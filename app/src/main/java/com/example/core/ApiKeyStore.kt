package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "ApiKeyStore"
private const val PREFS_NAME = "jarvis_custom_api_prefs"
private const val KEY_API_KEY_ENC = "custom_api_key_enc"
private const val KEY_API_KEY_IV = "custom_api_key_iv"
private const val KEY_MODEL_OVERRIDE = "custom_model_override"
private const val KEYSTORE_ALIAS = "jarvis_custom_api_aes_key"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128

data class CustomApiConfig(
    val apiKey: String = "",
    val modelOverride: String = ""
) {
    val isEnabled: Boolean get() = apiKey.isNotBlank()
    val maskedPreview: String
        get() = when {
            apiKey.length <= 8 -> "••••••••"
            else -> "${apiKey.take(4)}••••${apiKey.takeLast(4)}"
        }
}

/**
 * Stores an optional user-supplied Gemini API key encrypted at rest using an
 * Android Keystore-backed AES-GCM key. No key is ever bundled or logged.
 */
class ApiKeyStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<CustomApiConfig> = _config.asStateFlow()

    private fun loadConfig(): CustomApiConfig {
        val model = prefs.getString(KEY_MODEL_OVERRIDE, "").orEmpty().trim()
        val encB64 = prefs.getString(KEY_API_KEY_ENC, null)
        val ivB64 = prefs.getString(KEY_API_KEY_IV, null)
        if (encB64.isNullOrBlank() || ivB64.isNullOrBlank()) {
            return CustomApiConfig(apiKey = "", modelOverride = model)
        }
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val decrypted = cipher.doFinal(Base64.decode(encB64, Base64.NO_WRAP))
            CustomApiConfig(
                apiKey = String(decrypted, Charsets.UTF_8).trim(),
                modelOverride = model
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to decrypt stored API key; clearing entry.")
            prefs.edit().remove(KEY_API_KEY_ENC).remove(KEY_API_KEY_IV).apply()
            CustomApiConfig(apiKey = "", modelOverride = model)
        }
    }

    fun save(rawKey: String, rawModelOverride: String): Boolean {
        val cleanKey = rawKey.trim()
        val cleanModel = rawModelOverride.trim()
        if (cleanKey.isEmpty()) {
            clear()
            return true
        }
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val encrypted = cipher.doFinal(cleanKey.toByteArray(Charsets.UTF_8))
            val iv = cipher.iv
            prefs.edit()
                .putString(KEY_API_KEY_ENC, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_API_KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_MODEL_OVERRIDE, cleanModel)
                .apply()
            _config.value = CustomApiConfig(apiKey = cleanKey, modelOverride = cleanModel)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt and save custom API key", e)
            false
        }
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_API_KEY_ENC)
            .remove(KEY_API_KEY_IV)
            .remove(KEY_MODEL_OVERRIDE)
            .apply()
        _config.value = CustomApiConfig()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
