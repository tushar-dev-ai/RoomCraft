package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

data class SignedLinkVerification(
    val valid: Boolean,
    val reason: String,
    val expiresAtEpochSec: Long = 0L,
    val projectId: String = "",
)

/**
 * Generates and verifies HMAC-SHA256 signed expiring share URLs for RoomCraft specifications
 * using a Keystore-backed signing key.
 */
object SignedLinkManager {
    private const val TAG = "SignedLinkManager"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "roomcraft_hmac_sha256_v1"
    private const val HMAC_ALG = "HmacSHA256"
    private const val BASE_SHARE_URL = "https://share.roomcraft.app/plan"

    @Volatile
    private var inMemoryFallbackKey: SecretKey? = null

    private fun getOrCreateSigningKey(): SecretKey {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null)
            if (existing is SecretKey) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Exception) {
            Log.w(TAG, "Keystore HMAC unavailable, using ephemeral signing key")
            inMemoryFallbackKey ?: synchronized(this) {
                inMemoryFallbackKey ?: KeyGenerator.getInstance(HMAC_ALG).apply { init(256) }.generateKey()
                    .also { inMemoryFallbackKey = it }
            }
        }
    }

    private fun computeSignature(canonical: String): String {
        val mac = Mac.getInstance(HMAC_ALG)
        mac.init(getOrCreateSigningKey())
        val sigBytes = mac.doFinal(canonical.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(sigBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun createSignedShareUrl(
        projectId: String,
        ownerUid: String,
        ttlMinutes: Long = 60L,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L,
    ): String {
        val safeProjectId = projectId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").ifEmpty { "draft" }
        val safeOwner = ownerUid.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(24)
        val exp = nowEpochSec + (ttlMinutes.coerceIn(5L, 10080L) * 60L)
        val canonical = "pid=$safeProjectId&owner=$safeOwner&exp=$exp"
        val sig = computeSignature(canonical)
        return "$BASE_SHARE_URL?$canonical&sig=$sig"
    }

    fun verify(url: String, nowEpochSec: Long = System.currentTimeMillis() / 1000L): SignedLinkVerification {
        val check = UrlSafetyGuard.validate(url)
        if (check is UrlCheckResult.Blocked) {
            return SignedLinkVerification(false, check.reason)
        }
        val query = url.substringAfter('?', "")
        if (query.isEmpty()) return SignedLinkVerification(false, "Missing signed parameters.")

        val params = query.split('&')
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null else part.substring(0, idx) to part.substring(idx + 1)
            }
            .toMap()

        val pid = params["pid"] ?: return SignedLinkVerification(false, "Missing project ID.")
        val owner = params["owner"] ?: return SignedLinkVerification(false, "Missing owner tag.")
        val expStr = params["exp"] ?: return SignedLinkVerification(false, "Missing expiry timestamp.")
        val sig = params["sig"] ?: return SignedLinkVerification(false, "Missing signature.")
        val exp = expStr.toLongOrNull() ?: return SignedLinkVerification(false, "Invalid expiry timestamp.")

        if (exp <= nowEpochSec) {
            return SignedLinkVerification(false, "This signed link has expired.", exp, pid)
        }

        val canonical = "pid=$pid&owner=$owner&exp=$exp"
        val expected = computeSignature(canonical)
        val match = MessageDigest.isEqual(
            expected.toByteArray(StandardCharsets.UTF_8),
            sig.toByteArray(StandardCharsets.UTF_8),
        )
        return if (match) {
            SignedLinkVerification(true, "Valid signature and active expiry window.", exp, pid)
        } else {
            SignedLinkVerification(false, "Signature check failed — link was altered.", exp, pid)
        }
    }
}
