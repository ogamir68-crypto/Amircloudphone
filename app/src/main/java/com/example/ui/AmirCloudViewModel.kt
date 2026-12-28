package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLogEntry
import com.example.data.AppWorkspaceSnapshot
import com.example.data.AuthMode
import com.example.data.BackendConfig
import com.example.data.CalculatorSnapshot
import com.example.data.CloudDeviceStatus
import com.example.data.CloudPhoneRepository
import com.example.data.ConnectionTestResult
import com.example.data.DevicePowerState
import com.example.data.DisplayPreset
import com.example.data.EmulatorInstance
import com.example.data.EmulatorOrientation
import com.example.data.InstanceSavedState
import com.example.data.MainTab
import com.example.data.PreferencesRepository
import com.example.data.PreviewAppId
import com.example.data.QueuedApkItem
import com.example.data.SecurityUtils
import com.example.data.StopwatchSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AmirCloudUiState(
    val authMode: AuthMode = AuthMode.UNAUTHENTICATED,
    val sessionExpiresAtMs: Long = 0L,
    val passwordInput: String = "",
    val isPasswordVisible: Boolean = false,
    val isAuthenticating: Boolean = false,
    val loginError: String? = null,
    val failedAttempts: Int = 0,
    val lockoutRemainingSeconds: Int = 0,
    val localPreviewPasscode: String = "",

    val activeTab: MainTab = MainTab.DASHBOARD,
    val backendConfig: BackendConfig = BackendConfig(),
    val apiUrlDraft: String = "",
    val streamUrlDraft: String = "",
    val configValidationError: String? = null,
    val isTestingConnection: Boolean = false,
    val lastConnectionTest: ConnectionTestResult? = null,

    val instances: List<EmulatorInstance> = PreferencesRepository.defaultInstances(),
    val activeInstanceId: String = PreferencesRepository.DEFAULT_PRIMARY_ID,
    val orientation: EmulatorOrientation = EmulatorOrientation.PORTRAIT,
    val isPreviewShellEnabled: Boolean = true,
    val activePreviewApp: PreviewAppId = PreviewAppId.HOME,
    val previewBrowserUrl: String = "https://developer.android.com",
    val terminalLines: List<String> = InstanceSavedState.DEFAULT_TERMINAL_LINES,
    val queuedApks: List<QueuedApkItem> = emptyList(),
    val calculatorState: CalculatorSnapshot = CalculatorSnapshot(),
    val stopwatchState: StopwatchSnapshot = StopwatchSnapshot(),
    val showCreateInstanceDialog: Boolean = false,
    val showDisplayPresetDialog: Boolean = false,
    val showClipboardDialog: Boolean = false,
    val screenshotFlashTick: Int = 0,

    val deviceStatus: CloudDeviceStatus = CloudDeviceStatus(),
    val isActionInProgress: Boolean = false,
    val actionBannerMessage: String? = null,
    val actionBannerIsError: Boolean = false,
    val isPhoneFullscreen: Boolean = false,
    val webViewReloadCounter: Int = 0,

    val activityLogs: List<ActivityLogEntry> = emptyList(),
) {
    val activeInstance: EmulatorInstance
        get() = instances.firstOrNull { it.id == activeInstanceId }
            ?: instances.first()
}

class AmirCloudViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepository = PreferencesRepository(application.applicationContext)
    private val cloudRepository = CloudPhoneRepository()

    private val _uiState = MutableStateFlow(AmirCloudUiState())
    val uiState: StateFlow<AmirCloudUiState> = _uiState.asStateFlow()

    // Kept strictly in memory — never logged, never persisted to disk.
    private var activeBearerToken: String? = null
    private var pollingJob: Job? = null
    private var lockoutJob: Job? = null
    private var persistJob: Job? = null
    private var instanceStatesMap: MutableMap<String, InstanceSavedState> = mutableMapOf()
    private var hasHydratedPersistence: Boolean = false
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        _uiState.update { it.copy(localPreviewPasscode = SecurityUtils.generateLocalPreviewPasscode()) }
        viewModelScope.launch {
            val savedInstances = prefsRepository.instancesFlow.first()
            val savedActiveId = prefsRepository.activeInstanceIdFlow.first()
            val resolvedActiveId = savedInstances.firstOrNull { it.id == savedActiveId }?.id
                ?: savedInstances.first().id
            instanceStatesMap = prefsRepository.loadInstanceStates().toMutableMap()
            val activeSnapshot = instanceStatesMap[resolvedActiveId] ?: InstanceSavedState()
            val workspace = prefsRepository.loadWorkspaceSnapshot()

            _uiState.update { state ->
                state.copy(
                    instances = savedInstances,
                    activeInstanceId = resolvedActiveId,
                    activeTab = workspace?.activeTab ?: state.activeTab,
                    orientation = workspace?.orientation ?: state.orientation,
                    isPreviewShellEnabled = workspace?.isPreviewShellEnabled ?: state.isPreviewShellEnabled,
                    activityLogs = workspace?.activityLogs?.take(25) ?: state.activityLogs,
                    activePreviewApp = activeSnapshot.activePreviewApp,
                    previewBrowserUrl = SecurityUtils.normalizeAndValidateUrl(activeSnapshot.previewBrowserUrl)
                        ?: state.previewBrowserUrl,
                    terminalLines = activeSnapshot.terminalLines.ifEmpty { InstanceSavedState.DEFAULT_TERMINAL_LINES },
                    queuedApks = activeSnapshot.queuedApks,
                    calculatorState = activeSnapshot.calculator,
                    stopwatchState = activeSnapshot.stopwatch,
                    isPhoneFullscreen = activeSnapshot.isPhoneFullscreen && activeSnapshot.activePreviewApp != PreviewAppId.HOME,
                )
            }
            hasHydratedPersistence = true
            appendLog("Console initialized. Saved cloud phone data restored.")
        }
        viewModelScope.launch {
            prefsRepository.backendConfigFlow.collect { config ->
                _uiState.update { state ->
                    state.copy(
                        backendConfig = config,
                        apiUrlDraft = if (state.apiUrlDraft.isBlank()) config.controlApiUrl else state.apiUrlDraft,
                        streamUrlDraft = if (state.streamUrlDraft.isBlank()) config.directStreamUrl else state.streamUrlDraft,
                    )
                }
                if (config.isConfigured && _uiState.value.authMode != AuthMode.UNAUTHENTICATED) {
                    refreshDeviceStatus()
                } else if (!config.isConfigured) {
                    _uiState.update {
                        it.copy(
                            deviceStatus = CloudDeviceStatus(
                                state = DevicePowerState.UNCONFIGURED,
                                statusMessage = "No real cloud Android backend configured yet.",
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Safely processes incoming amircloudphone://open deep links.
     * Routes only to allowlisted tabs and validates optional endpoint drafts.
     */
    fun handleDeepLink(tabParam: String?, apiParam: String?, streamParam: String?) {
        val targetTab = when (tabParam?.trim()?.lowercase()) {
            "phone", "emulator" -> MainTab.PHONE
            "techtok", "feed" -> MainTab.TECHTOK
            "setup", "backend" -> MainTab.SETUP
            "dashboard", "home" -> MainTab.DASHBOARD
            else -> null
        }
        val safeApi = apiParam?.let { SecurityUtils.normalizeAndValidateUrl(it) }
        val safeStream = streamParam?.let { SecurityUtils.normalizeAndValidateUrl(it) }

        _uiState.update { state ->
            state.copy(
                activeTab = targetTab ?: state.activeTab,
                apiUrlDraft = safeApi ?: state.apiUrlDraft,
                streamUrlDraft = safeStream ?: state.streamUrlDraft,
            )
        }
        if (targetTab != null || safeApi != null || safeStream != null) {
            appendLog("Opened via deep link.")
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(passwordInput = value, loginError = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun regenerateLocalPreviewPasscode() {
        _uiState.update {
            it.copy(
                localPreviewPasscode = SecurityUtils.generateLocalPreviewPasscode(),
                loginError = null,
            )
        }
    }

    fun login() {
        val current = _uiState.value
        if (current.isAuthenticating || current.lockoutRemainingSeconds > 0) return

        val candidate = current.passwordInput
        if (candidate.isBlank()) {
            _uiState.update { it.copy(loginError = "Please enter your access password.") }
            return
        }

        _uiState.update { it.copy(isAuthenticating = true, loginError = null) }

        viewModelScope.launch {
            val config = _uiState.value.backendConfig
            if (config.hasControlApi) {
                val result = cloudRepository.loginWithBackend(config.controlApiUrl, candidate)
                result.fold(
                    onSuccess = { loginResp ->
                        activeBearerToken = loginResp.token
                        val expiresAt = System.currentTimeMillis() + (loginResp.expiresInSeconds * 1000L)
                        _uiState.update {
                            it.copy(
                                authMode = AuthMode.BACKEND_VERIFIED,
                                sessionExpiresAtMs = expiresAt,
                                passwordInput = "",
                                isPasswordVisible = false,
                                isAuthenticating = false,
                                failedAttempts = 0,
                                loginError = null,
                            )
                        }
                        appendLog("Authenticated with cloud backend over HTTPS.")
                        refreshDeviceStatus()
                        startPolling()
                    },
                    onFailure = { error ->
                        handleFailedLogin(
                            message = "Authentication failed: ${SecurityUtils.sanitizeErrorMessage(error, "Incorrect password or unreachable server.")}"
                        )
                    }
                )
            } else {
                // No backend configured yet: accept either the salted PBKDF2 gate hash
                // or the fresh per-session CSPRNG local preview passcode.
                val sessionPass = _uiState.value.localPreviewPasscode
                val ok = SecurityUtils.verifyLocalGatePassword(candidate) ||
                    SecurityUtils.constantTimeEquals(candidate.trim(), sessionPass)
                if (ok) {
                    activeBearerToken = SecurityUtils.generateLocalSessionToken()
                    val expiresAt = System.currentTimeMillis() + 3_600_000L
                    _uiState.update {
                        it.copy(
                            authMode = AuthMode.LOCAL_GATE_ONLY,
                            sessionExpiresAtMs = expiresAt,
                            passwordInput = "",
                            isPasswordVisible = false,
                            isAuthenticating = false,
                            failedAttempts = 0,
                            loginError = null,
                        )
                    }
                    appendLog("Unlocked console (local gate). Connect a real backend in Setup.")
                    if (config.hasDirectStream) {
                        refreshDeviceStatus()
                    }
                } else {
                    handleFailedLogin("Incorrect password. Access denied.")
                }
            }
        }
    }

    private fun handleFailedLogin(message: String) {
        val nextFailures = _uiState.value.failedAttempts + 1
        if (nextFailures >= 5) {
            _uiState.update {
                it.copy(
                    isAuthenticating = false,
                    failedAttempts = 0,
                    lockoutRemainingSeconds = 15,
                    loginError = "Too many failed attempts. Please wait 15 seconds.",
                    passwordInput = "",
                )
            }
            startLockoutCountdown()
        } else {
            _uiState.update {
                it.copy(
                    isAuthenticating = false,
                    failedAttempts = nextFailures,
                    loginError = message,
                )
            }
        }
        appendLog("Failed login attempt blocked.", isError = true)
    }

    private fun startLockoutCountdown() {
        lockoutJob?.cancel()
        lockoutJob = viewModelScope.launch {
            while (_uiState.value.lockoutRemainingSeconds > 0) {
                delay(1000L)
                _uiState.update { state ->
                    val next = (state.lockoutRemainingSeconds - 1).coerceAtLeast(0)
                    state.copy(
                        lockoutRemainingSeconds = next,
                        loginError = if (next > 0) "Too many failed attempts. Try again in ${next}s." else null,
                    )
                }
            }
        }
    }

    fun logout() {
        val config = _uiState.value.backendConfig
        val token = activeBearerToken
        val wasBackendAuth = _uiState.value.authMode == AuthMode.BACKEND_VERIFIED

        pollingJob?.cancel()
        pollingJob = null
        activeBearerToken = null

        if (wasBackendAuth && config.hasControlApi && !token.isNullOrBlank()) {
            viewModelScope.launch {
                cloudRepository.logoutFromBackend(config.controlApiUrl, token)
            }
        }

        persistAllState()
        _uiState.update {
            it.copy(
                authMode = AuthMode.UNAUTHENTICATED,
                sessionExpiresAtMs = 0L,
                passwordInput = "",
                isPasswordVisible = false,
                loginError = null,
                actionBannerMessage = null,
                localPreviewPasscode = SecurityUtils.generateLocalPreviewPasscode(),
            )
        }
        appendLog("Logged out. Session token cleared; cloud phone data kept safe.")
    }

    fun selectTab(tab: MainTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                isPhoneFullscreen = if (tab == MainTab.PHONE) it.isPhoneFullscreen else false,
            )
        }
        schedulePersist()
    }

    fun togglePhoneFullscreen() {
        _uiState.update { it.copy(isPhoneFullscreen = !it.isPhoneFullscreen) }
        schedulePersist()
    }

    fun triggerStreamReload() {
        _uiState.update { it.copy(webViewReloadCounter = it.webViewReloadCounter + 1) }
        appendLog("Reloading remote stream viewport.")
    }

    fun onStartFreeCloudPhoneClick() {
        _uiState.update { it.copy(activeTab = MainTab.PHONE) }
        val state = _uiState.value
        if (state.backendConfig.hasControlApi &&
            state.authMode == AuthMode.BACKEND_VERIFIED &&
            state.deviceStatus.state == DevicePowerState.STOPPED
        ) {
            startCloudDevice()
        }
    }

    fun onApiUrlDraftChange(value: String) {
        _uiState.update { it.copy(apiUrlDraft = value, configValidationError = null) }
    }

    fun onStreamUrlDraftChange(value: String) {
        _uiState.update { it.copy(streamUrlDraft = value, configValidationError = null) }
    }

    fun saveAndTestBackendConfig() {
        val rawApi = _uiState.value.apiUrlDraft.trim()
        val rawStream = _uiState.value.streamUrlDraft.trim()

        if (rawApi.isEmpty() && rawStream.isEmpty()) {
            _uiState.update {
                it.copy(configValidationError = "Enter at least a Control API URL or a Direct Stream URL.")
            }
            return
        }

        val validApi = if (rawApi.isNotEmpty()) {
            SecurityUtils.normalizeAndValidateUrl(rawApi) ?: run {
                _uiState.update {
                    it.copy(
                        configValidationError = "Control API URL must use https:// (or http://localhost / 10.0.2.2 for local testing)."
                    )
                }
                return
            }
        } else ""

        val validStream = if (rawStream.isNotEmpty()) {
            SecurityUtils.normalizeAndValidateUrl(rawStream) ?: run {
                _uiState.update {
                    it.copy(
                        configValidationError = "Stream URL must use https:// (or http://localhost / 10.0.2.2 for local testing)."
                    )
                }
                return
            }
        } else ""

        val config = BackendConfig(controlApiUrl = validApi, directStreamUrl = validStream)
        _uiState.update {
            it.copy(
                isTestingConnection = true,
                configValidationError = null,
                lastConnectionTest = null,
            )
        }

        viewModelScope.launch {
            prefsRepository.saveConfig(validApi, validStream)
            val result = cloudRepository.testConnection(config)
            _uiState.update {
                it.copy(
                    backendConfig = config,
                    apiUrlDraft = validApi,
                    streamUrlDraft = validStream,
                    isTestingConnection = false,
                    lastConnectionTest = result,
                )
            }
            appendLog(result.message, isError = !result.success)
            if (result.success) {
                refreshDeviceStatus()
                if (config.hasControlApi && _uiState.value.authMode == AuthMode.LOCAL_GATE_ONLY) {
                    showBanner("Backend reachable! Log out and sign in again to authenticate over HTTPS.", isError = false)
                } else {
                    startPolling()
                }
            }
        }
    }

    fun clearBackendConfig() {
        pollingJob?.cancel()
        pollingJob = null
        viewModelScope.launch {
            prefsRepository.clearConfig()
            _uiState.update {
                it.copy(
                    backendConfig = BackendConfig(),
                    apiUrlDraft = "",
                    streamUrlDraft = "",
                    lastConnectionTest = null,
                    configValidationError = null,
                    deviceStatus = CloudDeviceStatus(
                        state = DevicePowerState.UNCONFIGURED,
                        statusMessage = "Backend configuration cleared.",
                    ),
                )
            }
            appendLog("Backend configuration cleared.")
        }
    }

    fun refreshDeviceStatus() {
        if (isSessionExpired()) {
            logout()
            return
        }
        val config = _uiState.value.backendConfig
        val token = activeBearerToken
        viewModelScope.launch {
            val status = cloudRepository.fetchStatus(config, token)
            _uiState.update { it.copy(deviceStatus = status) }
        }
    }

    fun startCloudDevice() {
        runDeviceAction("Starting cloud Android container...") { apiUrl, token ->
            cloudRepository.startDevice(apiUrl, token)
        }
    }

    fun stopCloudDevice() {
        runDeviceAction("Stopping cloud Android container...") { apiUrl, token ->
            cloudRepository.stopDevice(apiUrl, token)
        }
    }

    fun restartCloudDevice() {
        runDeviceAction("Restarting cloud Android container...") { apiUrl, token ->
            cloudRepository.restartDevice(apiUrl, token)
        }
    }

    fun launchRemoteApp(packageName: String, label: String) {
        if (packageName.isBlank()) return
        runDeviceAction("Launching $label...") { apiUrl, token ->
            cloudRepository.launchApp(apiUrl, token, packageName)
        }
    }

    fun openPlayStoreOnCloudDevice(packageName: String) {
        if (packageName.isBlank()) return
        runDeviceAction("Opening $packageName in cloud Play Store...") { apiUrl, token ->
            cloudRepository.openPlayStoreApp(apiUrl, token, packageName)
        }
    }

    fun sendRemoteKeyEvent(keyCode: Int, label: String) {
        val state = _uiState.value
        val hasRealStream = state.deviceStatus.state == DevicePowerState.RUNNING &&
            SecurityUtils.normalizeAndValidateUrl(state.deviceStatus.streamUrl) != null

        // In UI Preview mode, route Back/Home keys straight to the interactive preview shell
        if (!hasRealStream && state.isPreviewShellEnabled) {
            when (keyCode) {
                3, 4 -> _uiState.update { it.copy(activePreviewApp = PreviewAppId.HOME) }
                187 -> _uiState.update { it.copy(activePreviewApp = PreviewAppId.TERMINAL) }
                24, 25 -> showBanner("Preview mode: $label pressed (no remote audio).", isError = false)
                26 -> showBanner("Preview mode: Power pressed. Connect Redroid backend for real power control.", isError = false)
            }
            return
        }

        val config = state.backendConfig
        val token = activeBearerToken
        if (!config.hasControlApi || state.authMode != AuthMode.BACKEND_VERIFIED || token.isNullOrBlank()) {
            showBanner("Hardware keys require a connected Control API backend.", isError = true)
            return
        }
        viewModelScope.launch {
            cloudRepository.sendKeyEvent(config.controlApiUrl, token, keyCode).fold(
                onSuccess = { appendLog("Sent keyevent: $label ($keyCode)") },
                onFailure = { e ->
                    appendLog("Keyevent $label failed: ${SecurityUtils.sanitizeErrorMessage(e, "Request failed")}", isError = true)
                },
            )
        }
    }

    // --- iDroid-style Emulator Instance & Toolbar Actions ---

    fun selectInstance(id: String) {
        val current = _uiState.value
        val target = current.instances.firstOrNull { it.id == id } ?: return
        if (current.activeInstanceId == target.id) return

        // Save outgoing instance's state before loading incoming instance's data
        captureCurrentInstanceSnapshot(current)
        val restored = instanceStatesMap[target.id] ?: InstanceSavedState()

        _uiState.update {
            it.copy(
                activeInstanceId = target.id,
                activePreviewApp = restored.activePreviewApp,
                previewBrowserUrl = SecurityUtils.normalizeAndValidateUrl(restored.previewBrowserUrl)
                    ?: "https://developer.android.com",
                terminalLines = restored.terminalLines.ifEmpty { InstanceSavedState.DEFAULT_TERMINAL_LINES },
                queuedApks = restored.queuedApks,
                calculatorState = restored.calculator,
                stopwatchState = restored.stopwatch,
                isPhoneFullscreen = restored.isPhoneFullscreen && restored.activePreviewApp != PreviewAppId.HOME,
            )
        }
        viewModelScope.launch {
            prefsRepository.saveInstances(_uiState.value.instances, target.id)
            prefsRepository.saveInstanceStates(instanceStatesMap.toMap())
        }
        appendLog("Switched active profile to ${target.name} (data restored).")
    }

    fun launchInstance(id: String) {
        selectInstance(id)
        _uiState.update { it.copy(activeTab = MainTab.PHONE) }
        schedulePersist()
    }

    fun setCreateInstanceDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showCreateInstanceDialog = visible) }
    }

    fun setDisplayPresetDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showDisplayPresetDialog = visible) }
    }

    fun setClipboardDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showClipboardDialog = visible) }
    }

    fun createInstance(name: String, androidVersion: String, ramGb: Int, preset: DisplayPreset) {
        val cleanName = name.trim().ifBlank { "Cloud Phone #${_uiState.value.instances.size + 1}" }
        val newInstance = EmulatorInstance(
            id = "inst-${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            androidVersionLabel = androidVersion,
            ramGb = ramGb,
            storageGb = if (ramGb >= 6) 64 else 32,
            presetName = preset.name,
            regionLabel = "Custom Profile",
        )
        val updated = _uiState.value.instances + newInstance
        _uiState.update {
            it.copy(
                instances = updated,
                activeInstanceId = newInstance.id,
                showCreateInstanceDialog = false,
            )
        }
        viewModelScope.launch { prefsRepository.saveInstances(updated, newInstance.id) }
        appendLog("Created virtual phone profile: $cleanName ($androidVersion).")
        showBanner("Created \"$cleanName\". Configure its backend in Setup when ready.", isError = false)
    }

    fun deleteInstance(id: String) {
        val current = _uiState.value.instances
        if (current.size <= 1) {
            showBanner("At least one virtual phone profile must remain.", isError = true)
            return
        }
        val updated = current.filterNot { it.id == id }
        instanceStatesMap.remove(id)
        val nextActive = if (_uiState.value.activeInstanceId == id) updated.first().id else _uiState.value.activeInstanceId
        val restored = instanceStatesMap[nextActive] ?: InstanceSavedState()
        _uiState.update {
            it.copy(
                instances = updated,
                activeInstanceId = nextActive,
                activePreviewApp = if (it.activeInstanceId == id) restored.activePreviewApp else it.activePreviewApp,
                previewBrowserUrl = if (it.activeInstanceId == id) {
                    SecurityUtils.normalizeAndValidateUrl(restored.previewBrowserUrl) ?: "https://developer.android.com"
                } else it.previewBrowserUrl,
                terminalLines = if (it.activeInstanceId == id) {
                    restored.terminalLines.ifEmpty { InstanceSavedState.DEFAULT_TERMINAL_LINES }
                } else it.terminalLines,
                queuedApks = if (it.activeInstanceId == id) restored.queuedApks else it.queuedApks,
                calculatorState = if (it.activeInstanceId == id) restored.calculator else it.calculatorState,
                stopwatchState = if (it.activeInstanceId == id) restored.stopwatch else it.stopwatchState,
            )
        }
        viewModelScope.launch {
            prefsRepository.saveInstances(updated, nextActive)
            prefsRepository.saveInstanceStates(instanceStatesMap.toMap())
        }
        appendLog("Removed virtual phone profile.")
    }

    fun updateActiveDisplayPreset(preset: DisplayPreset) {
        val activeId = _uiState.value.activeInstanceId
        val updated = _uiState.value.instances.map {
            if (it.id == activeId) it.copy(presetName = preset.name) else it
        }
        _uiState.update { it.copy(instances = updated, showDisplayPresetDialog = false) }
        viewModelScope.launch { prefsRepository.saveInstances(updated, activeId) }
        appendLog("Set display preset to ${preset.label} (${preset.resolution} @ ${preset.fps}fps).")
        showBanner("Display preset updated: ${preset.resolution} @ ${preset.fps}fps", isError = false)
    }

    fun toggleOrientation() {
        _uiState.update {
            val next = if (it.orientation == EmulatorOrientation.PORTRAIT) {
                EmulatorOrientation.LANDSCAPE
            } else {
                EmulatorOrientation.PORTRAIT
            }
            it.copy(orientation = next)
        }
        schedulePersist()
    }

    fun setPreviewShellEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isPreviewShellEnabled = enabled) }
        schedulePersist()
    }

    fun selectPreviewApp(app: PreviewAppId) {
        _uiState.update {
            it.copy(
                activePreviewApp = app,
                isPhoneFullscreen = app != PreviewAppId.HOME,
            )
        }
        schedulePersist()
    }

    fun navigatePreviewBrowser(rawUrl: String) {
        val trimmed = rawUrl.trim()
        val withScheme = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            "https://$trimmed"
        } else trimmed
        val safe = SecurityUtils.normalizeAndValidateUrl(withScheme)
        if (safe != null) {
            _uiState.update { it.copy(previewBrowserUrl = safe) }
            schedulePersist()
        } else {
            showBanner("Only valid https:// URLs are allowed in the preview browser.", isError = true)
        }
    }

    fun onBrowserUrlObserved(rawUrl: String) {
        val safe = SecurityUtils.normalizeAndValidateUrl(rawUrl) ?: return
        if (safe != _uiState.value.previewBrowserUrl) {
            _uiState.update { it.copy(previewBrowserUrl = safe) }
            schedulePersist()
        }
    }

    fun updateCalculatorState(snapshot: CalculatorSnapshot) {
        _uiState.update { it.copy(calculatorState = snapshot) }
        schedulePersist()
    }

    fun updateStopwatchState(snapshot: StopwatchSnapshot) {
        _uiState.update { it.copy(stopwatchState = snapshot) }
        schedulePersist()
    }

    fun runPreviewTerminalCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        val lower = cmd.lowercase()
        val state = _uiState.value
        val active = state.activeInstance
        val responseLines = when {
            lower == "clear" -> {
                _uiState.update { it.copy(terminalLines = listOf("Console cleared.")) }
                schedulePersist()
                return
            }
            lower == "help" -> listOf(
                "Commands: help, status, profile, config, date, adb devices, clear",
            )
            lower == "status" -> listOf(
                "power_state=${state.deviceStatus.state.name}",
                "backend_configured=${state.backendConfig.isConfigured}",
                "mode=${if (state.deviceStatus.state == DevicePowerState.RUNNING) "LIVE_STREAM" else "UI_PREVIEW"}",
            )
            lower == "profile" -> listOf(
                "name=${active.name}",
                "target=${active.androidVersionLabel}",
                "spec=${active.ramGb}GB RAM / ${active.storageGb}GB",
                "display=${active.displayPreset.resolution} @ ${active.displayPreset.fps}fps",
            )
            lower == "config" -> listOf(
                "control_api=${state.backendConfig.controlApiUrl.ifBlank { "(not set)" }}",
                "stream_url=${state.backendConfig.directStreamUrl.ifBlank { "(not set)" }}",
            )
            lower == "date" -> listOf(Date().toString())
            lower.startsWith("adb") -> listOf(
                if (state.backendConfig.hasControlApi) {
                    "Queued diagnostic note: run real ADB commands via backend Control API."
                } else {
                    "List of devices attached: (none — connect Redroid backend in Setup)"
                },
            )
            else -> listOf("Unknown command: '$cmd'. Type 'help' for available commands.")
        }
        _uiState.update {
            val next = (it.terminalLines + "$ $cmd" + responseLines).takeLast(60)
            it.copy(terminalLines = next)
        }
        schedulePersist()
    }

    fun triggerScreenshotFeedback() {
        _uiState.update { it.copy(screenshotFlashTick = it.screenshotFlashTick + 1) }
        val isLive = _uiState.value.deviceStatus.state == DevicePowerState.RUNNING
        showBanner(
            if (isLive) "Snapshot requested from active viewport." else "Preview shutter captured (connect Redroid for real device PNG export).",
            isError = false,
        )
        appendLog("Screenshot captured.")
    }

    fun queueApkFile(fileName: String) {
        val clean = fileName.trim().ifBlank { "selected-app.apk" }
        val status = if (_uiState.value.deviceStatus.state == DevicePowerState.RUNNING) {
            "Ready to push (requires backend /api/device/install)"
        } else {
            "Queued — connect Redroid backend to install"
        }
        val entry = QueuedApkItem(
            fileName = clean,
            queuedAt = timeFormatter.format(Date()),
            status = status,
        )
        _uiState.update {
            it.copy(
                queuedApks = (listOf(entry) + it.queuedApks).take(20),
                activePreviewApp = PreviewAppId.FILES,
                actionBannerMessage = "Queued $clean",
                actionBannerIsError = false,
            )
        }
        appendLog("APK queued: $clean")
        schedulePersist()
    }

    fun sendClipboardText(text: String) {
        _uiState.update { it.copy(showClipboardDialog = false) }
        if (text.isBlank()) return
        if (_uiState.value.backendConfig.hasControlApi && _uiState.value.authMode == AuthMode.BACKEND_VERIFIED) {
            appendLog("Clipboard text prepared (${text.length} chars) for remote backend.")
            showBanner("Clipboard text prepared (${text.length} chars).", isError = false)
        } else {
            showBanner("Connect a real backend to paste clipboard text into a cloud Android device.", isError = true)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(actionBannerMessage = null) }
    }

    private fun runDeviceAction(
        pendingLabel: String,
        action: suspend (apiUrl: String, token: String) -> Result<com.example.data.ActionResponse>,
    ) {
        val state = _uiState.value
        val config = state.backendConfig
        val token = activeBearerToken
        if (!config.hasControlApi || state.authMode != AuthMode.BACKEND_VERIFIED || token.isNullOrBlank()) {
            showBanner("Connect and sign in to a real Control API backend to run device commands.", isError = true)
            appendLog("Action blocked: no authenticated backend.", isError = true)
            return
        }
        if (state.isActionInProgress) return

        _uiState.update { it.copy(isActionInProgress = true, actionBannerMessage = pendingLabel, actionBannerIsError = false) }
        appendLog(pendingLabel)

        viewModelScope.launch {
            action(config.controlApiUrl, token).fold(
                onSuccess = { resp ->
                    val msg = resp.message ?: if (resp.ok) "Command executed." else "Command failed."
                    _uiState.update {
                        it.copy(
                            isActionInProgress = false,
                            actionBannerMessage = msg,
                            actionBannerIsError = !resp.ok,
                        )
                    }
                    appendLog(msg, isError = !resp.ok)
                    delay(1200L)
                    refreshDeviceStatus()
                },
                onFailure = { e ->
                    val err = SecurityUtils.sanitizeErrorMessage(e, "Backend command failed.")
                    _uiState.update {
                        it.copy(
                            isActionInProgress = false,
                            actionBannerMessage = err,
                            actionBannerIsError = true,
                        )
                    }
                    appendLog(err, isError = true)
                },
            )
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (_uiState.value.authMode == AuthMode.BACKEND_VERIFIED &&
                _uiState.value.backendConfig.hasControlApi
            ) {
                delay(6_000L)
                refreshDeviceStatus()
            }
        }
    }

    private fun isSessionExpired(): Boolean {
        val exp = _uiState.value.sessionExpiresAtMs
        return exp > 0L && System.currentTimeMillis() > exp
    }

    private fun showBanner(message: String, isError: Boolean) {
        _uiState.update { it.copy(actionBannerMessage = message, actionBannerIsError = isError) }
    }

    private fun captureCurrentInstanceSnapshot(state: AmirCloudUiState) {
        val snapshot = InstanceSavedState(
            activePreviewAppName = state.activePreviewApp.name,
            previewBrowserUrl = state.previewBrowserUrl,
            terminalLines = state.terminalLines.takeLast(60),
            queuedApks = state.queuedApks.take(20),
            calculator = state.calculatorState,
            stopwatch = state.stopwatchState,
            isPhoneFullscreen = state.isPhoneFullscreen,
            updatedAtMs = System.currentTimeMillis(),
        )
        instanceStatesMap[state.activeInstanceId] = snapshot
    }

    private fun schedulePersist() {
        if (!hasHydratedPersistence) return
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(180L)
            writePersistenceSnapshot()
        }
    }

    fun persistAllState() {
        if (!hasHydratedPersistence) return
        persistJob?.cancel()
        viewModelScope.launch {
            writePersistenceSnapshot()
        }
    }

    private suspend fun writePersistenceSnapshot() {
        val state = _uiState.value
        captureCurrentInstanceSnapshot(state)
        val workspace = AppWorkspaceSnapshot(
            activeTabName = state.activeTab.name,
            orientationName = state.orientation.name,
            isPreviewShellEnabled = state.isPreviewShellEnabled,
            activityLogs = state.activityLogs.take(25),
        )
        prefsRepository.saveInstanceStates(instanceStatesMap.toMap())
        prefsRepository.saveWorkspaceSnapshot(workspace)
    }

    private fun appendLog(message: String, isError: Boolean = false) {
        val stamp = timeFormatter.format(Date())
        _uiState.update { state ->
            val updated = listOf(ActivityLogEntry(stamp, message, isError)) + state.activityLogs
            state.copy(activityLogs = updated.take(25))
        }
        schedulePersist()
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
        lockoutJob?.cancel()
        persistJob?.cancel()
        activeBearerToken = null
    }
}
