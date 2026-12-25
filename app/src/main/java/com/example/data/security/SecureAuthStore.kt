package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES-256-GCM credential store for OAuth tokens
 * and CSRF state parameters. Tokens are never logged or stored in plaintext.
 */
class SecureAuthStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveAccessToken(token: String) {
        val encrypted = encrypt(token) ?: return
        prefs.edit().putString(KEY_ACCESS_TOKEN, encrypted).apply()
    }

    fun getAccessToken(): String? {
        val raw = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        return decrypt(raw)
    }

    fun saveUserId(userId: String) {
        val encrypted = encrypt(userId) ?: return
        prefs.edit().putString(KEY_USER_ID, encrypted).apply()
    }

    fun getUserId(): String? {
        val raw = prefs.getString(KEY_USER_ID, null) ?: return null
        return decrypt(raw)
    }

    fun savePendingOAuthState(state: String) {
        val encrypted = encrypt(state) ?: return
        prefs.edit()
            .putString(KEY_OAUTH_STATE, encrypted)
            .putLong(KEY_OAUTH_STATE_TS, System.currentTimeMillis())
            .apply()
    }

    fun consumeAndVerifyOAuthState(receivedState: String?): Boolean {
        val savedEncrypted = prefs.getString(KEY_OAUTH_STATE, null)
        val savedTs = prefs.getLong(KEY_OAUTH_STATE_TS, 0L)
        prefs.edit().remove(KEY_OAUTH_STATE).remove(KEY_OAUTH_STATE_TS).apply()
        if (savedEncrypted == null || receivedState.isNullOrBlank()) return false
        if (System.currentTimeMillis() - savedTs > STATE_TTL_MS) return false
        val expected = decrypt(savedEncrypted) ?: return false
        return constantTimeEquals(expected, receivedState)
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_OAUTH_STATE)
            .remove(KEY_OAUTH_STATE_TS)
            .apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plaintext: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        Base64.encodeToString(combined, Base64.NO_WRAP)
    }.getOrNull()

    private fun decrypt(encoded: String): String? = runCatching {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size <= GCM_IV_LENGTH) return null
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    companion object {
        private const val PREFS_NAME = "instasave_secure_auth"
        private const val KEY_ALIAS = "instasave_oauth_aes_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val STATE_TTL_MS = 10 * 60 * 1000L

        private const val KEY_ACCESS_TOKEN = "access_token_enc"
        private const val KEY_USER_ID = "user_id_enc"
        private const val KEY_OAUTH_STATE = "oauth_state_enc"
        private const val KEY_OAUTH_STATE_TS = "oauth_state_ts"
    }
}
