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
 * Encrypts small provider secrets with an AES-GCM key held by Android Keystore.
 * Only the ciphertext is stored in SharedPreferences.
 */
class SecureSecretStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(
        "mikasa_secure_secrets",
        Context.MODE_PRIVATE
    )

    private val keyAlias = "com.example.mikasa.provider-secrets.v1"
    private val encryptedValuePrefix = "enc_"

    fun get(name: String): String? {
        val encoded = preferences.getString(encryptedValuePrefix + name, null) ?: return null
        return runCatching {
            val packed = Base64.decode(encoded, Base64.NO_WRAP)
            require(packed.size > GCM_IV_LENGTH)
            val iv = packed.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = packed.copyOfRange(GCM_IV_LENGTH, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    fun put(name: String, value: String) {
        require(name.matches(Regex("^[a-zA-Z0-9_.-]{1,80}$")))
        if (value.isBlank()) {
            remove(name)
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        preferences.edit()
            .putString(encryptedValuePrefix + name, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    fun remove(name: String) {
        preferences.edit().remove(encryptedValuePrefix + name).apply()
    }

    /**
     * One-time migration from the legacy plaintext preference. The old value is
     * deleted only after the encrypted write succeeds.
     */
    fun migrateLegacyApiKey() {
        val legacyPreferences = appContext.getSharedPreferences("mikasa_prefs", Context.MODE_PRIVATE)
        val legacyValue = legacyPreferences.getString("custom_gemini_api_key", null)
        if (!get("gemini_api_key").isNullOrBlank()) {
            legacyPreferences.edit().remove("custom_gemini_api_key").apply()
        } else if (!legacyValue.isNullOrBlank()) {
            runCatching { put("gemini_api_key", legacyValue) }
                .onSuccess {
                    legacyPreferences.edit().remove("custom_gemini_api_key").apply()
                }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_LENGTH_BITS = 128
    }
}
