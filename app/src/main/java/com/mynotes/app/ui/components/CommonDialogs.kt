package com.mynotes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mynotes.app.data.db.LabelEntity
import com.mynotes.app.ui.theme.EDITOR_BACKGROUNDS
import com.mynotes.app.ui.theme.LocalAppPalette
import com.mynotes.app.ui.theme.LocalIsArabic
import com.mynotes.app.ui.theme.appStrings
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchRow(
    selectedColor: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val keys = listOf("", "1", "2", "3", "4", "5", "6", "7", "8")
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        keys.forEach { key ->
            val selected = selectedColor == key
            val fill = if (key.isEmpty()) palette.surface else palette.noteColors[key] ?: palette.surface
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .border(
                        width = if (selected) 2.5.dp else 1.5.dp,
                        color = if (selected) palette.accent else palette.line,
                        shape = CircleShape
                    )
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center
            ) {
                if (key.isEmpty()) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted, modifier = Modifier.size(18.dp))
                } else if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerSheet(
    selectedColor: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface2
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(s.colorTitle, color = palette.muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))
            ColorSwatchRow(
                selectedColor = selectedColor,
                onSelect = {
                    onSelect(it)
                    onDismiss()
                }
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundPickerSheet(
    selectedBgId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    val isArabic = LocalIsArabic.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface2
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                s.bgMenu,
                color = palette.muted,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                item {
                    val on = selectedBgId.isEmpty()
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surface)
                                .border(
                                    width = if (on) 2.5.dp else 1.dp,
                                    color = if (on) palette.accent else palette.line,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSelect("")
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(s.bgNone, color = palette.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
                items(EDITOR_BACKGROUNDS) { preset ->
                    val on = selectedBgId == preset.id
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(preset.colors))
                                .border(
                                    width = if (on) 2.5.dp else 1.dp,
                                    color = if (on) palette.accent else palette.line,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSelect(preset.id)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (on) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isArabic) preset.nameAr else preset.nameEn,
                            color = palette.muted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabelPickerSheet(
    labels: List<LabelEntity>,
    selectedLabelId: String,
    onSelect: (String) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface2
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                s.labelMenu,
                color = palette.muted,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
            SheetOptionRow(
                label = s.labNone,
                selected = selectedLabelId.isEmpty(),
                onClick = { onSelect(""); onDismiss() }
            )
            labels.forEach { label ->
                SheetOptionRow(
                    label = label.name,
                    selected = selectedLabelId == label.id,
                    leading = { Icon(Icons.Rounded.Tag, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { onSelect(label.id); onDismiss() }
                )
            }
            SheetOptionRow(
                label = s.labNew,
                leading = { Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                onClick = { onDismiss(); onCreateNew() }
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageLabelsSheet(
    labels: List<LabelEntity>,
    onRename: (LabelEntity) -> Unit,
    onDelete: (LabelEntity) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface2
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                s.labManage,
                color = palette.muted,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            labels.forEach { label ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Tag, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Text(
                        text = label.name,
                        color = palette.ink,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    )
                    IconButton(onClick = { onRename(label) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = s.labRename, tint = palette.muted)
                    }
                    IconButton(onClick = { onDelete(label) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = s.labDel, tint = palette.danger)
                    }
                }
            }
            SheetOptionRow(
                label = s.labNew,
                leading = { Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                onClick = { onDismiss(); onCreateNew() }
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderPickerSheet(
    hasReminder: Boolean,
    onSelectTimestamp: (Long) -> Unit,
    onRemove: () -> Unit,
    onPickCustom: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()

    fun inOneHour(): Long = System.currentTimeMillis() + 60L * 60L * 1000L

    fun tonight9pm(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 21)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    fun tomorrow9am(): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 1)
        cal.set(Calendar.HOUR_OF_DAY, 9)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        return cal.timeInMillis
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface2
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                s.reminder,
                color = palette.muted,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
            SheetOptionRow(
                label = s.reminderInHour,
                leading = { Icon(Icons.Rounded.Alarm, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                onClick = { onSelectTimestamp(inOneHour()); onDismiss() }
            )
            SheetOptionRow(
                label = s.reminderTonight,
                leading = { Icon(Icons.Rounded.Alarm, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                onClick = { onSelectTimestamp(tonight9pm()); onDismiss() }
            )
            SheetOptionRow(
                label = s.reminderTomorrow,
                leading = { Icon(Icons.Rounded.Alarm, null, tint = palette.accent, modifier = Modifier.size(20.dp)) },
                onClick = { onSelectTimestamp(tomorrow9am()); onDismiss() }
            )
            SheetOptionRow(
                label = s.reminderCustom,
                leading = { Icon(Icons.Rounded.Alarm, null, tint = palette.muted, modifier = Modifier.size(20.dp)) },
                onClick = { onDismiss(); onPickCustom() }
            )
            if (hasReminder) {
                SheetOptionRow(
                    label = s.reminderRemove,
                    isDanger = true,
                    onClick = { onRemove(); onDismiss() }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SheetOptionRow(
    label: String,
    selected: Boolean = false,
    isDanger: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val textColor = when {
        isDanger -> palette.danger
        selected -> palette.accent
        else -> palette.ink
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leading != null) leading()
        Text(
            text = label,
            color = textColor,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun TextInputDialog(
    title: String,
    initialValue: String,
    hint: String,
    maxLength: Int = 40,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    var text by remember { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface2,
        title = { Text(title, color = palette.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= maxLength) text = it },
                placeholder = { Text(hint, color = palette.muted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.line,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    cursorColor = palette.accent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmed = text.trim()
                if (trimmed.isNotEmpty()) {
                    onConfirm(trimmed)
                    onDismiss()
                }
            }) {
                Text(s.ok, color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = palette.muted)
            }
        }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    confirmLabel: String,
    isDanger: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface2,
        title = { Text(title, color = palette.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirmLabel, color = if (isDanger) palette.danger else palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = palette.muted)
            }
        }
    )
}
