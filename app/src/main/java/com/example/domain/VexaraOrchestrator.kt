package com.example.domain

import android.util.Base64
import com.example.agent.AndroidPhoneAgent
import com.example.agent.PhoneActionOutcome
import com.example.agent.PhoneActionRequest
import com.example.config.GeminiModelOption
import com.example.config.VexaraPromptConfig
import com.example.data.local.repository.ChatHistoryRepository
import com.example.data.local.repository.MemoryRepository
import com.example.data.local.repository.TaskRepository
import com.example.data.local.settings.SettingsRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.GeminiContentDto
import com.example.data.remote.GeminiException
import com.example.data.remote.GeminiInlineDataDto
import com.example.data.remote.GeminiPartDto
import com.example.domain.model.MessageRole
import com.example.domain.parser.AssistantTurnParser
import com.example.domain.parser.ParsedMemorySuggestion
import com.example.security.SecureApiKeyStore
import com.example.security.SensitiveDataFilter
import kotlinx.coroutines.flow.first

data class OrchestratorTurnResult(
    val speakText: String?,
    val replyText: String? = null,
    val activeModelId: String? = null,
    val pendingAction: PhoneActionRequest? = null,
    val pendingMemory: ParsedMemorySuggestion? = null,
    val createdTaskTitle: String? = null,
    val verifiedModels: List<GeminiModelOption> = emptyList(),
    val errorBanner: String? = null,
)

class VexaraOrchestrator(
    private val apiKeyStore: SecureApiKeyStore,
    private val geminiApiClient: GeminiApiClient,
    private val chatRepository: ChatHistoryRepository,
    private val memoryRepository: MemoryRepository,
    private val taskRepository: TaskRepository,
    private val settingsRepository: SettingsRepository,
    private val phoneAgent: AndroidPhoneAgent,
) {
    suspend fun handleUserInput(rawInput: String): OrchestratorTurnResult {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return OrchestratorTurnResult(speakText = null)
        }

        // Security rule: Never allow API keys to be sent or stored via chat
        if (SensitiveDataFilter.looksLikeApiKeySubmission(trimmed)) {
            val warning = "নিরাপত্তার স্বার্থে চ্যাটে কোনো API Key বা গোপন টোকেন পাঠাবেন না, Numan boss। অনুগ্রহ করে Settings > Gemini API Key অংশে গিয়ে আপনার Key নিরাপদে সেভ করুন।"
            chatRepository.addMessage(MessageRole.ASSISTANT, warning, isError = true)
            return OrchestratorTurnResult(speakText = warning, replyText = warning, errorBanner = warning)
        }

        chatRepository.addMessage(MessageRole.USER, trimmed)

        val apiKey = apiKeyStore.getDecryptedApiKey()
        if (apiKey.isNullOrBlank()) {
            val missingMsg = "Numan boss, Gemini AI চালু করতে প্রথমে Settings-এ গিয়ে আপনার নিজের Gemini API Key যুক্ত করুন।"
            chatRepository.addMessage(MessageRole.ASSISTANT, missingMsg, isError = true)
            return OrchestratorTurnResult(speakText = missingMsg, replyText = missingMsg, errorBanner = missingMsg)
        }

        val settings = settingsRepository.settings.first()
        memoryRepository.ensureDefaultOwnerMemories()
        val relevantMemories = memoryRepository.findRelevantMemories(trimmed, limit = 8)
        val historyMessages = chatRepository.getRecentHistory(limit = 14)
        val installedAppLabels = phoneAgent.getLaunchableApps().map { it.label }

        val systemInstruction = VexaraPromptConfig.buildSystemInstruction(
            ownerName = settings.ownerPreferredName,
            voiceLanguageMode = settings.voiceLanguageMode,
            relevantMemories = relevantMemories,
            deviceSummary = phoneAgent.buildDeviceSummary(),
            installedAppsSample = installedAppLabels,
            soulPersona = settings.soulPersona,
            customSoulDirective = settings.customSoulDirective,
        )

        val contents = buildAlternatingContents(historyMessages, trimmed)
        return executeGeminiTurn(
            apiKey = apiKey,
            preferredModelId = settings.selectedModelId,
            systemInstruction = systemInstruction,
            contents = contents,
            temperature = settings.responseCreativity.toDouble(),
            actionPrefix = null,
        )
    }

    suspend fun handleVisionAnalysis(
        sourceLabel: String,
        promptText: String,
        jpegBytes: ByteArray,
    ): OrchestratorTurnResult {
        val cleanPrompt = promptText.trim().ifBlank {
            "এই ছবিতে কী দেখা যাচ্ছে তা বিস্তারিত ও সহজভাবে বিশ্লেষণ করে বলো।"
        }
        if (SensitiveDataFilter.looksLikeApiKeySubmission(cleanPrompt)) {
            val warning = "নিরাপত্তার স্বার্থে প্রম্পটে কোনো API Key লিখবেন না, Numan boss।"
            return OrchestratorTurnResult(speakText = warning, replyText = warning, errorBanner = warning)
        }
        if (jpegBytes.isEmpty()) {
            val msg = "ছবি বা স্ক্রিন ফ্রেম পাওয়া যায়নি।"
            return OrchestratorTurnResult(speakText = null, replyText = msg, errorBanner = msg)
        }

        chatRepository.addMessage(
            role = MessageRole.USER,
            content = "[$sourceLabel] $cleanPrompt",
            actionSummary = sourceLabel,
        )

        val apiKey = apiKeyStore.getDecryptedApiKey()
        if (apiKey.isNullOrBlank()) {
            val missingMsg = "Numan boss, ভিশন অ্যানালাইসিস চালাতে Settings-এ গিয়ে আপনার Gemini API Key যুক্ত করুন।"
            chatRepository.addMessage(MessageRole.ASSISTANT, missingMsg, isError = true)
            return OrchestratorTurnResult(speakText = missingMsg, replyText = missingMsg, errorBanner = missingMsg)
        }

        val settings = settingsRepository.settings.first()
        memoryRepository.ensureDefaultOwnerMemories()
        val relevantMemories = memoryRepository.findRelevantMemories(cleanPrompt, limit = 6)
        val installedAppLabels = phoneAgent.getLaunchableApps().map { it.label }

        val systemInstruction = VexaraPromptConfig.buildSystemInstruction(
            ownerName = settings.ownerPreferredName,
            voiceLanguageMode = settings.voiceLanguageMode,
            relevantMemories = relevantMemories,
            deviceSummary = phoneAgent.buildDeviceSummary(),
            installedAppsSample = installedAppLabels,
            soulPersona = settings.soulPersona,
            customSoulDirective = settings.customSoulDirective,
        )

        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val multimodalContents = listOf(
            GeminiContentDto(
                role = "user",
                parts = listOf(
                    GeminiPartDto(
                        inlineData = GeminiInlineDataDto(
                            mimeType = "image/jpeg",
                            data = base64Image,
                        )
                    ),
                    GeminiPartDto(text = "[$sourceLabel] $cleanPrompt"),
                ),
            )
        )

        return executeGeminiTurn(
            apiKey = apiKey,
            preferredModelId = settings.selectedModelId,
            systemInstruction = systemInstruction,
            contents = multimodalContents,
            temperature = settings.responseCreativity.toDouble(),
            actionPrefix = sourceLabel,
        )
    }

    private suspend fun executeGeminiTurn(
        apiKey: String,
        preferredModelId: String,
        systemInstruction: String,
        contents: List<GeminiContentDto>,
        temperature: Double,
        actionPrefix: String?,
    ): OrchestratorTurnResult {
        return try {
            val (rawModelResponse, modelResolution) = geminiApiClient.generateContent(
                apiKey = apiKey,
                preferredModelId = preferredModelId,
                systemInstruction = systemInstruction,
                contents = contents,
                expectJson = true,
                temperature = temperature,
            )
            apiKeyStore.markVerified()

            val parsed = AssistantTurnParser.parse(rawModelResponse)
            val replyBuilder = StringBuilder(parsed.reply)
            var actionBadge: String? = actionPrefix
            var pendingAction: PhoneActionRequest? = null
            var createdTaskTitle: String? = null

            // Create multi-step task plan if AI generated one
            parsed.taskPlan?.let { plan ->
                taskRepository.createTaskPlan(
                    title = plan.title,
                    goal = plan.goal,
                    steps = plan.steps,
                    permissionNote = plan.permissionNote,
                )
                createdTaskTitle = plan.title
                actionBadge = "Task Plan: ${plan.title}"
            }

            // Handle Phone Action safely with allowlist + confirmation gate
            parsed.phoneAction?.let { request ->
                if (!request.requiresConfirmation) {
                    val outcome = phoneAgent.execute(request)
                    actionBadge = "${request.type.label}: ${if (outcome.success) "Done" else "Blocked"}"
                    replyBuilder.append("\n\n").append(outcome.message)
                } else {
                    pendingAction = request
                    actionBadge = "Needs Confirmation: ${request.type.label}"
                }
            }

            // Filter sensitive data out of suggested memory before offering approval
            val safeMemory = parsed.memorySuggestion?.takeIf { suggestion ->
                !SensitiveDataFilter.containsSensitiveSecret(suggestion.title) &&
                    !SensitiveDataFilter.containsSensitiveSecret(suggestion.content)
            }

            val finalReply = replyBuilder.toString().trim()
            chatRepository.addMessage(
                role = MessageRole.ASSISTANT,
                content = finalReply,
                isError = false,
                actionSummary = actionBadge,
                modelUsed = modelResolution.activeModelId,
            )

            OrchestratorTurnResult(
                speakText = if (parsed.phoneAction?.requiresConfirmation == false) {
                    finalReply
                } else {
                    parsed.speakText
                },
                replyText = finalReply,
                pendingAction = pendingAction,
                pendingMemory = safeMemory,
                createdTaskTitle = createdTaskTitle,
                verifiedModels = modelResolution.availableModels,
                activeModelId = modelResolution.activeModelId,
            )
        } catch (e: GeminiException) {
            val friendly = e.message ?: "Gemini API ত্রুটি হয়েছে।"
            chatRepository.addMessage(MessageRole.ASSISTANT, friendly, isError = true)
            OrchestratorTurnResult(speakText = null, replyText = friendly, errorBanner = friendly)
        } catch (e: Exception) {
            val friendly = "অপ্রত্যাশিত ত্রুটি হয়েছে: ${e.localizedMessage ?: "Unknown error"}"
            chatRepository.addMessage(MessageRole.ASSISTANT, friendly, isError = true)
            OrchestratorTurnResult(speakText = null, replyText = friendly, errorBanner = friendly)
        }
    }

    suspend fun confirmAndExecuteAction(action: PhoneActionRequest): PhoneActionOutcome {
        val outcome = phoneAgent.execute(action)
        val statusText = if (outcome.success) {
            "✅ ${outcome.message}"
        } else {
            "⚠️ ${outcome.message}"
        }
        chatRepository.addMessage(
            role = MessageRole.ASSISTANT,
            content = statusText,
            isError = !outcome.success,
            actionSummary = action.type.label,
        )
        return outcome
    }

    suspend fun declineAction(action: PhoneActionRequest) {
        chatRepository.addMessage(
            role = MessageRole.ASSISTANT,
            content = "ঠিক আছে Numan boss, \"${action.summary}\" কাজটি বাতিল করা হয়েছে।",
            actionSummary = "Cancelled: ${action.type.label}",
        )
    }

    suspend fun approveMemorySuggestion(suggestion: ParsedMemorySuggestion): Result<Long> {
        return memoryRepository.saveMemory(
            category = suggestion.category,
            title = suggestion.title,
            content = suggestion.content,
            importance = 4,
            isUserApproved = true,
        )
    }

    companion object {
        internal fun buildAlternatingContents(
            historyMessages: List<com.example.domain.model.ChatMessage>,
            latestUserText: String,
        ): List<GeminiContentDto> {
            val merged = mutableListOf<Pair<String, String>>()
            for (msg in historyMessages) {
                if (msg.isError || msg.content.isBlank()) continue
                val role = if (msg.role == MessageRole.USER) "user" else "model"
                if (merged.isEmpty() && role == "model") {
                    continue
                }
                if (merged.isNotEmpty() && merged.last().first == role) {
                    val prev = merged.removeAt(merged.lastIndex)
                    merged.add(role to "${prev.second}\n${msg.content}")
                } else {
                    merged.add(role to msg.content)
                }
            }
            if (merged.isEmpty() || merged.last().first != "user") {
                merged.add("user" to latestUserText)
            }
            return merged.map { (role, text) ->
                GeminiContentDto(
                    role = role,
                    parts = listOf(GeminiPartDto(text = text)),
                )
            }
        }
    }
}
