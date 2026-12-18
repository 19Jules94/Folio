package dev.folio

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupTest {
    @get:Rule val temp = TemporaryFolder()
    private val folder = Folder("Taller")
    private val ink = Line(Tool.Pen, -109, 3.2f, 190,
        listOf(Sample(-5f, 7f, .73f, 123, .2f), Sample(8f, 21f, 1.15f, 149, .4f)), smoothing = .3f)
    private val shape = Figure(Kind.Triangle, Sample(60f, 85f), 35f, 22f, .45f, -23, 3f, 180, -5, apex = .72f)
    private val page = Page(4, lines = listOf(shape, ink))
    private val book = Book("Ideas", folder.id, 4, 2, true, listOf(Page(7), page), true,
        created = 7, changed = 19, lastPage = page.id, opened = 16, viewport = Viewport(page.id, 2.5f, 41f, -2f))
    private val trash = Book("Archivo", trashed = true)
    private val library = Library(listOf(book, trash), listOf(Folder("Vacía"), folder), Prefs(theme = 2))
    private fun export(id: String? = null) = temp.newFile().also { BackupFormat.write(it, library, id, "0.5.0") }
    private fun pagePath() = "books/${book.id}/pages/${page.id}.json"

    @Test fun notebookRoundTrip() {
        val result = BackupFormat.read(export(book.id))
        assertEquals(BackupKind.Book, result.kind)
        assertEquals(Library(listOf(book), listOf(folder)), result.library)
        assertEquals(trash, BackupFormat.read(export(trash.id)).library.books.single())
    }

    @Test fun fullLibraryRoundTripAndMergeIntoEmptyLibrary() {
        val result = BackupFormat.read(export())
        assertEquals(BackupKind.Library, result.kind)
        assertEquals(library.copy(prefs = Prefs()), result.library)
        assertEquals(library, result.merge(Library(prefs = library.prefs), allowCopies = false))
    }

    @Test fun emptyLibrary() {
        val file = temp.newFile()
        BackupFormat.write(file, Library(), null, "0.5.0")
        assertEquals(Library(), BackupFormat.read(file).library)
    }

    @Test fun copyRemapsConflictsAndKeepsFreeIdsAndPageReferences() {
        val current = Library(
            listOf(book.copy(pages = listOf(page), name = "Actual")),
            listOf(folder.copy(name = "Otra")),
            Prefs(theme = 1, smart = false)
        )
        val incoming = BackupFormat.read(export())
        assertEquals(3, incoming.summary(current).conflicts)
        assertThrows(ImportConflict::class.java) { incoming.merge(current, allowCopies = false) }
        val merged = incoming.merge(current, allowCopies = true)
        val copy = merged.books[1]
        assertEquals(current.books[0], merged.books[0])
        assertEquals(current.folders[0], merged.folders[0])
        assertEquals(library.folders.first(), merged.folders[1])
        assertEquals(trash, merged.books.last())
        assertEquals(current.prefs, merged.prefs)
        assertNotEquals(book.id, copy.id)
        assertNotEquals(folder.id, copy.folder)
        assertEquals(Folder(folder.name, copy.folder!!), merged.folders.last())
        val newPageId = copy.pages.last().id
        assertNotEquals(page.id, newPageId)
        assertEquals(book.copy(id = copy.id, folder = copy.folder, pages = listOf(book.pages.first(), page.copy(id = newPageId)),
            lastPage = newPageId, viewport = book.viewport!!.copy(page = newPageId)), copy)
    }

    @Test fun identicalFolderIsReused() {
        val backup = BackupFormat.read(export(book.id))
        val current = Library(folders = listOf(folder))
        assertEquals(0, backup.summary(current).conflicts)
        assertEquals(Library(listOf(book), listOf(folder)), backup.merge(current, allowCopies = false))
    }

    @Test fun legacyPageInsideV1Backup() {
        val archive = contents(export(book.id))
        val legacy = """{"paper":4,"id":"${page.id}","lines":[${codec.encodeToString(ink)}]}"""
        val expected = book.copy(pages = listOf(book.pages.first(), page.copy(lines = listOf(ink))))
        for (contents in listOf(legacy, legacy.dropLast(1) + ",\"revision\":1}")) {
            replacePayload(archive, pagePath(), contents.encodeToByteArray())
            assertEquals(expected, BackupFormat.read(zip(archive)).library.books.single())
        }
    }

    @Test fun rejectsChecksumMismatchTruncationAndFutureVersion() {
        val good = export()
        val archive = contents(good)
        archive[pagePath()] = archive.getValue(pagePath()).also { it[it.lastIndex] = ' '.code.toByte() }
        assertThrows(Exception::class.java) { BackupFormat.read(zip(archive)) }
        val truncated = temp.newFile().also { it.writeBytes(good.readBytes().dropLast(10).toByteArray()) }
        assertThrows(Exception::class.java) { BackupFormat.read(truncated) }
        val future = contents(good)
        future["manifest.json"] = future.getValue("manifest.json").decodeToString()
            .replace("\"formatVersion\":1", "\"formatVersion\":2").encodeToByteArray()
        val error = assertThrows(BackupException::class.java) { BackupFormat.read(zip(future)) }
        assertEquals(BackupProblem.Version, error.problem)
    }

    @Test fun rejectsUnexpectedUnsafeAndDuplicateEntries() {
        val unexpected = contents(export())
        unexpected["extra.json"] = "{}".encodeToByteArray()
        assertThrows(Exception::class.java) { BackupFormat.read(zip(unexpected)) }
        for (path in listOf("../library.json", "/library.json", "books\\book.json")) {
            val archive = contents(export())
            val original = archive.remove("library.json")!!
            archive[path] = original
            archive["manifest.json"] = archive.getValue("manifest.json").decodeToString()
                .replace("\"path\":\"library.json\"", "\"path\":" + JsonPrimitive(path)).encodeToByteArray()
            assertThrows(Exception::class.java) { BackupFormat.read(zip(archive)) }
        }
        val good = export(book.id)
        val bytes = good.readBytes()
        val old = pagePath().encodeToByteArray()
        val replacement = "books/${book.id}/pages/${book.pages.first().id}.json".encodeToByteArray()
        var matches = 0
        for (offset in 0..bytes.size - old.size) {
            if (old.indices.all { bytes[offset + it] == old[it] }) {
                replacement.copyInto(bytes, offset)
                matches++
            }
        }
        assertEquals(2, matches)
        val duplicate = temp.newFile().also { it.writeBytes(bytes) }
        assertThrows(Exception::class.java) { BackupFormat.read(duplicate) }
    }

    @Test fun rejectsInvalidGeometryReferencesTypesAndMissingIdsWithValidHash() {
        val mutations = listOf<(String) -> String>(
            { it.replace("\"width\":3.0", "\"width\":-3.0") },
            { it.replace("\"apex\":0.72", "\"apex\":2.0") },
            { it.replace("\"id\":\"${ink.id}\"", "\"id\":\"${shape.id}\"") },
            { it.replace(",\"id\":\"${ink.id}\"", "") },
            { it.replace("\"id\":\"${page.id}\"", "\"id\":\"${uid()}\"") },
            { it.replace("\"type\":\"shape\"", "\"type\":\"text\"") },
            { it.replace("\"revision\":2", "\"revision\":3") }
        )
        val original = contents(export(book.id))
        mutations.forEach { mutation ->
            val archive = original.toMutableMap()
            val data = archive.getValue(pagePath()).decodeToString()
            val damaged = mutation(data)
            assertNotEquals(data, damaged)
            replacePayload(archive, pagePath(), damaged.encodeToByteArray())
            assertThrows(Exception::class.java) { BackupFormat.read(zip(archive)) }
        }
        val metaPath = "books/${book.id}/book.json"
        val metadata = original.getValue(metaPath).decodeToString().replace("\"lastPage\":\"${page.id}\"", "\"lastPage\":\"${uid()}\"")
        replacePayload(original, metaPath, metadata.encodeToByteArray())
        assertThrows(Exception::class.java) { BackupFormat.read(zip(original)) }
    }

    @Test fun rejectsOversizePageAndCompressedFileBeforeDecoding() {
        val archive = contents(export())
        replacePayload(archive, pagePath(), ByteArray(BackupFormat.maxPage + 1) { ' '.code.toByte() })
        val bomb = zip(archive)
        assertTrue(bomb.length() < 32 * 1024)
        assertEquals(BackupProblem.Limit, assertThrows(BackupException::class.java) { BackupFormat.read(bomb) }.problem)
        val oversized = temp.newFile()
        java.io.RandomAccessFile(oversized, "rw").use { it.setLength(BackupFormat.maxFile.toLong() + 1) }
        assertEquals(BackupProblem.Limit, assertThrows(BackupException::class.java) { BackupFormat.read(oversized) }.problem)
    }

    private fun contents(file: File): MutableMap<String, ByteArray> = ZipFile(file).use { zip ->
        zip.entries().asSequence().associate { it.name to zip.getInputStream(it).use { input -> input.readBytes() } }.toMutableMap()
    }

    private fun zip(entries: Map<String, ByteArray>): File = temp.newFile().also { file ->
        ZipOutputStream(file.outputStream()).use { stream ->
            entries.forEach { (name, data) ->
                stream.putNextEntry(ZipEntry(name))
                stream.write(data)
                stream.closeEntry()
            }
        }
    }

    private fun replacePayload(archive: MutableMap<String, ByteArray>, path: String, data: ByteArray) {
        archive[path] = data
        val manifest = codec.parseToJsonElement(archive.getValue("manifest.json").decodeToString()).jsonObject
        val entries = manifest.getValue("entries").jsonArray.map { element ->
            val entry = element.jsonObject
            if (entry.getValue("path").jsonPrimitive.content != path) entry else buildJsonObject {
                put("path", path)
                put("size", data.size)
                put("sha256", MessageDigest.getInstance("SHA-256").digest(data).toHexString())
            }
        }
        archive["manifest.json"] = JsonObject(manifest + ("entries" to JsonArray(entries))).toString().encodeToByteArray()
    }
}
