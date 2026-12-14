package com.example

import android.content.Context
import com.example.agent.AndroidPhoneAgent
import com.example.data.local.db.VexaraDatabase
import com.example.data.local.repository.ChatHistoryRepository
import com.example.data.local.repository.MemoryRepository
import com.example.data.local.repository.TaskRepository
import com.example.data.local.settings.SettingsRepository
import com.example.data.remote.GeminiApiClient
import com.example.domain.VexaraOrchestrator
import com.example.media.ScreenShareSessionManager
import com.example.security.SecureApiKeyStore
import com.example.voice.BanglaSpeechRecognizerManager
import com.example.voice.BanglaTtsManager
import com.example.voice.VoiceConversationController

class VexaraContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: VexaraDatabase by lazy { VexaraDatabase.getInstance(appContext) }
    val apiKeyStore: SecureApiKeyStore by lazy { SecureApiKeyStore(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val chatRepository: ChatHistoryRepository by lazy { ChatHistoryRepository(database.chatDao()) }
    val memoryRepository: MemoryRepository by lazy { MemoryRepository(database.memoryDao()) }
    val taskRepository: TaskRepository by lazy { TaskRepository(database.taskDao()) }

    val geminiApiClient: GeminiApiClient by lazy { GeminiApiClient() }
    val phoneAgent: AndroidPhoneAgent by lazy { AndroidPhoneAgent(appContext) }
    val screenShareSessionManager: ScreenShareSessionManager by lazy { ScreenShareSessionManager() }

    val speechRecognizerManager: BanglaSpeechRecognizerManager by lazy {
        BanglaSpeechRecognizerManager(appContext)
    }
    val ttsManager: BanglaTtsManager by lazy { BanglaTtsManager(appContext) }
    val voiceController: VoiceConversationController by lazy {
        VoiceConversationController(speechRecognizerManager, ttsManager)
    }

    val orchestrator: VexaraOrchestrator by lazy {
        VexaraOrchestrator(
            apiKeyStore = apiKeyStore,
            geminiApiClient = geminiApiClient,
            chatRepository = chatRepository,
            memoryRepository = memoryRepository,
            taskRepository = taskRepository,
            settingsRepository = settingsRepository,
            phoneAgent = phoneAgent,
        )
    }
}
