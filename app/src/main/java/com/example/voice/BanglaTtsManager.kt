package com.example.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class BanglaTtsManager(
    context: Context,
) {
    interface Callbacks {
        fun onChunkStarted(chunkText: String, chunkIndex: Int, totalChunks: Int)
        fun onAllUtterancesCompleted()
        fun onTtsError(message: String)
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionCounter = AtomicLong(0L)

    private var tts: TextToSpeech? = null
    private var activeSessionId: Long = 0L
    private var activeChunks: List<String> = emptyList()
    private var currentChunkIndex: Int = 0
    private var activeUtteranceId: String? = null
    private var currentCallbacks: Callbacks? = null
    private var manualStopped = false

    private var banglaLocale: Locale? = null
    private var englishLocale: Locale = Locale.US

    private val _availability = MutableStateFlow(TtsAvailabilityStatus())
    val availability: StateFlow<TtsAvailabilityStatus> = _availability.asStateFlow()

    @Volatile
    var isSpeaking: Boolean = false
        private set

    init {
        initializeEngine()
    }

    fun initializeEngine() {
        mainHandler.post {
            if (tts != null) return@post
            tts = TextToSpeech(appContext) { status ->
                mainHandler.post {
                    if (status != TextToSpeech.SUCCESS) {
                        _availability.value = TtsAvailabilityStatus(
                            isInitialized = false,
                            isBanglaAvailable = false,
                            isEnglishAvailable = false,
                            statusMessage = "Android Text-to-Speech engine failed to initialize.",
                        )
                        return@post
                    }
                    configureListeners()
                    refreshLanguageAvailability()
                }
            }
        }
    }

    fun refreshLanguageAvailability() {
        val engine = tts ?: return
        val bnBd = Locale("bn", "BD")
        val bnIn = Locale("bn", "IN")

        val bdStatus = runCatching { engine.isLanguageAvailable(bnBd) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val inStatus = runCatching { engine.isLanguageAvailable(bnIn) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)

        banglaLocale = when {
            bdStatus >= TextToSpeech.LANG_AVAILABLE -> bnBd
            inStatus >= TextToSpeech.LANG_AVAILABLE -> bnIn
            else -> null
        }

        val enUsStatus = runCatching { engine.isLanguageAvailable(Locale.US) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val enUkStatus = runCatching { engine.isLanguageAvailable(Locale.UK) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val englishReady = enUsStatus >= TextToSpeech.LANG_AVAILABLE || enUkStatus >= TextToSpeech.LANG_AVAILABLE
        englishLocale = if (enUsStatus >= TextToSpeech.LANG_AVAILABLE) Locale.US else Locale.UK

        val message = when {
            banglaLocale != null && englishReady ->
                "Bangla (${banglaLocale?.toLanguageTag()}) & English TTS ready"
            banglaLocale != null ->
                "Bangla (${banglaLocale?.toLanguageTag()}) TTS ready"
            englishReady ->
                "Bangla voice pack unavailable on device; phonetic English fallback active. Install Google Speech Synthesis Bengali voice in Android Settings for native Bangla voice."
            else ->
                "No supported TTS voice data installed on this device."
        }

        _availability.value = TtsAvailabilityStatus(
            isInitialized = true,
            isBanglaAvailable = banglaLocale != null,
            activeBanglaLocaleTag = banglaLocale?.toLanguageTag(),
            isEnglishAvailable = englishReady,
            statusMessage = message,
        )
    }

    fun speak(
        text: String,
        speechRate: Float,
        speechPitch: Float,
        callbacks: Callbacks,
    ) {
        mainHandler.post {
            val engine = tts
            if (engine == null || !_availability.value.isInitialized) {
                callbacks.onTtsError("Text-to-Speech engine is still initializing.")
                return@post
            }

            val chunks = BanglaSentenceChunker.chunk(text)
            if (chunks.isEmpty()) {
                callbacks.onAllUtterancesCompleted()
                return@post
            }

            manualStopped = false
            activeSessionId = sessionCounter.incrementAndGet()
            activeChunks = chunks
            currentChunkIndex = 0
            currentCallbacks = callbacks

            engine.stop()
            engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
            engine.setPitch(speechPitch.coerceIn(0.7f, 1.4f))
            isSpeaking = true

            speakCurrentChunk()
        }
    }

    private fun speakCurrentChunk() {
        val engine = tts ?: return
        if (manualStopped || currentChunkIndex >= activeChunks.size) {
            isSpeaking = false
            val cb = currentCallbacks
            currentCallbacks = null
            activeChunks = emptyList()
            activeUtteranceId = null
            if (!manualStopped) {
                cb?.onAllUtterancesCompleted()
            }
            return
        }

        val rawChunk = activeChunks[currentChunkIndex]
        val hasBangla = BanglaSentenceChunker.containsBengaliScript(rawChunk)

        val (targetLocale, spokenPayload) = when {
            hasBangla && banglaLocale != null -> banglaLocale!! to rawChunk
            !hasBangla && _availability.value.isEnglishAvailable -> englishLocale to rawChunk
            hasBangla && banglaLocale == null && _availability.value.isEnglishAvailable ->
                englishLocale to BanglaSentenceChunker.transliterateBanglaToPhoneticLatin(rawChunk)
            banglaLocale != null -> banglaLocale!! to rawChunk
            else -> {
                isSpeaking = false
                val cb = currentCallbacks
                currentCallbacks = null
                activeChunks = emptyList()
                activeUtteranceId = null
                cb?.onTtsError("Bangla and English TTS voice packs are missing on this device.")
                return
            }
        }

        val utteranceId = "vexara_${activeSessionId}_$currentChunkIndex"
        activeUtteranceId = utteranceId

        runCatching { engine.language = targetLocale }
        val result = engine.speak(spokenPayload, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            isSpeaking = false
            val cb = currentCallbacks
            currentCallbacks = null
            activeChunks = emptyList()
            activeUtteranceId = null
            cb?.onTtsError("Failed to speak chunk ${currentChunkIndex + 1}.")
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            manualStopped = true
            isSpeaking = false
            activeSessionId = sessionCounter.incrementAndGet()
            activeUtteranceId = null
            activeChunks = emptyList()
            currentChunkIndex = 0
            currentCallbacks = null
            runCatching { tts?.stop() }
        }
    }

    fun shutdown() {
        mainHandler.post {
            manualStopped = true
            isSpeaking = false
            activeUtteranceId = null
            activeChunks = emptyList()
            currentCallbacks = null
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            tts = null
        }
    }

    private fun configureListeners() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val id = utteranceId ?: return
                mainHandler.post {
                    if (manualStopped || id != activeUtteranceId) return@post
                    val chunkText = activeChunks.getOrNull(currentChunkIndex).orEmpty()
                    currentCallbacks?.onChunkStarted(chunkText, currentChunkIndex + 1, activeChunks.size)
                }
            }

            override fun onDone(utteranceId: String?) {
                val id = utteranceId ?: return
                mainHandler.post {
                    if (manualStopped || id != activeUtteranceId) return@post
                    currentChunkIndex++
                    speakCurrentChunk()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleUtteranceFailure(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleUtteranceFailure(utteranceId)
            }
        })
    }

    private fun handleUtteranceFailure(utteranceId: String?) {
        val id = utteranceId ?: return
        mainHandler.post {
            if (manualStopped || id != activeUtteranceId) return@post
            isSpeaking = false
            val cb = currentCallbacks
            currentCallbacks = null
            activeUtteranceId = null
            activeChunks = emptyList()
            cb?.onTtsError("Speech playback encountered an audio synthesis error.")
        }
    }
}
