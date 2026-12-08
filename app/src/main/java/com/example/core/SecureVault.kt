package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android Keystore-backed AES-256-GCM vault for local sensitive secrets (Gemini API key override,
 * optional custom OpenAI-compatible keys, owner PIN hash, lock state, and emergency contact).
 */
class SecureVault(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun saveSecret(key: String, plainValue: String): Boolean {
        return try {
            if (plainValue.isBlank()) {
                prefs.edit().remove(key).apply()
                return true
            }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainValue.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(1 + iv.size + cipherBytes.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            prefs.edit().putString(key, encoded).apply()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt secret for key=$key", e)
            false
        }
    }

    fun readSecret(key: String): String {
        return try {
            val encoded = prefs.getString(key, null) ?: return ""
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLen = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt secret for key=$key", e)
            ""
        }
    }

    fun clearSecret(key: String) {
        prefs.edit().remove(key).apply()
    }

    /**
     * Resolves active Gemini API key: prioritizes user-entered Keystore secret if set,
     * otherwise uses BuildConfig.GEMINI_API_KEY injected via .env / AI Studio Secrets.
     */
    fun resolveGeminiApiKey(): String {
        val vaultKey = readSecret(KEY_GEMINI_API_KEY_OVERRIDE).trim()
        if (vaultKey.isNotEmpty() && vaultKey != PLACEHOLDER_KEY) return vaultKey
        val buildKey = BuildConfig.GEMINI_API_KEY.trim()
        return if (buildKey.isNotEmpty() && buildKey != PLACEHOLDER_KEY) buildKey else ""
    }

    fun hasActiveGeminiApiKey(): Boolean = resolveGeminiApiKey().isNotBlank()

    fun setOwnerPin(pin: String) {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("ANIS_SALT_20_$pin").toByteArray(StandardCharsets.UTF_8))
        val hash = Base64.encodeToString(digest, Base64.NO_WRAP)
        saveSecret(KEY_PIN_HASH, hash)
    }

    fun verifyOwnerPin(pin: String): Boolean {
        val stored = readSecret(KEY_PIN_HASH)
        if (stored.isBlank()) return false
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("ANIS_SALT_20_$pin").toByteArray(StandardCharsets.UTF_8))
        val hash = Base64.encodeToString(digest, Base64.NO_WRAP)
        return stored == hash
    }

    fun hasOwnerPin(): Boolean = readSecret(KEY_PIN_HASH).isNotBlank()

    fun isBiometricLockEnabled(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun getSelectedProviderId(): String =
        prefs.getString(KEY_PROVIDER_ID, PROVIDER_GEMINI_API_KEY) ?: PROVIDER_GEMINI_API_KEY

    fun setSelectedProviderId(providerId: String) {
        prefs.edit().putString(KEY_PROVIDER_ID, providerId).apply()
    }

    fun getSelectedSpeedTier(): GeminiSpeedTier =
        GeminiSpeedTier.fromName(prefs.getString(KEY_SPEED_TIER, GeminiSpeedTier.TURBO_INSTANT.name) ?: "")

    fun setSelectedSpeedTier(tier: GeminiSpeedTier) {
        prefs.edit().putString(KEY_SPEED_TIER, tier.name).apply()
    }

    fun getCustomEndpointUrl(): String =
        prefs.getString(KEY_CUSTOM_ENDPOINT, "https://api.openai.com/v1/chat/completions")
            ?: "https://api.openai.com/v1/chat/completions"

    fun setCustomEndpointUrl(url: String) {
        prefs.edit().putString(KEY_CUSTOM_ENDPOINT, url.trim()).apply()
    }

    fun getCustomModelName(): String = prefs.getString(KEY_CUSTOM_MODEL, "gpt-4o-mini") ?: "gpt-4o-mini"

    fun setCustomModelName(model: String) {
        prefs.edit().putString(KEY_CUSTOM_MODEL, model.trim()).apply()
    }

    fun getCustomSystemInstruction(): String = prefs.getString(KEY_CUSTOM_SYSTEM_PROMPT, "") ?: ""

    fun setCustomSystemInstruction(prompt: String) {
        prefs.edit().putString(KEY_CUSTOM_SYSTEM_PROMPT, prompt.trim()).apply()
    }

    fun getEmergencyContact(): String = readSecret(KEY_EMERGENCY_CONTACT)

    fun setEmergencyContact(phone: String) {
        saveSecret(KEY_EMERGENCY_CONTACT, phone.trim())
    }

    companion object {
        private const val TAG = "SecureVault"
        private const val PREFS_NAME = "anis_secure_vault_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "anis_2_0_master_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PLACEHOLDER_KEY = "YOUR_GEMINI_API_KEY"

        const val KEY_PIN_HASH = "owner_pin_hash"
        const val KEY_BIOMETRIC_ENABLED = "biometric_lock_enabled"
        const val KEY_GEMINI_API_KEY_OVERRIDE = "gemini_api_key_override"
        const val KEY_CUSTOM_AI_API_KEY = "custom_ai_api_key"
        const val KEY_PROVIDER_ID = "selected_ai_provider"
        const val KEY_SPEED_TIER = "gemini_speed_tier"
        const val KEY_CUSTOM_ENDPOINT = "custom_ai_endpoint"
        const val KEY_CUSTOM_MODEL = "custom_ai_model"
        const val KEY_CUSTOM_SYSTEM_PROMPT = "custom_system_instruction"
        const val KEY_EMERGENCY_CONTACT = "emergency_contact_phone"

        const val PROVIDER_GEMINI_API_KEY = "GEMINI_API_KEY"
        const val PROVIDER_CUSTOM_OPENAI = "CUSTOM_OPENAI_COMPAT"
        const val PROVIDER_OFFLINE_CORE = "OFFLINE_CORE"
    }
}

/**
 * Prevents accidental storage of passwords, PINs, OTPs, or secrets inside assistant long-term memory.
 */
object SensitiveDataGuard {
    private val blockedKeywords = listOf(
        "password", "passcode", "pin is", "my pin", "otp", "cvv", "secret key",
        "api key", "private key", "bank pin", "atm pin", "ssn"
    )

    fun containsSensitiveSecret(text: String): Boolean {
        val lower = text.lowercase()
        if (blockedKeywords.any { it in lower }) return true
        if (Regex("\\b\\d{4,6}\\b").containsMatchIn(lower) &&
            (lower.contains("otp") || lower.contains("pin") || lower.contains("code"))
        ) {
            return true
        }
        return false
    }
}
