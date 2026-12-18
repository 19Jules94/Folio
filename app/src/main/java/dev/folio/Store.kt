package dev.folio

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock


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
            write(key,data)
        }
    }
    @Query("SELECT EXISTS(SELECT 1 FROM Block WHERE `key`=:id)") abstract fun exists(id:String):Boolean
    @Transaction open fun importBooks(index:ByteArray,pages:Map<String,ByteArray>){
        pages.forEach{(id,data)->
            check(!exists(id))
            write(id,data)
        }
        remove("index")
        write("index",index)
    }
    private fun write(key:String,data:ByteArray){
        val chunk=256*1024
        for(i in data.indices step chunk) insert(Block(key,i/chunk,data.copyOfRange(i,minOf(data.size,i+chunk))))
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
    private fun Library.index()=copy(books=books.map{b->b.copy(pages=b.pages.map{it.copy(lines=emptyList())})})
    fun save(state:Library){
        val pages=state.pagesById()
        val changes=mutableMapOf("index" to codec.encodeToString(state.index()).encodeToByteArray())
        pages.forEach{(id,page)->
            if(!page.cold&&saved[id]?.get()!==page&&hydrated[id]?.get()!==page)
                changes[id]=codec.encodeToString(page).encodeToByteArray()
        }
        dao.commit(changes,saved.keys-pages.keys)
        changes.keys.forEach{hydrated.remove(it)}
        hydrated.keys.retainAll(pages.keys)
        saved=pages.mapValues{java.lang.ref.WeakReference(it.value)}
    }
    internal fun importBooks(before:Library,merged:Library):Library{
        val books=merged.books.drop(before.books.size)
        val pages=books.flatMap{it.pages}.associate{it.id to codec.encodeToString(it).encodeToByteArray()}
        val state=merged.copy(books=before.books+books.map{book->
            book.copy(pages=book.pages.map{it.copy(lines=emptyList(),cold=true)})
        })
        val savedAfter=state.pagesById().mapValues{java.lang.ref.WeakReference(it.value)}
        dao.importBooks(codec.encodeToString(state.index()).encodeToByteArray(),pages)
        saved=savedAfter
        return state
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
    private val disk=Mutex()
    private var deferredEdits:MutableList<(Library)->Library>?=null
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
                        disk.withLock {
                            archive.save(snapshot.state)
                            synchronized(this@Store){
                                failed.value=false
                                saving.value=snapshot.revision!=revision
                                if(!saving.value)committed.value=snapshot.revision
                            }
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
    internal suspend fun exportBackup(file:File,bookId:String?,appVersion:String)=afterSave { state ->
        val context=currentCoroutineContext()
        BackupFormat.write(file,state,bookId,appVersion,context::ensureActive,archive::resolve)
    }
    internal suspend fun importBackup(backup:Backup,allowCopies:Boolean):ImportSummary {
        var result:ImportSummary?=null
        afterSave(reserveEdits=true){ before ->
            try {
                currentCoroutineContext().ensureActive()
                val summary=backup.summary(before)
                val merged=backup.merge(before,allowCopies)
                withContext(NonCancellable){
                    val imported=archive.importBooks(before,merged)
                    synchronized(this@Store){current.value=imported}
                    result=summary.copy(folders=merged.folders.size-before.folders.size)
                }
            } finally {
                synchronized(this){
                    val edits=checkNotNull(deferredEdits)
                    deferredEdits=null
                    edits.forEach(::update)
                }
            }
        }
        return checkNotNull(result)
    }
    private suspend fun afterSave(reserveEdits:Boolean=false,action:suspend (Library)->Unit)=withContext(Dispatchers.IO){
        while(true){
            combine(saving,failed){pending,error->!pending||error}.first{it}
            val done=disk.withLock{
                val snapshot=synchronized(this@Store){
                    if(failed.value)throw BackupException(BackupProblem.Save)
                    if(saving.value)null else checkNotNull(current.value).also{
                        if(reserveEdits)deferredEdits=mutableListOf()
                    }
                }
                if(snapshot!=null)action(snapshot)
                snapshot!=null
            }
            if(done)break
        }
    }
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
        deferredEdits?.let{it.add(change);return}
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
