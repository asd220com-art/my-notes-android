package com.mynotes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mynotes.app.data.db.Note
import com.mynotes.app.data.model.NoteSection
import com.mynotes.app.data.model.NoteUtils
import com.mynotes.app.data.model.ViewMode
import com.mynotes.app.reminder.ReminderScheduler
import com.mynotes.app.ui.MainViewModel
import com.mynotes.app.ui.ToastEvent
import com.mynotes.app.ui.components.ConfirmDialog
import com.mynotes.app.ui.components.PinLockScreen
import com.mynotes.app.ui.components.PinMode
import com.mynotes.app.ui.screens.EditorScreen
import com.mynotes.app.ui.screens.HomeScreen
import com.mynotes.app.ui.screens.SettingsScreen
import com.mynotes.app.ui.theme.LocalAppPalette
import com.mynotes.app.ui.theme.MyNotesTheme
import com.mynotes.app.ui.theme.appStrings
import kotlinx.coroutines.launch
import java.util.UUID

private sealed class AppScreen {
    data object Home : AppScreen()
    data class Editor(val note: Note) : AppScreen()
    data object Settings : AppScreen()
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialNoteId = intent?.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID)

        setContent {
            val homeState by viewModel.homeState.collectAsState()
            val updateState by viewModel.updateState.collectAsState()
            val recorderState by viewModel.recorderState.collectAsState()
            val playerState by viewModel.playerState.collectAsState()

            MyNotesTheme(settings = homeState.settings) {
                MyNotesAppRoot(
                    viewModel = viewModel,
                    homeState = homeState,
                    updateState = updateState,
                    recorderState = recorderState,
                    playerState = playerState,
                    initialReminderNoteId = initialNoteId,
                    onExitApp = { finish() }
                )
            }
        }
    }
}

@Composable
private fun MyNotesAppRoot(
    viewModel: MainViewModel,
    homeState: com.mynotes.app.ui.HomeUiState,
    updateState: com.mynotes.app.updater.UpdateState,
    recorderState: com.mynotes.app.audio.RecorderUiState,
    playerState: com.mynotes.app.audio.PlayerUiState,
    initialReminderNoteId: String?,
    onExitApp: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }
    var unlocked by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    // Open note if launched from a reminder notification
    LaunchedEffect(initialReminderNoteId) {
        if (!initialReminderNoteId.isNullOrBlank()) {
            val found = viewModel.getNoteById(initialReminderNoteId)
            if (found != null) {
                currentScreen = AppScreen.Editor(found)
            }
        }
    }

    // Collect toast/snackbar events with optional Undo action
    LaunchedEffect(Unit) {
        viewModel.toast.collect { event ->
            when (event) {
                is ToastEvent.Message -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = if (event.undoAction != null) s.undo else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        event.undoAction?.invoke()
                    }
                }
            }
        }
    }

    // Back button behavior on Home
    BackHandler(enabled = currentScreen is AppScreen.Home) {
        when {
            homeState.selectionMode -> viewModel.exitSelection()
            homeState.isSearchActive -> viewModel.setSearchActive(false)
            homeState.section != NoteSection.HOME -> viewModel.selectSection(NoteSection.HOME)
            homeState.settings.confirmExit -> showExitConfirm = true
            else -> onExitApp()
        }
    }

    // Lock Gate if PIN is configured and not yet unlocked this session
    if (homeState.settings.isLockedEnabled && !unlocked) {
        PinLockScreen(
            mode = PinMode.UNLOCK,
            storedHash = homeState.settings.lockPinHash,
            onSuccess = { unlocked = true }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                if (targetState is AppScreen.Home) {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 } + fadeOut())
                }
            },
            label = "screen_transition"
        ) { screen ->
            when (screen) {
                is AppScreen.Home -> HomeScreen(
                    state = homeState,
                    onOpenNote = { noteId, type ->
                        scope.launch {
                            val note = if (noteId != null) {
                                viewModel.getNoteById(noteId)
                            } else {
                                Note(
                                    id = UUID.randomUUID().toString().take(12),
                                    type = type,
                                    labelId = if (homeState.section == NoteSection.LABEL) homeState.activeLabelId else "",
                                    createdAt = System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis()
                                )
                            }
                            if (note != null) currentScreen = AppScreen.Editor(note)
                        }
                    },
                    onCreateFromTemplate = { template ->
                        val isAr = com.mynotes.app.data.model.AppLanguage.AR == homeState.settings.language ||
                            (homeState.settings.language == com.mynotes.app.data.model.AppLanguage.SYSTEM &&
                                java.util.Locale.getDefault().language == "ar")
                        val note = template.toNote(
                            isArabic = isAr,
                            labelId = if (homeState.section == NoteSection.LABEL) homeState.activeLabelId else ""
                        )
                        viewModel.saveNote(note)
                        currentScreen = AppScreen.Editor(note)
                    },
                    onOpenSettings = { currentScreen = AppScreen.Settings },
                    onSelectSection = viewModel::selectSection,
                    onSearchActiveChange = viewModel::setSearchActive,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onToggleViewMode = {
                        val next = if (homeState.settings.viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID
                        viewModel.setViewMode(next)
                    },
                    onEnterSelection = viewModel::enterSelection,
                    onToggleSelection = viewModel::toggleSelection,
                    onSelectAll = viewModel::selectAllVisible,
                    onExitSelection = viewModel::exitSelection,
                    onPinNote = viewModel::togglePin,
                    onArchiveNotes = { ids, archive ->
                        viewModel.archiveNotes(ids, archive, if (archive) s.toArch else s.toNotes)
                    },
                    onTrashNotes = { ids ->
                        val msg = if (ids.size == 1) s.toTrash else s.selTrash(ids.size)
                        viewModel.trashNotes(ids, msg)
                    },
                    onRestoreNotes = { ids -> viewModel.restoreNotes(ids, s.restored) },
                    onDeleteForever = { ids -> viewModel.deleteForever(ids, s.killed) },
                    onEmptyTrash = { viewModel.emptyTrash(s.binDone) },
                    onSetColor = viewModel::setColorForNotes,
                    onSetLabel = viewModel::setLabelForNotes,
                    onAddLabel = viewModel::addLabel,
                    onRenameLabel = viewModel::renameLabel,
                    onDeleteLabel = { label -> viewModel.deleteLabel(label, s.labDeleted) },
                    onCopyNote = { note ->
                        val txt = NoteUtils.formatShareText(note.title, note.type, note.body, note.items)
                        if (txt.isNotEmpty()) viewModel.copyTextToClipboard(txt, s.copiedTxt)
                    },
                    onShareNote = { note ->
                        val txt = NoteUtils.formatShareText(note.title, note.type, note.body, note.items)
                        if (txt.isNotEmpty()) viewModel.shareNoteAsText(txt)
                    },
                    onRefreshed = { viewModel.showToast(s.refreshed) }
                )

                is AppScreen.Editor -> EditorScreen(
                    initialNote = screen.note,
                    labels = homeState.labels,
                    recorderState = recorderState,
                    playerState = playerState,
                    onSave = viewModel::saveNote,
                    onClose = { finalNote ->
                        viewModel.audioManager.stopPlayback()
                        viewModel.deleteIfEmpty(finalNote)
                        currentScreen = AppScreen.Home
                    },
                    onArchiveToggle = { note ->
                        viewModel.audioManager.stopPlayback()
                        viewModel.saveNote(note)
                        viewModel.showToast(if (note.isArchived) s.toArch else s.toNotes)
                        currentScreen = AppScreen.Home
                    },
                    onDelete = { note ->
                        viewModel.audioManager.stopPlayback()
                        viewModel.trashNotes(listOf(note.id), s.toTrash)
                        currentScreen = AppScreen.Home
                    },
                    onAddLabel = viewModel::addLabel,
                    onImportImage = viewModel::importImageFromUri,
                    onStartRecording = { viewModel.audioManager.startRecording() },
                    onPauseRecording = { viewModel.audioManager.pauseRecording() },
                    onResumeRecording = { viewModel.audioManager.resumeRecording() },
                    onStopAndSaveRecording = { name -> viewModel.audioManager.stopAndSaveRecording(name) },
                    onCancelRecording = { viewModel.audioManager.cancelRecording() },
                    onTogglePlayRecording = { rec -> viewModel.audioManager.togglePlayback(rec) },
                    onSeekRecording = { id, frac -> viewModel.audioManager.seekTo(id, frac) },
                    onDeleteRecordingFile = viewModel::deleteRecordingFile,
                    onSetReminder = { note, ts, repeat -> viewModel.setReminder(note, ts, repeat, s.reminderSaved) },
                    onRemoveReminder = { noteId -> viewModel.removeReminder(noteId, s.reminderRemoved) },
                    onCopyText = { txt -> viewModel.copyTextToClipboard(txt, s.copiedTxt) },
                    onShareText = viewModel::shareNoteAsText,
                    onShareFile = viewModel::shareNoteAsFile,
                    onExportPdf = { note ->
                        val isAr = com.mynotes.app.data.model.AppLanguage.AR == homeState.settings.language ||
                            (homeState.settings.language == com.mynotes.app.data.model.AppLanguage.SYSTEM &&
                                java.util.Locale.getDefault().language == "ar")
                        viewModel.shareNoteAsPdf(note, isAr, s.pdfFailed)
                    },
                    onShowMessage = { msg -> viewModel.showToast(msg) }
                )

                is AppScreen.Settings -> {
                    BackHandler { currentScreen = AppScreen.Home }
                    SettingsScreen(
                        settings = homeState.settings,
                        totalNotesCount = homeState.totalNotesCount,
                        totalRecordingsCount = homeState.totalRecordingsCount,
                        updateState = updateState,
                        updater = viewModel.updater,
                        onBack = { currentScreen = AppScreen.Home },
                        onSetLanguage = viewModel::setLanguage,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetLightTone = viewModel::setLightTone,
                        onSetDarkTone = viewModel::setDarkTone,
                        onSetFontSize = viewModel::setFontSize,
                        onSetViewMode = viewModel::setViewMode,
                        onSetSortOrder = viewModel::setSortOrder,
                        onSetConfirmExit = viewModel::setConfirmExit,
                        onSetLockPin = viewModel::setLockPin,
                        suggestedBackupFileName = viewModel::suggestedBackupFileName,
                        onExportBackup = viewModel::exportBackupToUri,
                        onImportBackup = viewModel::importBackupFromUri,
                        onCheckUpdates = viewModel::checkForUpdates,
                        onDownloadUpdate = viewModel::downloadUpdate,
                        onShowMessage = { msg -> viewModel.showToast(msg) }
                    )
                }
            }
        }

        // Global Snackbar/Toast host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = palette.surface2,
                contentColor = palette.ink,
                actionColor = palette.accent
            )
        }
    }

    if (showExitConfirm) {
        ConfirmDialog(
            title = s.exitQ,
            confirmLabel = s.exitYes,
            onConfirm = onExitApp,
            onDismiss = { showExitConfirm = false }
        )
    }
}
