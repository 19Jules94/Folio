package dev.folio

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.room.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*


@Entity(primaryKeys=["key","part"])
data class Block(val key:String,val part:Int,val bytes:ByteArray)

@Dao abstract class Blocks {
    @Query("SELECT * FROM Block ORDER BY part") abstract fun read():List<Block>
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

    private var saved=emptyMap<String,Page>()
    fun load():Library{
        val records=dao.read().groupBy{it.key}
        if(records.isEmpty())return Library()
        fun data(id:String)=java.io.ByteArrayOutputStream().apply{
            records.getValue(id).forEach{write(it.bytes)}
        }.toString("UTF-8")
        val index=readIndex(data("index"))
        return index.copy(books=index.books.map{book->book.copy(pages=book.pages.map{
            decodePage(data(it.id)).also{decoded->require(decoded.id==it.id)}
        })}).also{saved=it.pagesById()}
    }
    private fun Library.pagesById()=books.flatMap{it.pages}.associateBy{it.id}
    fun save(state:Library){
        val pages=state.pagesById()
        val index=state.copy(books=state.books.map{b->b.copy(pages=b.pages.map{it.copy(lines=emptyList())})})
        val changes=mutableMapOf("index" to codec.encodeToString(index).encodeToByteArray())
        pages.forEach{(id,page)->if(saved[id]!==page)changes[id]=codec.encodeToString(page).encodeToByteArray()}
        dao.commit(changes,saved.keys-pages.keys)
        saved=pages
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
            try {current.value=archive.load()}catch(e:Exception){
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
    @Synchronized fun update(change:(Library)->Library){
        val next=change(checkNotNull(current.value))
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
    fun preferences(p:Prefs)=store.update{it.copy(prefs=p)}
    fun put(b:Book)=store.update{lib->lib.copy(books=lib.books.filterNot{it.id==b.id}+b.copy(changed=System.currentTimeMillis()))}
    fun visit(id:String,page:String)=store.update{lib->lib.copy(books=lib.books.map{
        if(it.id==id)it.copy(lastPage=page,opened=System.currentTimeMillis()) else it
    })}
    fun trash(b:Book)=store.update{lib->lib.copy(books=lib.books.map{
        if(it.id==b.id)it.copy(trashed=!it.trashed) else it
    })}
    fun delete(b:Book)=store.update{lib->lib.copy(books=lib.books.filterNot{it.id==b.id})}
    fun folder(name:String)=store.update{it.copy(folders=it.folders+Folder(name.trim()))}
}




