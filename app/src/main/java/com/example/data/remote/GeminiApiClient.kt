package com.example.data.remote

import com.example.config.GeminiModelOption
import com.example.config.ModelCatalog
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed class GeminiException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class MissingApiKey : GeminiException("Gemini API key is not configured. Please add your key in Settings.")
    class InvalidApiKey(detail: String) : GeminiException(detail)
    class ModelUnavailable(detail: String) : GeminiException(detail)
    class RateLimited(detail: String) : GeminiException(detail)
    class NetworkFailure(detail: String, cause: Throwable? = null) : GeminiException(detail, cause)
    class TimeoutFailure(detail: String, cause: Throwable? = null) : GeminiException(detail, cause)
    class EmptyOrBlockedResponse(detail: String) : GeminiException(detail)
    class ApiFailure(val httpCode: Int, detail: String) : GeminiException(detail)
}

data class VerifiedModelResult(
    val activeModelId: String,
    val availableModels: List<GeminiModelOption>,
    val fallbackApplied: Boolean = false,
)

class GeminiApiClient(
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val moshi: Moshi = defaultMoshi(),
) {
    private val modelsCacheMutex = Mutex()
    private var cachedKeyFingerprint: Int? = null
    private var cachedModels: List<GeminiModelOption> = emptyList()
    private var cachedAtMillis: Long = 0L

    private val modelsAdapter = moshi.adapter(GeminiModelsResponse::class.java)
    private val requestAdapter = moshi.adapter(GeminiGenerateRequest::class.java)
    private val responseAdapter = moshi.adapter(GeminiGenerateResponse::class.java)
    private val errorAdapter = moshi.adapter(GeminiApiErrorEnvelope::class.java)

    suspend fun verifyAvailableModels(
        apiKey: String,
        forceRefresh: Boolean = false,
    ): List<GeminiModelOption> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) throw GeminiException.MissingApiKey()

        val keyHash = cleanKey.hashCode()
        modelsCacheMutex.withLock {
            val fresh = !forceRefresh &&
                cachedKeyFingerprint == keyHash &&
                cachedModels.isNotEmpty() &&
                (System.currentTimeMillis() - cachedAtMillis) < CACHE_TTL_MS
            if (fresh) {
                return@withLock cachedModels
            }

            val request = Request.Builder()
                .url("${ModelCatalog.BASE_URL}/models?pageSize=100")
                .addHeader("x-goog-api-key", cleanKey)
                .get()
                .build()

            val bodyString = executeRequest(request)
            val parsed = runCatching { modelsAdapter.fromJson(bodyString) }.getOrNull()
                ?: throw GeminiException.ApiFailure(500, "Could not parse Gemini models response.")

            val curatedById = ModelCatalog.curatedModels.associateBy { it.id }
            val verified = parsed.models
                .asSequence()
                .filter { dto ->
                    val n = dto.name.lowercase()
                    dto.supportedGenerationMethods.contains("generateContent") &&
                        n.contains("gemini") &&
                        !n.contains("embedding") &&
                        !n.contains("imagen") &&
                        !n.contains("tts") &&
                        !n.contains("-image") &&
                        !n.contains("nano-banana") &&
                        !n.contains("robotics") &&
                        !n.contains("veo") &&
                        !n.contains("native-audio")
                }
                .map { dto ->
                    val id = ModelCatalog.normalizeModelId(dto.name)
                    val curated = curatedById[id]
                    GeminiModelOption(
                        id = id,
                        displayName = curated?.displayName ?: dto.displayName ?: id,
                        description = curated?.description ?: dto.description?.take(120) ?: "Available Gemini model",
                        isDefaultFallback = curated?.isDefaultFallback ?: false,
                    )
                }
                .distinctBy { it.id }
                .sortedWith(
                    compareBy<GeminiModelOption> { option ->
                        val rank = ModelCatalog.preferredFallbackOrder.indexOf(option.id)
                        if (rank >= 0) rank else Int.MAX_VALUE
                    }.thenBy { it.displayName }
                )
                .toList()

            if (verified.isEmpty()) {
                throw GeminiException.ModelUnavailable(
                    "No text-generation Gemini models are enabled for this API key."
                )
            }

            cachedKeyFingerprint = keyHash
            cachedModels = verified
            cachedAtMillis = System.currentTimeMillis()
            verified
        }
    }

    suspend fun resolveModelForUse(
        apiKey: String,
        preferredModelId: String,
        forceRefresh: Boolean = false,
    ): VerifiedModelResult {
        val available = verifyAvailableModels(apiKey, forceRefresh = forceRefresh)
        val normalizedPreferred = ModelCatalog.normalizeModelId(preferredModelId)
        val exactMatch = available.firstOrNull { it.id.equals(normalizedPreferred, ignoreCase = true) }
        if (exactMatch != null) {
            return VerifiedModelResult(
                activeModelId = exactMatch.id,
                availableModels = available,
                fallbackApplied = false,
            )
        }
        val fallback = ModelCatalog.preferredFallbackOrder
            .firstNotNullOfOrNull { candidateId -> available.firstOrNull { it.id == candidateId } }
            ?: available.first()

        return VerifiedModelResult(
            activeModelId = fallback.id,
            availableModels = available,
            fallbackApplied = true,
        )
    }

    suspend fun generateContent(
        apiKey: String,
        preferredModelId: String,
        systemInstruction: String,
        contents: List<GeminiContentDto>,
        expectJson: Boolean = true,
        temperature: Double = ModelCatalog.TEMPERATURE,
    ): Pair<String, VerifiedModelResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) throw GeminiException.MissingApiKey()

        val resolved = resolveModelForUse(cleanKey, preferredModelId)
        try {
            val text = executeWithJsonFallback(
                apiKey = cleanKey,
                modelId = resolved.activeModelId,
                systemInstruction = systemInstruction,
                contents = contents,
                expectJson = expectJson,
                temperature = temperature,
            )
            Pair(text, resolved)
        } catch (e: GeminiException) {
            val shouldFallback = e is GeminiException.RateLimited ||
                e is GeminiException.ModelUnavailable ||
                e is GeminiException.TimeoutFailure
            if (!shouldFallback) throw e

            val backup = resolved.availableModels.firstOrNull { it.id != resolved.activeModelId }
                ?: throw e

            val text = executeWithJsonFallback(
                apiKey = cleanKey,
                modelId = backup.id,
                systemInstruction = systemInstruction,
                contents = contents,
                expectJson = expectJson,
                temperature = temperature,
            )
            Pair(
                text,
                resolved.copy(activeModelId = backup.id, fallbackApplied = true),
            )
        }
    }

    private fun executeWithJsonFallback(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        contents: List<GeminiContentDto>,
        expectJson: Boolean,
        temperature: Double,
    ): String {
        return try {
            executeGenerate(apiKey, modelId, systemInstruction, contents, expectJson, temperature)
        } catch (e: GeminiException.ApiFailure) {
            val msg = e.message.orEmpty().lowercase()
            if (expectJson && e.httpCode == 400 && ("json" in msg || "mime" in msg)) {
                executeGenerate(apiKey, modelId, systemInstruction, contents, expectJson = false, temperature = temperature)
            } else {
                throw e
            }
        }
    }

    private fun executeGenerate(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        contents: List<GeminiContentDto>,
        expectJson: Boolean,
        temperature: Double,
    ): String {
        val payload = GeminiGenerateRequest(
            systemInstruction = GeminiContentDto(
                parts = listOf(GeminiPartDto(text = systemInstruction))
            ),
            contents = contents,
            generationConfig = GeminiGenerationConfigDto(
                temperature = temperature.coerceIn(0.1, 1.2),
                maxOutputTokens = ModelCatalog.MAX_OUTPUT_TOKENS,
                responseMimeType = if (expectJson) "application/json" else null,
            ),
        )
        val jsonBody = requestAdapter.toJson(payload)
        val request = Request.Builder()
            .url("${ModelCatalog.BASE_URL}/models/$modelId:generateContent")
            .addHeader("x-goog-api-key", apiKey)
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val responseRaw = executeRequest(request)
        val parsed = runCatching { responseAdapter.fromJson(responseRaw) }.getOrNull()
            ?: throw GeminiException.EmptyOrBlockedResponse("Invalid JSON received from Gemini API.")

        val blockReason = parsed.promptFeedback?.blockReason
        if (!blockReason.isNullOrBlank()) {
            throw GeminiException.EmptyOrBlockedResponse("Response blocked by safety policy: $blockReason")
        }

        val firstCandidate = parsed.candidates.firstOrNull()
            ?: throw GeminiException.EmptyOrBlockedResponse("Gemini returned no candidates.")

        val text = firstCandidate.content?.parts
            ?.mapNotNull { it.text }
            ?.joinToString(separator = "\n")
            ?.trim()

        if (text.isNullOrBlank()) {
            val reason = firstCandidate.finishReason ?: "EMPTY"
            throw GeminiException.EmptyOrBlockedResponse("Gemini returned an empty response ($reason).")
        }
        return text
    }

    private fun executeRequest(request: Request): String {
        val response = try {
            httpClient.newCall(request).execute()
        } catch (e: SocketTimeoutException) {
            throw GeminiException.TimeoutFailure("Gemini request timed out. Please check your connection.", e)
        } catch (e: UnknownHostException) {
            throw GeminiException.NetworkFailure("No internet connection or DNS unreachable.", e)
        } catch (e: IOException) {
            throw GeminiException.NetworkFailure("Network error communicating with Gemini: ${e.message ?: "IO error"}", e)
        }

        response.use { res ->
            val bodyString = res.body?.string().orEmpty()
            if (res.isSuccessful) {
                return bodyString
            }
            val parsedError = runCatching { errorAdapter.fromJson(bodyString) }.getOrNull()?.error
            val apiMsg = parsedError?.message?.takeIf { it.isNotBlank() } ?: "HTTP ${res.code}"
            when (res.code) {
                400 -> {
                    if (apiMsg.contains("API key", ignoreCase = true) ||
                        apiMsg.contains("API_KEY_INVALID", ignoreCase = true)
                    ) {
                        throw GeminiException.InvalidApiKey("Invalid Gemini API key. Please update it in Settings.")
                    }
                    throw GeminiException.ApiFailure(400, "Gemini request error: $apiMsg")
                }
                401, 403 -> throw GeminiException.InvalidApiKey(
                    "Gemini API key was rejected (HTTP ${res.code}). Please verify your key in Settings."
                )
                404 -> throw GeminiException.ModelUnavailable("Selected model is unavailable: $apiMsg")
                429 -> throw GeminiException.RateLimited("Gemini API quota or rate limit reached: $apiMsg")
                503, 504 -> throw GeminiException.TimeoutFailure("Gemini service is temporarily overloaded (HTTP ${res.code}).")
                else -> throw GeminiException.ApiFailure(res.code, "Gemini API error (${res.code}): $apiMsg")
            }
        }
    }

    fun invalidateCache() {
        cachedKeyFingerprint = null
        cachedModels = emptyList()
        cachedAtMillis = 0L
    }

    companion object {
        private const val CACHE_TTL_MS = 10 * 60 * 1000L
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultMoshi(): Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(ModelCatalog.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(ModelCatalog.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(ModelCatalog.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }
}
