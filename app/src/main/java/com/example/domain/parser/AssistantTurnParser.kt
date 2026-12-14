package com.example.domain.parser

import com.example.agent.PhoneActionRequest
import com.example.agent.PhoneActionType
import com.example.domain.model.MemoryCategory
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class MemorySuggestionDto(
    @Json(name = "title") val title: String? = null,
    @Json(name = "content") val content: String? = null,
    @Json(name = "category") val category: String? = null,
)

@JsonClass(generateAdapter = true)
data class TaskPlanSuggestionDto(
    @Json(name = "title") val title: String? = null,
    @Json(name = "goal") val goal: String? = null,
    @Json(name = "permissionNote") val permissionNote: String? = null,
    @Json(name = "steps") val steps: List<String>? = null,
)

@JsonClass(generateAdapter = true)
data class PhoneActionSuggestionDto(
    @Json(name = "type") val type: String? = null,
    @Json(name = "target") val target: String? = null,
    @Json(name = "value") val value: String? = null,
    @Json(name = "requiresConfirmation") val requiresConfirmation: Boolean? = null,
    @Json(name = "summary") val summary: String? = null,
)

@JsonClass(generateAdapter = true)
data class AssistantTurnEnvelopeDto(
    @Json(name = "reply") val reply: String? = null,
    @Json(name = "speakText") val speakText: String? = null,
    @Json(name = "memorySuggestion") val memorySuggestion: MemorySuggestionDto? = null,
    @Json(name = "taskPlan") val taskPlan: TaskPlanSuggestionDto? = null,
    @Json(name = "phoneAction") val phoneAction: PhoneActionSuggestionDto? = null,
)

data class ParsedMemorySuggestion(
    val title: String,
    val content: String,
    val category: MemoryCategory,
)

data class ParsedTaskPlan(
    val title: String,
    val goal: String,
    val permissionNote: String?,
    val steps: List<String>,
)

data class ParsedAssistantTurn(
    val reply: String,
    val speakText: String,
    val memorySuggestion: ParsedMemorySuggestion?,
    val taskPlan: ParsedTaskPlan?,
    val phoneAction: PhoneActionRequest?,
)

object AssistantTurnParser {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(AssistantTurnEnvelopeDto::class.java)

    fun parse(rawModelText: String): ParsedAssistantTurn {
        val cleanedJson = extractJsonCandidate(rawModelText)
        val parsed = runCatching { adapter.fromJson(cleanedJson) }.getOrNull()

        if (parsed == null || parsed.reply.isNullOrBlank()) {
            val fallbackReply = rawModelText.trim().ifBlank {
                "দুঃখিত Numan boss, আমি এই মুহূর্তে উত্তর তৈরি করতে পারিনি।"
            }
            return ParsedAssistantTurn(
                reply = fallbackReply,
                speakText = fallbackReply,
                memorySuggestion = null,
                taskPlan = null,
                phoneAction = null,
            )
        }

        val reply = parsed.reply.trim()
        val speakText = parsed.speakText?.trim()?.takeIf { it.isNotBlank() } ?: reply

        val memory = parsed.memorySuggestion?.let { dto ->
            val title = dto.title?.trim().orEmpty()
            val content = dto.content?.trim().orEmpty()
            if (title.isNotBlank() && content.isNotBlank()) {
                val category = runCatching {
                    MemoryCategory.valueOf(dto.category.orEmpty().trim().uppercase())
                }.getOrDefault(MemoryCategory.FACT)
                ParsedMemorySuggestion(title = title, content = content, category = category)
            } else null
        }

        val taskPlan = parsed.taskPlan?.let { dto ->
            val title = dto.title?.trim().orEmpty()
            val steps = dto.steps.orEmpty().map { it.trim() }.filter { it.isNotBlank() }
            if (title.isNotBlank() && steps.isNotEmpty()) {
                ParsedTaskPlan(
                    title = title,
                    goal = dto.goal?.trim()?.takeIf { it.isNotBlank() } ?: title,
                    permissionNote = dto.permissionNote?.trim()?.takeIf { it.isNotBlank() },
                    steps = steps,
                )
            } else null
        }

        val action = parsed.phoneAction?.let { dto ->
            val actionType = PhoneActionType.fromRaw(dto.type) ?: return@let null
            PhoneActionRequest(
                type = actionType,
                target = dto.target?.trim().orEmpty(),
                value = dto.value?.trim()?.takeIf { it.isNotBlank() },
                requiresConfirmation = dto.requiresConfirmation ?: actionType.defaultRequiresConfirmation,
                summary = dto.summary?.trim()?.takeIf { it.isNotBlank() }
                    ?: actionType.defaultSummary(dto.target.orEmpty(), dto.value),
            )
        }

        return ParsedAssistantTurn(
            reply = reply,
            speakText = speakText,
            memorySuggestion = memory,
            taskPlan = taskPlan,
            phoneAction = action,
        )
    }

    internal fun extractJsonCandidate(raw: String): String {
        var trimmed = raw.trim()
        if (trimmed.startsWith("```")) {
            trimmed = trimmed
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .trim()
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.removeSuffix("```").trim()
            }
        }
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1)
        }
        return trimmed
    }
}
