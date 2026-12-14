package com.example

import com.example.agent.AndroidPhoneAgent
import com.example.agent.PhoneActionType
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.GeminiContentDto
import com.example.data.remote.GeminiException
import com.example.data.remote.GeminiPartDto
import com.example.domain.parser.AssistantTurnParser
import com.example.security.SensitiveDataFilter
import com.example.voice.BanglaSentenceChunker
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VexaraCoreTests {

    @Test
    fun `sensitive data filter detects secrets and spares normal memories`() {
        assertTrue(SensitiveDataFilter.looksLikeApiKeySubmission("AIzaSyA1234567890abcdefGHIJKLmnopqr"))
        assertTrue(SensitiveDataFilter.containsSensitiveSecret("My password is secret123"))
        assertTrue(SensitiveDataFilter.containsSensitiveSecret("OTP is 482910"))
        assertFalse(SensitiveDataFilter.containsSensitiveSecret("Numan boss likes Bengali sci-fi books."))
    }

    @Test
    fun `bangla sentence chunker preserves full content across sentences and long lines`() {
        val longText = "নমস্কার Numan boss। আজকের আবহাওয়া চমৎকার! " +
            "আমি আপনার সব কাজ গুছিয়ে দিতে প্রস্তুত আছি এবং কোনো উত্তর অর্ধেক রেখে থামব না। " +
            "Let us also test **markdown** cleanup and https://example.com link handling."
        val chunks = BanglaSentenceChunker.chunk(longText, maxChunkChars = 60)

        assertTrue(chunks.size >= 3)
        assertTrue(chunks.all { it.length <= 60 })
        assertTrue(BanglaSentenceChunker.containsBengaliScript(chunks.first()))
        assertFalse(chunks.joinToString(" ").contains("**"))
    }

    @Test
    fun `assistant turn parser decodes valid json and blocks unknown phone actions`() {
        val validJson = """
            ```json
            {
              "reply": "অবশ্যই Numan boss, আমি ৭টার অ্যালার্ম সেট করে দিচ্ছি।",
              "speakText": "অবশ্যই Numan boss, ৭টার অ্যালার্ম সেট করে দিচ্ছি।",
              "memorySuggestion": {
                "title": "Wake Up Time",
                "content": "Usually wakes up at 7:00 AM",
                "category": "HABIT"
              },
              "taskPlan": null,
              "phoneAction": {
                "type": "SET_ALARM",
                "target": "Morning Wakeup",
                "value": "07:00",
                "requiresConfirmation": true,
                "summary": "Set morning alarm for 07:00"
              }
            }
            ```
        """.trimIndent()

        val parsed = AssistantTurnParser.parse(validJson)
        assertTrue(parsed.reply.contains("Numan boss"))
        assertNotNull(parsed.memorySuggestion)
        assertEquals(PhoneActionType.SET_ALARM, parsed.phoneAction?.type)

        val disallowedJson = """
            {
              "reply": "Done",
              "phoneAction": {
                "type": "RUN_SHELL_COMMAND",
                "target": "rm -rf /"
              }
            }
        """.trimIndent()
        val parsedDisallowed = AssistantTurnParser.parse(disallowedJson)
        assertNull(parsedDisallowed.phoneAction)

        val plainFallback = AssistantTurnParser.parse("Simple plain response without JSON")
        assertEquals("Simple plain response without JSON", plainFallback.reply)
    }

    @Test
    fun `alarm and timer parsers handle 12h and duration formats`() {
        assertEquals(19 to 30, AndroidPhoneAgent.parseHourMinute("7:30 PM"))
        assertEquals(0 to 15, AndroidPhoneAgent.parseHourMinute("12:15 am"))
        assertEquals(300, AndroidPhoneAgent.parseDurationSeconds("5 minutes"))
        assertEquals(7200, AndroidPhoneAgent.parseDurationSeconds("2 ঘণ্টা"))
    }

    @Test
    fun `gemini client verifies models and fails over on 429 rate limit`() = runBlocking {
        val modelsJson = """
            {
              "models": [
                {
                  "name": "models/gemini-2.5-pro",
                  "displayName": "Gemini 2.5 Pro",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/gemini-2.5-flash",
                  "displayName": "Gemini 2.5 Flash",
                  "supportedGenerationMethods": ["generateContent"]
                }
              ]
            }
        """.trimIndent()

        val generateSuccessJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": "{\"reply\":\"হ্যালো Numan boss!\"}" }
                    ]
                  },
                  "finishReason": "STOP"
                }
              ]
            }
        """.trimIndent()

        val interceptor = Interceptor { chain ->
            val url = chain.request().url.toString()
            val (code, body) = when {
                url.contains("/models?") -> 200 to modelsJson
                url.contains("gemini-2.5-pro:generateContent") ->
                    429 to """{"error":{"code":429,"message":"Quota exceeded"}}"""
                url.contains("gemini-2.5-flash:generateContent") ->
                    200 to generateSuccessJson
                else -> 404 to """{"error":{"code":404,"message":"Not found"}}"""
            }
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("OK")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }

        val client = GeminiApiClient(
            httpClient = OkHttpClient.Builder().addInterceptor(interceptor).build(),
        )
        val (text, resolution) = client.generateContent(
            apiKey = "AIzaSyTestKeyForUnitTesting1234567890",
            preferredModelId = "gemini-2.5-pro",
            systemInstruction = "System",
            contents = listOf(GeminiContentDto(role = "user", parts = listOf(GeminiPartDto("Hi")))),
        )

        assertTrue(text.contains("Numan boss"))
        assertEquals("gemini-2.5-flash", resolution.activeModelId)
        assertTrue(resolution.fallbackApplied)
    }

    @Test
    fun `gemini client maps 401 unauthorized to InvalidApiKey`() = runBlocking {
        val interceptor = Interceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(401)
                .message("Unauthorized")
                .body("""{"error":{"code":401,"message":"API key not valid"}}""".toResponseBody("application/json".toMediaType()))
                .build()
        }
        val client = GeminiApiClient(
            httpClient = OkHttpClient.Builder().addInterceptor(interceptor).build(),
        )

        var caughtInvalid = false
        try {
            client.verifyAvailableModels("AIzaSyInvalidKey12345678901234567890")
        } catch (_: GeminiException.InvalidApiKey) {
            caughtInvalid = true
        }
        assertTrue(caughtInvalid)
    }

    @Test
    fun `bangla phonetic transliterator converts Bengali script for fallback TTS`() {
        val phonetic = com.example.voice.BanglaSentenceChunker
            .transliterateBanglaToPhoneticLatin("নমস্কার Numan boss।")
        assertFalse(com.example.voice.BanglaSentenceChunker.containsBengaliScript(phonetic))
        assertTrue(phonetic.contains("Numan boss"))
        assertTrue(phonetic.contains("n"))
    }

    @Test
    fun `orchestrator builds strictly alternating user and model Gemini turns`() {
        val history = listOf(
            com.example.domain.model.ChatMessage(1, com.example.domain.model.MessageRole.ASSISTANT, "Welcome", 1L),
            com.example.domain.model.ChatMessage(2, com.example.domain.model.MessageRole.USER, "Hello", 2L),
            com.example.domain.model.ChatMessage(3, com.example.domain.model.MessageRole.ASSISTANT, "Hi Numan boss", 3L),
            com.example.domain.model.ChatMessage(4, com.example.domain.model.MessageRole.ASSISTANT, "✅ Action done", 4L),
            com.example.domain.model.ChatMessage(5, com.example.domain.model.MessageRole.USER, "ধন্যবাদ", 5L),
        )
        val contents = com.example.domain.VexaraOrchestrator.buildAlternatingContents(history, "ধন্যবাদ")
        assertEquals(listOf("user", "model", "user"), contents.map { it.role })
        assertTrue(contents[1].parts.first().text!!.contains("Action done"))
    }

    @Test
    fun `gemini client retries without responseMimeType when model rejects JSON mode with 400`() = runBlocking {
        var sawPlainTextRetry = false
        val interceptor = Interceptor { chain ->
            val url = chain.request().url.toString()
            if (url.contains("/models?")) {
                return@Interceptor Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(
                        """{"models":[{"name":"models/gemini-2.5-flash","supportedGenerationMethods":["generateContent"]}]}"""
                            .toResponseBody("application/json".toMediaType())
                    )
                    .build()
            }
            val buffer = okio.Buffer()
            chain.request().body?.writeTo(buffer)
            val reqJson = buffer.readUtf8()
            if (reqJson.contains("application/json")) {
                return@Interceptor Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(400)
                    .message("Bad Request")
                    .body(
                        """{"error":{"code":400,"message":"JSON mode is not enabled for this model"}}"""
                            .toResponseBody("application/json".toMediaType())
                    )
                    .build()
            }
            sawPlainTextRetry = true
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(
                    """{"candidates":[{"content":{"parts":[{"text":"আমি ভালো আছি Numan boss!"}]}}]}"""
                        .toResponseBody("application/json".toMediaType())
                )
                .build()
        }

        val client = GeminiApiClient(
            httpClient = OkHttpClient.Builder().addInterceptor(interceptor).build(),
        )
        val (text, _) = client.generateContent(
            apiKey = "AIzaSyTestKeyForUnitTesting1234567890",
            preferredModelId = "gemini-2.5-flash",
            systemInstruction = "System",
            contents = listOf(GeminiContentDto(role = "user", parts = listOf(GeminiPartDto("কেমন আছো?")))),
        )
        assertTrue(sawPlainTextRetry)
        assertTrue(text.contains("Numan boss"))
    }

    @Test
    fun `gemini part dto omits inlineData when null and serializes when present`() {
        val moshi = GeminiApiClient.defaultMoshi()
        val adapter = moshi.adapter(GeminiPartDto::class.java)

        val textOnly = adapter.toJson(GeminiPartDto(text = "Hello Numan boss"))
        assertFalse(textOnly.contains("inlineData"))
        assertTrue(textOnly.contains("Hello Numan boss"))

        val visionPart = adapter.toJson(
            GeminiPartDto(
                inlineData = com.example.data.remote.GeminiInlineDataDto(
                    mimeType = "image/jpeg",
                    data = "AQID",
                )
            )
        )
        assertTrue(visionPart.contains("inlineData"))
        assertTrue(visionPart.contains("image/jpeg"))
        assertTrue(visionPart.contains("AQID"))
    }

    @Test
    fun `screen share session manager transitions cleanly and stops immediately`() {
        val manager = com.example.media.ScreenShareSessionManager()
        assertFalse(manager.state.value.isActive)

        var stoppedCallbackInvoked = false
        manager.markSessionActive(
            width = 720,
            height = 1280,
            onGrabFrame = { byteArrayOf(1, 2, 3) },
            onStopRequested = { stoppedCallbackInvoked = true },
        )
        assertTrue(manager.state.value.isActive)
        assertEquals(720, manager.state.value.captureWidth)

        val frame = manager.captureCurrentFrameJpeg()
        assertNotNull(frame)
        assertEquals(3, frame!!.size)

        manager.requestStop()
        assertTrue(stoppedCallbackInvoked)
        assertFalse(manager.state.value.isActive)
    }

    @Test
    fun `soul prompt config includes persona and custom directive`() {
        val prompt = com.example.config.VexaraPromptConfig.buildSystemInstruction(
            ownerName = "Numan boss",
            voiceLanguageMode = com.example.domain.model.VoiceLanguageMode.BANGLA_PRIMARY,
            relevantMemories = emptyList(),
            deviceSummary = "Battery: 90%",
            installedAppsSample = listOf("YouTube"),
            soulPersona = com.example.domain.model.SoulPersona.MENTOR,
            customSoulDirective = "Always summarize study notes in bullet points.",
        )
        assertTrue(prompt.contains("VEXARA (ভেক্সারা), version 3.0"))
        assertTrue(prompt.contains("Deep Mentor"))
        assertTrue(prompt.contains("Always summarize study notes in bullet points."))
    }
}
