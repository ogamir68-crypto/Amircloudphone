package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CalculatorSnapshot
import com.example.data.DisplayPreset
import com.example.data.EmulatorInstance
import com.example.data.OfficialApp
import com.example.data.OfficialAppLauncher
import com.example.data.PreviewAppId
import com.example.data.QueuedApkItem
import com.example.data.SecurityUtils
import com.example.data.StopwatchSnapshot
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoBridge
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateCardHigh
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Interactive flagship-style Android UI shell rendered when no real remote Redroid
 * stream is connected yet. Clearly badged "UI PREVIEW • NOT REAL VM" so the app
 * never misleads users into thinking a local preview is a live cloud Android VM.
 */
@Composable
fun EmulatorPreviewShell(
    activeInstance: EmulatorInstance,
    activeApp: PreviewAppId,
    terminalLines: List<String>,
    browserUrl: String,
    queuedApks: List<QueuedApkItem>,
    calculatorState: CalculatorSnapshot = CalculatorSnapshot(),
    stopwatchState: StopwatchSnapshot = StopwatchSnapshot(),
    onCalculatorChanged: (CalculatorSnapshot) -> Unit = {},
    onStopwatchChanged: (StopwatchSnapshot) -> Unit = {},
    onBrowserUrlObserved: (String) -> Unit = {},
    onSelectApp: (PreviewAppId) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onNavigateBrowser: (String) -> Unit,
    onChangePreset: (DisplayPreset) -> Unit,
    onPickApkClick: () -> Unit,
    onOpenSetupClick: () -> Unit,
    isLockedExternal: Boolean = false,
    onLockedChange: (Boolean) -> Unit = {},
    techTokContent: @Composable (onBack: () -> Unit) -> Unit = {},
    hideFakeStatusBar: Boolean = false,
    isBackendConnected: Boolean = false,
    persistentStorage: Boolean? = null,
    onInstallFromPlayStore: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var clockText by remember { mutableStateOf(currentClock("HH:mm")) }
    var dateText by remember { mutableStateOf(currentClock("EEEE, MMM d")) }
    var quickSettingsOpen by remember { mutableStateOf(false) }
    var brightness by remember { mutableStateOf(1f) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = currentClock("HH:mm")
            dateText = currentClock("EEEE, MMM d")
            delay(15_000L)
        }
    }

    val wallpaperPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_phone_wallpaper)
    } else null

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed flagship OLED silk-wave wallpaper
        AsyncImage(
            model = R.drawable.img_phone_wallpaper,
            contentDescription = "Smartphone OLED wallpaper",
            placeholder = wallpaperPainter,
            error = wallpaperPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Subtle top/bottom vignette for sharp Android icon & text contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.58f),
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.14f),
                            Color.Black.copy(alpha = 0.72f),
                        )
                    )
                ),
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Authentic Android 15 Status Bar (hidden when an app runs true full-screen)
            if (!hideFakeStatusBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLockedExternal) { quickSettingsOpen = true }
                        .padding(start = 20.dp, end = 16.dp, top = 7.dp, bottom = 5.dp)
                        .testTag("phone_status_bar_trigger"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(24.dp)) // Space under punch-hole camera
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.SignalCellularAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Icon(Icons.Filled.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }

            // Active App Content inside Virtual OLED Screen
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = activeApp,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "previewAppSwitch",
                ) { app ->
                    when (app) {
                        PreviewAppId.HOME -> LauncherHome(
                            instance = activeInstance,
                            timeText = clockText,
                            dateText = dateText,
                            onOpenApp = onSelectApp,
                            onOpenOfficialWeb = { url ->
                                onNavigateBrowser(url)
                                onSelectApp(PreviewAppId.BROWSER)
                            },
                            onOpenSetupClick = onOpenSetupClick,
                        )
                        PreviewAppId.CALCULATOR -> BuiltInCalculator(
                            snapshot = calculatorState,
                            onSnapshotChange = onCalculatorChanged,
                            onBack = { onSelectApp(PreviewAppId.HOME) },
                        )
                        PreviewAppId.TERMINAL -> BuiltInTerminal(
                            lines = terminalLines,
                            onRunCommand = onRunTerminalCommand,
                            onBack = { onSelectApp(PreviewAppId.HOME) },
                        )
                        PreviewAppId.CLOCK -> BuiltInClock(
                            snapshot = stopwatchState,
                            onSnapshotChange = onStopwatchChanged,
                            onBack = { onSelectApp(PreviewAppId.HOME) },
                        )
                        PreviewAppId.BROWSER -> BuiltInBrowser(
                            url = browserUrl,
                            isBackendConnected = isBackendConnected,
                            onInstallFromPlayStore = onInstallFromPlayStore,
                            onNavigate = onNavigateBrowser,
                            onUrlObserved = onBrowserUrlObserved,
                            onBack = { onSelectApp(PreviewAppId.HOME) },
                        )
                        PreviewAppId.SETTINGS -> BuiltInProfileSettings(
                            instance = activeInstance,
                            isBackendConnected = isBackendConnected,
                            persistentStorage = persistentStorage,
                            onChangePreset = onChangePreset,
                            onOpenSetupClick = onOpenSetupClick,
                            onBack = { onSelectApp(PreviewAppId.HOME) },
                        )
                        PreviewAppId.FILES -> BuiltInApkQueue(
                            queuedApks = queuedApks,
                            onPickApkClick = onPickApkClick,
                            onBack = { onSelectApp(PreviewAppId.HOME) },
                        )
                        PreviewAppId.TECHTOK -> techTokContent {
                            onSelectApp(PreviewAppId.HOME)
                        }
                    }
                }
            }
        }

        // Interactive Quick Settings Shade
        PhoneQuickSettingsShade(
            visible = quickSettingsOpen && !isLockedExternal,
            brightness = brightness,
            onBrightnessChange = { brightness = it },
            onLockClick = { onLockedChange(true) },
            onOpenSetup = onOpenSetupClick,
            onDismiss = { quickSettingsOpen = false },
        )

        // Realistic OLED Lock Screen
        PhoneLockScreenOverlay(
            visible = isLockedExternal,
            timeText = clockText,
            dateText = dateText,
            onUnlock = { onLockedChange(false) },
            onOpenSetup = {
                onLockedChange(false)
                onOpenSetupClick()
            },
        )

        // Brightness dimming overlay controlled by Quick Settings slider
        if (brightness < 0.99f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1f - brightness).coerceIn(0f, 0.65f))),
            )
        }
    }
}

@Composable
private fun LauncherHome(
    instance: EmulatorInstance,
    timeText: String,
    dateText: String,
    onOpenApp: (PreviewAppId) -> Unit,
    onOpenOfficialWeb: (String) -> Unit,
    onOpenSetupClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Flagship At-a-Glance Hero Clock
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White.copy(alpha = 0.88f),
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 54.sp,
                    lineHeight = 58.sp,
                ),
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                onClick = onOpenSetupClick,
                shape = RoundedCornerShape(50),
                color = StatusAmberContainer.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("preview_connect_real_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(11.dp))
                    Text(
                        text = "UI PREVIEW • NOT REAL VM",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = StatusAmber,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Authentic 2-row flagship Android app grid + frosted search + frosted dock
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                LauncherIconTile("YouTube", Icons.Filled.PlayArrow, StatusCoral) {
                    onOpenOfficialWeb(OfficialApp.YOUTUBE.webUrl)
                }
                LauncherIconTile("TikTok", Icons.Filled.MusicNote, CyanAccent) {
                    onOpenOfficialWeb(OfficialApp.TIKTOK.webUrl)
                }
                LauncherIconTile("Play", Icons.Filled.Shop, StatusEmerald) {
                    onOpenOfficialWeb(OfficialApp.PLAY_STORE.webUrl)
                }
                LauncherIconTile("Chrome", Icons.Filled.Language, ElectricBlue) {
                    onOpenOfficialWeb(OfficialApp.CHROME.webUrl)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                LauncherIconTile("TechTok", Icons.Filled.SmartDisplay, RoyalPurple) {
                    onOpenApp(PreviewAppId.TECHTOK)
                }
                LauncherIconTile("Calc", Icons.Filled.Calculate, IndigoBridge) {
                    onOpenApp(PreviewAppId.CALCULATOR)
                }
                LauncherIconTile("Clock", Icons.Filled.Schedule, StatusEmerald) {
                    onOpenApp(PreviewAppId.CLOCK)
                }
                LauncherIconTile("Terminal", Icons.Filled.Terminal, CyanAccent) {
                    onOpenApp(PreviewAppId.TERMINAL)
                }
            }

            // Frosted Search Bar
            Surface(
                onClick = { onOpenApp(PreviewAppId.BROWSER) },
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth().testTag("preview_search_bar"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Text(
                        text = "Search web • ${instance.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Frosted Glass Smartphone App Dock
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianBg.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    DockIconBtn("YouTube", Icons.Filled.PlayArrow, StatusCoral) {
                        onOpenOfficialWeb(OfficialApp.YOUTUBE.webUrl)
                    }
                    DockIconBtn("TikTok", Icons.Filled.MusicNote, ElectricBlue) {
                        onOpenOfficialWeb(OfficialApp.TIKTOK.webUrl)
                    }
                    DockIconBtn("Play Store", Icons.Filled.Shop, StatusEmerald) {
                        onOpenOfficialWeb(OfficialApp.PLAY_STORE.webUrl)
                    }
                    DockIconBtn("Settings", Icons.Filled.Settings, IndigoBridge) {
                        onOpenApp(PreviewAppId.SETTINGS)
                    }
                }
            }
        }
    }
}

@Composable
private fun DockIconBtn(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag("preview_dock_${label.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.9f),
        shadowElevation = 4.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
private fun LauncherIconTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("preview_icon_${label.lowercase()}"),
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(15.dp),
            color = accent.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

@Composable
private fun MiniAppHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBg.copy(alpha = 0.8f))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to launcher", tint = CyanAccent, modifier = Modifier.size(18.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun BuiltInCalculator(
    snapshot: CalculatorSnapshot,
    onSnapshotChange: (CalculatorSnapshot) -> Unit,
    onBack: () -> Unit,
) {
    val display = snapshot.display
    val stored = snapshot.stored
    val pendingOp = snapshot.pendingOp
    val resetNext = snapshot.resetNext

    fun update(
        nextDisplay: String = display,
        nextStored: Double? = stored,
        nextPendingOp: String? = pendingOp,
        nextResetNext: Boolean = resetNext,
    ) {
        onSnapshotChange(CalculatorSnapshot(nextDisplay, nextStored, nextPendingOp, nextResetNext))
    }

    fun pressDigit(d: String) {
        val next = if (resetNext || display == "0") d else if (display.length < 12) display + d else display
        update(nextDisplay = next, nextResetNext = false)
    }

    fun applyOp(op: String) {
        val current = display.toDoubleOrNull() ?: 0.0
        var nextDisplay = display
        var nextStored: Double? = current
        if (stored != null && pendingOp != null && !resetNext) {
            val res = when (pendingOp) {
                "+" -> stored + current
                "−" -> stored - current
                "×" -> stored * current
                "÷" -> if (current == 0.0) Double.NaN else stored / current
                else -> current
            }
            nextDisplay = if (res.isNaN() || res.isInfinite()) "Error" else formatCalc(res)
            nextStored = if (res.isNaN() || res.isInfinite()) null else res
        }
        update(
            nextDisplay = nextDisplay,
            nextStored = nextStored,
            nextPendingOp = if (op == "=") null else op,
            nextResetNext = true,
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        MiniAppHeader("Calculator", onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(
                text = display,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("±", "0", ".", "="),
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "−", "+", "=")
                        Surface(
                            onClick = {
                                when (key) {
                                    "C" -> update("0", null, null, false)
                                    "⌫" -> update(nextDisplay = if (display.length > 1) display.dropLast(1) else "0")
                                    "±" -> update(
                                        nextDisplay = if (display.startsWith("-")) display.drop(1) else if (display != "0") "-$display" else "0"
                                    )
                                    "%" -> update(nextDisplay = formatCalc((display.toDoubleOrNull() ?: 0.0) / 100.0))
                                    "." -> if (!display.contains(".")) update(nextDisplay = "$display.", nextResetNext = false)
                                    "+", "−", "×", "÷", "=" -> applyOp(key)
                                    else -> pressDigit(key)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                key == "=" -> ElectricBlue
                                isOp -> RoyalPurple.copy(alpha = 0.35f)
                                else -> SlateCardHigh
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuiltInTerminal(
    lines: List<String>,
    onRunCommand: (String) -> Unit,
    onBack: () -> Unit,
) {
    var cmd by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        MiniAppHeader("ADB / Console", onBack)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(lines) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (line.startsWith("$")) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = cmd,
                onValueChange = { cmd = it },
                placeholder = { Text("help, status, adb devices", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelSmall,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (cmd.isNotBlank()) {
                        onRunCommand(cmd)
                        cmd = ""
                    }
                }),
                modifier = Modifier.weight(1f).testTag("preview_terminal_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanAccent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
            )
            Button(
                onClick = {
                    if (cmd.isNotBlank()) {
                        onRunCommand(cmd)
                        cmd = ""
                    }
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
            ) {
                Text("Run", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun BuiltInClock(
    snapshot: StopwatchSnapshot,
    onSnapshotChange: (StopwatchSnapshot) -> Unit,
    onBack: () -> Unit,
) {
    var displayElapsedMs by remember(snapshot) { mutableLongStateOf(snapshot.currentElapsedMs()) }

    LaunchedEffect(snapshot.isRunning, snapshot.startedAtWallMs, snapshot.elapsedMs) {
        displayElapsedMs = snapshot.currentElapsedMs()
        while (snapshot.isRunning) {
            delay(100L)
            displayElapsedMs = snapshot.currentElapsedMs()
        }
    }

    val secs = displayElapsedMs / 1000
    val mins = secs / 60
    val remSecs = secs % 60
    val tenths = (displayElapsedMs % 1000) / 100

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        MiniAppHeader("Clock & Stopwatch", onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = String.format(Locale.US, "%02d:%02d.%d", mins, remSecs, tenths),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp),
                color = CyanAccent,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Local time: ${currentClock("HH:mm:ss")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (snapshot.isRunning) {
                            onSnapshotChange(
                                StopwatchSnapshot(
                                    elapsedMs = snapshot.currentElapsedMs(now),
                                    isRunning = false,
                                    startedAtWallMs = 0L,
                                )
                            )
                        } else {
                            onSnapshotChange(
                                StopwatchSnapshot(
                                    elapsedMs = snapshot.elapsedMs,
                                    isRunning = true,
                                    startedAtWallMs = now,
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (snapshot.isRunning) StatusAmber else StatusEmerald),
                ) {
                    Text(if (snapshot.isRunning) "Pause" else "Start")
                }
                OutlinedButton(onClick = { onSnapshotChange(StopwatchSnapshot()) }) {
                    Text("Reset")
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun BuiltInBrowser(
    url: String,
    isBackendConnected: Boolean = false,
    onInstallFromPlayStore: (String) -> Unit = {},
    onNavigate: (String) -> Unit,
    onUrlObserved: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var draft by remember(url) { mutableStateOf(url) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val safeUrl = remember(url) { SecurityUtils.normalizeAndValidateUrl(url) }
    val activeOfficialApp = remember(url) {
        when {
            url.contains("youtube.com", ignoreCase = true) || url.contains("youtu.be", ignoreCase = true) -> OfficialApp.YOUTUBE
            url.contains("tiktok.com", ignoreCase = true) -> OfficialApp.TIKTOK
            url.contains("play.google.com", ignoreCase = true) -> OfficialApp.PLAY_STORE
            url.contains("google.com", ignoreCase = true) -> OfficialApp.CHROME
            else -> null
        }
    }
    var showAddressBar by remember(activeOfficialApp) {
        mutableStateOf(activeOfficialApp == null || activeOfficialApp == OfficialApp.CHROME)
    }
    var detectedPlayPackage by remember(url) {
        mutableStateOf(OfficialAppLauncher.extractPlayStorePackageId(url))
    }
    var rendererCrashed by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val activeView = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { activeView.onResume() }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    runCatching {
                        activeView.url?.let { current ->
                            if (current.isNotBlank()) onUrlObserved(current)
                        }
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
                    activeView.url?.let { current ->
                        if (current.isNotBlank()) onUrlObserved(current)
                    }
                    CookieManager.getInstance().flush()
                    activeView.stopLoading()
                    activeView.destroy()
                }
                webViewRef = null
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianBg.copy(alpha = 0.94f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("browser_back_home_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to phone", tint = CyanAccent, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = activeOfficialApp?.let { "Official ${it.displayName}" } ?: "HTTPS Browser",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showAddressBar = !showAddressBar },
                    modifier = Modifier.testTag("browser_toggle_address_bar"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Link,
                        contentDescription = if (showAddressBar) "Hide URL bar" else "Show URL bar",
                        tint = if (showAddressBar) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = {
                        if (activeOfficialApp != null) {
                            OfficialAppLauncher.openOfficialAppOrWeb(context, activeOfficialApp)
                        } else if (safeUrl != null) {
                            OfficialAppLauncher.openOfficialWebUrl(context, safeUrl)
                        }
                    },
                    modifier = Modifier.testTag("browser_open_external_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = activeOfficialApp?.let { "Open original ${it.displayName} app" } ?: "Open in Chrome",
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (showAddressBar) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    OfficialApp.CHROME to ElectricBlue,
                    OfficialApp.YOUTUBE to StatusCoral,
                    OfficialApp.TIKTOK to CyanAccent,
                    OfficialApp.PLAY_STORE to StatusEmerald,
                ).forEach { (app, color) ->
                    val selected = activeOfficialApp == app
                    Surface(
                        onClick = { onNavigate(app.webUrl) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) color.copy(alpha = 0.25f) else SlateCardHigh,
                        border = BorderStroke(1.dp, if (selected) color else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("browser_quick_${app.name.lowercase()}"),
                    ) {
                        Text(
                            text = app.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) color else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelSmall,
                    placeholder = { Text("https://...") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onNavigate(draft) }),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onNavigate(draft) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Go", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (safeUrl == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Only valid https:// URLs are allowed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusCoral,
                )
            }
        } else if (rendererCrashed) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Browser view reset after a graphics error.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { rendererCrashed = false }) {
                        Text("Reload")
                    }
                    OutlinedButton(onClick = { OfficialAppLauncher.openOfficialWebUrl(context, safeUrl) }) {
                        Text("Open in Chrome")
                    }
                }
            }
        } else {
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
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
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val next = request?.url?.toString().orEmpty()
                                val playPkg = OfficialAppLauncher.extractPlayStorePackageId(next)
                                if (playPkg != null) {
                                    detectedPlayPackage = playPkg
                                    // If user tapped a market:// or intent:// Install link, handle directly instead of showing an error page.
                                    if (!next.startsWith("https://", ignoreCase = true)) {
                                        return true
                                    }
                                }
                                return SecurityUtils.normalizeAndValidateUrl(next) == null
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, visitedUrl: String?, isReload: Boolean) {
                                val currentUrl = visitedUrl.orEmpty()
                                if (SecurityUtils.normalizeAndValidateUrl(currentUrl) != null) {
                                    view?.tag = currentUrl
                                    onUrlObserved(currentUrl)
                                }
                            }

                            override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                                val currentUrl = loadedUrl.orEmpty()
                                val playPkg = OfficialAppLauncher.extractPlayStorePackageId(currentUrl)
                                if (playPkg != null) {
                                    detectedPlayPackage = playPkg
                                }
                                if (SecurityUtils.normalizeAndValidateUrl(currentUrl) != null) {
                                    view?.tag = currentUrl
                                    onUrlObserved(currentUrl)
                                }
                                runCatching { CookieManager.getInstance().flush() }
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?,
                            ): Boolean {
                                runCatching {
                                    CookieManager.getInstance().flush()
                                    view?.destroy()
                                }
                                webViewRef = null
                                rendererCrashed = true
                                return true
                            }
                        }
                        tag = safeUrl
                        loadUrl(safeUrl)
                        webViewRef = this
                    }
                },
                update = { view ->
                    if (view.tag != safeUrl) {
                        view.tag = safeUrl
                        view.loadUrl(safeUrl)
                    }
                },
            )
        }

        // Honest Play Store download action bar
        val pkgToInstall = detectedPlayPackage
        if (pkgToInstall != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                shape = RoundedCornerShape(14.dp),
                color = SlateCardHigh,
                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.7f)),
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (isBackendConnected) {
                            "Ready to open in Cloud Phone Play Store"
                        } else {
                            "Open in Real Google Play Store to Download"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Package: $pkgToInstall",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (isBackendConnected) {
                                    onInstallFromPlayStore(pkgToInstall)
                                } else {
                                    OfficialAppLauncher.openPlayStoreDetails(context, pkgToInstall)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                            modifier = Modifier.weight(1f).testTag("browser_playstore_download_button"),
                        ) {
                            Text(
                                text = if (isBackendConnected) "Install on Cloud Phone" else "Open in Play Store",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBg,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        OutlinedButton(
                            onClick = { detectedPlayPackage = null },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Hide", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        } else if (activeOfficialApp == OfficialApp.PLAY_STORE) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianBg.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
            ) {
                Text(
                    text = if (isBackendConnected) {
                        "Tap any app to open its listing in your cloud phone's Play Store (requires GApps/Play Store in Redroid)."
                    } else {
                        "Preview browser cannot install APKs directly — tap any app to open it in the real Google Play Store."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusAmber,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BuiltInProfileSettings(
    instance: EmulatorInstance,
    isBackendConnected: Boolean = false,
    persistentStorage: Boolean? = null,
    onChangePreset: (DisplayPreset) -> Unit,
    onOpenSetupClick: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        MiniAppHeader("Device Profile", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SlateCardHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Memory, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(16.dp))
                            Text(instance.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text("Target OS: ${instance.androidVersionLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Profile RAM: ${instance.ramGb} GB • Storage: ${instance.storageGb} GB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Preset: ${instance.displayPreset.resolution} @ ${instance.displayPreset.fps} fps", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                    }
                }
            }
            item {
                val storageTitle = when {
                    isBackendConnected && persistentStorage == true -> "Persistent Storage Active (/data)"
                    isBackendConnected && persistentStorage == false -> "Check Backend Volume Mount"
                    else -> "Saved Automatically on This Device"
                }
                val storageBody = when {
                    isBackendConnected && persistentStorage == true -> "Your apps, files, and logins stay on the Redroid /data volume when you leave, stop, or restart."
                    isBackendConnected && persistentStorage == false -> "Your Redroid container did not report a mounted /data volume. Enable redroid-data:/data in docker-compose.yml."
                    else -> "Your open app, browser pages, cookies, terminal history, APK queue, calculator, stopwatch, and TechTok posts stay saved when you leave."
                }
                val storageColor = if (isBackendConnected && persistentStorage == false) StatusAmber else StatusEmerald
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SlateCardHigh,
                    border = BorderStroke(1.dp, storageColor.copy(alpha = 0.55f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(storageTitle, style = MaterialTheme.typography.labelSmall, color = storageColor, fontWeight = FontWeight.Bold)
                        Text(storageBody, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Text("Display Preset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DisplayPreset.entries.forEach { preset ->
                        val selected = instance.displayPreset == preset
                        Surface(
                            onClick = { onChangePreset(preset) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else SlateCardHigh,
                            border = BorderStroke(1.dp, if (selected) ElectricBlue else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(preset.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${preset.resolution} • ${preset.fps}fps", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                            }
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = onOpenSetupClick, modifier = Modifier.fillMaxWidth()) {
                    Text("Connect Real Backend")
                }
            }
        }
    }
}

@Composable
private fun BuiltInApkQueue(
    queuedApks: List<QueuedApkItem>,
    onPickApkClick: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        MiniAppHeader("APK Installer Queue", onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onPickApkClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Select APK File", style = MaterialTheme.typography.labelSmall)
            }
            if (queuedApks.isEmpty()) {
                Text(
                    text = "Pick a real .apk file using Android's system picker to queue it for installation once your Redroid backend is connected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(queuedApks) { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = SlateCardHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(item.fileName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${item.queuedAt} • ${item.status}", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = StatusAmber)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatCalc(value: Double): String {
    return if (value % 1.0 == 0.0 && value in -1e9..1e9) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
    }
}

private fun currentClock(pattern: String): String =
    SimpleDateFormat(pattern, Locale.US).format(Date())
