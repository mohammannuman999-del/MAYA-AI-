package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class BanglaSpeechRecognizerManager(
    context: Context,
) {
    interface Callbacks {
        fun onReady()
        fun onPartialResult(text: String)
        fun onRmsChanged(rmsdB: Float)
        fun onFinalResult(text: String)
        fun onRecognitionError(errorCode: Int, message: String, isTimeoutOrNoMatch: Boolean)
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var callbacks: Callbacks? = null
    private var isActive = false

    fun isRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun startListening(languageTag: String, listener: Callbacks) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                listener.onRecognitionError(
                    SpeechRecognizer.ERROR_CLIENT,
                    "Speech recognition service is not available on this device.",
                    isTimeoutOrNoMatch = false,
                )
                return@post
            }

            destroyInternal()
            callbacks = listener

            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isActive = true
                    callbacks?.onReady()
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    if (isActive) {
                        callbacks?.onRmsChanged(rmsdB)
                    }
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    isActive = false
                }

                override fun onError(error: Int) {
                    isActive = false
                    val (msg, isNoMatchOrTimeout) = mapError(error)
                    callbacks?.onRecognitionError(error, msg, isNoMatchOrTimeout)
                }

                override fun onResults(results: Bundle?) {
                    isActive = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
                    if (best.isBlank()) {
                        callbacks?.onRecognitionError(
                            SpeechRecognizer.ERROR_NO_MATCH,
                            "কোনো কথা বোঝা যায়নি। আবার চেষ্টা করুন।",
                            isTimeoutOrNoMatch = true,
                        )
                    } else {
                        callbacks?.onFinalResult(best)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { !it.isNullOrBlank() }
                        ?.trim()
                    if (!partial.isNullOrBlank()) {
                        callbacks?.onPartialResult(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 800L)
            }

            isActive = true
            recognizer.startListening(intent)
        }
    }

    fun stopListening() {
        mainHandler.post {
            isActive = false
            runCatching { speechRecognizer?.stopListening() }
        }
    }

    fun cancelAndDestroy() {
        mainHandler.post {
            destroyInternal()
        }
    }

    private fun destroyInternal() {
        isActive = false
        callbacks = null
        runCatching { speechRecognizer?.cancel() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    private fun mapError(error: Int): Pair<String, Boolean> {
        return when (error) {
            SpeechRecognizer.ERROR_NO_MATCH ->
                "কোনো কথা শনাক্ত করা যায়নি। আবার বলুন।" to true
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                "কথা বলার সময় শেষ হয়েছে। মাইক ট্যাপ করে আবার বলুন।" to true
            SpeechRecognizer.ERROR_AUDIO ->
                "অডিও রেকর্ডিংয়ে সমস্যা হয়েছে।" to false
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                "স্পিচ রিকগনিশনে নেটওয়ার্ক সমস্যা হয়েছে।" to false
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                "মাইক্রোফোন অনুমতি (RECORD_AUDIO) প্রয়োজন।" to false
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                "স্পিচ ইঞ্জিন ব্যস্ত আছে, আবার চেষ্টা করা হচ্ছে।" to true
            SpeechRecognizer.ERROR_SERVER ->
                "ভয়েস সার্ভার সাময়িকভাবে পাওয়া যাচ্ছে না।" to false
            else ->
                "ভয়েস ইনপুট ত্রুটি ($error)।" to false
        }
    }
}
