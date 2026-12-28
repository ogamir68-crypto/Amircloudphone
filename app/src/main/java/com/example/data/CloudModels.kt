package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class AuthMode {
    UNAUTHENTICATED,
    BACKEND_VERIFIED,
    LOCAL_GATE_ONLY,
}

enum class DevicePowerState {
    UNCONFIGURED,
    UNREACHABLE,
    STOPPED,
    STARTING,
    RUNNING,
    RESTARTING,
    ERROR,
}

enum class MainTab {
    DASHBOARD,
    PHONE,
    TECHTOK,
    SETUP,
}

enum class EmulatorOrientation {
    PORTRAIT,
    LANDSCAPE,
}

enum class DisplayPreset(
    val label: String,
    val resolution: String,
    val fps: Int,
    val dpi: Int,
) {
    ECO_540P("Economy", "540×960", 24, 240),
    BALANCED_720P("Balanced", "720×1280", 30, 320),
    HD_1080P("HD Smooth", "1080×1920", 60, 420),
}

enum class PreviewAppId {
    HOME,
    CALCULATOR,
    TERMINAL,
    CLOCK,
    BROWSER,
    SETTINGS,
    FILES,
    TECHTOK,
}

@JsonClass(generateAdapter = true)
data class EmulatorInstance(
    val id: String,
    val name: String,
    val androidVersionLabel: String = "Android 12 (Redroid)",
    val ramGb: Int = 4,
    val storageGb: Int = 32,
    val presetName: String = DisplayPreset.BALANCED_720P.name,
    val regionLabel: String = "Self-Hosted",
    val controlApiUrl: String = "",
    val streamUrl: String = "",
) {
    val displayPreset: DisplayPreset
        get() = DisplayPreset.entries.firstOrNull { it.name == presetName } ?: DisplayPreset.BALANCED_720P
}

@JsonClass(generateAdapter = true)
data class QueuedApkItem(
    val fileName: String,
    val queuedAt: String,
    val status: String,
)

@JsonClass(generateAdapter = true)
data class CalculatorSnapshot(
    val display: String = "0",
    val stored: Double? = null,
    val pendingOp: String? = null,
    val resetNext: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class StopwatchSnapshot(
    val elapsedMs: Long = 0L,
    val isRunning: Boolean = false,
    val startedAtWallMs: Long = 0L,
) {
    fun currentElapsedMs(nowMs: Long = System.currentTimeMillis()): Long {
        if (!isRunning || startedAtWallMs <= 0L) return elapsedMs.coerceAtLeast(0L)
        return (elapsedMs + (nowMs - startedAtWallMs)).coerceAtLeast(0L)
    }
}

@JsonClass(generateAdapter = true)
data class InstanceSavedState(
    val activePreviewAppName: String = PreviewAppId.HOME.name,
    val previewBrowserUrl: String = "https://developer.android.com",
    val terminalLines: List<String> = DEFAULT_TERMINAL_LINES,
    val queuedApks: List<QueuedApkItem> = emptyList(),
    val calculator: CalculatorSnapshot = CalculatorSnapshot(),
    val stopwatch: StopwatchSnapshot = StopwatchSnapshot(),
    val isPhoneFullscreen: Boolean = false,
    val updatedAtMs: Long = 0L,
) {
    val activePreviewApp: PreviewAppId
        get() = PreviewAppId.entries.firstOrNull { it.name == activePreviewAppName } ?: PreviewAppId.HOME

    companion object {
        val DEFAULT_TERMINAL_LINES = listOf(
            "Amir Cloud Phone Shell [UI Preview Console]",
            "Type 'help' for diagnostic commands. No fake VM output.",
        )
    }
}

@JsonClass(generateAdapter = true)
data class AppWorkspaceSnapshot(
    val activeTabName: String = MainTab.DASHBOARD.name,
    val orientationName: String = EmulatorOrientation.PORTRAIT.name,
    val isPreviewShellEnabled: Boolean = true,
    val activityLogs: List<ActivityLogEntry> = emptyList(),
) {
    val activeTab: MainTab
        get() = MainTab.entries.firstOrNull { it.name == activeTabName } ?: MainTab.DASHBOARD

    val orientation: EmulatorOrientation
        get() = EmulatorOrientation.entries.firstOrNull { it.name == orientationName } ?: EmulatorOrientation.PORTRAIT
}

data class CloudAppInfo(
    val packageName: String,
    val label: String,
    val category: String = "App",
)

data class CloudDeviceStatus(
    val state: DevicePowerState = DevicePowerState.UNCONFIGURED,
    val androidVersion: String = "—",
    val deviceModel: String = "—",
    val backendHost: String = "",
    val streamUrl: String = "",
    val latencyMs: Long? = null,
    val uptimeSeconds: Long? = null,
    val cpuLoadPercent: Int? = null,
    val memoryUsedMb: Int? = null,
    val memoryTotalMb: Int? = null,
    val statusMessage: String = "No real cloud Android backend configured yet.",
    val installedApps: List<CloudAppInfo> = emptyList(),
    val isDirectStreamOnly: Boolean = false,
    val hasPlayStore: Boolean = false,
    val hasChrome: Boolean = false,
    val persistentStorage: Boolean? = null,
)

data class BackendConfig(
    val controlApiUrl: String = "",
    val directStreamUrl: String = "",
) {
    val hasControlApi: Boolean get() = controlApiUrl.isNotBlank()
    val hasDirectStream: Boolean get() = directStreamUrl.isNotBlank()
    val isConfigured: Boolean get() = hasControlApi || hasDirectStream
}

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long? = null,
    val detectedState: DevicePowerState = DevicePowerState.UNREACHABLE,
)

@JsonClass(generateAdapter = true)
data class ActivityLogEntry(
    val timestampLabel: String,
    val message: String,
    val isError: Boolean = false,
)

// Retrofit / Moshi DTOs for the Redroid + ws-scrcpy companion backend

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val ok: Boolean = false,
    val service: String? = null,
    val version: String? = null,
    @Json(name = "deviceState") val deviceState: String? = null,
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val password: String,
)

@JsonClass(generateAdapter = true)
data class LoginResponse(
    val token: String,
    @Json(name = "expiresInSeconds") val expiresInSeconds: Long = 3600L,
    val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class AppListItemDto(
    @Json(name = "packageName") val packageName: String,
    val label: String,
    val category: String? = null,
)

@JsonClass(generateAdapter = true)
data class StatusResponse(
    val state: String,
    @Json(name = "androidVersion") val androidVersion: String? = null,
    @Json(name = "deviceModel") val deviceModel: String? = null,
    @Json(name = "streamUrl") val streamUrl: String? = null,
    @Json(name = "uptimeSeconds") val uptimeSeconds: Long? = null,
    @Json(name = "cpuLoadPercent") val cpuLoadPercent: Int? = null,
    @Json(name = "memoryUsedMb") val memoryUsedMb: Int? = null,
    @Json(name = "memoryTotalMb") val memoryTotalMb: Int? = null,
    val message: String? = null,
    val apps: List<AppListItemDto>? = null,
    @Json(name = "hasPlayStore") val hasPlayStore: Boolean? = null,
    @Json(name = "hasChrome") val hasChrome: Boolean? = null,
    @Json(name = "persistentStorage") val persistentStorage: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class ActionResponse(
    val ok: Boolean,
    val state: String? = null,
    val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class LaunchAppRequest(
    @Json(name = "packageName") val packageName: String,
)

@JsonClass(generateAdapter = true)
data class KeyEventRequest(
    @Json(name = "keyCode") val keyCode: Int,
)
