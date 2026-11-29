package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.core.common.AuthSession
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class StoredSessionPayload(
    val userId: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSec: Long,
    val isEmailVerified: Boolean,
    val mfaEnabled: Boolean
)

/**
 * Encrypts sensitive session credentials (access/refresh tokens) using an AES-256-GCM key
 * stored inside the Android Keystore hardware/TEE-backed vault whenever available.
 * Never logs tokens or persists plaintext secrets.
 */
class KeystoreSessionVault(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    @Synchronized
    fun saveSession(session: AuthSession): Boolean {
        return runCatching {
            val payload = StoredSessionPayload(
                userId = session.userId,
                email = session.email,
                accessToken = session.accessToken,
                refreshToken = session.refreshToken,
                expiresAtEpochSec = session.expiresAtEpochSec,
                isEmailVerified = session.isEmailVerified,
                mfaEnabled = session.mfaEnabled
            )
            val plaintext = json.encodeToString(payload).toByteArray(StandardCharsets.UTF_8)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext)

            prefs.edit()
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .apply()
            true
        }.getOrDefault(false)
    }

    @Synchronized
    fun loadSession(): AuthSession? {
        val ivB64 = prefs.getString(KEY_IV, null) ?: return null
        val cipherB64 = prefs.getString(KEY_CIPHERTEXT, null) ?: return null
        return runCatching {
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val ciphertext = Base64.decode(cipherB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
            val plaintext = String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
            val payload = json.decodeFromString<StoredSessionPayload>(plaintext)
            AuthSession(
                userId = payload.userId,
                email = payload.email,
                accessToken = payload.accessToken,
                refreshToken = payload.refreshToken,
                expiresAtEpochSec = payload.expiresAtEpochSec,
                isEmailVerified = payload.isEmailVerified,
                mfaEnabled = payload.mfaEnabled
            )
        }.getOrNull()
    }

    @Synchronized
    fun clearSession() {
        prefs.edit().remove(KEY_IV).remove(KEY_CIPHERTEXT).apply()
    }

    fun hasStoredSession(): Boolean {
        return prefs.contains(KEY_IV) && prefs.contains(KEY_CIPHERTEXT)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "pssgmm_session_aes256_gcm_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFS_NAME = "pssgmm_secure_vault"
        private const val KEY_IV = "session_iv"
        private const val KEY_CIPHERTEXT = "session_ct"
    }
}
