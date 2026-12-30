package com.mynotes.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mynotes.app.BuildConfig
import com.mynotes.app.data.model.AppLanguage
import com.mynotes.app.data.model.AppSettings
import com.mynotes.app.data.model.DarkTone
import com.mynotes.app.data.model.LightTone
import com.mynotes.app.data.model.SortOrder
import com.mynotes.app.data.model.ThemeMode
import com.mynotes.app.data.model.ViewMode
import com.mynotes.app.ui.components.AmbientScaffoldBackground
import com.mynotes.app.ui.components.PinLockScreen
import com.mynotes.app.ui.components.PinMode
import com.mynotes.app.ui.components.SheetOptionRow
import com.mynotes.app.ui.theme.LocalAppPalette
import com.mynotes.app.ui.theme.appStrings
import com.mynotes.app.updater.AppUpdater
import com.mynotes.app.updater.RemoteVersionInfo
import com.mynotes.app.updater.UpdateState
import com.mynotes.app.updater.VersionComparator
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    totalNotesCount: Int,
    totalRecordingsCount: Int,
    updateState: UpdateState,
    updater: AppUpdater,
    onBack: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLightTone: (LightTone) -> Unit,
    onSetDarkTone: (DarkTone) -> Unit,
    onSetFontSize: (Int) -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onSetSortOrder: (SortOrder) -> Unit,
    onSetConfirmExit: (Boolean) -> Unit,
    onSetLockPin: (String) -> Unit,
    suggestedBackupFileName: () -> String,
    onExportBackup: suspend (Uri) -> Boolean,
    onImportBackup: suspend (Uri) -> Result<Int>,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (RemoteVersionInfo) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pinFlow by remember { mutableStateOf<String?>(null) } // null | "create" | "check_change" | "check_remove"
    var showLockSheet by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = onExportBackup(uri)
                onShowMessage(if (ok) s.exported else s.expFail)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onImportBackup(uri)
                    .onSuccess { count -> onShowMessage(s.imported(count)) }
                    .onFailure { onShowMessage(s.impBad) }
            }
        }
    }

    if (pinFlow != null) {
        when (pinFlow) {
            "create" -> PinLockScreen(
                mode = PinMode.CREATE,
                storedHash = "",
                onSuccess = { newPin ->
                    if (!newPin.isNullOrEmpty()) {
                        onSetLockPin(newPin)
                        onShowMessage(s.pinDone)
                    }
                    pinFlow = null
                },
                onDismiss = { pinFlow = null }
            )
            "check_change" -> PinLockScreen(
                mode = PinMode.CHECK,
                storedHash = settings.lockPinHash,
                onSuccess = { pinFlow = "create" },
                onDismiss = { pinFlow = null }
            )
            "check_remove" -> PinLockScreen(
                mode = PinMode.CHECK,
                storedHash = settings.lockPinHash,
                onSuccess = {
                    onSetLockPin("")
                    onShowMessage(s.pinOff)
                    pinFlow = null
                },
                onDismiss = { pinFlow = null }
            )
        }
        return
    }

    AmbientScaffoldBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = palette.ink)
                }
                Text(
                    text = s.settings,
                    color = palette.ink,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                // Appearance section
                SectionHeader(s.appearance)

                SettingLabel(s.uiLang)
                SegmentedUnderlineRow(
                    options = listOf(
                        AppLanguage.SYSTEM to s.bySys,
                        AppLanguage.AR to s.langAr,
                        AppLanguage.EN to s.langEn
                    ),
                    selected = settings.language,
                    onSelect = onSetLanguage
                )

                SettingLabel(s.theme)
                SegmentedUnderlineRow(
                    options = listOf(
                        ThemeMode.SYSTEM to s.bySys,
                        ThemeMode.LIGHT to s.light,
                        ThemeMode.DARK to s.dark
                    ),
                    selected = settings.themeMode,
                    onSelect = onSetThemeMode
                )

                // Note font size slider with live preview
                SettingLabel(s.textSize)
                Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("A", color = palette.muted, fontSize = 13.sp)
                            Slider(
                                value = settings.fontSizeSp.toFloat(),
                                onValueChange = { onSetFontSize(it.toInt()) },
                                valueRange = 12f..32f,
                                steps = 19,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accent,
                                    activeTrackColor = palette.accent,
                                    inactiveTrackColor = palette.line
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text("A", color = palette.ink, fontSize = 26.sp)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onSetFontSize(16) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(s.fsReset, color = palette.ink, fontSize = 14.sp)
                        }
                        Text(
                            text = "${settings.fontSizeSp} sp",
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = palette.card,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.cardLine, RoundedCornerShape(16.dp))
                    ) {
                        Text(
                            text = s.fsSample,
                            color = palette.ink,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp + 10).sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Light tones
                SettingLabel(s.lightTone)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TonePreviewTile(
                        label = s.paper,
                        selected = settings.lightTone == LightTone.PAPER,
                        outerBg = Color(0xFFF7F5F0),
                        innerBg = Color(0xFFECE9E2),
                        lineColor = Color(0xFFC4C0B8),
                        onClick = { onSetLightTone(LightTone.PAPER) },
                        modifier = Modifier.weight(1f)
                    )
                    TonePreviewTile(
                        label = s.white,
                        selected = settings.lightTone == LightTone.WHITE,
                        outerBg = Color(0xFFFFFFFF),
                        innerBg = Color(0xFFEFF1F1),
                        lineColor = Color(0xFFC9CDD0),
                        onClick = { onSetLightTone(LightTone.WHITE) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Dark tones
                SettingLabel(s.darkTone)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TonePreviewTile(
                        label = s.gray,
                        selected = settings.darkTone == DarkTone.GRAY,
                        outerBg = Color(0xFF23272C),
                        innerBg = Color(0xFF181B1F),
                        lineColor = Color(0xFF7D8288),
                        onClick = { onSetDarkTone(DarkTone.GRAY) },
                        modifier = Modifier.weight(1f)
                    )
                    TonePreviewTile(
                        label = s.black,
                        selected = settings.darkTone == DarkTone.BLACK,
                        outerBg = Color(0xFF000000),
                        innerBg = Color(0xFF101114),
                        lineColor = Color(0xFF6B7076),
                        onClick = { onSetDarkTone(DarkTone.BLACK) },
                        modifier = Modifier.weight(1f)
                    )
                }

                SettingLabel(s.defView)
                SegmentedUnderlineRow(
                    options = listOf(
                        ViewMode.GRID to s.vGrid,
                        ViewMode.LIST to s.vList
                    ),
                    selected = settings.viewMode,
                    onSelect = onSetViewMode
                )

                SettingLabel(s.sortT)
                SegmentedUnderlineRow(
                    options = listOf(
                        SortOrder.MODIFIED to s.sMod,
                        SortOrder.OLDEST to s.sOld,
                        SortOrder.NAME to s.sName,
                        SortOrder.CREATED to s.sNew
                    ),
                    selected = settings.sortOrder,
                    onSelect = onSetSortOrder
                )

                // Behavior & Security
                SectionHeader(s.behavior)
                HorizontalDivider(color = palette.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetConfirmExit(!settings.confirmExit) }
                        .padding(horizontal = 6.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.confirmExit, color = palette.ink, fontSize = 17.sp)
                    Switch(
                        checked = settings.confirmExit,
                        onCheckedChange = onSetConfirmExit,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.accent
                        )
                    )
                }
                HorizontalDivider(color = palette.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (settings.isLockedEnabled) showLockSheet = true else pinFlow = "create"
                        }
                        .padding(horizontal = 6.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.line, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = palette.accent)
                    }
                    Text(
                        text = if (settings.isLockedEnabled) s.lockOn else s.lockSet,
                        color = palette.ink,
                        fontSize = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.muted)
                }
                HorizontalDivider(color = palette.line)

                // Backup & Restore
                SectionHeader(s.backup)
                Text(
                    text = s.backupTxt,
                    color = palette.muted,
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        onClick = { exportLauncher.launch(suggestedBackupFileName()) },
                        color = palette.surface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, palette.accent, RoundedCornerShape(20.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CloudUpload, null, tint = palette.accent)
                            Spacer(Modifier.width(8.dp))
                            Text(s.exportF, color = palette.accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        color = palette.surface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, palette.line, RoundedCornerShape(20.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CloudDownload, null, tint = palette.ink)
                            Spacer(Modifier.width(8.dp))
                            Text(s.importF, color = palette.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // In-App GitHub Updater
                SectionHeader(s.updateSection)
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.line, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, null, tint = palette.accent, modifier = Modifier.size(26.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.updateSection, color = palette.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("${s.versionLabel}: ${BuildConfig.VERSION_NAME}", color = palette.muted, fontSize = 13.sp)
                            }
                        }

                        Text(s.updateDesc, color = palette.muted, fontSize = 14.sp, lineHeight = 22.sp)

                        when (updateState) {
                            is UpdateState.Idle -> {
                                Button(
                                    onClick = onCheckUpdates,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF002022)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.checkUpdate, fontWeight = FontWeight.Bold)
                                }
                            }
                            is UpdateState.Checking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.accent)
                                    Text(s.checkingUpdate, color = palette.ink, fontSize = 14.sp)
                                }
                            }
                            is UpdateState.UpToDate -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = palette.accent)
                                    Text(s.upToDate, color = palette.accent, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(onClick = onCheckUpdates, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(s.checkUpdate, color = palette.ink)
                                }
                            }
                            is UpdateState.Available -> {
                                val info = updateState.info
                                Text(
                                    text = s.updateAvailable(info.versionName),
                                    color = palette.accent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (info.sizeBytes > 0L) {
                                    Text(
                                        text = "${s.updateSize}: ${VersionComparator.formatBytes(info.sizeBytes)}",
                                        color = palette.muted,
                                        fontSize = 13.sp
                                    )
                                }
                                if (info.releaseNotes.isNotBlank()) {
                                    Surface(
                                        color = palette.bg,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(s.updateNotes, color = palette.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Spacer(Modifier.height(4.dp))
                                            Text(info.releaseNotes, color = palette.muted, fontSize = 13.sp, lineHeight = 20.sp)
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onDownloadUpdate(info) },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF002022)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.downloadUpdate, fontWeight = FontWeight.Bold)
                                }
                            }
                            is UpdateState.Downloading -> {
                                Text(
                                    text = s.downloading(updateState.percent),
                                    color = palette.ink,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LinearProgressIndicator(
                                    progress = { updateState.percent / 100f },
                                    color = palette.accent,
                                    trackColor = palette.line,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                if (updateState.totalBytes > 0L) {
                                    Text(
                                        text = "${VersionComparator.formatBytes(updateState.downloadedBytes)} / ${VersionComparator.formatBytes(updateState.totalBytes)}",
                                        color = palette.muted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            is UpdateState.Verifying -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.accent)
                                    Text(s.verifyingApk, color = palette.ink)
                                }
                            }
                            is UpdateState.ReadyToInstall -> {
                                Button(
                                    onClick = {
                                        if (!updater.canInstallPackages()) {
                                            onShowMessage(s.installPermNeeded)
                                            updater.openInstallPermissionSettings()
                                        } else {
                                            updater.launchPackageInstaller(updateState.apkFile)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF002022)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.SystemUpdate, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.installUpdate, fontWeight = FontWeight.Bold)
                                }
                                if (!updater.canInstallPackages()) {
                                    Text(s.installPermNeeded, color = palette.muted, fontSize = 12.sp)
                                    TextButton(onClick = { updater.openInstallPermissionSettings() }) {
                                        Text(s.openSettings, color = palette.accent)
                                    }
                                }
                            }
                            is UpdateState.Error -> {
                                Text(
                                    text = "${s.updateError}: ${updateState.message}",
                                    color = palette.danger,
                                    fontSize = 13.sp
                                )
                                OutlinedButton(onClick = onCheckUpdates, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(s.checkUpdate, color = palette.ink)
                                }
                            }
                        }
                    }
                }

                // About / App Info Section
                SectionHeader(s.aboutSection)
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.line, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Info, null, tint = palette.accent)
                            Text(s.app, color = palette.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("${s.versionLabel}: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = palette.muted, fontSize = 14.sp)
                        Text("${s.packageLabel}: ${BuildConfig.APPLICATION_ID}", color = palette.muted, fontSize = 13.sp)
                        Text("${s.statsNotes(totalNotesCount)} · ${s.statsRecordings(totalRecordingsCount)}", color = palette.muted, fontSize = 13.sp)
                        TextButton(
                            onClick = {
                                val url = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.openGithub, color = palette.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(40.dp))
            }
        }
    }

    if (showLockSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLockSheet = false },
            containerColor = palette.surface2
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SheetOptionRow(
                    label = s.pinChange,
                    onClick = { showLockSheet = false; pinFlow = "check_change" }
                )
                SheetOptionRow(
                    label = s.pinRemove,
                    isDanger = true,
                    onClick = { showLockSheet = false; pinFlow = "check_remove" }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp, start = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(palette.accent)
        )
        Text(
            text = title,
            color = palette.ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SettingLabel(text: String) {
    val palette = LocalAppPalette.current
    Text(
        text = text,
        color = palette.ink,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp, start = 6.dp)
    )
}

@Composable
private fun <T> SegmentedUnderlineRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val palette = LocalAppPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { (value, label) ->
                val active = value == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(value) }
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        color = if (active) palette.ink else palette.muted,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 15.sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(2.dp)
                            .background(if (active) palette.ink else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(color = palette.line)
    }
}

@Composable
private fun TonePreviewTile(
    label: String,
    selected: Boolean,
    outerBg: Color,
    innerBg: Color,
    lineColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Surface(
        onClick = onClick,
        color = palette.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.border(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) palette.accent else palette.line,
            shape = RoundedCornerShape(20.dp)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(outerBg),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(32.dp)
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(innerBg)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF1F9AA0))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(lineColor)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, color = palette.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
