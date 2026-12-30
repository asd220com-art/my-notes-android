package com.mynotes.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mynotes.app.data.db.LabelEntity
import com.mynotes.app.data.db.Note
import com.mynotes.app.data.model.NoteSection
import com.mynotes.app.data.model.NoteUtils
import com.mynotes.app.data.model.ViewMode
import com.mynotes.app.ui.HomeUiState
import com.mynotes.app.ui.components.AmbientScaffoldBackground
import com.mynotes.app.ui.components.ColorPickerSheet
import com.mynotes.app.ui.components.ColorSwatchRow
import com.mynotes.app.ui.components.ConfirmDialog
import com.mynotes.app.ui.components.GoldDotDivider
import com.mynotes.app.ui.components.LabelPickerSheet
import com.mynotes.app.ui.components.ManageLabelsSheet
import com.mynotes.app.ui.components.SheetOptionRow
import com.mynotes.app.ui.components.TextInputDialog
import com.mynotes.app.ui.theme.LocalAppPalette
import com.mynotes.app.ui.theme.LocalIsArabic
import com.mynotes.app.ui.theme.LocalNoteFontSize
import com.mynotes.app.ui.theme.appStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenNote: (noteId: String?, type: String) -> Unit,
    onCreateFromTemplate: (com.mynotes.app.data.model.NoteTemplate) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectSection: (NoteSection, String) -> Unit,
    onSearchActiveChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onEnterSelection: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onExitSelection: () -> Unit,
    onPinNote: (Note) -> Unit,
    onArchiveNotes: (List<String>, Boolean) -> Unit,
    onTrashNotes: (List<String>) -> Unit,
    onRestoreNotes: (List<String>) -> Unit,
    onDeleteForever: (List<String>) -> Unit,
    onEmptyTrash: () -> Unit,
    onSetColor: (List<String>, String) -> Unit,
    onSetLabel: (List<String>, String) -> Unit,
    onAddLabel: (String, ((LabelEntity) -> Unit)?) -> Unit,
    onRenameLabel: (LabelEntity, String) -> Unit,
    onDeleteLabel: (LabelEntity) -> Unit,
    onCopyNote: (Note) -> Unit,
    onShareNote: (Note) -> Unit,
    onRefreshed: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var menuNote by remember { mutableStateOf<Note?>(null) }
    var showBulkColor by remember { mutableStateOf(false) }
    var showBulkLabel by remember { mutableStateOf(false) }
    var showNoteLabelPicker by remember { mutableStateOf<Note?>(null) }
    var showNewLabelDialog by remember { mutableStateOf(false) }
    var showManageLabels by remember { mutableStateOf(false) }
    var labelToRename by remember { mutableStateOf<LabelEntity?>(null) }
    var showKillConfirm by remember { mutableStateOf<List<String>?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }

    val activeLabel = state.labels.find { it.id == state.activeLabelId }
    val headerTitle = when (state.section) {
        NoteSection.HOME -> s.notes
        NoteSection.ARCHIVE -> s.arch
        NoteSection.TRASH -> s.trash
        NoteSection.LABEL -> activeLabel?.name ?: s.notes
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = palette.surface2,
                modifier = Modifier.width(290.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = s.app,
                            color = palette.ink,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ".",
                            color = palette.accent,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))

                    DrawerNavItem(
                        label = s.notes,
                        icon = { Icon(Icons.Rounded.Description, null, modifier = Modifier.size(20.dp)) },
                        selected = state.section == NoteSection.HOME,
                        onClick = {
                            onSelectSection(NoteSection.HOME, "")
                            scope.launch { drawerState.close() }
                        }
                    )

                    HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))
                    Text(
                        text = s.labels,
                        color = palette.muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )

                    state.labels.forEach { label ->
                        DrawerNavItem(
                            label = label.name,
                            icon = { Icon(Icons.Rounded.Tag, null, modifier = Modifier.size(20.dp)) },
                            selected = state.section == NoteSection.LABEL && state.activeLabelId == label.id,
                            onClick = {
                                onSelectSection(NoteSection.LABEL, label.id)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    DrawerNavItem(
                        label = s.labNew,
                        icon = { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(20.dp)) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showNewLabelDialog = true
                        }
                    )
                    if (state.labels.isNotEmpty()) {
                        DrawerNavItem(
                            label = s.labManage,
                            icon = { Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, null, modifier = Modifier.size(20.dp)) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showManageLabels = true
                            }
                        )
                    }

                    HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))

                    DrawerNavItem(
                        label = s.arch,
                        icon = { Icon(Icons.Rounded.Archive, null, modifier = Modifier.size(20.dp)) },
                        selected = state.section == NoteSection.ARCHIVE,
                        onClick = {
                            onSelectSection(NoteSection.ARCHIVE, "")
                            scope.launch { drawerState.close() }
                        }
                    )
                    DrawerNavItem(
                        label = s.trash,
                        icon = { Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(20.dp)) },
                        selected = state.section == NoteSection.TRASH,
                        onClick = {
                            onSelectSection(NoteSection.TRASH, "")
                            scope.launch { drawerState.close() }
                        }
                    )

                    HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))

                    DrawerNavItem(
                        label = s.settings,
                        icon = { Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(20.dp)) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenSettings()
                        }
                    )
                }
            }
        }
    ) {
        AmbientScaffoldBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                // Header or Multi-Select Toolbar
                if (state.selectionMode) {
                    SelectionTopBar(
                        count = state.selectedIds.size,
                        isTrash = state.section == NoteSection.TRASH,
                        onCancel = onExitSelection,
                        onSelectAll = onSelectAll,
                        onLabel = { showBulkLabel = true },
                        onColor = { showBulkColor = true },
                        onArchive = {
                            val selectedNotes = state.notes.filter { it.id in state.selectedIds }
                            val allArchived = selectedNotes.isNotEmpty() && selectedNotes.all { it.isArchived }
                            onArchiveNotes(state.selectedIds.toList(), !allArchived)
                        },
                        onRestore = { onRestoreNotes(state.selectedIds.toList()) },
                        onDelete = {
                            if (state.section == NoteSection.TRASH) {
                                showKillConfirm = state.selectedIds.toList()
                            } else {
                                onTrashNotes(state.selectedIds.toList())
                            }
                        }
                    )
                } else if (state.isSearchActive) {
                    SearchTopBar(
                        query = state.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onClose = { onSearchActiveChange(false) }
                    )
                } else {
                    MainTopBar(
                        title = headerTitle,
                        isGrid = state.settings.viewMode == ViewMode.GRID,
                        onMenu = { scope.launch { drawerState.open() } },
                        onSearch = { onSearchActiveChange(true) },
                        onToggleView = onToggleViewMode,
                        onSettings = onOpenSettings
                    )
                }

                GoldDotDivider()

                // Trash info banner
                if (state.section == NoteSection.TRASH) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.trashInfo, color = palette.muted, fontSize = 13.sp)
                        if (state.notes.isNotEmpty()) {
                            TextButton(onClick = { showEmptyTrashConfirm = true }) {
                                Text(s.emptyBin, color = palette.danger, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Pull-to-refresh notes list/grid
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        isRefreshing = true
                        scope.launch {
                            delay(500)
                            isRefreshing = false
                            onRefreshed()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.notes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val emptyText = when {
                                state.searchQuery.isNotBlank() -> s.noRes
                                state.section == NoteSection.LABEL -> s.emptyLab
                                state.section == NoteSection.ARCHIVE -> s.emptyArch
                                state.section == NoteSection.TRASH -> s.emptyTrash
                                else -> s.empty
                            }
                            Text(
                                text = emptyText,
                                color = palette.muted,
                                fontSize = 16.sp,
                                lineHeight = 28.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (state.settings.viewMode == ViewMode.GRID) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 150.dp),
                            verticalItemSpacing = 12.dp,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.notes, key = { it.id }) { note ->
                                val labelName = if (state.section != NoteSection.LABEL) {
                                    state.labels.find { it.id == note.labelId }?.name
                                } else null
                                NoteCard(
                                    note = note,
                                    labelName = labelName,
                                    showPin = state.section == NoteSection.HOME,
                                    selected = state.selectionMode && note.id in state.selectedIds,
                                    onClick = {
                                        if (state.selectionMode) {
                                            onToggleSelection(note.id)
                                        } else if (state.section == NoteSection.TRASH) {
                                            menuNote = note
                                        } else {
                                            onOpenNote(note.id, note.type)
                                        }
                                    },
                                    onLongClick = {
                                        if (state.selectionMode) {
                                            onToggleSelection(note.id)
                                        } else {
                                            menuNote = note
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 150.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.notes, key = { it.id }) { note ->
                                val labelName = if (state.section != NoteSection.LABEL) {
                                    state.labels.find { it.id == note.labelId }?.name
                                } else null
                                NoteCard(
                                    note = note,
                                    labelName = labelName,
                                    showPin = state.section == NoteSection.HOME,
                                    selected = state.selectionMode && note.id in state.selectedIds,
                                    onClick = {
                                        if (state.selectionMode) {
                                            onToggleSelection(note.id)
                                        } else if (state.section == NoteSection.TRASH) {
                                            menuNote = note
                                        } else {
                                            onOpenNote(note.id, note.type)
                                        }
                                    },
                                    onLongClick = {
                                        if (state.selectionMode) {
                                            onToggleSelection(note.id)
                                        } else {
                                            menuNote = note
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Dual FABs (Home & Label sections only, hidden during multi-select)
            if (!state.selectionMode && (state.section == NoteSection.HOME || state.section == NoteSection.LABEL)) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = { showTemplatesSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, palette.cardLine, RoundedCornerShape(16.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Description, contentDescription = s.templates, tint = palette.accent)
                        }
                    }

                    Surface(
                        onClick = { onOpenNote(null, "list") },
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, palette.cardLine, RoundedCornerShape(16.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Checklist, contentDescription = s.newList, tint = palette.accent)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(10.dp, RoundedCornerShape(26.dp))
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF5CCFCE), Color(0xFF2A8D93))
                                )
                            )
                            .clickable { onOpenNote(null, "text") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = s.newNote,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }
    }

    // Long-press Note Context Menu Sheet
    menuNote?.let { note ->
        ModalBottomSheet(
            onDismissRequest = { menuNote = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface2
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                if (state.section != NoteSection.TRASH) {
                    Text(s.colorTitle, color = palette.muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    ColorSwatchRow(
                        selectedColor = note.colorKey,
                        onSelect = { col ->
                            onSetColor(listOf(note.id), col)
                            menuNote = null
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    if (state.section == NoteSection.HOME || state.section == NoteSection.LABEL) {
                        SheetOptionRow(
                            label = if (note.isPinned) s.unpin else s.pinTop,
                            leading = { Icon(Icons.Rounded.PushPin, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                            onClick = { onPinNote(note); menuNote = null }
                        )
                    }
                    SheetOptionRow(
                        label = s.selBtn,
                        leading = { Icon(Icons.Rounded.SelectAll, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                        onClick = { onEnterSelection(note.id); menuNote = null }
                    )
                    SheetOptionRow(
                        label = s.copyNote,
                        leading = { Icon(Icons.Rounded.ContentCopy, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                        onClick = { onCopyNote(note); menuNote = null }
                    )
                    SheetOptionRow(
                        label = s.share,
                        leading = { Icon(Icons.Rounded.Share, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                        onClick = { onShareNote(note); menuNote = null }
                    )
                    SheetOptionRow(
                        label = s.labelMenu,
                        leading = { Icon(Icons.Rounded.Tag, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                        onClick = { showNoteLabelPicker = note; menuNote = null }
                    )
                    SheetOptionRow(
                        label = if (note.isArchived) s.unarch else s.archive,
                        leading = { Icon(if (note.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                        onClick = { onArchiveNotes(listOf(note.id), !note.isArchived); menuNote = null }
                    )
                    SheetOptionRow(
                        label = s.del,
                        isDanger = true,
                        leading = { Icon(Icons.Rounded.Delete, null, tint = palette.danger, modifier = Modifier.size(20.dp)) },
                        onClick = { onTrashNotes(listOf(note.id)); menuNote = null }
                    )
                } else {
                    SheetOptionRow(
                        label = s.selBtn,
                        leading = { Icon(Icons.Rounded.SelectAll, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                        onClick = { onEnterSelection(note.id); menuNote = null }
                    )
                    SheetOptionRow(
                        label = s.restore,
                        leading = { Icon(Icons.AutoMirrored.Rounded.Undo, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                        onClick = { onRestoreNotes(listOf(note.id)); menuNote = null }
                    )
                    SheetOptionRow(
                        label = s.kill,
                        isDanger = true,
                        leading = { Icon(Icons.Rounded.Delete, null, tint = palette.danger, modifier = Modifier.size(20.dp)) },
                        onClick = { showKillConfirm = listOf(note.id); menuNote = null }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showBulkColor) {
        ColorPickerSheet(
            selectedColor = "",
            onSelect = { col -> onSetColor(state.selectedIds.toList(), col) },
            onDismiss = { showBulkColor = false }
        )
    }

    if (showBulkLabel) {
        LabelPickerSheet(
            labels = state.labels,
            selectedLabelId = "",
            onSelect = { labId -> onSetLabel(state.selectedIds.toList(), labId) },
            onCreateNew = { showNewLabelDialog = true },
            onDismiss = { showBulkLabel = false }
        )
    }

    showNoteLabelPicker?.let { note ->
        LabelPickerSheet(
            labels = state.labels,
            selectedLabelId = note.labelId,
            onSelect = { labId -> onSetLabel(listOf(note.id), labId) },
            onCreateNew = { showNewLabelDialog = true },
            onDismiss = { showNoteLabelPicker = null }
        )
    }

    if (showNewLabelDialog) {
        TextInputDialog(
            title = s.labNew,
            initialValue = "",
            hint = s.labName,
            maxLength = 30,
            onConfirm = { name -> onAddLabel(name, null) },
            onDismiss = { showNewLabelDialog = false }
        )
    }

    if (showManageLabels) {
        ManageLabelsSheet(
            labels = state.labels,
            onRename = { label -> labelToRename = label },
            onDelete = { label -> onDeleteLabel(label) },
            onCreateNew = { showNewLabelDialog = true },
            onDismiss = { showManageLabels = false }
        )
    }

    labelToRename?.let { label ->
        TextInputDialog(
            title = s.labRename,
            initialValue = label.name,
            hint = s.labName,
            maxLength = 30,
            onConfirm = { newName -> onRenameLabel(label, newName) },
            onDismiss = { labelToRename = null }
        )
    }

    showKillConfirm?.let { ids ->
        ConfirmDialog(
            title = s.sureKill(ids.size),
            confirmLabel = s.kill,
            onConfirm = { onDeleteForever(ids) },
            onDismiss = { showKillConfirm = null }
        )
    }

    if (showEmptyTrashConfirm) {
        ConfirmDialog(
            title = s.emptyBin,
            confirmLabel = s.kill,
            onConfirm = onEmptyTrash,
            onDismiss = { showEmptyTrashConfirm = false }
        )
    }

    if (showTemplatesSheet) {
        com.mynotes.app.ui.components.TemplatePickerSheet(
            onSelectTemplate = onCreateFromTemplate,
            onDismiss = { showTemplatesSheet = false }
        )
    }
}

@Composable
private fun MainTopBar(
    title: String,
    isGrid: Boolean,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onToggleView: () -> Unit,
    onSettings: () -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMenu) {
            Icon(Icons.Rounded.Menu, contentDescription = null, tint = palette.ink, modifier = Modifier.size(26.dp))
        }
        Text(
            text = title,
            color = palette.ink,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        )
        IconButton(onClick = onSearch) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.ink)
        }
        IconButton(onClick = onToggleView) {
            Icon(
                imageVector = if (isGrid) Icons.Rounded.ViewStream else Icons.Rounded.GridView,
                contentDescription = null,
                tint = palette.ink
            )
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = palette.ink)
        }
    }
}

@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(palette.surface)
            .border(1.dp, palette.line, RoundedCornerShape(30.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = palette.ink)
        }
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(s.search, color = palette.muted, fontSize = 16.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.ink, fontSize = 16.sp),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
            }
        }
    }
}

@Composable
private fun SelectionTopBar(
    count: Int,
    isTrash: Boolean,
    onCancel: () -> Unit,
    onSelectAll: () -> Unit,
    onLabel: () -> Unit,
    onColor: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCancel) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.ink)
        }
        Text(
            text = s.selN(count),
            color = palette.ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onSelectAll) {
            Icon(Icons.Rounded.SelectAll, contentDescription = s.selAll, tint = palette.ink)
        }
        if (!isTrash) {
            IconButton(onClick = onLabel) {
                Icon(Icons.Rounded.Tag, contentDescription = s.labelMenu, tint = palette.ink)
            }
            IconButton(onClick = onColor) {
                Icon(Icons.Rounded.Palette, contentDescription = s.colorTitle, tint = palette.ink)
            }
            IconButton(onClick = onArchive) {
                Icon(Icons.Rounded.Archive, contentDescription = s.archive, tint = palette.ink)
            }
        } else {
            IconButton(onClick = onRestore) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = s.restore, tint = palette.accent)
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = s.del, tint = palette.danger)
        }
    }
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides if (selected) palette.accent else palette.ink
        ) {
            icon()
        }
        Text(
            text = label,
            color = if (selected) palette.accent else palette.ink,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: Note,
    labelName: String?,
    showPin: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val fontSize = LocalNoteFontSize.current
    val isArabic = LocalIsArabic.current
    val s = appStrings()

    val cardColor = palette.noteColors[note.colorKey] ?: palette.card
    val borderColor = when {
        selected -> palette.accent
        note.colorKey.isNotEmpty() -> Color.Transparent
        else -> palette.cardLine
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardColor)
            .border(if (selected) 2.5.dp else 1.dp, borderColor, RoundedCornerShape(24.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(16.dp)
    ) {
        Column {
            // Optional image thumbnail
            note.firstImagePath?.let { path ->
                val imgFile = File(path)
                if (imgFile.exists()) {
                    AsyncImage(
                        model = imgFile,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            if (note.title.isNotBlank() || (showPin && note.isPinned)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (note.title.isNotBlank()) {
                        Text(
                            text = note.title,
                            color = palette.ink,
                            fontSize = (fontSize + 2).sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = (fontSize + 8).sp,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (showPin && note.isPinned) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (note.type == "list") {
                val sortedItems = note.items
                    .filter { it.text.isNotBlank() }
                    .sortedBy { if (it.done) 1 else 0 }
                sortedItems.take(7).forEach { item ->
                    Text(
                        text = (if (item.done) "☑ " else "☐ ") + item.text,
                        color = palette.ink.copy(alpha = if (item.done) 0.5f else 0.88f),
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize + 7).sp,
                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
                if (sortedItems.size > 7) {
                    Text("…", color = palette.muted, fontSize = fontSize.sp)
                }
            } else if (note.body.isNotBlank()) {
                Text(
                    text = note.body,
                    color = palette.ink.copy(alpha = 0.9f),
                    fontSize = fontSize.sp,
                    lineHeight = (fontSize + 8).sp,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Metadata chips row (label, audio recordings, reminder, last edit time)
            val hasBadges = labelName != null || note.recordings.isNotEmpty() || note.reminderAt > System.currentTimeMillis()
            if (hasBadges) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    labelName?.let { name ->
                        MetaBadge(text = name)
                    }
                    if (note.recordings.isNotEmpty()) {
                        MetaBadge(
                            icon = { Icon(Icons.Rounded.Mic, null, tint = palette.accent, modifier = Modifier.size(12.dp)) },
                            text = "${note.recordings.size}"
                        )
                    }
                    if (note.reminderAt > System.currentTimeMillis()) {
                        MetaBadge(
                            icon = { Icon(Icons.Rounded.Alarm, null, tint = palette.accent, modifier = Modifier.size(12.dp)) },
                            text = formatShortTime(note.reminderAt, isArabic, s.today)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = formatShortTime(note.updatedAt, isArabic, s.today),
                color = palette.muted.copy(alpha = 0.72f),
                fontSize = 11.sp,
                maxLines = 1
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun MetaBadge(
    text: String,
    icon: (@Composable () -> Unit)? = null
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, palette.muted.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (icon != null) icon()
        Text(
            text = text,
            color = palette.muted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatShortTime(timeMs: Long, isArabic: Boolean, todayPrefix: String): String {
    val locale = if (isArabic) Locale("ar", "EG") else Locale.US
    val nowCal = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
    val sameDay = nowCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
        nowCal.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
    return if (sameDay) {
        todayPrefix + SimpleDateFormat("h:mm a", locale).format(Date(timeMs))
    } else {
        SimpleDateFormat("d MMM", locale).format(Date(timeMs))
    }
}
