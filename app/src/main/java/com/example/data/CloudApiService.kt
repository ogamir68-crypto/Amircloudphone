package com.example.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Retrofit contract matching the included Redroid + ws-scrcpy companion backend
 * (see backend/server.js and BACKEND_SETUP.md).
 */
interface CloudApiService {

    @GET("health")
    suspend fun health(): HealthResponse

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("api/auth/logout")
    suspend fun logout(@Header("Authorization") bearerToken: String): ActionResponse

    @GET("api/device/status")
    suspend fun getDeviceStatus(@Header("Authorization") bearerToken: String): StatusResponse

    @POST("api/device/start")
    suspend fun startDevice(@Header("Authorization") bearerToken: String): ActionResponse

    @POST("api/device/stop")
    suspend fun stopDevice(@Header("Authorization") bearerToken: String): ActionResponse

    @POST("api/device/restart")
    suspend fun restartDevice(@Header("Authorization") bearerToken: String): ActionResponse

    @POST("api/device/launch")
    suspend fun launchApp(
        @Header("Authorization") bearerToken: String,
        @Body request: LaunchAppRequest,
    ): ActionResponse

    @POST("api/device/playstore")
    suspend fun openPlayStoreApp(
        @Header("Authorization") bearerToken: String,
        @Body request: LaunchAppRequest,
    ): ActionResponse

    @POST("api/device/keyevent")
    suspend fun sendKeyEvent(
        @Header("Authorization") bearerToken: String,
        @Body request: KeyEventRequest,
    ): ActionResponse
}
