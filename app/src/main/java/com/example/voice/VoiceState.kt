package com.example.voice

sealed interface VoiceState {
    data object Idle : VoiceState
    data class Listening(
        val partialTranscript: String = "",
        val rmsDb: Float = 0f,
    ) : VoiceState
    data class Processing(val recognizedText: String) : VoiceState
    data class Speaking(
        val currentText: String,
        val chunkIndex: Int,
        val totalChunks: Int,
    ) : VoiceState
    data class Error(val message: String) : VoiceState
}

data class TtsAvailabilityStatus(
    val isInitialized: Boolean = false,
    val isBanglaAvailable: Boolean = false,
    val activeBanglaLocaleTag: String? = null,
    val isEnglishAvailable: Boolean = false,
    val statusMessage: String = "Initializing Text-to-Speech...",
)
