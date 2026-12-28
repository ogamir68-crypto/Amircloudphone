package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AuthMode
import com.example.ui.AmirCloudUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald

private const val ONE_COMMAND_SETUP = """# Run on Oracle Cloud Always Free ARM VM or Ubuntu/WSL2 PC:
bash backend/setup-free-cloud.sh

# Then copy the two free HTTPS URLs printed by Cloudflare Tunnel:
cloudflared tunnel --url http://127.0.0.1:8787
cloudflared tunnel --url http://127.0.0.1:8000"""

@Composable
fun SetupScreen(
    state: AmirCloudUiState,
    onApiUrlChange: (String) -> Unit,
    onStreamUrlChange: (String) -> Unit,
    onSaveAndTest: () -> Unit,
    onClearConfig: () -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf(false) }

    val step1Done = state.backendConfig.isConfigured
    val step2Done = state.lastConnectionTest?.success == true
    val step3Done = state.authMode == AuthMode.BACKEND_VERIFIED

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Connect your own real free cloud Android VM so you can stream it directly inside Amir Cloud Phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Honest clarification card comparing hosted preview emulator vs self-hosted cloud phone
            item {
                GlassCard(
                    borderColor = CyanAccent.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "How Free Cloud Streaming Works",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Hosted browser emulators run on remote cloud servers—an Android APK cannot create a free public VM inside itself without a server. Use the included 1-command Redroid script below on a free Oracle Cloud ARM VM or your PC/WSL2 to get your own live streaming cloud Android device at \$0/month.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Guided Setup Progress Checklist
            item {
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Cloud Setup Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    ChecklistRow("1. Start backend with setup-free-cloud.sh & copy URLs", step1Done)
                    Spacer(Modifier.height(6.dp))
                    ChecklistRow("2. Verify live connection (Save & Test below)", step2Done)
                    Spacer(Modifier.height(6.dp))
                    ChecklistRow("3. Log out & sign back in for HTTPS session control", step3Done)
                }
            }

            // Endpoint Config Form + One-Tap Dev Presets
            item {
                GlassCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Dns, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Real Cloud Android Endpoints",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Quick-Fill Presets",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AssistChip(
                            onClick = {
                                onApiUrlChange("http://10.0.2.2:8787")
                                onStreamUrlChange("http://10.0.2.2:8000")
                            },
                            label = { Text("Android Emulator (10.0.2.2)", style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors(labelColor = CyanAccent),
                            modifier = Modifier.testTag("preset_emulator_chip"),
                        )
                        AssistChip(
                            onClick = {
                                onApiUrlChange("http://localhost:8787")
                                onStreamUrlChange("http://localhost:8000")
                            },
                            label = { Text("Localhost PC", style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors(labelColor = CyanAccent),
                            modifier = Modifier.testTag("preset_localhost_chip"),
                        )
                        AssistChip(
                            onClick = {
                                onApiUrlChange("https://")
                                onStreamUrlChange("https://")
                            },
                            label = { Text("Cloud HTTPS Template", style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors(labelColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.testTag("preset_https_chip"),
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.apiUrlDraft,
                        onValueChange = onApiUrlChange,
                        modifier = Modifier.fillMaxWidth().testTag("setup_api_url_input"),
                        singleLine = true,
                        label = { Text(stringResource(R.string.setup_backend_url_label)) },
                        placeholder = { Text(stringResource(R.string.setup_backend_url_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Http, contentDescription = null, tint = CyanAccent) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.streamUrlDraft,
                        onValueChange = onStreamUrlChange,
                        modifier = Modifier.fillMaxWidth().testTag("setup_stream_url_input"),
                        singleLine = true,
                        label = { Text(stringResource(R.string.setup_stream_url_label)) },
                        placeholder = { Text(stringResource(R.string.setup_stream_url_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, tint = RoyalPurple) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                    )

                    AnimatedVisibility(visible = state.configValidationError != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = state.configValidationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusCoral,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    AnimatedVisibility(visible = state.lastConnectionTest != null) {
                        val res = state.lastConnectionTest
                        if (res != null) {
                            val col = if (res.success) StatusEmerald else StatusCoral
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("setup_test_result_banner"),
                                shape = RoundedCornerShape(12.dp),
                                color = col.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, col.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = if (res.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = col,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = res.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = col,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    GradientPrimaryButton(
                        text = stringResource(R.string.setup_save_connect),
                        isLoading = state.isTestingConnection,
                        onClick = onSaveAndTest,
                        testTag = "setup_save_test_button",
                    )

                    if (state.backendConfig.isConfigured) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onClearConfig,
                            modifier = Modifier.fillMaxWidth().testTag("setup_clear_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.45f)),
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = StatusCoral, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.setup_disconnect), color = StatusCoral)
                        }
                    }
                }
            }

            // One-Command Free Cloud Script Card
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "1-Command Cloud Launcher",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(ONE_COMMAND_SETUP))
                                copiedNotice = true
                            },
                            modifier = Modifier.testTag("setup_copy_commands_button"),
                        ) {
                            Icon(
                                imageVector = if (copiedNotice) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                                contentDescription = "Copy setup script commands",
                                tint = if (copiedNotice) StatusEmerald else CyanAccent,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                    ) {
                        Text(
                            text = ONE_COMMAND_SETUP,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent,
                        )
                    }
                }
            }

            // Free Hosting Options
            item {
                GlassCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Best Free Cloud Android Hosts",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    HostingOptionRow(
                        title = "1. Oracle Cloud Always Free ARM VM (\$0/mo)",
                        detail = "Up to 4 Ampere OCPU & 24 GB RAM with no subscription. Run backend/setup-free-cloud.sh for 24/7 real Android 12 streaming.",
                    )
                    Spacer(Modifier.height(10.dp))
                    HostingOptionRow(
                        title = "2. Your Own PC / WSL2 + Cloudflare Tunnel",
                        detail = "Free on your home computer—expose ports 8787 and 8000 over HTTPS safely without opening router ports.",
                    )
                    Spacer(Modifier.height(10.dp))
                    HostingOptionRow(
                        title = "3. Google Android Emulator WebRTC",
                        detail = "Paste any HTTPS WebRTC / ws-scrcpy endpoint from Google's open-source docker-android-emulator image.",
                    )
                }
            }

            // Chrome-Compatible HTTPS Link Card
            item {
                val context = androidx.compose.ui.platform.LocalContext.current
                var linkCopied by remember { mutableStateOf(false) }
                GlassCard(borderColor = ElectricBlue.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Chrome Link",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(com.example.APP_SHARE_LINK))
                                linkCopied = true
                            },
                            modifier = Modifier.testTag("setup_copy_app_link_button"),
                        ) {
                            Icon(
                                imageVector = if (linkCopied) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                                contentDescription = "Copy Chrome link",
                                tint = if (linkCopied) StatusEmerald else CyanAccent,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Paste or open this HTTPS link directly in Google Chrome on any phone or computer:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                    ) {
                        Text(
                            text = com.example.APP_SHARE_LINK,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val safeUrl = com.example.data.SecurityUtils.normalizeAndValidateUrl(com.example.APP_SHARE_LINK)
                            if (safeUrl != null) {
                                val browserIntent = android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(safeUrl),
                                )
                                context.startActivity(browserIntent)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("setup_open_in_chrome_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                    ) {
                        Text("Open Link in Chrome", color = CyanAccent)
                    }
                }
            }

            // Security Guarantee Card
            item {
                GlassCard(borderColor = StatusEmerald.copy(alpha = 0.35f)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = StatusEmerald,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "Security Safeguards",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "• HTTPS enforced for all remote servers (loopback HTTP allowed for local dev only).\n• Secrets are stored only in backend/.env (chmod 600) and never committed to code.\n• Session Bearer tokens stay strictly in memory and are cleared on logout.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ChecklistRow(label: String, done: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier.size(20.dp).clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (done) "Completed" else "Pending",
                tint = if (done) StatusEmerald else StatusAmber,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (done) StatusEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HostingOptionRow(title: String, detail: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
