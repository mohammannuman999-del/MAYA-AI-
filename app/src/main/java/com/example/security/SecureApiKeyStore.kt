package com.example.security

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class ApiKeyStatus(
    val isConfigured: Boolean = false,
    val maskedPreview: String? = null,
    val lastVerifiedAt: Long? = null,
    val keystoreError: String? = null,
)

class SecureApiKeyStore(
    context: Context,
    private val cryptoManager: KeystoreCryptoManager = KeystoreCryptoManager(),
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _status = MutableStateFlow(readStatus())
    val status: StateFlow<ApiKeyStatus> = _status.asStateFlow()

    suspend fun saveApiKey(rawKey: String): Result<ApiKeyStatus> = withContext(Dispatchers.IO) {
        val trimmed = rawKey.trim()
        val validationError = validateFormat(trimmed)
        if (validationError != null) {
            return@withContext Result.failure(IllegalArgumentException(validationError))
        }
        return@withContext runCatching {
            val payload = cryptoManager.encrypt(trimmed)
            val masked = buildMaskedPreview(trimmed)
            prefs.edit()
                .putString(KEY_CIPHERTEXT, payload.ciphertextBase64)
                .putString(KEY_IV, payload.ivBase64)
                .putString(KEY_MASKED_PREVIEW, masked)
                .remove(KEY_LAST_VERIFIED_AT)
                .commit()
            val updated = ApiKeyStatus(
                isConfigured = true,
                maskedPreview = masked,
                lastVerifiedAt = null,
                keystoreError = null,
            )
            _status.value = updated
            updated
        }
    }

    suspend fun getDecryptedApiKey(): String? = withContext(Dispatchers.IO) {
        val ciphertext = prefs.getString(KEY_CIPHERTEXT, null) ?: return@withContext null
        val iv = prefs.getString(KEY_IV, null) ?: return@withContext null
        runCatching {
            cryptoManager.decrypt(ciphertext, iv)
        }.onFailure { error ->
            _status.value = _status.value.copy(
                keystoreError = "Stored key could not be decrypted. Please re-enter your key (${error.javaClass.simpleName})."
            )
        }.getOrNull()
    }

    suspend fun markVerified() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST_VERIFIED_AT, now).commit()
        _status.value = readStatus()
    }

    suspend fun clearApiKey() = withContext(Dispatchers.IO) {
        prefs.edit()
            .remove(KEY_CIPHERTEXT)
            .remove(KEY_IV)
            .remove(KEY_MASKED_PREVIEW)
            .remove(KEY_LAST_VERIFIED_AT)
            .commit()
        runCatching { cryptoManager.deleteKey() }
        _status.value = ApiKeyStatus()
    }

    private fun readStatus(): ApiKeyStatus {
        val hasCipher = !prefs.getString(KEY_CIPHERTEXT, null).isNullOrBlank() &&
            !prefs.getString(KEY_IV, null).isNullOrBlank()
        val masked = prefs.getString(KEY_MASKED_PREVIEW, null)
        val verified = prefs.getLong(KEY_LAST_VERIFIED_AT, 0L).takeIf { it > 0L }
        return ApiKeyStatus(
            isConfigured = hasCipher,
            maskedPreview = if (hasCipher) masked ?: "•••• ••••" else null,
            lastVerifiedAt = if (hasCipher) verified else null,
        )
    }

    private fun validateFormat(key: String): String? {
        if (key.isBlank()) return "API key cannot be empty."
        if (key.any { it.isWhitespace() }) return "API key must not contain spaces or line breaks."
        if (key.length < 20) return "API key appears too short to be a valid Gemini key."
        return null
    }

    private fun buildMaskedPreview(key: String): String {
        if (key.length <= 8) return "••••••••"
        val prefix = key.take(4)
        val suffix = key.takeLast(4)
        return "$prefix••••••••••••$suffix"
    }

    companion object {
        private const val PREFS_NAME = "vexara_secure_prefs"
        private const val KEY_CIPHERTEXT = "encrypted_gemini_key"
        private const val KEY_IV = "encrypted_gemini_iv"
        private const val KEY_MASKED_PREVIEW = "masked_gemini_preview"
        private const val KEY_LAST_VERIFIED_AT = "last_verified_at"
    }
}
