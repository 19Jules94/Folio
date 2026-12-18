package dev.folio

internal data class ImportSummary(
    val books: Int, val trashed: Int, val pages: Int, val folders: Int, val conflicts: Int
)

internal class ImportConflict : Exception()

internal fun Backup.summary(current: Library): ImportSummary = ImportSummary(
    library.books.size,
    library.books.count { it.trashed },
    library.books.sumOf { it.pages.size },
    library.folders.size,
    ImportIds(current).countConflicts(library)
)

internal fun Backup.merge(current: Library, allowCopies: Boolean): Library {
    val ids = ImportIds(current)
    if (!allowCopies && ids.countConflicts(library) != 0) throw ImportConflict()
    // Reserve all original incoming IDs before generating replacements.
    val folderIds = replacements(ids.differentFolders(library), ids.folders.keys + library.folders.map { it.id })
    val bookIds = replacements(library.books.map { it.id }.filter { it in ids.books }, ids.books + library.books.map { it.id })
    val pageIds = replacements(library.books.flatMap { it.pages }.map { it.id }.filter { it in ids.pages },
        ids.pages + library.books.flatMap { book -> book.pages.map { it.id } })
    val folders = library.folders.filter { it != ids.folders[it.id] }.map { it.copy(id = folderIds[it.id] ?: it.id) }
    val books = library.books.map { book ->
        book.copy(
            id = bookIds[book.id] ?: book.id,
            folder = book.folder?.let { folderIds[it] ?: it },
            pages = book.pages.map { page -> pageIds[page.id]?.let { page.copy(id = it) } ?: page },
            lastPage = book.lastPage?.let { pageIds[it] ?: it },
            viewport = book.viewport?.let { it.copy(page = pageIds[it.page] ?: it.page) }
        )
    }
    return current.copy(books = current.books + books, folders = current.folders + folders)
}

private class ImportIds(current: Library) {
    val folders = current.folders.associateBy { it.id }
    val books = current.books.mapTo(mutableSetOf()) { it.id }
    val pages = current.books.flatMapTo(mutableSetOf()) { book -> book.pages.map { it.id } }

    fun differentFolders(incoming: Library) = incoming.folders.filter { it.id in folders && it != folders[it.id] }.map { it.id }

    fun countConflicts(incoming: Library): Int = differentFolders(incoming).size + incoming.books.count { it.id in books } +
        incoming.books.sumOf { book -> book.pages.count { it.id in pages } }
}

private fun replacements(conflicts: List<String>, reserved: Set<String>): Map<String, String> {
    val used = reserved.toMutableSet()
    return conflicts.associateWith {
        generateSequence(::uid).first { used.add(it) }
    }
}
