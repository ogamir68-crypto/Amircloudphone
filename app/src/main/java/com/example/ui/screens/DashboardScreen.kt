package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AuthMode
import com.example.data.DevicePowerState
import com.example.data.DisplayPreset
import com.example.data.EmulatorInstance
import com.example.data.OfficialApp
import com.example.data.OfficialAppLauncher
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

@Composable
fun DashboardScreen(
    state: AmirCloudUiState,
    onStartCloudPhoneClick: () -> Unit,
    onLaunchInstance: (String) -> Unit,
    onCreateInstanceClick: () -> Unit,
    onCreateInstanceConfirm: (name: String, androidVersion: String, ramGb: Int, preset: DisplayPreset) -> Unit,
    onDismissCreateDialog: () -> Unit,
    onDeleteInstance: (String) -> Unit,
    onOpenSetupClick: () -> Unit,
    onRefreshStatusClick: () -> Unit,
) {
    val context = LocalContext.current
    val heroPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_cloud_hero)
    } else null

    val status = state.deviceStatus
    val isRunning = status.state == DevicePowerState.RUNNING
    val ctaText = if (isRunning) {
        stringResource(R.string.cta_open_cloud_phone)
    } else {
        stringResource(R.string.cta_start_cloud_phone)
    }

    if (state.showCreateInstanceDialog) {
        CreateInstanceDialog(
            onCreate = onCreateInstanceConfirm,
            onDismiss = onDismissCreateDialog,
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 960.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Banner Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(ElectricBlue.copy(alpha = 0.55f), RoyalPurple.copy(alpha = 0.55f))),
                    ),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_cloud_hero,
                            contentDescription = "Amir Cloud Phone banner illustration",
                            placeholder = heroPainter,
                            error = heroPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize().clip(RoundedCornerShape(24.dp)),
                        )
                        Box(
                            modifier = Modifier.matchParentSize().background(
                                Brush.horizontalGradient(
                                    listOf(ObsidianBg.copy(alpha = 0.94f), ObsidianBg.copy(alpha = 0.80f), ObsidianBg.copy(alpha = 0.48f))
                                )
                            ),
                        )
                        Column(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Filled.Cloud, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(13.dp))
                                        Text(stringResource(R.string.free_tier_badge), style = MaterialTheme.typography.labelSmall, color = CyanAccent, fontWeight = FontWeight.Bold)
                                    }
                                }
                                DeviceStatusPill(state = status.state)
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.welcome_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.widthIn(max = 520.dp),
                            )
                            Spacer(Modifier.height(20.dp))
                            GradientPrimaryButton(
                                text = ctaText,
                                icon = if (isRunning) Icons.AutoMirrored.Filled.OpenInNew else Icons.Filled.PlayArrow,
                                onClick = onStartCloudPhoneClick,
                                height = 56.dp,
                                testTag = "start_free_cloud_phone_button",
                            )
                        }
                    }
                }
            }

            // Official Original Apps: YouTube, TikTok & Google Play Store
            item {
                val ytInstalled = remember { OfficialAppLauncher.isNativeAppInstalled(context, OfficialApp.YOUTUBE) }
                val ttInstalled = remember { OfficialAppLauncher.isNativeAppInstalled(context, OfficialApp.TIKTOK) }
                val playInstalled = remember { OfficialAppLauncher.isNativeAppInstalled(context, OfficialApp.PLAY_STORE) }
                val chromeInstalled = remember { OfficialAppLauncher.isNativeAppInstalled(context, OfficialApp.CHROME) }
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Official Apps (YouTube, TikTok, Play Store & Chrome)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Opens the real installed official app on your device, or launches its official HTTPS site.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                onClick = { OfficialAppLauncher.openOfficialAppOrWeb(context, OfficialApp.YOUTUBE) },
                                shape = RoundedCornerShape(14.dp),
                                color = StatusCoral.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.65f)),
                                modifier = Modifier.weight(1f).testTag("dashboard_open_youtube_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = StatusCoral, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text("YouTube", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                        Text(if (ytInstalled) "Open app" else "youtube.com", style = MaterialTheme.typography.labelSmall, color = StatusCoral)
                                    }
                                }
                            }
                            Surface(
                                onClick = { OfficialAppLauncher.openOfficialAppOrWeb(context, OfficialApp.TIKTOK) },
                                shape = RoundedCornerShape(14.dp),
                                color = CyanAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.65f)),
                                modifier = Modifier.weight(1f).testTag("dashboard_open_tiktok_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text("TikTok", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                        Text(if (ttInstalled) "Open app" else "tiktok.com", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                onClick = { OfficialAppLauncher.openOfficialAppOrWeb(context, OfficialApp.PLAY_STORE) },
                                shape = RoundedCornerShape(14.dp),
                                color = StatusEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.65f)),
                                modifier = Modifier.weight(1f).testTag("dashboard_open_playstore_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.Shop, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text("Play Store", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (playInstalled) "Open app" else "play.google", style = MaterialTheme.typography.labelSmall, color = StatusEmerald)
                                    }
                                }
                            }
                            Surface(
                                onClick = { OfficialAppLauncher.openOfficialAppOrWeb(context, OfficialApp.CHROME) },
                                shape = RoundedCornerShape(14.dp),
                                color = ElectricBlue.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f)),
                                modifier = Modifier.weight(1f).testTag("dashboard_open_chrome_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.Language, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text("Chrome", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                        Text(if (chromeInstalled) "Open app" else "google.com", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // iDroid-style Virtual Phone Instances Manager
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Virtual Cloud Phones (${state.instances.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    OutlinedButton(
                        onClick = onCreateInstanceClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("dashboard_create_instance_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Phone", color = CyanAccent)
                    }
                }
            }

            items(state.instances, key = { it.id }) { instance ->
                InstanceCard(
                    instance = instance,
                    isSelected = instance.id == state.activeInstanceId,
                    powerState = state.deviceStatus.state,
                    canDelete = state.instances.size > 1,
                    onOpen = { onLaunchInstance(instance.id) },
                    onDelete = { onDeleteInstance(instance.id) },
                )
            }

            // Availability & Honesty Banner
            item {
                val accentColor = when {
                    isRunning -> StatusEmerald
                    status.state == DevicePowerState.UNREACHABLE || status.state == DevicePowerState.ERROR -> StatusCoral
                    else -> StatusAmber
                }
                GlassCard(borderColor = accentColor.copy(alpha = 0.45f), contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Surface(shape = RoundedCornerShape(12.dp), color = accentColor.copy(alpha = 0.14f)) {
                            Icon(
                                imageVector = if (isRunning) Icons.Filled.CheckCircle else Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.padding(10.dp).size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRunning) "Real Cloud Android Device Available" else stringResource(R.string.honesty_banner_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isRunning) status.statusMessage else stringResource(R.string.honesty_banner_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!state.backendConfig.isConfigured) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onOpenSetupClick,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("dashboard_configure_backend_button"),
                                ) {
                                    Icon(Icons.Filled.SettingsEthernet, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.cta_configure_backend))
                                }
                            }
                        }
                    }
                }
            }

            // Telemetry Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Cloud Device Telemetry", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    IconButton(onClick = onRefreshStatusClick, modifier = Modifier.testTag("dashboard_refresh_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh status", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricTile(Icons.Filled.PhoneAndroid, ElectricBlue, "DEVICE OS", status.androidVersion, status.deviceModel, Modifier.weight(1f))
                        MetricTile(Icons.Filled.Speed, CyanAccent, "LATENCY", status.latencyMs?.let { "${it} ms" } ?: "—", status.backendHost.ifBlank { "No host set" }, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricTile(
                            Icons.Filled.Memory, RoyalPurple, "MEMORY",
                            if (status.memoryUsedMb != null && status.memoryTotalMb != null) "${status.memoryUsedMb}/${status.memoryTotalMb} MB" else "—",
                            status.cpuLoadPercent?.let { "CPU load: $it%" } ?: "Awaiting backend",
                            Modifier.weight(1f),
                        )
                        MetricTile(
                            Icons.Filled.Timer, StatusEmerald, "SESSION",
                            if (state.authMode == AuthMode.BACKEND_VERIFIED) "HTTPS" else "LOCAL GATE",
                            status.uptimeSeconds?.let { formatUptime(it) } ?: "In-memory token",
                            Modifier.weight(1f),
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun InstanceCard(
    instance: EmulatorInstance,
    isSelected: Boolean,
    powerState: DevicePowerState,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    GlassCard(
        borderColor = if (isSelected) ElectricBlue.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(54.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, Brush.linearGradient(listOf(ElectricBlue, RoyalPurple))),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(28.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = instance.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isSelected) {
                        Surface(shape = RoundedCornerShape(50), color = ElectricBlue.copy(alpha = 0.2f)) {
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${instance.androidVersionLabel} • ${instance.ramGb}GB RAM • ${instance.displayPreset.resolution} @ ${instance.displayPreset.fps}fps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (powerState == DevicePowerState.RUNNING && isSelected) "Live backend online" else "UI preview ready • Connect Redroid for real VM",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (powerState == DevicePowerState.RUNNING && isSelected) StatusEmerald else StatusAmber,
                )
            }
            if (canDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_instance_${instance.id}")) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${instance.name}", tint = StatusCoral)
                }
            }
            Button(
                onClick = onOpen,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("open_instance_${instance.id}"),
            ) {
                Text("Open")
            }
        }
    }
}

@Composable
private fun CreateInstanceDialog(
    onCreate: (String, String, Int, DisplayPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var androidVersion by remember { mutableStateOf("Android 12 (Redroid)") }
    var ramGb by remember { mutableIntStateOf(4) }
    var preset by remember { mutableStateOf(DisplayPreset.BALANCED_720P) }

    val versions = listOf("Android 12 (Redroid)", "Android 13 (Redroid)", "Android 14 (Redroid)")
    val ramOptions = listOf(2, 4, 6, 8)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Virtual Phone Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Phone Name") },
                    placeholder = { Text("e.g. Work Cloud Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_instance_name_input"),
                )
                Text("Target OS Image", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    versions.forEach { ver ->
                        FilterChip(
                            selected = androidVersion == ver,
                            onClick = { androidVersion = ver },
                            label = { Text(ver.substringBefore(" ("), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text("RAM Profile", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ramOptions.forEach { gb ->
                        FilterChip(
                            selected = ramGb == gb,
                            onClick = { ramGb = gb },
                            label = { Text("${gb}GB") },
                        )
                    }
                }
                Text("Display Preset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DisplayPreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { preset = p },
                            label = { Text(p.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, androidVersion, ramGb, preset) },
                modifier = Modifier.testTag("confirm_create_instance_button"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun formatUptime(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    return if (hrs > 0) "Up ${hrs}h ${mins}m" else "Up ${mins}m"
}
