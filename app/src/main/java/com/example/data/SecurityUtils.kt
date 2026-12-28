package com.example.data

import android.util.Base64
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Security utilities for URL validation, salted PBKDF2 passcode verification
 * (for offline gate mode when no remote backend is yet deployed), and CSPRNG
 * session token generation. Plaintext credentials are never stored in source code.
 */
object SecurityUtils {

    // Salted PBKDF2-HMAC-SHA1 (100,000 iterations, 256-bit derived key)
    // Verified locally only when no remote HTTPS backend is configured.
    private const val LOCAL_GATE_SALT_B64 = "JdYUTStcdiWAN3OZox6/pA=="
    private const val LOCAL_GATE_HASH_B64 = "ZGZiEXiC6MZKs2BLeMtMeh59o3YzJzlcE88wkYCwG9E="
    private const val PBKDF2_ITERATIONS = 100_000
    private const val PBKDF2_KEY_BITS = 256

    private val ALLOWED_DEV_HTTP_HOSTS = setOf("localhost", "127.0.0.1", "10.0.2.2")
    private val secureRandom = SecureRandom()

    fun verifyLocalGatePassword(candidate: String): Boolean {
        if (candidate.isEmpty() || candidate.length > 256) return false
        return try {
            val salt = Base64.decode(LOCAL_GATE_SALT_B64, Base64.DEFAULT)
            val expected = Base64.decode(LOCAL_GATE_HASH_B64, Base64.DEFAULT)
            val spec = PBEKeySpec(candidate.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            val derived = factory.generateSecret(spec).encoded
            spec.clearPassword()
            MessageDigest.isEqual(expected, derived)
        } catch (_: Exception) {
            false
        }
    }

    fun generateLocalSessionToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    /**
     * Generates a fresh random temporary passcode strictly for local UI preview
     * access when no real HTTPS backend is configured. Never hardcoded.
     */
    fun generateLocalPreviewPasscode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sb = StringBuilder("ACP-")
        repeat(6) {
            sb.append(alphabet[secureRandom.nextInt(alphabet.length)])
        }
        return sb.toString()
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        return MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
    }

    /**
     * Validates a backend or stream URL strictly:
     * - Remote hosts must use https:// (or wss:// if explicitly allowed for streams)
     * - http:// is permitted only for loopback / Android emulator dev hosts
     * - Blocks javascript:, file:, data:, content:, and malformed URLs
     */
    fun normalizeAndValidateUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return null
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase() ?: return null
            val host = uri.host?.lowercase() ?: return null
            when (scheme) {
                "https" -> uri.toString().trimEnd('/')
                "http" -> if (host in ALLOWED_DEV_HTTP_HOSTS) uri.toString().trimEnd('/') else null
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isSameOriginOrAllowedStreamHost(candidateUrl: String, allowedHosts: Set<String>): Boolean {
        val normalized = normalizeAndValidateUrl(candidateUrl) ?: return false
        return try {
            val host = URI(normalized).host?.lowercase() ?: return false
            host in allowedHosts
        } catch (_: Exception) {
            false
        }
    }

    fun extractHost(url: String): String? {
        return try {
            URI(url.trim()).host?.lowercase()
        } catch (_: Exception) {
            null
        }
    }

    fun sanitizeErrorMessage(error: Throwable, fallback: String): String {
        val raw = error.message?.trim().orEmpty()
        return if (raw.isEmpty() || raw.length > 180) fallback else raw
    }
}
