package com.mynotes.app.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.mynotes.app.audio.PlayerUiState
import com.mynotes.app.audio.RecorderUiState
import com.mynotes.app.audio.RecordingPhase
import com.mynotes.app.data.db.LabelEntity
import com.mynotes.app.data.db.Note
import com.mynotes.app.data.model.ChecklistItem
import com.mynotes.app.data.model.NotePart
import com.mynotes.app.data.model.NoteUtils
import com.mynotes.app.data.model.VoiceRecording
import com.mynotes.app.ui.components.BackgroundPickerSheet
import com.mynotes.app.ui.components.ColorSwatchRow
import com.mynotes.app.ui.components.EditorPatternBackground
import com.mynotes.app.ui.components.LabelPickerSheet
import com.mynotes.app.ui.components.LiveRecorderPanel
import com.mynotes.app.ui.components.ReminderPickerSheet
import com.mynotes.app.ui.components.SheetOptionRow
import com.mynotes.app.ui.components.TextInputDialog
import com.mynotes.app.ui.components.VoiceRecordingCard
import com.mynotes.app.ui.theme.LocalAppPalette
import com.mynotes.app.ui.theme.LocalIsArabic
import com.mynotes.app.ui.theme.LocalNoteFontSize
import com.mynotes.app.ui.theme.appStrings
import com.mynotes.app.ui.theme.editorBgById
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class EditorSnapshot(
    val title: String,
    val parts: List<NotePart>,
    val items: List<ChecklistItem>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    initialNote: Note,
    labels: List<LabelEntity>,
    recorderState: RecorderUiState,
    playerState: PlayerUiState,
    onSave: (Note) -> Unit,
    onClose: (Note) -> Unit,
    onArchiveToggle: (Note) -> Unit,
    onDelete: (Note) -> Unit,
    onAddLabel: (String, (LabelEntity) -> Unit) -> Unit,
    onImportImage: suspend (android.net.Uri) -> String?,
    onStartRecording: () -> Boolean,
    onPauseRecording: () -> Unit,
    onResumeRecording: () -> Unit,
    onStopAndSaveRecording: (String) -> VoiceRecording?,
    onCancelRecording: () -> Unit,
    onTogglePlayRecording: (VoiceRecording) -> Unit,
    onSeekRecording: (String, Float) -> Unit,
    onDeleteRecordingFile: (VoiceRecording) -> Unit,
    onSetReminder: (Note, Long, String) -> Unit,
    onRemoveReminder: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onShareFile: (String, String) -> Unit,
    onExportPdf: (Note) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val baseFontSize = LocalNoteFontSize.current
    val isArabic = LocalIsArabic.current
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(initialNote.id) { mutableStateOf(initialNote.title) }
    var parts by remember(initialNote.id) {
        mutableStateOf(
            NoteUtils.normalizeParts(
                if (initialNote.parts.isNotEmpty()) initialNote.parts
                else listOf(NotePart(type = "text", value = initialNote.body))
            )
        )
    }
    var items by remember(initialNote.id) {
        mutableStateOf(
            if (initialNote.items.isNotEmpty()) initialNote.items
            else listOf(ChecklistItem(text = "", done = false))
        )
    }
    var recordings by remember(initialNote.id) { mutableStateOf(initialNote.recordings) }
    var isPinned by remember(initialNote.id) { mutableStateOf(initialNote.isPinned) }
    var isArchived by remember(initialNote.id) { mutableStateOf(initialNote.isArchived) }
    var labelId by remember(initialNote.id) { mutableStateOf(initialNote.labelId) }
    var colorKey by remember(initialNote.id) { mutableStateOf(initialNote.colorKey) }
    var bgId by remember(initialNote.id) { mutableStateOf(initialNote.backgroundId) }
    var reminderAt by remember(initialNote.id) { mutableStateOf(initialNote.reminderAt) }
    var reminderRepeat by remember(initialNote.id) { mutableStateOf(initialNote.reminderRepeat) }
    var updatedAt by remember(initialNote.id) { mutableStateOf(initialNote.updatedAt) }
    var savedLabel by remember(initialNote.id) {
        mutableStateOf(
            if (initialNote.title.isEmpty() && initialNote.body.isEmpty() && initialNote.items.isEmpty()) {
                if (initialNote.type == "list") s.newList else s.newNote
            } else {
                formatEditorTime(initialNote.updatedAt, isArabic, s.today)
            }
        )
    }

    // Undo / Redo history (up to 100 steps)
    var history by remember(initialNote.id) {
        mutableStateOf(listOf(EditorSnapshot(title, parts, items)))
    }
    var historyIndex by remember(initialNote.id) { mutableIntStateOf(0) }

    // UI states
    var showMoreSheet by remember { mutableStateOf(false) }
    var showLabelSheet by remember { mutableStateOf(false) }
    var showNewLabelDialog by remember { mutableStateOf(false) }
    var showBgSheet by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var movingImageIndex by remember { mutableStateOf<Int?>(null) }
    var lightboxImagePath by remember { mutableStateOf<String?>(null) }
    var recordingToRename by remember { mutableStateOf<VoiceRecording?>(null) }

    val bgPreset = editorBgById(bgId)
    val effectiveInk = when {
        bgPreset != null && bgPreset.isDark -> Color(0xFFF1F3F5)
        bgPreset != null && !bgPreset.isDark -> Color(0xFF1C1F23)
        else -> palette.ink
    }
    val effectiveMuted = when {
        bgPreset != null && bgPreset.isDark -> Color(0xFFC3C8CE)
        bgPreset != null && !bgPreset.isDark -> Color(0xFF4F555C)
        else -> palette.muted
    }
    val chipBg = when {
        bgPreset != null && bgPreset.isDark -> Color.White.copy(alpha = 0.14f)
        bgPreset != null && !bgPreset.isDark -> Color.Black.copy(alpha = 0.08f)
        else -> palette.surface
    }

    fun buildCurrentNote(touchUpdated: Boolean = true): Note {
        val ts = if (touchUpdated) System.currentTimeMillis() else updatedAt
        val cleanBody = NoteUtils.bodyFromParts(parts)
        return initialNote.copy(
            title = title,
            body = if (initialNote.type == "text") cleanBody else "",
            parts = if (initialNote.type == "text") NoteUtils.normalizeParts(parts) else emptyList(),
            items = if (initialNote.type == "list") items else emptyList(),
            recordings = recordings,
            isPinned = isPinned,
            isArchived = isArchived,
            labelId = labelId,
            colorKey = colorKey,
            backgroundId = bgId,
            reminderAt = reminderAt,
            reminderRepeat = reminderRepeat,
            updatedAt = ts
        )
    }

    fun persistNow(touchUpdated: Boolean = true) {
        val current = buildCurrentNote(touchUpdated)
        if (!NoteUtils.isNoteEmpty(current.title, current.parts, current.items, current.recordings)) {
            if (touchUpdated) updatedAt = current.updatedAt
            onSave(current)
            savedLabel = s.saved
        }
    }

    fun pushHistory(newTitle: String, newParts: List<NotePart>, newItems: List<ChecklistItem>) {
        val snap = EditorSnapshot(newTitle, newParts, newItems)
        if (history.getOrNull(historyIndex) == snap) return
        val next = history.take(historyIndex + 1).toMutableList()
        next.add(snap)
        if (next.size > 100) next.removeAt(0)
        history = next
        historyIndex = next.lastIndex
    }

    fun applyUndoRedo(delta: Int) {
        val target = historyIndex + delta
        if (target !in history.indices) return
        historyIndex = target
        val snap = history[target]
        title = snap.title
        parts = snap.parts
        items = snap.items
        persistNow()
    }

    fun handleBack() {
        if (movingImageIndex != null) {
            movingImageIndex = null
            return
        }
        if (recorderState.phase != RecordingPhase.IDLE) {
            val saved = onStopAndSaveRecording(s.recDefaultName(recordings.size + 1))
            if (saved != null) {
                recordings = recordings + saved
            }
        }
        onClose(buildCurrentNote(touchUpdated = false))
    }

    BackHandler { handleBack() }

    // Image picker launcher
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = onImportImage(uri)
                if (savedPath != null) {
                    val imgPart = NotePart(type = "img", src = savedPath, widthPercent = 100)
                    val lastTextIdx = parts.indexOfLast { it.type == "text" }.coerceAtLeast(0)
                    val lastTextLen = parts.getOrNull(lastTextIdx)?.value?.length ?: 0
                    val updatedParts = NoteUtils.insertPartAt(parts, imgPart, lastTextIdx, lastTextLen)
                    parts = updatedParts
                    pushHistory(title, updatedParts, items)
                    persistNow()
                }
            }
        }
    }

    // Audio permission launcher (requested only when user taps Voice button!)
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (!onStartRecording()) onShowMessage(s.recError)
        } else {
            onShowMessage(s.micPermNeeded)
        }
    }

    // Notification permission launcher (Android 13+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showReminderSheet = true else onShowMessage(s.notifPermNeeded)
    }

    fun requestReminderPicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!ok) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        showReminderSheet = true
    }

    fun openCustomDateTimePicker(repeat: String) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val picked = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                        }
                        if (picked.timeInMillis > System.currentTimeMillis()) {
                            reminderAt = picked.timeInMillis
                            reminderRepeat = repeat
                            persistNow()
                            onSetReminder(buildCurrentNote(false), picked.timeInMillis, repeat)
                        }
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EditorPatternBackground(preset = bgPreset)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { handleBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = effectiveInk)
                }
                Text(
                    text = savedLabel,
                    color = effectiveMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row {
                        IconButton(
                            onClick = { applyUndoRedo(-1) },
                            enabled = historyIndex > 0
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = s.undo,
                                tint = if (historyIndex > 0) effectiveInk else effectiveMuted.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(
                            onClick = { applyUndoRedo(1) },
                            enabled = historyIndex < history.lastIndex
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = null,
                                tint = if (historyIndex < history.lastIndex) effectiveInk else effectiveMuted.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
                IconButton(onClick = {
                    val cur = buildCurrentNote(false)
                    if (NoteUtils.isNoteEmpty(cur.title, cur.parts, cur.items, cur.recordings)) {
                        onShowMessage(s.writeFirst)
                    } else {
                        isPinned = !isPinned
                        persistNow(touchUpdated = false)
                    }
                }) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = s.pinTop,
                        tint = if (isPinned) palette.accent else effectiveInk
                    )
                }
                IconButton(onClick = {
                    persistNow(touchUpdated = false)
                    showShareSheet = true
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = s.share, tint = effectiveInk)
                }
                IconButton(onClick = {
                    persistNow(touchUpdated = false)
                    showMoreSheet = true
                }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = s.more, tint = effectiveInk)
                }
            }

            // Scrollable Editor Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Title
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    if (title.isEmpty()) {
                        Text(
                            s.titlePh,
                            color = effectiveMuted.copy(alpha = 0.7f),
                            fontSize = (baseFontSize + 6).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            pushHistory(it, parts, items)
                            persistNow()
                        },
                        textStyle = TextStyle(
                            color = effectiveInk,
                            fontSize = (baseFontSize + 6).sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Chips Row (Label, Image, Voice Record, Reminder)
                val currentLabel = labels.find { it.id == labelId }
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorChip(
                        label = currentLabel?.name ?: s.labAdd,
                        icon = Icons.Rounded.Tag,
                        active = currentLabel != null,
                        bgColor = chipBg,
                        textColor = effectiveMuted,
                        onClick = { showLabelSheet = true }
                    )
                    if (initialNote.type == "text") {
                        EditorChip(
                            label = s.imgBtn,
                            icon = Icons.Rounded.Image,
                            active = false,
                            bgColor = chipBg,
                            textColor = effectiveMuted,
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                    EditorChip(
                        label = s.voiceBtn,
                        icon = Icons.Rounded.Mic,
                        active = recorderState.phase != RecordingPhase.IDLE,
                        bgColor = chipBg,
                        textColor = effectiveMuted,
                        onClick = {
                            if (recorderState.phase == RecordingPhase.IDLE) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    if (!onStartRecording()) onShowMessage(s.recError)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                    )
                    EditorChip(
                        label = if (reminderAt > System.currentTimeMillis()) {
                            formatEditorTime(reminderAt, isArabic, s.today)
                        } else {
                            s.reminder
                        },
                        icon = Icons.Rounded.Alarm,
                        active = reminderAt > System.currentTimeMillis(),
                        bgColor = chipBg,
                        textColor = effectiveMuted,
                        onClick = { requestReminderPicker() }
                    )
                }

                // Info bar (words, chars, done/total, created & last edited)
                val infoText = remember(parts, items, updatedAt, isArabic) {
                    val isList = initialNote.type == "list"
                    val nonEmptyItems = items.filter { it.text.isNotBlank() }
                    val combinedText = if (isList) {
                        nonEmptyItems.joinToString(" ") { it.text }
                    } else {
                        NoteUtils.bodyFromParts(parts)
                    }
                    val words = NoteUtils.wordCount(combinedText)
                    val chars = NoteUtils.charCount(combinedText)
                    buildString {
                        append("$words ${s.wordsU} · $chars ${s.charsU}")
                        if (isList) {
                            val done = nonEmptyItems.count { it.done }
                            append(" · $done/${nonEmptyItems.size} ${s.doneU}")
                        }
                        append(" · ${s.infEdit}: ${formatEditorTime(updatedAt, isArabic, s.today)}")
                    }
                }
                Text(
                    text = infoText,
                    color = effectiveMuted,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                )

                // Live Audio Recorder Panel
                AnimatedVisibility(visible = recorderState.phase != RecordingPhase.IDLE) {
                    LiveRecorderPanel(
                        state = recorderState,
                        onPause = onPauseRecording,
                        onResume = onResumeRecording,
                        onStopAndSave = {
                            val saved = onStopAndSaveRecording(s.recDefaultName(recordings.size + 1))
                            if (saved != null) {
                                recordings = recordings + saved
                                persistNow()
                            }
                        },
                        onCancel = onCancelRecording
                    )
                }

                // Saved Voice Recordings
                if (recordings.isNotEmpty()) {
                    Text(
                        text = s.voiceRecordings,
                        color = effectiveMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                    )
                    recordings.forEach { rec ->
                        VoiceRecordingCard(
                            recording = rec,
                            playerState = playerState,
                            onTogglePlay = { onTogglePlayRecording(rec) },
                            onSeek = { frac -> onSeekRecording(rec.id, frac) },
                            onRename = { recordingToRename = rec },
                            onDelete = {
                                onDeleteRecordingFile(rec)
                                recordings = recordings.filterNot { it.id == rec.id }
                                persistNow()
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }

                // Text Mode: Interleaved Text & Images
                if (initialNote.type == "text") {
                    parts.forEachIndexed { idx, part ->
                        if (part.type == "text") {
                            val isMoveTarget = movingImageIndex != null
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isMoveTarget) {
                                            Modifier
                                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                                .border(1.5.dp, palette.accent, RoundedCornerShape(12.dp))
                                                .clickable {
                                                    val from = movingImageIndex ?: return@clickable
                                                    val imgPart = parts.getOrNull(from) ?: return@clickable
                                                    val without = parts.filterIndexed { i, _ -> i != from }
                                                    val adjustedIdx = if (from < idx) idx - 1 else idx
                                                    val updatedParts = NoteUtils.insertPartAt(without, imgPart, adjustedIdx, 0)
                                                    parts = updatedParts
                                                    movingImageIndex = null
                                                    pushHistory(title, updatedParts, items)
                                                    persistNow()
                                                }
                                                .padding(12.dp)
                                        } else {
                                            Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                                        }
                                    )
                            ) {
                                if (part.value.isEmpty() && parts.size == 1) {
                                    Text(
                                        s.bodyPh,
                                        color = effectiveMuted.copy(alpha = 0.65f),
                                        fontSize = (baseFontSize + 1).sp
                                    )
                                }
                                BasicTextField(
                                    value = part.value,
                                    onValueChange = { newVal ->
                                        val next = parts.toMutableList()
                                        next[idx] = part.copy(value = newVal)
                                        parts = next
                                        pushHistory(title, next, items)
                                        persistNow()
                                    },
                                    enabled = !isMoveTarget,
                                    textStyle = TextStyle(
                                        color = effectiveInk,
                                        fontSize = (baseFontSize + 1).sp,
                                        lineHeight = (baseFontSize + 12).sp
                                    ),
                                    cursorBrush = SolidColor(palette.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (idx == parts.lastIndex) Modifier.height(260.dp) else Modifier)
                                )
                            }
                        } else {
                            // Image part
                            val imgFile = File(part.src)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (imgFile.exists()) {
                                    AsyncImage(
                                        model = imgFile,
                                        contentDescription = null,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth(part.widthPercent / 100f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                if (movingImageIndex == null) {
                                                    lightboxImagePath = part.src
                                                }
                                            }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(1.dp, effectiveMuted, RoundedCornerShape(14.dp))
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(s.imgMissing, color = effectiveMuted)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SmallActionButton(s.imgMove, chipBg, effectiveInk) {
                                        movingImageIndex = idx
                                    }
                                    SmallActionButton("${s.imgSize} ${part.widthPercent}%", chipBg, effectiveInk) {
                                        val sizes = listOf(100, 60, 35)
                                        val nextSize = sizes[(sizes.indexOf(part.widthPercent) + 1) % sizes.size]
                                        val next = parts.toMutableList()
                                        next[idx] = part.copy(widthPercent = nextSize)
                                        parts = next
                                        pushHistory(title, next, items)
                                        persistNow()
                                    }
                                    SmallActionButton(s.imgDel, chipBg, palette.danger) {
                                        val next = NoteUtils.normalizeParts(parts.filterIndexed { i, _ -> i != idx })
                                        parts = next
                                        pushHistory(title, next, items)
                                        persistNow()
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Checklist Mode
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                        items.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.done,
                                    onCheckedChange = { checked ->
                                        val updated = items.toMutableList()
                                        updated[idx] = item.copy(done = checked)
                                        val sorted = updated.filter { !it.done } + updated.filter { it.done }
                                        items = sorted
                                        pushHistory(title, parts, sorted)
                                        persistNow()
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.accent,
                                        uncheckedColor = effectiveMuted
                                    )
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (item.text.isEmpty()) {
                                        Text(
                                            s.itemPh,
                                            color = effectiveMuted.copy(alpha = 0.65f),
                                            fontSize = (baseFontSize + 1).sp
                                        )
                                    }
                                    BasicTextField(
                                        value = item.text,
                                        onValueChange = { txt ->
                                            val updated = items.toMutableList()
                                            updated[idx] = item.copy(text = txt)
                                            items = updated
                                            pushHistory(title, parts, updated)
                                            persistNow()
                                        },
                                        textStyle = TextStyle(
                                            color = if (item.done) effectiveMuted else effectiveInk,
                                            fontSize = (baseFontSize + 1).sp,
                                            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        cursorBrush = SolidColor(palette.accent),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (idx > 0) {
                                    IconButton(
                                        onClick = {
                                            val next = items.toMutableList()
                                            val moved = next.removeAt(idx)
                                            next.add(idx - 1, moved)
                                            items = next
                                            persistNow()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, null, tint = effectiveMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < items.lastIndex) {
                                    IconButton(
                                        onClick = {
                                            val next = items.toMutableList()
                                            val moved = next.removeAt(idx)
                                            next.add(idx + 1, moved)
                                            items = next
                                            persistNow()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, null, tint = effectiveMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val next = items.filterIndexed { i, _ -> i != idx }
                                            .ifEmpty { listOf(ChecklistItem(id = UUID.randomUUID().toString())) }
                                        items = next
                                        pushHistory(title, parts, next)
                                        persistNow()
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, null, tint = effectiveMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TextButton(onClick = {
                                val next = items + ChecklistItem(text = "", done = false)
                                items = next
                                pushHistory(title, parts, next)
                            }) {
                                Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.addItem, color = palette.accent, fontSize = 15.sp)
                            }
                            if (items.any { it.done }) {
                                TextButton(onClick = {
                                    val next = items.filter { !it.done }
                                        .ifEmpty { listOf(ChecklistItem()) }
                                    items = next
                                    pushHistory(title, parts, next)
                                    persistNow()
                                }) {
                                    Text(s.clearDone, color = palette.danger, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(120.dp))
                }
            }

            // Image Move Banner
            if (movingImageIndex != null) {
                Surface(
                    color = palette.surface2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .border(1.dp, palette.accent, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.mvHint, color = palette.ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { movingImageIndex = null }) {
                            Text(s.cancel, color = palette.accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // More Menu Bottom Sheet
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface2
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(s.colorTitle, color = palette.muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                ColorSwatchRow(
                    selectedColor = colorKey,
                    onSelect = { col ->
                        colorKey = col
                        persistNow(touchUpdated = false)
                        showMoreSheet = false
                    }
                )
                Spacer(Modifier.height(10.dp))
                SheetOptionRow(
                    label = s.labelMenu,
                    leading = { Icon(Icons.Rounded.Tag, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { showMoreSheet = false; showLabelSheet = true }
                )
                SheetOptionRow(
                    label = s.bgMenu,
                    leading = { Icon(Icons.Rounded.Wallpaper, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { showMoreSheet = false; showBgSheet = true }
                )
                SheetOptionRow(
                    label = s.reminderSet,
                    leading = { Icon(Icons.Rounded.Alarm, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { showMoreSheet = false; requestReminderPicker() }
                )
                SheetOptionRow(
                    label = s.copyNote,
                    leading = { Icon(Icons.Rounded.ContentCopy, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                    onClick = {
                        showMoreSheet = false
                        val txt = NoteUtils.formatShareText(title, initialNote.type, NoteUtils.bodyFromParts(parts), items)
                        if (txt.isEmpty()) onShowMessage(s.writeFirst) else onCopyText(txt)
                    }
                )
                SheetOptionRow(
                    label = if (isArchived) s.unarch else s.archive,
                    leading = { Icon(if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                    onClick = {
                        showMoreSheet = false
                        isArchived = !isArchived
                        isPinned = false
                        onArchiveToggle(buildCurrentNote(false))
                    }
                )
                SheetOptionRow(
                    label = s.del,
                    isDanger = true,
                    leading = { Icon(Icons.Rounded.Delete, null, tint = palette.danger, modifier = Modifier.size(20.dp)) },
                    onClick = {
                        showMoreSheet = false
                        onDelete(buildCurrentNote(false))
                    }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showShareSheet) {
        val shareText = NoteUtils.formatShareText(title, initialNote.type, NoteUtils.bodyFromParts(parts), items)
        ModalBottomSheet(
            onDismissRequest = { showShareSheet = false },
            containerColor = palette.surface2
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SheetOptionRow(
                    label = s.share,
                    leading = { Icon(Icons.Rounded.Share, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                    onClick = {
                        showShareSheet = false
                        if (shareText.isEmpty()) onShowMessage(s.writeFirst) else onShareText(shareText)
                    }
                )
                SheetOptionRow(
                    label = s.shareAsFile,
                    leading = { Icon(Icons.Rounded.InsertDriveFile, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                    onClick = {
                        showShareSheet = false
                        if (shareText.isEmpty()) onShowMessage(s.writeFirst) else onShareFile(title, shareText)
                    }
                )
                SheetOptionRow(
                    label = s.exportPdf,
                    leading = { Icon(Icons.Rounded.InsertDriveFile, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                    onClick = {
                        showShareSheet = false
                        val current = buildCurrentNote(touchUpdated = false)
                        if (NoteUtils.isNoteEmpty(current.title, current.parts, current.items, current.recordings)) {
                            onShowMessage(s.writeFirst)
                        } else {
                            onExportPdf(current)
                        }
                    }
                )
                SheetOptionRow(
                    label = s.copyNote,
                    leading = { Icon(Icons.Rounded.ContentCopy, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                    onClick = {
                        showShareSheet = false
                        if (shareText.isEmpty()) onShowMessage(s.writeFirst) else onCopyText(shareText)
                    }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showLabelSheet) {
        LabelPickerSheet(
            labels = labels,
            selectedLabelId = labelId,
            onSelect = { labId ->
                labelId = labId
                persistNow(touchUpdated = false)
            },
            onCreateNew = { showNewLabelDialog = true },
            onDismiss = { showLabelSheet = false }
        )
    }

    if (showNewLabelDialog) {
        TextInputDialog(
            title = s.labNew,
            initialValue = "",
            hint = s.labName,
            maxLength = 30,
            onConfirm = { name ->
                onAddLabel(name) { created ->
                    labelId = created.id
                    persistNow(touchUpdated = false)
                }
            },
            onDismiss = { showNewLabelDialog = false }
        )
    }

    if (showBgSheet) {
        BackgroundPickerSheet(
            selectedBgId = bgId,
            onSelect = { newBg ->
                bgId = newBg
                persistNow(touchUpdated = false)
            },
            onDismiss = { showBgSheet = false }
        )
    }

    if (showReminderSheet) {
        ReminderPickerSheet(
            hasReminder = reminderAt > System.currentTimeMillis(),
            initialRepeat = reminderRepeat,
            onSelectTimestamp = { ts, repeat ->
                reminderAt = ts
                reminderRepeat = repeat
                persistNow(touchUpdated = false)
                onSetReminder(buildCurrentNote(false), ts, repeat)
            },
            onRemove = {
                reminderAt = 0L
                reminderRepeat = "none"
                persistNow(touchUpdated = false)
                onRemoveReminder(initialNote.id)
            },
            onPickCustom = { repeat -> openCustomDateTimePicker(repeat) },
            onDismiss = { showReminderSheet = false }
        )
    }

    recordingToRename?.let { rec ->
        TextInputDialog(
            title = s.recRename,
            initialValue = rec.name,
            hint = s.recNameHint,
            maxLength = 50,
            onConfirm = { newName ->
                recordings = recordings.map { if (it.id == rec.id) it.copy(name = newName) else it }
                persistNow()
            },
            onDismiss = { recordingToRename = null }
        )
    }

    // Full-screen pinch-to-zoom Image Lightbox
    lightboxImagePath?.let { path ->
        ImageLightboxDialog(
            imagePath = path,
            onDismiss = { lightboxImagePath = null }
        )
    }
}

@Composable
private fun EditorChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    bgColor: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val tint = if (active) palette.accent else textColor
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, if (active) palette.accent else palette.line.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, color = tint, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun SmallActionButton(
    label: String,
    bgColor: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    Text(
        text = label,
        color = textColor,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, palette.line.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun ImageLightboxDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 5f)
                        scale = nextScale
                        offset = if (nextScale > 1.05f) offset + pan else Offset.Zero
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
            }
        }
    }
}

private fun formatEditorTime(timeMs: Long, isArabic: Boolean, todayPrefix: String): String {
    val locale = if (isArabic) Locale("ar", "EG") else Locale.US
    val nowCal = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
    val sameDay = nowCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
        nowCal.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
    return if (sameDay) {
        todayPrefix + SimpleDateFormat("h:mm a", locale).format(Date(timeMs))
    } else {
        SimpleDateFormat("d MMMM", locale).format(Date(timeMs))
    }
}
