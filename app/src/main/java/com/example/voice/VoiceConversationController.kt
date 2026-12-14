package com.example.voice

import android.os.Handler
import android.os.Looper
import com.example.domain.model.VoiceLanguageMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VoiceConversationController(
    private val speechManager: BanglaSpeechRecognizerManager,
    private val ttsManager: BanglaTtsManager,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _voiceState = MutableStateFlow<VoiceState>(VoiceState.Idle)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    val ttsAvailability: StateFlow<TtsAvailabilityStatus> = ttsManager.availability

    private var continuousEnabled = false
    private var currentLanguageMode = VoiceLanguageMode.BANGLA_PRIMARY
    private var currentSpeechRate = 1.0f
    private var currentSpeechPitch = 1.0f
    private var continuousEmptyRetries = 0
    private var pendingTranscriptHandler: ((String) -> Unit)? = null
    private var hasAudioPermissionCheck: (() -> Boolean)? = null
    private var pendingRestartRunnable: Runnable? = null

    fun updateSettings(
        continuousMode: Boolean,
        languageMode: VoiceLanguageMode,
        speechRate: Float,
        speechPitch: Float,
    ) {
        continuousEnabled = continuousMode
        currentLanguageMode = languageMode
        currentSpeechRate = speechRate
        currentSpeechPitch = speechPitch
        if (!continuousMode) {
            cancelPendingRestart()
        }
    }

    fun startListening(
        hasAudioPermission: Boolean,
        hasAudioPermissionProvider: (() -> Boolean)? = null,
        onTranscriptReady: (String) -> Unit,
    ) {
        cancelPendingRestart()
        if (hasAudioPermissionProvider != null) {
            hasAudioPermissionCheck = hasAudioPermissionProvider
        }
        if (!hasAudioPermission) {
            _voiceState.value = VoiceState.Error("মাইক্রোফোন ব্যবহারের অনুমতি দিন।")
            return
        }
        if (!speechManager.isRecognitionAvailable()) {
            _voiceState.value = VoiceState.Error("এই ডিভাইসে স্পিচ রিকগনিশন সেবা পাওয়া যায়নি।")
            return
        }

        // Prevent speech overlap: stop TTS completely before starting mic
        if (ttsManager.isSpeaking) {
            ttsManager.stopSpeaking()
        }

        pendingTranscriptHandler = onTranscriptReady
        beginRecognitionSession()
    }

    fun stopListeningManually() {
        cancelPendingRestart()
        continuousEmptyRetries = 0
        speechManager.cancelAndDestroy()
        if (!ttsManager.isSpeaking) {
            _voiceState.value = VoiceState.Idle
        }
    }

    fun speakAssistantReply(
        text: String,
        hasAudioPermissionProvider: (() -> Boolean)? = null,
        onTranscriptReadyForContinuous: (String) -> Unit,
    ) {
        cancelPendingRestart()
        if (hasAudioPermissionProvider != null) {
            hasAudioPermissionCheck = hasAudioPermissionProvider
        }
        pendingTranscriptHandler = onTranscriptReadyForContinuous
        continuousEmptyRetries = 0

        // Never allow SpeechRecognizer to stay active while TTS is speaking
        speechManager.cancelAndDestroy()

        if (text.isBlank()) {
            _voiceState.value = VoiceState.Idle
            return
        }

        ttsManager.speak(
            text = text,
            speechRate = currentSpeechRate,
            speechPitch = currentSpeechPitch,
            callbacks = object : BanglaTtsManager.Callbacks {
                override fun onChunkStarted(chunkText: String, chunkIndex: Int, totalChunks: Int) {
                    _voiceState.value = VoiceState.Speaking(
                        currentText = chunkText,
                        chunkIndex = chunkIndex,
                        totalChunks = totalChunks,
                    )
                }

                override fun onAllUtterancesCompleted() {
                    val micAllowed = hasAudioPermissionCheck?.invoke() ?: false
                    if (continuousEnabled && micAllowed) {
                        scheduleContinuousListenRestart()
                    } else {
                        _voiceState.value = VoiceState.Idle
                    }
                }

                override fun onTtsError(message: String) {
                    _voiceState.value = VoiceState.Error(message)
                }
            },
        )
    }

    fun stopSpeaking() {
        cancelPendingRestart()
        continuousEmptyRetries = 0
        ttsManager.stopSpeaking()
        _voiceState.value = VoiceState.Idle
    }

    fun markProcessing(recognizedText: String) {
        cancelPendingRestart()
        speechManager.cancelAndDestroy()
        _voiceState.value = VoiceState.Processing(recognizedText)
    }

    fun resetToIdle() {
        cancelPendingRestart()
        _voiceState.value = VoiceState.Idle
    }

    fun refreshTtsStatus() {
        ttsManager.refreshLanguageAvailability()
    }

    fun release() {
        cancelPendingRestart()
        speechManager.cancelAndDestroy()
        ttsManager.shutdown()
    }

    private fun beginRecognitionSession() {
        if (ttsManager.isSpeaking) return

        _voiceState.value = VoiceState.Listening()
        speechManager.startListening(
            languageTag = currentLanguageMode.sttLocaleTag,
            listener = object : BanglaSpeechRecognizerManager.Callbacks {
                override fun onReady() {
                    if (!ttsManager.isSpeaking) {
                        _voiceState.value = VoiceState.Listening()
                    }
                }

                override fun onPartialResult(text: String) {
                    if (!ttsManager.isSpeaking) {
                        val currentRms = (_voiceState.value as? VoiceState.Listening)?.rmsDb ?: 0f
                        _voiceState.value = VoiceState.Listening(
                            partialTranscript = text,
                            rmsDb = currentRms,
                        )
                    }
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val current = _voiceState.value
                    if (current is VoiceState.Listening) {
                        _voiceState.value = current.copy(rmsDb = rmsdB)
                    }
                }

                override fun onFinalResult(text: String) {
                    continuousEmptyRetries = 0
                    speechManager.cancelAndDestroy()
                    _voiceState.value = VoiceState.Processing(text)
                    pendingTranscriptHandler?.invoke(text)
                }

                override fun onRecognitionError(
                    errorCode: Int,
                    message: String,
                    isTimeoutOrNoMatch: Boolean,
                ) {
                    speechManager.cancelAndDestroy()
                    val micAllowed = hasAudioPermissionCheck?.invoke() ?: false
                    if (continuousEnabled && micAllowed && isTimeoutOrNoMatch && continuousEmptyRetries < MAX_CONTINUOUS_RETRIES) {
                        continuousEmptyRetries++
                        scheduleContinuousListenRestart()
                    } else {
                        continuousEmptyRetries = 0
                        _voiceState.value = VoiceState.Error(message)
                    }
                }
            },
        )
    }

    private fun scheduleContinuousListenRestart() {
        cancelPendingRestart()
        val runnable = Runnable {
            val micAllowed = hasAudioPermissionCheck?.invoke() ?: false
            if (continuousEnabled && micAllowed && !ttsManager.isSpeaking && pendingTranscriptHandler != null) {
                beginRecognitionSession()
            } else {
                _voiceState.value = VoiceState.Idle
            }
        }
        pendingRestartRunnable = runnable
        mainHandler.postDelayed(runnable, ECHO_GUARD_DELAY_MS)
    }

    private fun cancelPendingRestart() {
        pendingRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRestartRunnable = null
    }

    companion object {
        private const val ECHO_GUARD_DELAY_MS = 450L
        private const val MAX_CONTINUOUS_RETRIES = 2
    }
}
