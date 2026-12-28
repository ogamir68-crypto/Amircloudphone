package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri

enum class OfficialApp(
    val displayName: String,
    val webUrl: String,
    val packageNames: List<String>,
) {
    YOUTUBE(
        displayName = "YouTube",
        webUrl = "https://m.youtube.com",
        packageNames = listOf("com.google.android.youtube"),
    ),
    TIKTOK(
        displayName = "TikTok",
        webUrl = "https://www.tiktok.com",
        packageNames = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
    ),
    PLAY_STORE(
        displayName = "Play Store",
        webUrl = "https://play.google.com/store/apps",
        packageNames = listOf("com.android.vending"),
    ),
    CHROME(
        displayName = "Chrome",
        webUrl = "https://www.google.com",
        packageNames = listOf("com.android.chrome"),
    ),
}

object OfficialAppLauncher {

    private val PACKAGE_NAME_RE = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

    /**
     * Checks whether the original native Android app is installed on the host device.
     */
    fun isNativeAppInstalled(context: Context, app: OfficialApp): Boolean {
        val pm = context.packageManager
        return app.packageNames.any { pkg ->
            runCatching { pm.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)
        }
    }

    /**
     * Safely extracts and validates a Play Store app package ID from
     * play.google.com/store/apps/details?id=..., market://details?id=..., or intent:// URLs.
     */
    fun extractPlayStorePackageId(rawUrl: String): String? {
        if (rawUrl.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(rawUrl)
            val scheme = uri.scheme?.lowercase().orEmpty()
            val candidate = when {
                scheme == "market" && uri.host.equals("details", ignoreCase = true) -> {
                    uri.getQueryParameter("id")
                }
                scheme == "https" &&
                    uri.host.equals("play.google.com", ignoreCase = true) &&
                    uri.path?.startsWith("/store/apps/details") == true -> {
                    uri.getQueryParameter("id")
                }
                scheme == "intent" && rawUrl.contains("id=", ignoreCase = true) -> {
                    Regex("[?&]id=([a-zA-Z][a-zA-Z0-9_]*(?:\\.[a-zA-Z0-9_]+)+)")
                        .find(rawUrl)
                        ?.groupValues
                        ?.getOrNull(1)
                }
                else -> null
            }?.trim()
            candidate?.takeIf { PACKAGE_NAME_RE.matches(it) }
        }.getOrNull()
    }

    /**
     * Opens the specific app listing directly inside the real Google Play Store app
     * (market://details?id=...), falling back to https://play.google.com in Chrome.
     */
    fun openPlayStoreDetails(context: Context, packageId: String): Boolean {
        if (!PACKAGE_NAME_RE.matches(packageId)) return false
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageId")).apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(marketIntent) }.isSuccess) return true
        return openOfficialWebUrl(context, "https://play.google.com/store/apps/details?id=$packageId")
    }

    /**
     * Launches the genuine native YouTube or TikTok or Play Store app if installed;
     * otherwise opens the official HTTPS web site in the user's browser (e.g., Chrome).
     */
    fun openOfficialAppOrWeb(context: Context, app: OfficialApp): Boolean {
        val pm = context.packageManager
        for (pkg in app.packageNames) {
            val launchIntent = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val started = runCatching { context.startActivity(launchIntent) }.isSuccess
                if (started) return true
            }
        }
        return openOfficialWebUrl(context, app.webUrl)
    }

    /**
     * Safely opens a validated HTTPS URL in the user's browser (Chrome/default).
     */
    fun openOfficialWebUrl(context: Context, rawUrl: String): Boolean {
        val safeUrl = SecurityUtils.normalizeAndValidateUrl(rawUrl) ?: return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
