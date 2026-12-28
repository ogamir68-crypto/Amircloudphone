package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class CloudPhoneRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Intentionally omit Authorization/body logging so credentials and tokens never hit Logcat.
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    private fun buildService(baseUrl: String): CloudApiService {
        val safeBase = baseUrl.trimEnd('/') + "/"
        return Retrofit.Builder()
            .baseUrl(safeBase)
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(CloudApiService::class.java)
    }

    suspend fun testConnection(config: BackendConfig): ConnectionTestResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        if (config.hasControlApi) {
            val validUrl = SecurityUtils.normalizeAndValidateUrl(config.controlApiUrl)
                ?: return@withContext ConnectionTestResult(
                    success = false,
                    message = "Invalid Control API URL. Use https:// (or http://localhost for local dev).",
                    detectedState = DevicePowerState.ERROR,
                )
            return@withContext try {
                val res = buildService(validUrl).health()
                val latency = System.currentTimeMillis() - startMs
                val parsed = parseState(res.deviceState)
                if (res.ok) {
                    ConnectionTestResult(
                        success = true,
                        message = "Connected to ${res.service ?: "Cloud Android Gateway"} (${latency}ms).",
                        latencyMs = latency,
                        detectedState = parsed,
                    )
                } else {
                    ConnectionTestResult(
                        success = false,
                        message = "Backend responded, but reported not ready.",
                        latencyMs = latency,
                        detectedState = DevicePowerState.ERROR,
                    )
                }
            } catch (e: Exception) {
                ConnectionTestResult(
                    success = false,
                    message = "Could not reach backend: ${SecurityUtils.sanitizeErrorMessage(e, "Connection refused or timed out.")}",
                    detectedState = DevicePowerState.UNREACHABLE,
                )
            }
        }

        if (config.hasDirectStream) {
            val validStream = SecurityUtils.normalizeAndValidateUrl(config.directStreamUrl)
                ?: return@withContext ConnectionTestResult(
                    success = false,
                    message = "Invalid Stream URL. Use https:// (or http://localhost for local dev).",
                    detectedState = DevicePowerState.ERROR,
                )
            return@withContext try {
                val req = Request.Builder().url(validStream).head().build()
                httpClient.newCall(req).execute().use { resp ->
                    val latency = System.currentTimeMillis() - startMs
                    if (resp.code in 200..399) {
                        ConnectionTestResult(
                            success = true,
                            message = "Direct stream endpoint reachable (HTTP ${resp.code}, ${latency}ms).",
                            latencyMs = latency,
                            detectedState = DevicePowerState.RUNNING,
                        )
                    } else {
                        ConnectionTestResult(
                            success = false,
                            message = "Stream endpoint returned HTTP ${resp.code}.",
                            latencyMs = latency,
                            detectedState = DevicePowerState.ERROR,
                        )
                    }
                }
            } catch (e: Exception) {
                ConnectionTestResult(
                    success = false,
                    message = "Stream endpoint unreachable: ${SecurityUtils.sanitizeErrorMessage(e, "Network error")}",
                    detectedState = DevicePowerState.UNREACHABLE,
                )
            }
        }

        ConnectionTestResult(
            success = false,
            message = "No backend URL configured.",
            detectedState = DevicePowerState.UNCONFIGURED,
        )
    }

    suspend fun loginWithBackend(apiUrl: String, password: String): Result<LoginResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val valid = SecurityUtils.normalizeAndValidateUrl(apiUrl)
                    ?: throw IllegalArgumentException("Invalid Control API URL.")
                buildService(valid).login(LoginRequest(password = password))
            }
        }

    suspend fun logoutFromBackend(apiUrl: String, token: String) = withContext(Dispatchers.IO) {
        runCatching {
            val valid = SecurityUtils.normalizeAndValidateUrl(apiUrl) ?: return@runCatching
            buildService(valid).logout("Bearer $token")
        }
    }

    suspend fun fetchStatus(config: BackendConfig, token: String?): CloudDeviceStatus =
        withContext(Dispatchers.IO) {
            if (!config.isConfigured) {
                return@withContext CloudDeviceStatus(
                    state = DevicePowerState.UNCONFIGURED,
                    statusMessage = "No real cloud Android backend configured yet.",
                )
            }

            if (config.hasControlApi && !token.isNullOrBlank()) {
                val validApi = SecurityUtils.normalizeAndValidateUrl(config.controlApiUrl)
                    ?: return@withContext CloudDeviceStatus(
                        state = DevicePowerState.ERROR,
                        statusMessage = "Configured Control API URL is invalid.",
                    )
                val startMs = System.currentTimeMillis()
                return@withContext try {
                    val res = buildService(validApi).getDeviceStatus("Bearer $token")
                    val latency = System.currentTimeMillis() - startMs
                    val effectiveStream = res.streamUrl
                        ?.let { SecurityUtils.normalizeAndValidateUrl(it) }
                        ?: config.directStreamUrl.takeIf { it.isNotBlank() }
                            ?.let { SecurityUtils.normalizeAndValidateUrl(it) }
                        ?: ""

                    CloudDeviceStatus(
                        state = parseState(res.state),
                        androidVersion = res.androidVersion ?: "Android",
                        deviceModel = res.deviceModel ?: "Redroid Container",
                        backendHost = SecurityUtils.extractHost(validApi).orEmpty(),
                        streamUrl = effectiveStream,
                        latencyMs = latency,
                        uptimeSeconds = res.uptimeSeconds,
                        cpuLoadPercent = res.cpuLoadPercent,
                        memoryUsedMb = res.memoryUsedMb,
                        memoryTotalMb = res.memoryTotalMb,
                        statusMessage = res.message ?: "Connected to live cloud Android gateway.",
                        installedApps = res.apps.orEmpty().map {
                            CloudAppInfo(
                                packageName = it.packageName,
                                label = it.label,
                                category = it.category ?: "App",
                            )
                        },
                        isDirectStreamOnly = false,
                        hasPlayStore = res.hasPlayStore == true,
                        hasChrome = res.hasChrome == true,
                        persistentStorage = res.persistentStorage,
                    )
                } catch (e: Exception) {
                    CloudDeviceStatus(
                        state = DevicePowerState.UNREACHABLE,
                        backendHost = SecurityUtils.extractHost(validApi).orEmpty(),
                        statusMessage = "Backend unreachable: ${SecurityUtils.sanitizeErrorMessage(e, "Check server status and URL.")}",
                    )
                }
            }

            if (config.hasDirectStream) {
                val validStream = SecurityUtils.normalizeAndValidateUrl(config.directStreamUrl)
                    ?: return@withContext CloudDeviceStatus(
                        state = DevicePowerState.ERROR,
                        statusMessage = "Direct stream URL is invalid.",
                    )
                return@withContext CloudDeviceStatus(
                    state = DevicePowerState.RUNNING,
                    androidVersion = "External Stream",
                    deviceModel = "ws-scrcpy / WebRTC",
                    backendHost = SecurityUtils.extractHost(validStream).orEmpty(),
                    streamUrl = validStream,
                    statusMessage = "Direct stream URL ready. Open Cloud Phone to view live screen.",
                    isDirectStreamOnly = true,
                )
            }

            CloudDeviceStatus(
                state = DevicePowerState.STOPPED,
                backendHost = SecurityUtils.extractHost(config.controlApiUrl).orEmpty(),
                statusMessage = "Log in via your configured backend to retrieve live device status.",
            )
        }

    suspend fun startDevice(apiUrl: String, token: String): Result<ActionResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val valid = SecurityUtils.normalizeAndValidateUrl(apiUrl)
                    ?: throw IllegalArgumentException("Invalid Control API URL.")
                buildService(valid).startDevice("Bearer $token")
            }
        }

    suspend fun stopDevice(apiUrl: String, token: String): Result<ActionResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val valid = SecurityUtils.normalizeAndValidateUrl(apiUrl)
                    ?: throw IllegalArgumentException("Invalid Control API URL.")
                buildService(valid).stopDevice("Bearer $token")
            }
        }

    suspend fun restartDevice(apiUrl: String, token: String): Result<ActionResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val valid = SecurityUtils.normalizeAndValidateUrl(apiUrl)
                    ?: throw IllegalArgumentException("Invalid Control API URL.")
                buildService(valid).restartDevice("Bearer $token")
            }
        }

    suspend fun launchApp(apiUrl: String, token: String, packageName: String): Result<ActionResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val valid = SecurityUtils.normalizeAndValidateUrl(apiUrl)
                    ?: throw IllegalArgumentException("Invalid Control API URL.")
                buildService(valid).launchApp("Bearer $token", LaunchAppRequest(packageName))
            }
        }

    suspend fun openPlayStoreApp(apiUrl: String, token: String, packageName: String): Result<ActionResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val valid = SecurityUtils.normalizeAndValidateUrl(apiUrl)
                    ?: throw IllegalArgumentException("Invalid Control API URL.")
                buildService(valid).openPlayStoreApp("Bearer $token", LaunchAppRequest(packageName))
            }
        }

    suspend fun sendKeyEvent(apiUrl: String, token: String, keyCode: Int): Result<ActionResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val valid = SecurityUtils.normalizeAndValidateUrl(apiUrl)
                    ?: throw IllegalArgumentException("Invalid Control API URL.")
                buildService(valid).sendKeyEvent("Bearer $token", KeyEventRequest(keyCode))
            }
        }

    private fun parseState(raw: String?): DevicePowerState {
        return when (raw?.trim()?.lowercase()) {
            "running", "online", "ready" -> DevicePowerState.RUNNING
            "starting", "booting" -> DevicePowerState.STARTING
            "restarting", "rebooting" -> DevicePowerState.RESTARTING
            "stopped", "offline", "idle" -> DevicePowerState.STOPPED
            "error", "failed" -> DevicePowerState.ERROR
            null, "" -> DevicePowerState.UNREACHABLE
            else -> DevicePowerState.STOPPED
        }
    }
}
