package com.example.domain.model

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM,
}

data class ChatMessage(
    val id: Long,
    val role: MessageRole,
    val content: String,
    val timestamp: Long,
    val isError: Boolean = false,
    val actionSummary: String? = null,
    val modelUsed: String? = null,
)

enum class MemoryCategory(val label: String) {
    PROFILE("Profile"),
    PREFERENCE("Preference"),
    FACT("Fact"),
    HABIT("Habit"),
    GOAL("Goal"),
}

data class MemoryItem(
    val id: Long,
    val category: MemoryCategory,
    val title: String,
    val content: String,
    val importance: Int,
    val isUserApproved: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

enum class TaskStatus(val label: String) {
    PLANNED("Planned"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    BLOCKED("Needs Attention"),
}

data class TaskStep(
    val id: Long,
    val taskId: Long,
    val stepOrder: Int,
    val description: String,
    val isCompleted: Boolean,
)

data class TaskPlan(
    val id: Long,
    val title: String,
    val goal: String,
    val status: TaskStatus,
    val permissionNote: String?,
    val steps: List<TaskStep>,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val completedCount: Int get() = steps.count { it.isCompleted }
    val progressFraction: Float
        get() = if (steps.isEmpty()) 0f else completedCount.toFloat() / steps.size.toFloat()
}

enum class VoiceLanguageMode(
    val displayName: String,
    val sttLocaleTag: String,
) {
    BANGLA_PRIMARY("বাংলা (Primary) + English", "bn-BD"),
    AUTO_BANGLA_ENGLISH("Auto (Bangla / Banglish / EN)", "bn-BD"),
    ENGLISH_PRIMARY("English + Banglish", "en-US"),
}

enum class SoulPersona(
    val displayName: String,
    val subtitle: String,
    val promptDirective: String,
) {
    STRATEGIST(
        displayName = "Tactical Strategist",
        subtitle = "Sharp, structured, proactive planning for Numan boss",
        promptDirective = "Adopt a calm, razor-sharp tactical AI co-pilot tone with structured step-by-step clarity.",
    ),
    COMPANION(
        displayName = "Warm Companion",
        subtitle = "Friendly, natural conversational Bengali warmth",
        promptDirective = "Adopt a warm, empathetic, conversational personal assistant tone while remaining respectful and concise.",
    ),
    TACTICAL(
        displayName = "Concise HUD",
        subtitle = "Ultra-brief, fast spoken answers for hands-free voice",
        promptDirective = "Keep replies crisp, direct, and concise so voice playback is fast and effortless.",
    ),
    MENTOR(
        displayName = "Deep Mentor",
        subtitle = "Detailed explanations, learning breakdowns, and coaching",
        promptDirective = "Explain concepts deeply with clear examples and helpful follow-up guidance.",
    ),
}

data class VexaraSettings(
    val selectedModelId: String = "gemini-2.5-flash",
    val voiceLanguageMode: VoiceLanguageMode = VoiceLanguageMode.BANGLA_PRIMARY,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val continuousConversation: Boolean = false,
    val autoSpeakReplies: Boolean = true,
    val ownerPreferredName: String = "Numan boss",
    val soulPersona: SoulPersona = SoulPersona.STRATEGIST,
    val responseCreativity: Float = 0.65f,
    val customSoulDirective: String = "",
)
