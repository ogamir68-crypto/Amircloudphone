package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.AuthMode
import com.example.data.CalculatorSnapshot
import com.example.data.DevicePowerState
import com.example.data.DisplayPreset
import com.example.data.EmulatorOrientation
import com.example.data.OfficialApp
import com.example.data.OfficialAppLauncher
import com.example.data.PreviewAppId
import com.example.data.QueuedApkItem
import com.example.data.SecurityUtils
import com.example.data.StopwatchSnapshot
import com.example.ui.AmirCloudUiState
import com.example.ui.components.DeviceStatusPill
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import kotlinx.coroutines.delay

@Composable
fun CloudPhoneScreen(
    state: AmirCloudUiState,
    onSelectInstance: (String) -> Unit,
    onStartDevice: () -> Unit,
    onStopDevice: () -> Unit,
    onRestartDevice: () -> Unit,
    onLaunchApp: (packageName: String, label: String) -> Unit,
    onSendKeyEvent: (keyCode: Int, label: String) -> Unit,
    onToggleOrientation: () -> Unit,
    onTogglePreviewMode: (Boolean) -> Unit,
    onSelectPreviewApp: (PreviewAppId) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onNavigateBrowser: (String) -> Unit,
    onChangeDisplayPreset: (DisplayPreset) -> Unit,
    onShowDisplayPresetDialog: (Boolean) -> Unit,
    onShowClipboardDialog: (Boolean) -> Unit,
    onSendClipboardText: (String) -> Unit,
    onScreenshotClick: () -> Unit,
    onApkPicked: (String) -> Unit,
    onOpenSetupClick: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onReloadStream: () -> Unit,
    onDismissBanner: () -> Unit,
    onInstallFromPlayStore: (String) -> Unit = {},
    onBrowserUrlObserved: (String) -> Unit = {},
    onCalculatorChanged: (CalculatorSnapshot) -> Unit = {},
    onStopwatchChanged: (StopwatchSnapshot) -> Unit = {},
    techTokContent: @Composable (onBack: () -> Unit) -> Unit = {},
) {
    val context = LocalContext.current
    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            var fileName = "selected.apk"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex) ?: fileName
                }
            }
            onApkPicked(fileName)
        }
    }

    val status = state.deviceStatus
    val safeStreamUrl = remember(status.streamUrl) {
        SecurityUtils.normalizeAndValidateUrl(status.streamUrl)
    }
    val hasLiveStream = safeStreamUrl != null && status.state == DevicePowerState.RUNNING
    val hasControlApi = state.backendConfig.hasControlApi && state.authMode == AuthMode.BACKEND_VERIFIED
    val canControlPower = hasControlApi && !state.isActionInProgress

    var flashTarget by remember { mutableFloatStateOf(0f) }
    val flashAlpha by animateFloatAsState(flashTarget, tween(160), label = "shutterFlash")
    LaunchedEffect(state.screenshotFlashTick) {
        if (state.screenshotFlashTick > 0) {
            flashTarget = 0.72f
            delay(140L)
            flashTarget = 0f
        }
    }

    BackHandler(enabled = state.isPhoneFullscreen || state.activePreviewApp != PreviewAppId.HOME) {
        if (state.activePreviewApp != PreviewAppId.HOME) {
            onSelectPreviewApp(PreviewAppId.HOME)
        } else if (state.isPhoneFullscreen) {
            onToggleFullscreen()
        }
    }

    if (state.showDisplayPresetDialog) {
        DisplayPresetDialog(
            current = state.activeInstance.displayPreset,
            onSelect = onChangeDisplayPreset,
            onDismiss = { onShowDisplayPresetDialog(false) },
        )
    }

    if (state.showClipboardDialog) {
        ClipboardSyncDialog(
            onSend = onSendClipboardText,
            onDismiss = { onShowClipboardDialog(false) },
        )
    }

    val isBorderlessFullScreenApp = state.isPhoneFullscreen &&
        state.activePreviewApp != PreviewAppId.HOME &&
        state.isPreviewShellEnabled &&
        !hasLiveStream

    if (isBorderlessFullScreenApp) {
        EmulatorPreviewShell(
            activeInstance = state.activeInstance,
            activeApp = state.activePreviewApp,
            terminalLines = state.terminalLines,
            browserUrl = state.previewBrowserUrl,
            queuedApks = state.queuedApks,
            calculatorState = state.calculatorState,
            stopwatchState = state.stopwatchState,
            onCalculatorChanged = onCalculatorChanged,
            onStopwatchChanged = onStopwatchChanged,
            onBrowserUrlObserved = onBrowserUrlObserved,
            onSelectApp = onSelectPreviewApp,
            onRunTerminalCommand = onRunTerminalCommand,
            onNavigateBrowser = onNavigateBrowser,
            onChangePreset = onChangeDisplayPreset,
            onPickApkClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
            onOpenSetupClick = onOpenSetupClick,
            techTokContent = techTokContent,
            hideFakeStatusBar = true,
            isBackendConnected = hasControlApi && state.deviceStatus.state == DevicePowerState.RUNNING,
            persistentStorage = state.deviceStatus.persistentStorage,
            onInstallFromPlayStore = onInstallFromPlayStore,
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        val useWideSplit = maxWidth >= 820.dp && !state.isPhoneFullscreen
        val isLandscape = state.orientation == EmulatorOrientation.LANDSCAPE

        if (state.isPhoneFullscreen) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EmulatorHeaderBar(
                    state = state,
                    hasLiveStream = hasLiveStream,
                    onReloadStream = onReloadStream,
                    onToggleFullscreen = onToggleFullscreen,
                )
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        EmulatorBezel(
                            state = state,
                            safeStreamUrl = safeStreamUrl,
                            hasLiveStream = hasLiveStream,
                            hasControlApi = hasControlApi,
                            flashAlpha = flashAlpha,
                            onSelectPreviewApp = onSelectPreviewApp,
                            onRunTerminalCommand = onRunTerminalCommand,
                            onNavigateBrowser = onNavigateBrowser,
                            onChangeDisplayPreset = onChangeDisplayPreset,
                            onPickApkClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                            onOpenSetupClick = onOpenSetupClick,
                            onSendKeyEvent = onSendKeyEvent,
                            techTokContent = techTokContent,
                            onInstallFromPlayStore = onInstallFromPlayStore,
                            onBrowserUrlObserved = onBrowserUrlObserved,
                            onCalculatorChanged = onCalculatorChanged,
                            onStopwatchChanged = onStopwatchChanged,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    VerticalIDroidToolbar(
                        onRotate = onToggleOrientation,
                        onScreenshot = onScreenshotClick,
                        onInstallApk = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                        onDisplaySettings = { onShowDisplayPresetDialog(true) },
                        onClipboard = { onShowClipboardDialog(true) },
                        onRestart = onRestartDevice,
                        canRestart = canControlPower,
                    )
                }
            }
        } else if (useWideSplit) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1140.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1.2f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmulatorHeaderBar(
                        state = state,
                        hasLiveStream = hasLiveStream,
                        onReloadStream = onReloadStream,
                        onToggleFullscreen = onToggleFullscreen,
                    )
                    Spacer(Modifier.height(8.dp))
                    InstanceSwitcherRow(state = state, onSelectInstance = onSelectInstance)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EmulatorBezel(
                            state = state,
                            safeStreamUrl = safeStreamUrl,
                            hasLiveStream = hasLiveStream,
                            hasControlApi = hasControlApi,
                            flashAlpha = flashAlpha,
                            onSelectPreviewApp = onSelectPreviewApp,
                            onRunTerminalCommand = onRunTerminalCommand,
                            onNavigateBrowser = onNavigateBrowser,
                            onChangeDisplayPreset = onChangeDisplayPreset,
                            onPickApkClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                            onOpenSetupClick = onOpenSetupClick,
                            onSendKeyEvent = onSendKeyEvent,
                            techTokContent = techTokContent,
                            onInstallFromPlayStore = onInstallFromPlayStore,
                            onBrowserUrlObserved = onBrowserUrlObserved,
                            onCalculatorChanged = onCalculatorChanged,
                            onStopwatchChanged = onStopwatchChanged,
                            modifier = if (isLandscape) {
                                Modifier.weight(1f).aspectRatio(16f / 10f)
                            } else {
                                Modifier.widthIn(max = 390.dp).fillMaxSize()
                            },
                        )
                        Spacer(Modifier.width(10.dp))
                        VerticalIDroidToolbar(
                            onRotate = onToggleOrientation,
                            onScreenshot = onScreenshotClick,
                            onInstallApk = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                            onDisplaySettings = { onShowDisplayPresetDialog(true) },
                            onClipboard = { onShowClipboardDialog(true) },
                            onRestart = onRestartDevice,
                            canRestart = canControlPower,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ModeSwitchRow(
                        isPreviewEnabled = state.isPreviewShellEnabled,
                        hasLiveStream = hasLiveStream,
                        onTogglePreviewMode = onTogglePreviewMode,
                    )
                    ControlsPanel(
                        state = state,
                        canControlPower = canControlPower,
                        hasControlApi = hasControlApi,
                        onStartDevice = onStartDevice,
                        onStopDevice = onStopDevice,
                        onRestartDevice = onRestartDevice,
                        onLaunchApp = onLaunchApp,
                        onOpenSetupClick = onOpenSetupClick,
                        onDismissBanner = onDismissBanner,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero-first: Real smartphone immediately fills the viewport!
                EmulatorBezel(
                    state = state,
                    safeStreamUrl = safeStreamUrl,
                    hasLiveStream = hasLiveStream,
                    hasControlApi = hasControlApi,
                    flashAlpha = flashAlpha,
                    onSelectPreviewApp = onSelectPreviewApp,
                    onRunTerminalCommand = onRunTerminalCommand,
                    onNavigateBrowser = onNavigateBrowser,
                    onChangeDisplayPreset = onChangeDisplayPreset,
                    onPickApkClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                    onOpenSetupClick = onOpenSetupClick,
                    onSendKeyEvent = onSendKeyEvent,
                    techTokContent = techTokContent,
                    onInstallFromPlayStore = onInstallFromPlayStore,
                    onBrowserUrlObserved = onBrowserUrlObserved,
                    onCalculatorChanged = onCalculatorChanged,
                    onStopwatchChanged = onStopwatchChanged,
                    modifier = if (isLandscape) {
                        Modifier.fillMaxWidth().aspectRatio(16f / 10.5f)
                    } else {
                        Modifier.widthIn(max = 376.dp).fillMaxWidth(0.92f).aspectRatio(9f / 18.8f)
                    },
                )

                HorizontalIDroidToolbar(
                    onRotate = onToggleOrientation,
                    onScreenshot = onScreenshotClick,
                    onInstallApk = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                    onDisplaySettings = { onShowDisplayPresetDialog(true) },
                    onClipboard = { onShowClipboardDialog(true) },
                )

                EmulatorHeaderBar(
                    state = state,
                    hasLiveStream = hasLiveStream,
                    onReloadStream = onReloadStream,
                    onToggleFullscreen = onToggleFullscreen,
                )

                InstanceSwitcherRow(state = state, onSelectInstance = onSelectInstance)

                ModeSwitchRow(
                    isPreviewEnabled = state.isPreviewShellEnabled,
                    hasLiveStream = hasLiveStream,
                    onTogglePreviewMode = onTogglePreviewMode,
                )

                ControlsPanel(
                    state = state,
                    canControlPower = canControlPower,
                    hasControlApi = hasControlApi,
                    onStartDevice = onStartDevice,
                    onStopDevice = onStopDevice,
                    onRestartDevice = onRestartDevice,
                    onLaunchApp = onLaunchApp,
                    onOpenSetupClick = onOpenSetupClick,
                    onDismissBanner = onDismissBanner,
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun EmulatorHeaderBar(
    state: AmirCloudUiState,
    hasLiveStream: Boolean,
    onReloadStream: () -> Unit,
    onToggleFullscreen: () -> Unit,
) {
    val active = state.activeInstance
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = active.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeviceStatusPill(state = state.deviceStatus.state)
                Text(
                    text = buildString {
                        append("${active.displayPreset.resolution} • ${active.displayPreset.fps}fps")
                        state.deviceStatus.latencyMs?.let { append(" • ${it}ms") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (hasLiveStream) {
                IconButton(onClick = onReloadStream, modifier = Modifier.testTag("phone_reload_stream_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.phone_refresh), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onToggleFullscreen, modifier = Modifier.testTag("phone_fullscreen_button")) {
                Icon(
                    imageVector = if (state.isPhoneFullscreen) Icons.Filled.CloseFullscreen else Icons.Filled.OpenInFull,
                    contentDescription = stringResource(R.string.phone_fullscreen),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun InstanceSwitcherRow(
    state: AmirCloudUiState,
    onSelectInstance: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.instances.forEach { instance ->
            val selected = instance.id == state.activeInstanceId
            FilterChip(
                selected = selected,
                onClick = { onSelectInstance(instance.id) },
                label = { Text(instance.name, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = CyanAccent,
                ),
            )
        }
    }
}

@Composable
private fun ModeSwitchRow(
    isPreviewEnabled: Boolean,
    hasLiveStream: Boolean,
    onTogglePreviewMode: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = isPreviewEnabled && !hasLiveStream,
            onClick = { onTogglePreviewMode(true) },
            label = { Text("iDroid Preview Shell", style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.weight(1f).testTag("mode_preview_shell_chip"),
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        )
        FilterChip(
            selected = !isPreviewEnabled || hasLiveStream,
            onClick = { onTogglePreviewMode(false) },
            label = { Text("Real Cloud Stream", style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.weight(1f).testTag("mode_real_stream_chip"),
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = CyanAccent,
            ),
        )
    }
}

@Composable
private fun VerticalIDroidToolbar(
    onRotate: () -> Unit,
    onScreenshot: () -> Unit,
    onInstallApk: () -> Unit,
    onDisplaySettings: () -> Unit,
    onClipboard: () -> Unit,
    onRestart: () -> Unit,
    canRestart: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ToolbarIconBtn(Icons.Filled.ScreenRotation, "Rotate screen", onRotate, "tool_rotate")
            ToolbarIconBtn(Icons.Filled.CameraAlt, "Screenshot", onScreenshot, "tool_screenshot")
            ToolbarIconBtn(Icons.Filled.UploadFile, "Install APK", onInstallApk, "tool_apk")
            ToolbarIconBtn(Icons.Filled.Tune, "Display preset", onDisplaySettings, "tool_display")
            ToolbarIconBtn(Icons.Filled.ContentPasteGo, "Paste clipboard", onClipboard, "tool_clipboard")
            ToolbarIconBtn(Icons.Filled.RestartAlt, "Restart cloud device", onRestart, "tool_restart", enabled = canRestart)
        }
    }
}

@Composable
private fun HorizontalIDroidToolbar(
    onRotate: () -> Unit,
    onScreenshot: () -> Unit,
    onInstallApk: () -> Unit,
    onDisplaySettings: () -> Unit,
    onClipboard: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolbarIconBtn(Icons.Filled.ScreenRotation, "Rotate", onRotate, "tool_rotate")
            ToolbarIconBtn(Icons.Filled.CameraAlt, "Snapshot", onScreenshot, "tool_screenshot")
            ToolbarIconBtn(Icons.Filled.UploadFile, "APK", onInstallApk, "tool_apk")
            ToolbarIconBtn(Icons.Filled.Tune, "Display", onDisplaySettings, "tool_display")
            ToolbarIconBtn(Icons.Filled.ContentPasteGo, "Paste", onClipboard, "tool_clipboard")
        }
    }
}

@Composable
private fun ToolbarIconBtn(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tag: String,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) CyanAccent else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun EmulatorBezel(
    state: AmirCloudUiState,
    safeStreamUrl: String?,
    hasLiveStream: Boolean,
    hasControlApi: Boolean,
    flashAlpha: Float,
    onSelectPreviewApp: (PreviewAppId) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onNavigateBrowser: (String) -> Unit,
    onChangeDisplayPreset: (DisplayPreset) -> Unit,
    onPickApkClick: () -> Unit,
    onOpenSetupClick: () -> Unit,
    onSendKeyEvent: (Int, String) -> Unit,
    techTokContent: @Composable (onBack: () -> Unit) -> Unit = {},
    onInstallFromPlayStore: (String) -> Unit = {},
    onBrowserUrlObserved: (String) -> Unit = {},
    onCalculatorChanged: (CalculatorSnapshot) -> Unit = {},
    onStopwatchChanged: (StopwatchSnapshot) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var isPreviewLocked by remember { mutableStateOf(false) }
    val keysEnabled = hasControlApi || (state.isPreviewShellEnabled && !hasLiveStream)
    val outerChassisColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val metallicBorder = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.34f),
            ElectricBlue.copy(alpha = 0.38f),
            outerChassisColor.copy(alpha = 0.65f),
            RoyalPurple.copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.2f),
        )
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Real flagship smartphone body with dual-side hardware buttons
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
        ) {
            // Left Action / Mute switch button bump
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 84.dp)
                    .offset(x = (-3).dp)
                    .width(4.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                    .background(outerChassisColor),
            )
            // Physical Volume Rocker (right edge upper)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 96.dp)
                    .offset(x = 3.dp)
                    .width(4.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(outerChassisColor),
            )
            // Physical Power Button (right edge lower)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 172.dp)
                    .offset(x = 3.dp)
                    .width(4.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(outerChassisColor),
            )

            // Outer titanium-obsidian frame
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(44.dp),
                color = Color.Black,
                border = BorderStroke(3.dp, metallicBorder),
                shadowElevation = 24.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp)
                        .clip(RoundedCornerShape(37.dp))
                        .background(Color.Black),
                ) {
                    // Edge-to-edge OLED display content
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            hasLiveStream && safeStreamUrl != null -> HardenedStreamWebView(
                                streamUrl = safeStreamUrl,
                                reloadCounter = state.webViewReloadCounter,
                            )
                            state.isPreviewShellEnabled -> EmulatorPreviewShell(
                                activeInstance = state.activeInstance,
                                activeApp = state.activePreviewApp,
                                terminalLines = state.terminalLines,
                                browserUrl = state.previewBrowserUrl,
                                queuedApks = state.queuedApks,
                                calculatorState = state.calculatorState,
                                stopwatchState = state.stopwatchState,
                                onCalculatorChanged = onCalculatorChanged,
                                onStopwatchChanged = onStopwatchChanged,
                                onBrowserUrlObserved = onBrowserUrlObserved,
                                onSelectApp = onSelectPreviewApp,
                                onRunTerminalCommand = onRunTerminalCommand,
                                onNavigateBrowser = onNavigateBrowser,
                                onChangePreset = onChangeDisplayPreset,
                                onPickApkClick = onPickApkClick,
                                onOpenSetupClick = onOpenSetupClick,
                                isLockedExternal = isPreviewLocked,
                                onLockedChange = { isPreviewLocked = it },
                                techTokContent = techTokContent,
                                isBackendConnected = hasControlApi && state.deviceStatus.state == DevicePowerState.RUNNING,
                                persistentStorage = state.deviceStatus.persistentStorage,
                                onInstallFromPlayStore = onInstallFromPlayStore,
                            )
                            else -> UnconnectedStreamNotice(onOpenSetupClick = onOpenSetupClick)
                        }

                        // Screenshot shutter flash overlay
                        if (flashAlpha > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(flashAlpha)
                                    .background(Color.White),
                            )
                        }
                    }

                    // Thin earpiece speaker slit along top edge
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-5).dp)
                            .width(50.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.DarkGray.copy(alpha = 0.78f)),
                    )

                    // Realistic punch-hole front camera lens with sapphire optical glint
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 7.dp)
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(CyanAccent.copy(alpha = 0.6f), Color.Black)
                                    )
                                ),
                        )
                    }

                    // Authentic Android gesture navigation pill at bottom edge of display
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp)
                            .width(98.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.76f)),
                    )

                    // Subtle diagonal glass sheen border for realism
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.18f),
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.1f),
                                    )
                                ),
                                shape = RoundedCornerShape(37.dp),
                            ),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Detached slim hardware navigation bar below the smartphone body
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HardwareKeyBtn(Icons.AutoMirrored.Filled.ArrowBack, "Back", keysEnabled) { onSendKeyEvent(4, "BACK") }
                HardwareKeyBtn(Icons.Filled.Circle, "Home", keysEnabled) {
                    isPreviewLocked = false
                    onSendKeyEvent(3, "HOME")
                }
                HardwareKeyBtn(Icons.Filled.CropSquare, "Recents", keysEnabled) { onSendKeyEvent(187, "RECENTS") }
                HardwareKeyBtn(Icons.AutoMirrored.Filled.VolumeDown, "Vol Down", keysEnabled) { onSendKeyEvent(25, "VOL_DOWN") }
                HardwareKeyBtn(Icons.AutoMirrored.Filled.VolumeUp, "Vol Up", keysEnabled) { onSendKeyEvent(24, "VOL_UP") }
                HardwareKeyBtn(Icons.Filled.PowerSettingsNew, "Power", keysEnabled) {
                    if (!hasLiveStream && state.isPreviewShellEnabled) {
                        isPreviewLocked = !isPreviewLocked
                    } else {
                        onSendKeyEvent(26, "POWER")
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareKeyBtn(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.testTag("hw_key_${label.lowercase().replace(' ', '_')}"),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun UnconnectedStreamNotice(onOpenSetupClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.phone_no_backend_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.phone_no_backend_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        GradientPrimaryButton(
            text = "Configure Real Backend",
            icon = Icons.Filled.SettingsEthernet,
            onClick = onOpenSetupClick,
            height = 48.dp,
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun HardenedStreamWebView(streamUrl: String, reloadCounter: Int) {
    val allowedHost = remember(streamUrl) {
        SecurityUtils.extractHost(streamUrl)?.let { setOf(it) }.orEmpty()
    }
    var isLoading by remember { mutableStateOf(true) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val activeView = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { activeView.onResume() }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    runCatching {
                        CookieManager.getInstance().flush()
                        activeView.onPause()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val activeView = webViewRef
            if (activeView != null) {
                runCatching {
                    CookieManager.getInstance().flush()
                    activeView.stopLoading()
                    activeView.destroy()
                }
                webViewRef = null
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize().testTag("cloud_phone_stream_webview"),
            factory = { context ->
                WebView(context).apply {
                    runCatching {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                        setSupportMultipleWindows(false)
                        javaScriptCanOpenWindowsAutomatically = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mediaPlaybackRequiresUserGesture = false
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val target = request?.url?.toString().orEmpty()
                            return !SecurityUtils.isSameOriginOrAllowedStreamHost(target, allowedHost)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true; lastError = null
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            runCatching { CookieManager.getInstance().flush() }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: android.webkit.WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) {
                                isLoading = false
                                lastError = error?.description?.toString() ?: "Unable to connect to stream."
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?,
                        ): Boolean {
                            isLoading = false
                            lastError = "Stream renderer reset after a graphics error. Tap refresh to retry."
                            runCatching {
                                CookieManager.getInstance().flush()
                                view?.destroy()
                            }
                            webViewRef = null
                            return true
                        }
                    }
                    tag = reloadCounter to streamUrl
                    loadUrl(streamUrl)
                    webViewRef = this
                }
            },
            update = { view ->
                val expected = reloadCounter to streamUrl
                if (view.tag != expected) {
                    view.tag = expected
                    view.loadUrl(streamUrl)
                }
            },
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyanAccent)
            }
        }
        if (lastError != null && !isLoading) {
            Box(modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.94f)).padding(20.dp), contentAlignment = Alignment.Center) {
                Text(text = lastError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = StatusCoral, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun ControlsPanel(
    state: AmirCloudUiState,
    canControlPower: Boolean,
    hasControlApi: Boolean,
    onStartDevice: () -> Unit,
    onStopDevice: () -> Unit,
    onRestartDevice: () -> Unit,
    onLaunchApp: (String, String) -> Unit,
    onOpenSetupClick: () -> Unit,
    onDismissBanner: () -> Unit,
) {
    AnimatedVisibility(visible = state.actionBannerMessage != null) {
        val color = if (state.actionBannerIsError) StatusCoral else StatusEmerald
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = color.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
            onClick = onDismissBanner,
        ) {
            Text(
                text = state.actionBannerMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier.padding(12.dp),
            )
        }
    }

    GlassCard {
        Text("Device Power Controls", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (hasControlApi) "Control real container lifecycle on ${state.deviceStatus.backendHost}."
            else "Connect a Control API backend in Setup to power a real Redroid Android device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        val persistLabel = when {
            hasControlApi && state.deviceStatus.persistentStorage == true -> "Persistent /data volume active — apps & data stay after stop/restart."
            hasControlApi && state.deviceStatus.persistentStorage == false -> "Warning: mount redroid-data:/data on your backend to keep data after restart."
            else -> "Your open apps, pages, logs, calculator, stopwatch, and TechTok posts stay saved when you leave."
        }
        val persistTint = if (hasControlApi && state.deviceStatus.persistentStorage == false) StatusAmber else StatusEmerald
        Text(
            text = persistLabel,
            style = MaterialTheme.typography.labelSmall,
            color = persistTint,
        )
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onStartDevice,
                enabled = canControlPower,
                modifier = Modifier.weight(1f).testTag("phone_start_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.phone_start), maxLines = 1)
            }
            Button(
                onClick = onStopDevice,
                enabled = canControlPower,
                modifier = Modifier.weight(1f).testTag("phone_stop_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusCoral),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
            ) {
                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.phone_stop), maxLines = 1)
            }
            OutlinedButton(
                onClick = onRestartDevice,
                enabled = canControlPower,
                modifier = Modifier.weight(1f).testTag("phone_restart_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalPurple)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.phone_restart), maxLines = 1, color = RoyalPurple)
            }
        }
    }

    GlassCard {
        val ctx = LocalContext.current
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Apps, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
            Text("Remote Cloud Apps", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (hasControlApi && state.deviceStatus.state == DevicePowerState.RUNNING) {
                        onLaunchApp("com.google.android.youtube", "YouTube")
                    } else {
                        OfficialAppLauncher.openOfficialAppOrWeb(ctx, OfficialApp.YOUTUBE)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.7f)),
                modifier = Modifier.weight(1f).testTag("cloud_open_youtube_button"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = StatusCoral, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("YouTube", color = StatusCoral)
            }
            OutlinedButton(
                onClick = {
                    if (hasControlApi && state.deviceStatus.state == DevicePowerState.RUNNING) {
                        onLaunchApp("com.zhiliaoapp.musically", "TikTok")
                    } else {
                        OfficialAppLauncher.openOfficialAppOrWeb(ctx, OfficialApp.TIKTOK)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.7f)),
                modifier = Modifier.weight(1f).testTag("cloud_open_tiktok_button"),
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("TikTok", color = CyanAccent)
            }
        }
        Spacer(Modifier.height(8.dp))
        val isLiveBackend = hasControlApi && state.deviceStatus.state == DevicePowerState.RUNNING
        val playStatusLabel = when {
            isLiveBackend && state.deviceStatus.hasPlayStore -> "Google Play Store • Installed on Cloud"
            isLiveBackend && !state.deviceStatus.hasPlayStore -> "Play Store • Install GApps in Redroid"
            else -> "Google Play Store (Official)"
        }
        val playAccent = if (isLiveBackend && !state.deviceStatus.hasPlayStore) StatusAmber else StatusEmerald
        OutlinedButton(
            onClick = {
                if (isLiveBackend) {
                    onLaunchApp("com.android.vending", "Play Store")
                } else {
                    OfficialAppLauncher.openOfficialAppOrWeb(ctx, OfficialApp.PLAY_STORE)
                }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, playAccent.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("cloud_open_playstore_button"),
        ) {
            Icon(Icons.Filled.Shop, contentDescription = null, tint = playAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(playStatusLabel, color = playAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(8.dp))
        val chromeStatusLabel = when {
            isLiveBackend && state.deviceStatus.hasChrome -> "Google Chrome • Installed on Cloud"
            isLiveBackend && !state.deviceStatus.hasChrome -> "Chrome • Install in Redroid"
            else -> "Google Chrome (Official)"
        }
        val chromeAccent = if (isLiveBackend && !state.deviceStatus.hasChrome) StatusAmber else ElectricBlue
        OutlinedButton(
            onClick = {
                if (isLiveBackend) {
                    onLaunchApp("com.android.chrome", "Chrome")
                } else {
                    OfficialAppLauncher.openOfficialAppOrWeb(ctx, OfficialApp.CHROME)
                }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, chromeAccent.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("cloud_open_chrome_button"),
        ) {
            Icon(Icons.Filled.Language, contentDescription = null, tint = chromeAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(chromeStatusLabel, color = chromeAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        val apps = state.deviceStatus.installedApps
        if (apps.isEmpty()) {
            Text(
                text = "When connected to your Redroid backend, real installed Android packages appear here for one-tap launching. The buttons above open the original YouTube, TikTok, Play Store, or Chrome apps or official sites.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!state.backendConfig.isConfigured) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onOpenSetupClick, shape = RoundedCornerShape(12.dp)) {
                    Text("Go to Backend Setup")
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                apps.forEach { app ->
                    Surface(
                        onClick = { onLaunchApp(app.packageName, app.label) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Launch ${app.label}", tint = CyanAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisplayPresetDialog(
    current: DisplayPreset,
    onSelect: (DisplayPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Display Resolution & FPS") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DisplayPreset.entries.forEach { preset ->
                    val selected = preset == current
                    Surface(
                        onClick = { onSelect(preset) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (selected) ElectricBlue else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(preset.label, fontWeight = FontWeight.SemiBold)
                            Text("${preset.resolution} • ${preset.fps}fps", color = CyanAccent, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun ClipboardSyncDialog(
    onSend: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send Clipboard Text") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Text to send to cloud phone") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onSend(text) }) { Text("Send") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
