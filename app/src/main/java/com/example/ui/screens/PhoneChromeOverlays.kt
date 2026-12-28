package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer

@Composable
fun PhoneLockScreenOverlay(
    visible: Boolean,
    timeText: String,
    dateText: String,
    onUnlock: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.72f),
                            ObsidianBg.copy(alpha = 0.42f),
                            Color.Black.copy(alpha = 0.85f),
                        )
                    )
                )
                .clickable(onClick = onUnlock)
                .padding(horizontal = 20.dp, vertical = 34.dp)
                .testTag("phone_lock_screen"),
        ) {
            // Giant stacked Material You Lock Screen Clock
            Column(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val parts = timeText.split(":")
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = parts.getOrElse(0) { "12" },
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 68.sp, lineHeight = 64.sp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = parts.getOrElse(1) { "00" },
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 68.sp, lineHeight = 64.sp),
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    onClick = onOpenSetup,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(15.dp))
                        Text(
                            text = "UI PREVIEW • Tap to link Redroid",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            // Under-display optical fingerprint unlock cue
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = "Tap to unlock phone",
                            tint = CyanAccent,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tap to unlock",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
fun PhoneQuickSettingsShade(
    visible: Boolean,
    brightness: Float,
    onBrightnessChange: (Float) -> Unit,
    onLockClick: () -> Unit,
    onOpenSetup: () -> Unit,
    onDismiss: () -> Unit,
) {
    var wifiOn by remember { mutableStateOf(true) }
    var btOn by remember { mutableStateOf(true) }
    var flashOn by remember { mutableStateOf(false) }
    var airplaneOn by remember { mutableStateOf(false) }
    var rotateOn by remember { mutableStateOf(false) }
    var darkOn by remember { mutableStateOf(true) }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.96f))
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("phone_quick_settings_shade"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Quick Settings",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = StatusAmberContainer,
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = "PREVIEW ONLY",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = StatusAmber,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            // Brightness Slider (actually adjusts preview screen dim overlay!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.BrightnessHigh, contentDescription = "Brightness", tint = CyanAccent, modifier = Modifier.size(18.dp))
                Slider(
                    value = brightness,
                    onValueChange = onBrightnessChange,
                    valueRange = 0.35f..1f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = CyanAccent,
                        activeTrackColor = ElectricBlue,
                    ),
                )
            }

            // Interactive Quick Tile Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickTile("Wi-Fi", if (wifiOn) "CloudNet" else "Off", Icons.Filled.Wifi, wifiOn, Modifier.weight(1f)) { wifiOn = !wifiOn }
                    QuickTile("Bluetooth", if (btOn) "On" else "Off", Icons.Filled.Bluetooth, btOn, Modifier.weight(1f)) { btOn = !btOn }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickTile("Torch", if (flashOn) "On" else "Off", Icons.Filled.FlashlightOn, flashOn, Modifier.weight(1f)) { flashOn = !flashOn }
                    QuickTile("Auto-Rotate", if (rotateOn) "On" else "Locked", Icons.Filled.ScreenRotation, rotateOn, Modifier.weight(1f)) { rotateOn = !rotateOn }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickTile("Dark Mode", if (darkOn) "Active" else "Off", Icons.Filled.DarkMode, darkOn, Modifier.weight(1f)) { darkOn = !darkOn }
                    QuickTile("Airplane", if (airplaneOn) "On" else "Off", Icons.Filled.AirplanemodeActive, airplaneOn, Modifier.weight(1f)) { airplaneOn = !airplaneOn }
                }
            }

            // Action notification row
            Surface(
                onClick = {
                    onDismiss()
                    onOpenSetup()
                },
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.SettingsEthernet, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Backend Not Connected", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Tap to link your free Redroid server.", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = {
                        onDismiss()
                        onLockClick()
                    },
                    shape = RoundedCornerShape(50),
                    color = RoyalPurple.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("Lock", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    color = ElectricBlue.copy(alpha = 0.3f),
                ) {
                    Text(
                        text = "Close Shade",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            // Pull handle bar
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(46.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.35f))
                    .clickable(onClick = onDismiss),
            )
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (active) ElectricBlue.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, if (active) CyanAccent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.78f), maxLines = 1)
            }
        }
    }
}
