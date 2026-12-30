package com.mynotes.app.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mynotes.app.MyNotesApplication
import com.mynotes.app.audio.PlayerUiState
import com.mynotes.app.audio.RecorderUiState
import com.mynotes.app.audio.VoiceAudioManager
import com.mynotes.app.data.db.LabelEntity
import com.mynotes.app.data.db.Note
import com.mynotes.app.data.model.AppLanguage
import com.mynotes.app.data.model.AppSettings
import com.mynotes.app.data.model.DarkTone
import com.mynotes.app.data.model.LightTone
import com.mynotes.app.data.model.NoteSection
import com.mynotes.app.data.model.NoteUtils
import com.mynotes.app.data.model.SortOrder
import com.mynotes.app.data.model.ThemeMode
import com.mynotes.app.data.model.ViewMode
import com.mynotes.app.data.model.VoiceRecording
import com.mynotes.app.export.PdfExporter
import com.mynotes.app.reminder.ReminderScheduler
import com.mynotes.app.updater.AppUpdater
import com.mynotes.app.updater.RemoteVersionInfo
import com.mynotes.app.updater.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class ToastEvent {
    data class Message(val text: String, val undoAction: (() -> Unit)? = null) : ToastEvent()
}

data class HomeUiState(
    val section: NoteSection = NoteSection.HOME,
    val activeLabelId: String = "",
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val selectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val notes: List<Note> = emptyList(),
    val labels: List<LabelEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val totalNotesCount: Int = 0,
    val totalRecordingsCount: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MyNotesApplication
    val notesRepo = app.notesRepository
    val settingsRepo = app.settingsRepository
    val audioManager = VoiceAudioManager(application)
    val updater = AppUpdater(application)

    private val _section = MutableStateFlow(NoteSection.HOME)
    private val _activeLabelId = MutableStateFlow("")
    private val _searchQuery = MutableStateFlow("")
    private val _isSearchActive = MutableStateFlow(false)
    private val _selectionMode = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _toast = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 10)
    val toast = _toast.asSharedFlow()

    val recorderState: StateFlow<RecorderUiState> = audioManager.recorderState
    val playerState: StateFlow<PlayerUiState> = audioManager.playerState

    val allNotes: StateFlow<List<Note>> = notesRepo.notesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val labels: StateFlow<List<LabelEntity>> = notesRepo.labelsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    val homeState: StateFlow<HomeUiState> = combine(
        combine(_section, _activeLabelId, _searchQuery, _isSearchActive) { sec, lab, q, sOn ->
            arrayOf<Any>(sec, lab, q, sOn)
        },
        combine(_selectionMode, _selectedIds) { selOn, selIds -> selOn to selIds },
        allNotes,
        labels,
        settings
    ) { nav, sel, notes, labs, prefs ->
        val sec = nav[0] as NoteSection
        val labId = nav[1] as String
        val query = (nav[2] as String).trim().lowercase()
        val searchOn = nav[3] as Boolean

        val validLabelId = if (sec == NoteSection.LABEL && labs.none { it.id == labId }) "" else labId
        val validSection = if (sec == NoteSection.LABEL && validLabelId.isEmpty()) NoteSection.HOME else sec

        val filtered = notes.filter { note ->
            val inSec = when (validSection) {
                NoteSection.HOME -> !note.isTrashed && !note.isArchived
                NoteSection.ARCHIVE -> !note.isTrashed && note.isArchived
                NoteSection.TRASH -> note.isTrashed
                NoteSection.LABEL -> !note.isTrashed && !note.isArchived && note.labelId == validLabelId
            }
            val matchesQuery = query.isEmpty() || note.searchableText().contains(query)
            inSec && matchesQuery
        }.let { sortNotes(it, prefs.sortOrder, validSection == NoteSection.HOME || validSection == NoteSection.LABEL) }

        HomeUiState(
            section = validSection,
            activeLabelId = validLabelId,
            searchQuery = nav[2] as String,
            isSearchActive = searchOn,
            selectionMode = sel.first,
            selectedIds = sel.second,
            notes = filtered,
            labels = labs,
            settings = prefs,
            totalNotesCount = notes.count { !it.isTrashed },
            totalRecordingsCount = notes.filter { !it.isTrashed }.sumOf { it.recordings.size }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    private fun sortNotes(notes: List<Note>, order: SortOrder, prioritizePin: Boolean): List<Note> {
        return notes.sortedWith(Comparator { a, b ->
            if (prioritizePin) {
                val pDiff = (if (b.isPinned) 1 else 0) - (if (a.isPinned) 1 else 0)
                if (pDiff != 0) return@Comparator pDiff
            }
            when (order) {
                SortOrder.MODIFIED -> b.updatedAt.compareTo(a.updatedAt)
                SortOrder.OLDEST -> a.updatedAt.compareTo(b.updatedAt)
                SortOrder.CREATED -> b.createdAt.compareTo(a.createdAt)
                SortOrder.NAME -> {
                    val na = (a.title.ifBlank { a.body.ifBlank { a.items.firstOrNull()?.text.orEmpty() } }).lowercase()
                    val nb = (b.title.ifBlank { b.body.ifBlank { b.items.firstOrNull()?.text.orEmpty() } }).lowercase()
                    na.compareTo(nb)
                }
            }
        })
    }

    fun showToast(message: String, undoAction: (() -> Unit)? = null) {
        _toast.tryEmit(ToastEvent.Message(message, undoAction))
    }

    // Navigation & Filtering
    fun selectSection(section: NoteSection, labelId: String = "") {
        _section.value = section
        _activeLabelId.value = labelId
        _searchQuery.value = ""
        _isSearchActive.value = false
        exitSelection()
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Multi-selection
    fun enterSelection(id: String) {
        _selectionMode.value = true
        _selectedIds.value = setOf(id)
    }

    fun toggleSelection(id: String) {
        val next = _selectedIds.value.toMutableSet()
        if (!next.add(id)) next.remove(id)
        if (next.isEmpty()) exitSelection() else _selectedIds.value = next
    }

    fun selectAllVisible() {
        _selectedIds.value = homeState.value.notes.map { it.id }.toSet()
    }

    fun exitSelection() {
        _selectionMode.value = false
        _selectedIds.value = emptySet()
    }

    // Note CRUD
    suspend fun getNoteById(id: String): Note? = notesRepo.getNoteById(id)

    fun saveNote(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.upsertNote(note)
        }
    }

    fun deleteIfEmpty(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            if (NoteUtils.isNoteEmpty(note.title, note.parts, note.items, note.recordings)) {
                notesRepo.deleteNoteForever(note.id)
            }
        }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.upsertNote(note.copy(isPinned = !note.isPinned))
        }
    }

    fun archiveNotes(ids: List<String>, archive: Boolean, toastText: String) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.setArchived(ids, archive)
            withContext(Dispatchers.Main) {
                exitSelection()
                showToast(toastText) {
                    viewModelScope.launch(Dispatchers.IO) {
                        notesRepo.setArchived(ids, !archive)
                    }
                }
            }
        }
    }

    fun trashNotes(ids: List<String>, toastText: String) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.moveToTrash(ids)
            ids.forEach { ReminderScheduler.cancelReminder(getApplication(), it) }
            withContext(Dispatchers.Main) {
                exitSelection()
                showToast(toastText) {
                    viewModelScope.launch(Dispatchers.IO) {
                        notesRepo.restoreFromTrash(ids)
                    }
                }
            }
        }
    }

    fun restoreNotes(ids: List<String>, toastText: String) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.restoreFromTrash(ids)
            withContext(Dispatchers.Main) {
                exitSelection()
                showToast(toastText)
            }
        }
    }

    fun deleteForever(ids: List<String>, toastText: String) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val backup = ids.mapNotNull { notesRepo.getNoteById(it) }
            notesRepo.deleteNotesForever(ids)
            withContext(Dispatchers.Main) {
                exitSelection()
                showToast(toastText) {
                    viewModelScope.launch(Dispatchers.IO) {
                        backup.forEach { notesRepo.upsertNote(it) }
                    }
                }
            }
        }
    }

    fun emptyTrash(toastText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.emptyTrash()
            withContext(Dispatchers.Main) {
                showToast(toastText)
            }
        }
    }

    fun setColorForNotes(ids: List<String>, colorKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.setColor(ids, colorKey)
            withContext(Dispatchers.Main) { exitSelection() }
        }
    }

    fun setLabelForNotes(ids: List<String>, labelId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.setLabel(ids, labelId)
            withContext(Dispatchers.Main) { exitSelection() }
        }
    }

    // Labels
    fun addLabel(name: String, onAdded: ((LabelEntity) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val created = notesRepo.addLabel(name)
            if (created != null && onAdded != null) {
                withContext(Dispatchers.Main) { onAdded(created) }
            }
        }
    }

    fun renameLabel(label: LabelEntity, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.renameLabel(label, newName)
        }
    }

    fun deleteLabel(label: LabelEntity, toastText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.deleteLabel(label.id)
            withContext(Dispatchers.Main) {
                if (_section.value == NoteSection.LABEL && _activeLabelId.value == label.id) {
                    selectSection(NoteSection.HOME)
                }
                showToast(toastText)
            }
        }
    }

    // Reminders
    fun setReminder(note: Note, triggerAtMs: Long, repeat: String, savedText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.setReminder(note.id, triggerAtMs, repeat)
            ReminderScheduler.scheduleReminder(
                context = getApplication(),
                noteId = note.id,
                title = note.title,
                body = note.body,
                triggerAtMs = triggerAtMs,
                repeat = repeat
            )
            withContext(Dispatchers.Main) { showToast(savedText) }
        }
    }

    fun removeReminder(noteId: String, removedText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            notesRepo.setReminder(noteId, 0L)
            ReminderScheduler.cancelReminder(getApplication(), noteId)
            withContext(Dispatchers.Main) { showToast(removedText) }
        }
    }

    // Images (copied into app-private files/images so they persist forever!)
    suspend fun importImageFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = getApplication<Application>()
            val imagesDir = File(ctx.filesDir, "images").apply { if (!exists()) mkdirs() }
            val file = File(imagesDir, "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            if (file.exists() && file.length() > 0L) file.absolutePath else null
        }.getOrNull()
    }

    // Share & Copy
    fun copyTextToClipboard(text: String, toastText: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("note", text))
        showToast(toastText)
    }

    fun shareNoteAsText(text: String) {
        val ctx = getApplication<Application>()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(chooser)
    }

    fun shareNoteAsFile(title: String, text: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val ctx = getApplication<Application>()
                val dir = File(ctx.cacheDir, "shared").apply { if (!exists()) mkdirs() }
                val safeName = title.ifBlank { "note" }.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(30)
                val file = File(dir, "$safeName.txt")
                file.writeText(text, Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(intent, null).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(chooser)
            }
        }
    }

    fun shareNoteAsPdf(note: Note, isArabic: Boolean, failText: String) {
        viewModelScope.launch {
            val result = PdfExporter.exportNoteToPdf(getApplication(), note, isArabic)
            result.onSuccess { pdfFile ->
                val ctx = getApplication<Application>()
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", pdfFile)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(intent, null).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(chooser)
            }.onFailure {
                showToast(failText)
            }
        }
    }

    // Voice Recording helpers
    fun deleteRecordingFile(rec: VoiceRecording) {
        audioManager.deleteRecordingFile(rec)
    }

    // Settings
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepo.setLanguage(lang) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    fun setLightTone(tone: LightTone) = viewModelScope.launch { settingsRepo.setLightTone(tone) }
    fun setDarkTone(tone: DarkTone) = viewModelScope.launch { settingsRepo.setDarkTone(tone) }
    fun setFontSize(sizeSp: Int) = viewModelScope.launch { settingsRepo.setFontSize(sizeSp) }
    fun setViewMode(mode: ViewMode) = viewModelScope.launch { settingsRepo.setViewMode(mode) }
    fun setSortOrder(order: SortOrder) = viewModelScope.launch { settingsRepo.setSortOrder(order) }
    fun setConfirmExit(confirm: Boolean) = viewModelScope.launch { settingsRepo.setConfirmExit(confirm) }
    fun setLockPin(pin: String) = viewModelScope.launch { settingsRepo.setLockPin(pin) }

    // Backup Export / Import
    suspend fun exportBackupToUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val json = notesRepo.exportBackupJson()
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    fun suggestedBackupFileName(): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "notes-backup-$dateStr.json"
    }

    suspend fun importBackupFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalStateException("Cannot open file")
            notesRepo.importBackupJson(raw).getOrThrow()
        }
    }

    // In-App GitHub Updater
    fun checkForUpdates() {
        viewModelScope.launch {
            _updateState.value = UpdateState.Checking
            updater.checkForUpdate()
                .onSuccess { info ->
                    _updateState.value = if (info != null) {
                        UpdateState.Available(info)
                    } else {
                        UpdateState.UpToDate
                    }
                }
                .onFailure { err ->
                    _updateState.value = UpdateState.Error(err.localizedMessage ?: "Network error")
                }
        }
    }

    fun downloadUpdate(info: RemoteVersionInfo) {
        viewModelScope.launch {
            updater.downloadAndVerify(info).collect { state ->
                _updateState.value = state
            }
        }
    }

    fun resetUpdateState() {
        _updateState.value = UpdateState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.releaseAll()
    }
}
