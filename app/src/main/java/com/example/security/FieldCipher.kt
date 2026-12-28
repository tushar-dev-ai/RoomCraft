package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android Keystore-backed AES-256-GCM field cipher for encrypting sensitive text fields
 * before storing them in Firestore. Ciphertext format: "enc:v1:<base64_iv>:<base64_ciphertext>".
 */
object FieldCipher {
    private const val TAG = "FieldCipher"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "roomcraft_field_aes256_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val PREFIX = "enc:v1:"

    @Volatile
    private var inMemoryFallbackKey: SecretKey? = null

    private fun getOrCreateKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null)
            if (existing is SecretKey) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (e: Exception) {
            Log.w(TAG, "AndroidKeyStore unavailable in this runtime, using ephemeral AES-256 key")
            inMemoryFallbackKey ?: synchronized(this) {
                inMemoryFallbackKey ?: KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
                    .also { inMemoryFallbackKey = it }
            }
        }
    }

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    /**
     * Encrypts plaintext into an authenticated AES-GCM envelope. Blank strings remain blank
     * so optional empty notes do not emit unnecessary ciphertext payloads.
     */
    fun encrypt(plaintext: String): String {
        val trimmed = plaintext.trim()
        if (trimmed.isEmpty()) return ""
        if (isEncrypted(trimmed)) return trimmed
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(trimmed.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            "$PREFIX$ivB64:$ctB64"
        } catch (e: Exception) {
            Log.e(TAG, "Encryption failed; refusing to persist sensitive text", e)
            throw IllegalStateException("Unable to encrypt sensitive note field", e)
        }
    }

    /**
     * Decrypts an "enc:v1:..." envelope back to plaintext. Legacy unencrypted text
     * passes through unchanged so older documents stay readable.
     */
    fun decrypt(storedValue: String): String {
        if (!isEncrypted(storedValue)) return storedValue
        return try {
            val body = storedValue.removePrefix(PREFIX)
            val parts = body.split(":")
            if (parts.size != 2) return "[Protected note]"
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            String(plainBytes, StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Could not decrypt protected field (different device key or altered data)")
            "[Encrypted on another device]"
        }
    }
}
