package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeminiModelsResponse(
    @Json(name = "models") val models: List<GeminiModelInfoDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeminiModelInfoDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "displayName") val displayName: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "supportedGenerationMethods") val supportedGenerationMethods: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
    @Json(name = "systemInstruction") val systemInstruction: GeminiContentDto? = null,
    @Json(name = "contents") val contents: List<GeminiContentDto>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfigDto,
)

@JsonClass(generateAdapter = true)
data class GeminiContentDto(
    @Json(name = "role") val role: String? = null,
    @Json(name = "parts") val parts: List<GeminiPartDto>,
)

@JsonClass(generateAdapter = true)
data class GeminiInlineDataDto(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String,
)

@JsonClass(generateAdapter = true)
data class GeminiPartDto(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: GeminiInlineDataDto? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfigDto(
    @Json(name = "temperature") val temperature: Double,
    @Json(name = "maxOutputTokens") val maxOutputTokens: Int,
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidateDto> = emptyList(),
    @Json(name = "promptFeedback") val promptFeedback: GeminiPromptFeedbackDto? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiCandidateDto(
    @Json(name = "content") val content: GeminiContentDto? = null,
    @Json(name = "finishReason") val finishReason: String? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiPromptFeedbackDto(
    @Json(name = "blockReason") val blockReason: String? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiApiErrorEnvelope(
    @Json(name = "error") val error: GeminiApiErrorDetail? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiApiErrorDetail(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "status") val status: String? = null,
)
