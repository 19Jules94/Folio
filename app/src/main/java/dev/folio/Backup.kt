package dev.folio

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import kotlin.math.abs

@Serializable
internal enum class BackupKind {
    @SerialName("book") Book,
    @SerialName("library") Library
}

@Serializable
private data class BackupEntry(val path: String, val size: Int, val sha256: String)

@Serializable
private data class BackupManifest(
    val formatVersion: Int, val kind: BackupKind, val appVersion: String,
    val createdAt: String, val entries: List<BackupEntry>
)

@Serializable
private data class BackupIndex(val folders: List<Folder>, val books: List<String>)

@Serializable
private data class BackupBook(val book: Book, val folder: Folder? = null)

internal data class Backup(val kind: BackupKind, val library: Library)

internal enum class BackupProblem { Version, Limit, Save }
internal class BackupException(val problem: BackupProblem) : Exception()

internal object BackupFormat {
    internal const val maxFile = 26 * 1024 * 1024
    internal const val maxPage = 6 * 1024 * 1024
    private const val maxData = 24 * 1024 * 1024
    private const val maxMetadata = 1024 * 1024
    private const val maxEntries = 4096
    private const val maxSamples = 200_000
    private const val maxElements = 30_000
    private const val manifestPath = "manifest.json"
    private const val libraryPath = "library.json"
    private const val uuidPattern = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
    private val bookPath = Regex("books/($uuidPattern)/book\\.json")
    private val pagePath = Regex("books/($uuidPattern)/pages/($uuidPattern)\\.json")
    private val hashPattern = Regex("[0-9a-f]{64}")
    private val json = Json(codec) { ignoreUnknownKeys = false }

    fun write(
        file: File, source: Library, bookId: String?, appVersion: String,
        checkActive: () -> Unit = {}, resolve: (Page) -> Page = { it }
    ) {
        val kind = if (bookId == null) BackupKind.Library else BackupKind.Book
        val books = if (bookId == null) source.books else listOf(source.books.single { it.id == bookId })
        limit(books.size.toLong() + books.sumOf { it.pages.size.toLong() } + 2 <= maxEntries)
        val entries = mutableListOf<BackupEntry>()
        val budget = Budget()
        var total = 0L
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            fun add(path: String, data: ByteArray) {
                checkActive()
                limit(data.size <= entryLimit(path))
                if (path != manifestPath) {
                    total += data.size
                    limit(total <= maxData)
                    entries += BackupEntry(path, data.size, hash(data))
                }
                zip.putNextEntry(ZipEntry(path))
                zip.write(data)
                zip.closeEntry()
            }
            if (kind == BackupKind.Library) {
                add(libraryPath, json.encodeToString(BackupIndex(source.folders, books.map { it.id })).encodeToByteArray())
            }
            books.forEach { book ->
                val folder = if (kind == BackupKind.Book) {
                    book.folder?.let { id -> source.folders.single { it.id == id } }
                } else null
                val base = "books/${book.id}"
                val index = book.copy(pages = book.pages.map { it.copy(lines = emptyList(), revision = 2) })
                add("$base/book.json", json.encodeToString(BackupBook(index, folder)).encodeToByteArray())
                book.pages.forEach { ref ->
                    checkActive()
                    val page = resolve(ref)
                    require(!page.cold && page.id == ref.id && page.paper == ref.paper)
                    validatePage(page, budget)
                    add("$base/pages/${page.id}.json", json.encodeToString(page).encodeToByteArray())
                }
            }
            val manifest = BackupManifest(1, kind, appVersion, Instant.now().toString(), entries)
            add(manifestPath, json.encodeToString(manifest).encodeToByteArray())
        }
        limit(file.length() <= maxFile)
    }

    fun read(file: File, checkActive: () -> Unit = {}): Backup {
        val entryCount = zipEntryCount(file)
        val records = mutableMapOf<String, BackupBook>()
        val pages = mutableMapOf<String, Page>()
        val budget = Budget()
        var index: BackupIndex? = null
        val manifest = ZipFile(file).use { zip ->
            val table = zip.entries().asSequence().associateByUnique { it.name }
            require(table.size == entryCount)
            val manifestEntry = requireNotNull(table[manifestPath])
            limit(manifestEntry.size in 1L..maxMetadata.toLong())
            val rawManifest = zip.getInputStream(manifestEntry).use { it.readBounded(maxMetadata, checkActive) }
            val root = tree(rawManifest)
            if (root["formatVersion"]?.jsonPrimitive?.int != 1) {
                throw BackupException(BackupProblem.Version)
            }
            val manifest = json.decodeFromJsonElement<BackupManifest>(root)
            require(manifest.appVersion.isNotBlank() && manifest.appVersion.length <= 100)
            require(manifest.createdAt.endsWith("Z"))
            Instant.parse(manifest.createdAt)
            val declared = manifest.entries.associateByUnique { it.path }
            require(table.keys == declared.keys + manifestPath && manifestPath !in declared)
            require(manifestEntry.size == rawManifest.size.toLong())
            limit(declared.values.sumOf { it.size.toLong() } <= maxData)
            declared.forEach { (path, entry) ->
                require(path == libraryPath || bookPath.matches(path) || pagePath.matches(path))
                limit(entry.size in 1..entryLimit(path))
                require(table.getValue(path).size == entry.size.toLong() && hashPattern.matches(entry.sha256))
            }
            val seen = mutableSetOf<String>()
            ZipInputStream(file.inputStream().buffered()).use { stream ->
                while (true) {
                    checkActive()
                    val local = stream.nextEntry ?: break
                    val path = local.name
                    require(seen.add(path))
                    val central = table.getValue(path)
                    val data = stream.readBounded(central.size.toInt(), checkActive)
                    require(local.size == central.size && local.crc == central.crc && data.size.toLong() == central.size)
                    if (path == manifestPath) {
                        require(data.contentEquals(rawManifest))
                        continue
                    }
                    require(hash(data) == declared.getValue(path).sha256)
                    val objectData = tree(data)
                    when {
                        path == libraryPath -> {
                            objectData.getValue("folders").jsonArray.forEach { requireId(it.jsonObject) }
                            index = json.decodeFromJsonElement<BackupIndex>(objectData)
                        }
                        bookPath.matches(path) -> {
                            val metadata = objectData.getValue("book").jsonObject
                            requireId(metadata)
                            require("created" in metadata && "changed" in metadata)
                            metadata.getValue("pages").jsonArray.forEach { requireId(it.jsonObject) }
                            objectData["folder"]?.takeUnless { it == JsonNull }?.let { requireId(it.jsonObject) }
                            records[path] = json.decodeFromJsonElement<BackupBook>(objectData)
                        }
                        else -> {
                            requireId(objectData)
                            val elements = (objectData["elements"] ?: objectData.getValue("lines")).jsonArray
                            elements.forEach { requireId(it.jsonObject) }
                            pages[path] = decodePage(objectData, json).also { validatePage(it, budget) }
                        }
                    }
                }
            }
            require(seen == table.keys)
            manifest
        }
        val library = when (manifest.kind) {
            BackupKind.Book -> {
                require(index == null && records.size == 1)
                val record = records.values.single()
                BackupIndex(listOfNotNull(record.folder), listOf(record.book.id))
            }
            BackupKind.Library -> requireNotNull(index)
        }
        val folders = library.folders.associateByUnique { it.id }
        folders.values.forEach { require(valid(it.name) && canonicalId(it.id)) }
        val pageIds = mutableSetOf<String>()
        require(library.books.size == records.size && library.books.toSet().size == records.size)
        val books = library.books.map { id ->
            val record = records.getValue("books/$id/book.json")
            val book = record.book
            require(canonicalId(id) && book.id == id && book.format in 0..2 && book.cover in 0..7)
            require(book.folder == null || book.folder in folders)
            if (manifest.kind == BackupKind.Book) require(book.folder == record.folder?.id)
            else require(record.folder == null)
            val restored = book.pages.map { ref ->
                require(canonicalId(ref.id) && pageIds.add(ref.id) && ref.lines.isEmpty() && ref.revision == 2)
                val page = requireNotNull(pages.remove("books/$id/pages/${ref.id}.json"))
                require(page.id == ref.id && page.paper == ref.paper)
                page
            }
            require(book.lastPage == null || restored.any { it.id == book.lastPage })
            book.viewport?.let { view ->
                require(restored.any { it.id == view.page } && view.zoom > 0 && bounded(view.zoom))
                require(bounded(view.x) && bounded(view.y))
            }
            book.copy(pages = restored)
        }
        require(pages.isEmpty())
        return Backup(manifest.kind, Library(books, library.folders))
    }

    // Bound the central directory before opening ZipFile. Format v1 uses a single ZIP32 disk.
    private fun zipEntryCount(file: File): Int = RandomAccessFile(file, "r").use { zip ->
        val length = zip.length()
        limit(length <= maxFile)
        require(length >= 22)
        zip.seek(length - 22)
        require(zip.readInt() == 0x504b0506 && zip.readInt() == 0)
        fun shortLE() = java.lang.Short.reverseBytes(zip.readShort()).toInt() and 0xffff
        fun intLE() = Integer.reverseBytes(zip.readInt()).toLong() and 0xffffffffL
        val diskEntries = shortLE()
        val entries = shortLE()
        limit(entries in 1..maxEntries)
        require(diskEntries == entries)
        val size = intLE()
        val position = intLE()
        limit(size <= maxMetadata)
        require(position + size == length - 22 && shortLE() == 0)
        entries
    }

    private fun entryLimit(path: String) = if (pagePath.matches(path)) maxPage else maxMetadata

    private fun tree(bytes: ByteArray): JsonObject {
        val text = bytes.decodeToString(throwOnInvalidSequence = true)
        var depth = 0
        var tokens = 0
        var quoted = false
        var escaped = false
        for (c in text) {
            if (quoted) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') quoted = false
            } else when (c) {
                '"' -> quoted = true
                '{', '[' -> {
                    limit(++depth <= 16)
                    limit(++tokens <= 650_000)
                }
                '}', ']' -> require(--depth >= 0)
                ',', ':' -> limit(++tokens <= 650_000)
            }
        }
        return json.parseToJsonElement(text).jsonObject
    }

    private fun requireId(data: JsonObject) {
        require(canonicalId(data.getValue("id").jsonPrimitive.content))
    }

    private fun validatePage(page: Page, budget: Budget) {
        require(canonicalId(page.id) && page.paper in 0..7 && page.revision == 2)
        budget.elements += page.lines.size
        limit(budget.elements <= maxElements)
        val ids = mutableSetOf<String>()
        page.lines.forEach { item ->
            require(canonicalId(item.id) && ids.add(item.id))
            require(item.width > 0 && bounded(item.width) && item.alpha in 0..255)
            when (item) {
                is Line -> {
                    require(item.points.isNotEmpty() && item.smoothing in 0f..1f)
                    budget.samples += item.points.size
                    limit(budget.samples <= maxSamples)
                    item.points.forEach(::validateSample)
                }
                is Figure -> {
                    validateSample(item.center)
                    require(item.w > 0 && bounded(item.w) && bounded(item.h) && bounded(item.angle))
                    require(if (item.kind.closed) item.h > 0 else item.h >= 0)
                    require(item.apex in 0f..1f)
                }
            }
        }
    }

    private fun validateSample(point: Sample) {
        require(bounded(point.x) && bounded(point.y) && bounded(point.tilt) && point.p >= 0 && bounded(point.p) && point.time >= 0)
    }

    private fun bounded(value: Float) = abs(value) <= 1_000_000f
    private class Budget(var samples: Int = 0, var elements: Int = 0)

    private fun hash(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
}

internal fun canonicalId(value: String): Boolean =
    value.length == 36 && runCatching { UUID.fromString(value).toString() == value }.getOrDefault(false)

private fun <T, K> Sequence<T>.associateByUnique(key: (T) -> K): Map<K, T> =
    linkedMapOf<K, T>().apply { this@associateByUnique.forEach { require(put(key(it), it) == null) } }

private fun <T, K> Iterable<T>.associateByUnique(key: (T) -> K) = asSequence().associateByUnique(key)

internal fun limit(ok: Boolean) {
    if (!ok) throw BackupException(BackupProblem.Limit)
}

private fun InputStream.readBounded(max: Int, checkActive: () -> Unit): ByteArray =
    ByteArrayOutputStream().also { copyBackupTo(it, max, checkActive) }.toByteArray()

internal fun InputStream.copyBackupTo(output: OutputStream, max: Int, checkActive: () -> Unit) {
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        checkActive()
        val size = read(buffer)
        if (size == -1) return
        total += size
        limit(total <= max)
        output.write(buffer, 0, size)
    }
}
