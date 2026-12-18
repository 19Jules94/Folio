package dev.folio

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test

class BackupStoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private inline fun withDatabase(block: (FolioDb) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder(context, FolioDb::class.java).build()
        try {
            block(db)
        } finally {
            db.close()
        }
    }
    private suspend fun Store.loaded() = withTimeout(10_000) { state.filterNotNull().first() }
    private suspend fun Store.saved() = withTimeout(10_000) { saving.first { !it } }
    private suspend fun CountDownLatch.waitForSignal() = withContext(Dispatchers.IO) {
        assertTrue(await(10, TimeUnit.SECONDS))
    }

    @Test fun exportWaitsForOutstandingWritesAndIncludesDenseAndLegacyPages() = runBlocking {
        withDatabase { db ->
            val legacyId = uid()
            val strokeId = uid()
            val old = Book("Anterior", pages = listOf(Page(4, legacyId)))
            val legacy = """{"paper":4,"id":"$legacyId","lines":[{"tool":"Pen","color":-1,"width":2.4,"alpha":210,"id":"$strokeId","points":[{"x":3,"y":4,"p":0.2,"time":15,"tilt":0.1}]}]}"""
            val dao = db.blocks()
            dao.commit(mapOf("index" to codec.encodeToString(Library(listOf(old))).encodeToByteArray(),
                legacyId to legacy.encodeToByteArray()), emptySet())
            val started = CountDownLatch(1)
            val release = CountDownLatch(1)
            val store = Store(Archive(object : DelegatingBlocks(dao) {
                override fun commit(changes: Map<String, ByteArray>, deleted: Set<String>) {
                    started.countDown()
                    check(release.await(10, TimeUnit.SECONDS))
                    super.commit(changes, deleted)
                }
            }))
            val initial = store.loaded()
            assertTrue(initial.books.single().pages.single().cold)
            val dense = Page(lines = listOf(Line(Tool.Pencil, -1, 5f, 160, List(22_000) { i ->
                Sample((i % 800).toFloat(), (i % 1100).toFloat(), .58f, i.toLong(), .1f)
            })))
            val newer = Page(lines = listOf(Figure(Kind.Circle, Sample(10f, 14f), 5f, 5f, fill = -2)))
            val file = File.createTempFile("folio-test-", ".folio", context.cacheDir)
            try {
                store.update { it.copy(books = listOf(it.books.single().copy(pages = listOf(it.books.single().pages.single(), dense)))) }
                started.waitForSignal()
                store.update { state -> state.copy(books = listOf(state.books.single().let {
                    it.copy(pages = it.pages + newer, lastPage = newer.id)
                })) }
                val exported = async(start = CoroutineStart.UNDISPATCHED) { store.exportBackup(file, null, "0.5.0") }
                assertFalse(exported.isCompleted)
                release.countDown()
                withTimeout(10_000) { exported.await() }
                val result = BackupFormat.read(file).library.books.single()
                assertEquals(listOf(decodePage(legacy), dense, newer), result.pages)
                assertEquals(newer.id, result.lastPage)
                assertTrue(dao.parts(dense.id).size > 1)
                assertEquals(legacy, dao.parts(legacyId).single().bytes.decodeToString())
            } finally {
                release.countDown()
                file.delete()
            }
        }
    }

    @Test fun failedPendingWriteBlocksExportAndImport() = runBlocking {
        withDatabase { db ->
            val fail = AtomicBoolean(true)
            val store = Store(Archive(object : DelegatingBlocks(db.blocks()) {
                override fun commit(changes: Map<String, ByteArray>, deleted: Set<String>) {
                    if (fail.get()) throw IOException("Injected write failure")
                    super.commit(changes, deleted)
                }
            }))
            store.loaded()
            store.update { Library(listOf(Book("Pendiente"))) }
            withTimeout(10_000) { store.failed.first { it } }
            val file = File.createTempFile("folio-test-", ".folio", context.cacheDir)
            try {
                suspend fun verify(action: suspend () -> Unit) {
                    val failure = runCatching { withTimeout(10_000) { action() } }.exceptionOrNull()
                    assertEquals(BackupProblem.Save, (failure as? BackupException)?.problem)
                }
                verify { store.exportBackup(file, null, "0.5.0") }
                verify { store.importBackup(Backup(BackupKind.Book, Library(listOf(Book("Copia")))), false) }
                assertEquals(0L, file.length())
                assertTrue(db.blocks().read().isEmpty())
            } finally {
                file.delete()
                fail.set(false)
                store.retrySave()
                store.saved()
            }
        }
    }

    @Test fun rollsBackPagesAndIndexOnCommitFailureAndCanRetry() = runBlocking {
        withDatabase { db ->
            val dao = db.blocks()
            val folder = Folder("Actual")
            val existing = Library(listOf(Book("Actual", folder.id)), listOf(folder), Prefs(theme = 2))
            Archive(dao).save(existing)
            val store = Store(Archive(dao))
            val before = store.loaded()
            val incoming = Library(listOf(Book("Copia", trashed = true), Book("Otro")))
            val backup = Backup(BackupKind.Library, incoming)
            val importedId = incoming.books.last().pages.single().id
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_import BEFORE INSERT ON Block
                WHEN NEW.`key` = 'index' AND EXISTS (SELECT 1 FROM Block WHERE `key` = '$importedId')
                BEGIN SELECT RAISE(ABORT, 'Injected index failure'); END
            """.trimIndent())
            assertNotNull(runCatching { store.importBackup(backup, false) }.exceptionOrNull())
            assertEquals(before, store.state.value)
            assertEquals(existing, Archive(dao).load())
            assertTrue(incoming.books.all { dao.parts(it.pages.single().id).isEmpty() })
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_import")
            val summary = store.importBackup(backup, false)
            assertEquals(ImportSummary(2, 1, 2, 0, 0), summary)
            assertEquals(existing.copy(books = existing.books + incoming.books), Archive(dao).load())
            assertTrue(store.state.value!!.books.drop(1).all { it.pages.single().cold })
        }
    }

    @Test fun restoresCompleteBackupIntoAnEmptyDatabase() = runBlocking {
        withDatabase { db ->
            val folders = listOf(Folder("Vacía"), Folder("Trabajo"))
            val page = Page(5, lines = listOf(Figure(Kind.Arrow, Sample(14f, 27f), 12f, 0f, .8f)))
            val book = Book("Activo", folders.last().id, 1, 2, true, listOf(Page(7), page),
                lastPage = page.id, viewport = Viewport(page.id, 1.6f, 52f, 45f))
            val library = Library(listOf(Book("Papelera", trashed = true), book), folders)
            val file = File.createTempFile("folio-test-", ".foliobackup", context.cacheDir)
            try {
                BackupFormat.write(file, library, null, "0.5.0")
                val store = Store(Archive(db.blocks()))
                assertEquals(Library(), store.loaded())
                store.importBackup(BackupFormat.read(file), false)
                assertEquals(library, Archive(db.blocks()).load())
            } finally {
                file.delete()
            }
        }
    }

    @Test fun importsAfterPendingWriteAndKeepsEditsDuringCommit() = runBlocking {
        withDatabase { db ->
            val dao = db.blocks()
            val started = CountDownLatch(1)
            val release = CountDownLatch(1)
            val store = Store(Archive(object : DelegatingBlocks(dao) {
                override fun importBooks(index: ByteArray, pages: Map<String, ByteArray>) {
                    started.countDown()
                    check(release.await(10, TimeUnit.SECONDS))
                    super.importBooks(index, pages)
                }
            }))
            store.loaded()
            val existing = Book("Pendiente")
            val folder = Folder("Nueva")
            val imported = Book("Copia", folder.id)
            val file = File.createTempFile("folio-test-", ".foliobackup", context.cacheDir)
            try {
                val source = Library(listOf(imported), listOf(folder))
                BackupFormat.write(file, source, null, "0.5.0")
                val backup = BackupFormat.read(file)
                store.update { Library(listOf(existing), prefs = Prefs(theme = 2)) }
                val applied = async { store.importBackup(backup, false) }
                started.waitForSignal()
                store.update { it.copy(prefs = it.prefs.copy(finger = true)) }
                assertEquals(listOf(existing), store.state.value!!.books)
                release.countDown()
                assertEquals(ImportSummary(1, 0, 1, 1, 0), applied.await())
                store.saved()
                assertEquals(Library(listOf(existing, imported), listOf(folder), Prefs(theme = 2, finger = true)), Archive(dao).load())
            } finally {
                release.countDown()
                file.delete()
            }
        }
    }

    private open class DelegatingBlocks(private val dao: Blocks) : Blocks() {
        override fun read() = dao.read()
        override fun parts(id: String) = dao.parts(id)
        override fun exists(id: String) = dao.exists(id)
        override fun insert(block: Block) = dao.insert(block)
        override fun remove(key: String) = dao.remove(key)
        override fun commit(changes: Map<String, ByteArray>, deleted: Set<String>) = dao.commit(changes, deleted)
        override fun importBooks(index: ByteArray, pages: Map<String, ByteArray>) = dao.importBooks(index, pages)
    }
}
