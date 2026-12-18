package dev.folio

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.*

internal sealed interface BackupStatus {
    data class Busy(val text: Int, val cancelable: Boolean = false) : BackupStatus
    data class Ready(val file: File, val name: String, val launched: Boolean = false) : BackupStatus
    data class Confirm(val backup: Backup, val summary: ImportSummary) : BackupStatus
    data class Message(val text: Int, val summary: ImportSummary? = null) : BackupStatus
}

internal class BackupTransfer(private val application: Application, private val store: Store) : ViewModel() {
    var status by mutableStateOf<BackupStatus?>(null)
        private set
    private var job: Job? = null

    fun prepare(book: Book?) {
        if (status != null || job?.isActive == true) return
        job = viewModelScope.launch {
            status = BackupStatus.Busy(R.string.backup_preparing, cancelable = true)
            var file: File? = null
            try {
                val context = currentCoroutineContext()
                withContext(Dispatchers.IO) {
                    val temp = File.createTempFile("folio-export-", ".zip", application.cacheDir)
                    file = temp
                    store.exportBackup(temp, book?.id, application.folioVersion())
                    BackupFormat.read(temp, context::ensureActive)
                }
                val name = if (book == null) "Folio.foliobackup" else {
                    val title = book.name.map { c -> if (c in "/\\:*?\"<>|" || c.isISOControl()) '_' else c }
                        .joinToString("").trim(' ', '.').ifBlank { "Folio" }
                    "$title.folio"
                }
                status = BackupStatus.Ready(checkNotNull(file), name)
                file = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                status = BackupStatus.Message(e.backupMessage(R.string.backup_prepare_error))
            } finally {
                clean(file)
            }
        }
    }

    fun launched() {
        val ready = status as? BackupStatus.Ready ?: return
        status = ready.copy(launched = true)
    }

    fun finishExport(uri: Uri?) {
        val ready = status as? BackupStatus.Ready
        if (ready == null) {
            if (uri != null && status == null) status = BackupStatus.Message(R.string.backup_copy_error)
            return
        }
        status = BackupStatus.Busy(R.string.backup_writing)
        job = viewModelScope.launch {
            try {
                if (uri != null) {
                    withContext(Dispatchers.IO + NonCancellable) {
                        check(uri.scheme == "content")
                        checkNotNull(application.contentResolver.openOutputStream(uri, "wt")).use { output ->
                            ready.file.inputStream().use { it.copyBackupTo(output, BackupFormat.maxFile) {} }
                        }
                    }
                }
                status = uri?.let { BackupStatus.Message(R.string.backup_exported) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                status = BackupStatus.Message(R.string.backup_copy_error)
            } finally {
                clean(ready.file)
            }
        }
    }

    fun read(uri: Uri?) {
        if (uri == null || status != null || job?.isActive == true) return
        job = viewModelScope.launch {
            status = BackupStatus.Busy(R.string.backup_reading, cancelable = true)
            var readingFile = true
            try {
                val scope = currentCoroutineContext()
                val backup = withContext(Dispatchers.IO) {
                    val file = File.createTempFile("folio-import-", ".zip", application.cacheDir)
                    try {
                        check(uri.scheme == "content")
                        checkNotNull(application.contentResolver.openInputStream(uri)).use { input ->
                            file.outputStream().use { input.copyBackupTo(it, BackupFormat.maxFile, scope::ensureActive) }
                        }
                        readingFile = false
                        BackupFormat.read(file, scope::ensureActive)
                    } finally {
                        file.delete()
                    }
                }
                showConfirmation(backup)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                val fallback = if (readingFile) R.string.backup_read_error else R.string.backup_invalid
                status = BackupStatus.Message(e.backupMessage(fallback))
            }
        }
    }

    fun applyImport() {
        val request = status as? BackupStatus.Confirm ?: return
        status = BackupStatus.Busy(R.string.backup_applying)
        job = viewModelScope.launch {
            try {
                val summary = store.importBackup(request.backup, request.summary.conflicts != 0)
                status = BackupStatus.Message(R.string.backup_imported, summary)
            } catch (_: ImportConflict) {
                showConfirmation(request.backup)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = BackupStatus.Message(e.backupMessage(R.string.backup_apply_error))
            }
        }
    }

    fun close() {
        when (val current = status) {
            is BackupStatus.Busy -> if (current.cancelable) {
                job?.cancel()
                status = null
            }
            is BackupStatus.Confirm, is BackupStatus.Message -> status = null
            else -> Unit
        }
    }

    fun pickerFailed() {
        val ready = status as? BackupStatus.Ready
        status = BackupStatus.Message(R.string.backup_picker_error)
        if (ready != null) job = viewModelScope.launch { clean(ready.file) }
    }

    override fun onCleared() {
        (status as? BackupStatus.Ready)?.file?.delete()
    }

    private suspend fun showConfirmation(backup: Backup) {
        val current = checkNotNull(store.state.value)
        val summary = withContext(Dispatchers.Default) { backup.summary(current) }
        status = BackupStatus.Confirm(backup, summary)
    }

    private suspend fun clean(file: File?) {
        if (file != null) withContext(Dispatchers.IO + NonCancellable) { file.delete() }
    }
}

internal fun Context.folioVersion(): String = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

private fun Exception.backupMessage(fallback: Int) = when ((this as? BackupException)?.problem) {
    BackupProblem.Version -> R.string.backup_version
    BackupProblem.Limit -> R.string.backup_limit
    BackupProblem.Save -> R.string.backup_save_error
    else -> fallback
}

private object CreateBackupDocument : ActivityResultContracts.CreateDocument("application/octet-stream") {
    override fun createIntent(context: Context, input: String): Intent =
        super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}

private object OpenBackupDocument : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}

@Composable
internal fun backupPicker(transfer: BackupTransfer): () -> Unit {
    val open = rememberLauncherForActivityResult(OpenBackupDocument, transfer::read)
    val create = rememberLauncherForActivityResult(CreateBackupDocument, transfer::finishExport)
    val ready = transfer.status as? BackupStatus.Ready
    LaunchedEffect(ready) {
        if (ready != null && !ready.launched) {
            transfer.launched()
            try {
                create.launch(ready.name)
            } catch (_: android.content.ActivityNotFoundException) {
                transfer.pickerFailed()
            }
        }
    }
    return {
        if (transfer.status == null) {
            try {
                open.launch(arrayOf("*/*"))
            } catch (_: android.content.ActivityNotFoundException) {
                transfer.pickerFailed()
            }
        }
    }
}

@Composable
internal fun BackupDialog(transfer: BackupTransfer) {
    when (val status = transfer.status) {
        is BackupStatus.Busy -> Sheet(s(R.string.backup_title), transfer::close) {
            CircularProgressIndicator()
            Text(s(status.text))
            if (status.cancelable) Pill(s(R.string.cancel), click = transfer::close)
        }
        is BackupStatus.Confirm -> Sheet(s(R.string.backup_import), transfer::close) {
            val book = status.backup.library.books.singleOrNull()
            if (status.backup.kind == BackupKind.Book && book != null) Text(book.name, style = heading)
            else Text(s(R.string.backup_library_scope))
            BackupCounts(status.summary)
            if (status.summary.conflicts != 0) Text(s(R.string.backup_conflicts))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = transfer::close) { Text(s(R.string.cancel)) }
                Button(onClick = transfer::applyImport) {
                    Text(s(if (status.summary.conflicts == 0) R.string.backup_import else R.string.backup_import_copy))
                }
            }
        }
        is BackupStatus.Message -> Sheet(s(R.string.backup_title), transfer::close) {
            Text(s(status.text))
            status.summary?.let { BackupCounts(it) }
            Pill(s(R.string.back), primary = true, click = transfer::close)
        }
        else -> Unit
    }
}

@Composable
private fun BackupCounts(summary: ImportSummary) {
    Text(stringResource(R.string.backup_counts, summary.books, summary.trashed, summary.pages, summary.folders))
}
