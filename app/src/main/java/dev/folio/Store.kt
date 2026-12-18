package dev.folio

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*


@Entity(primaryKeys=["key","part"])
data class Block(val key:String,val part:Int,val bytes:ByteArray)

@Dao abstract class Blocks {
    @Query("SELECT * FROM Block ORDER BY part") abstract fun read():List<Block>
    @Query("SELECT * FROM Block WHERE `key`=:id ORDER BY part") abstract fun parts(id:String):List<Block>
    @Query("DELETE FROM Block WHERE `key`=:key") abstract fun remove(key:String)
    @Insert abstract fun insert(block:Block)
    @Transaction open fun commit(changes:Map<String,ByteArray>,deleted:Set<String>){
        deleted.forEach(::remove)
        changes.forEach{(key,data)->
            remove(key)
            val chunk=256*1024
            for(i in data.indices step chunk) insert(Block(key,i/chunk,data.copyOfRange(i,minOf(data.size,i+chunk))))
        }
    }
}
@Database(entities=[Block::class],version=1,exportSchema=false)
abstract class FolioDb:RoomDatabase(){ abstract fun blocks():Blocks }

// Additive index migration. Legacy page records remain independent and untouched.
internal fun readIndex(data:String):Library{
    val index=codec.decodeFromString<Library>(data)
    return index.copy(books=index.books.map{book->
        if(book.lastPage==null||book.pages.any{it.id==book.lastPage})book else book.copy(lastPage=null)
    })
}

class Archive(private val dao:Blocks){

    private val hydrated=java.util.concurrent.ConcurrentHashMap<String,java.lang.ref.WeakReference<Page>>()
    private var saved=emptyMap<String,java.lang.ref.WeakReference<Page>>()
    private fun data(id:String):String{
        val parts=dao.parts(id)
        require(parts.isNotEmpty())
        return java.io.ByteArrayOutputStream().apply{
            parts.forEachIndexed{i,block->require(i==block.part);write(block.bytes)}
        }.toString("UTF-8")
    }
    fun resolve(page:Page):Page=if(!page.cold)page else decodePage(data(page.id)).also{
        require(it.id==page.id)
        hydrated[it.id]=java.lang.ref.WeakReference(it)
    }
    fun load(lazy:Boolean=false):Library{
        if(dao.parts("index").isEmpty()){
            check(dao.read().isEmpty())
            return Library()
        }
        val index=readIndex(data("index"))
        return index.copy(books=index.books.map{book->book.copy(pages=book.pages.map{
            val ref=it.copy(cold=true)
            if(lazy)ref else resolve(ref)
        })}).also{saved=it.pagesById().mapValues{java.lang.ref.WeakReference(it.value)}}
    }
    private fun Library.pagesById()=books.flatMap{it.pages}.associateBy{it.id}
    fun save(state:Library){
        val pages=state.pagesById()
        val index=state.copy(books=state.books.map{b->b.copy(pages=b.pages.map{it.copy(lines=emptyList())})})
        val changes=mutableMapOf("index" to codec.encodeToString(index).encodeToByteArray())
        pages.forEach{(id,page)->
            if(!page.cold&&saved[id]?.get()!==page&&hydrated[id]?.get()!==page)
                changes[id]=codec.encodeToString(page).encodeToByteArray()
        }
        dao.commit(changes,saved.keys-pages.keys)
        changes.keys.forEach{hydrated.remove(it)}
        hydrated.keys.retainAll(pages.keys)
        saved=pages.mapValues{java.lang.ref.WeakReference(it.value)}
    }
}

class Store(private val archive:Archive){
    private data class Pending(val state:Library,val revision:Long)
    private var revision=0L

    val saving=MutableStateFlow(false)
    private val queue=Channel<Pending>(Channel.CONFLATED)
    private val current=MutableStateFlow<Library?>(null)
    val state=current.asStateFlow()
    val failed=MutableStateFlow(false)
    val committed=MutableStateFlow(0L)
    private val retry=Channel<Unit>(Channel.CONFLATED)
    fun retrySave(){retry.trySend(Unit)}
    init {
        CoroutineScope(Dispatchers.IO).launch{
            try {current.value=archive.load(lazy=true)}catch(e:Exception){
                android.util.Log.e("Folio","Read: ${e.javaClass.simpleName}")
                failed.value=true
                return@launch
            }
            for(snapshot in queue){
                while(true){
                    try{
                        archive.save(snapshot.state)
                        synchronized(this@Store){
                            failed.value=false
                            saving.value=snapshot.revision!=revision
                            if(!saving.value)committed.value=snapshot.revision
                        }
                        break
                    }
                    catch(e:Exception){
                        android.util.Log.e("Folio","Save: ${e.javaClass.simpleName}")
                        failed.value=true
                        withTimeoutOrNull(1500){retry.receive()}
                    }
                }
            }
        }
    }
    val readError=MutableStateFlow(false)
    suspend fun resolve(page:Page)=withContext(Dispatchers.IO){archive.resolve(page)}
    // Never evict uncommitted edits. Hydration changes only the cache, not the revision.
    suspend fun window(id:String,center:Int){
        val book=current.value?.books?.find{it.id==id}?:return
        for(delta in listOf(0,1,-1,2,-2,3,-3,4,-4)){
            val ref=book.pages.getOrNull(center+delta)?:continue
            if(!ref.cold)continue
            val loaded=try{resolve(ref)}catch(e:CancellationException){throw e}
                catch(_:Exception){readError.value=true;return}
            synchronized(this){
                val lib=current.value!!
                current.value=lib.copy(books=lib.books.map{b->
                    if(b.id!=id)b else b.copy(pages=b.pages.map{if(it===ref)loaded else it})
                })
            }
        }
        readError.value=false
        trim(id,center)
    }
    @Synchronized fun trim(id:String,center:Int){
        val lib=current.value?:return
        if(saving.value||failed.value)return
        if(lib.books.none{b->b.pages.withIndex().any{(i,p)->!p.cold&&p.lines.isNotEmpty()&&(b.id!=id||kotlin.math.abs(center-i)>5)}})return
        current.value=lib.copy(books=lib.books.map{b->
            b.copy(pages=b.pages.mapIndexed{i,p->
                if(p.cold||p.lines.isEmpty()||b.id==id&&kotlin.math.abs(center-i)<=5)p
                else p.copy(lines=emptyList(),cold=true)
            })
        })
    }
    @Synchronized fun update(change:(Library)->Library){
        val next=change(checkNotNull(current.value))
        if(next==current.value)return
        saving.value=true
        current.value=next
        queue.trySend(Pending(next,++revision))
    }
    companion object {
        @Volatile private var instance:Store?=null
        internal fun useForTest(store:Store?){instance=store}
        fun get(context:Context)=instance?:synchronized(this){
            instance?:Store(Archive(Room.databaseBuilder(context.applicationContext,FolioDb::class.java,"folio.db").build().blocks())).also{instance=it}
        }
    }
}
class Desk(val store:Store):ViewModel(){
    fun duplicate(book:Book){
        viewModelScope.launch{
            try{
                val copy=withContext(Dispatchers.IO){book.copy(pages=book.pages.map{store.resolve(it)}).duplicate()}
                put(copy)
                store.readError.value=false
            }catch(e:CancellationException){throw e}
            catch(_:Exception){store.readError.value=true}
        }
    }
    fun preferences(p:Prefs)=store.update{it.copy(prefs=p)}
    fun put(b:Book)=store.update{lib->lib.copy(books=lib.books.filterNot{it.id==b.id}+b.copy(changed=System.currentTimeMillis()))}
    fun visit(id:String,page:String,view:Viewport?=null)=store.update{lib->lib.copy(books=lib.books.map{
        if(it.id==id)it.copy(lastPage=page,opened=System.currentTimeMillis(),viewport=view?:it.viewport?.takeIf{v->v.page==page}) else it
    })}
    fun trash(b:Book)=store.update{lib->lib.copy(books=lib.books.map{
        if(it.id==b.id)it.copy(trashed=!it.trashed) else it
    })}
    fun delete(b:Book)=store.update{lib->lib.copy(books=lib.books.filterNot{it.id==b.id})}
    fun folder(name:String)=store.update{it.copy(folders=it.folders+Folder(name.trim()))}
}
