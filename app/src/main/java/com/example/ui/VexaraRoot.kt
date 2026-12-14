package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.FuturisticGridBackdrop
import com.example.ui.components.VexaraTopDashboardBar
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.LiveCameraScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.ScreenShareScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoulScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TranscriptScreen
import com.example.ui.theme.BorderCyanGlow
import com.example.ui.theme.BorderVioletGlow
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.HudGlassPanel
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMutedIndigo
import com.example.ui.theme.TextStarlight

enum class VexaraDest(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
) {
    Chat("chat", "CHAT", Icons.Rounded.AutoAwesome, CyanCore),
    Transcript("transcript", "TRANSCRIPT", Icons.Rounded.GraphicEq, CyanCore),
    LiveCamera("camera", "LIVE CAMERA", Icons.Rounded.CameraAlt, NeonGreen),
    ScreenShare("screen_share", "SCREEN SHARE", Icons.Rounded.ScreenShare, NeonOrange),
    Tasks("tasks", "TASKS", Icons.Rounded.Checklist, NeonOrange),
    Memory("memory", "MEMORY", Icons.Rounded.Memory, NeonViolet),
    Soul("soul", "SOUL", Icons.Rounded.Psychology, NeonViolet),
    Settings("settings", "SETTINGS", Icons.Rounded.Settings, CyanCore);

    companion object {
        val all: List<VexaraDest> get() = entries
    }
}

@Composable
fun VexaraRoot(
    viewModel: VexaraViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: VexaraDest.Chat.route
    val snackbarHostState = remember { SnackbarHostState() }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissionsAndTts()
        if (granted) {
            viewModel.toggleMicrophone(hasAudioPermission = true)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissionsAndTts()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissionsAndTts()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndTts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTo(dest: VexaraDest) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BackHandler(enabled = currentRoute != VexaraDest.Chat.route) {
        navigateTo(VexaraDest.Chat)
    }

    fun handleMicTrigger() {
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudio) {
            viewModel.toggleMicrophone(hasAudioPermission = true)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun handleStartAiTrigger() {
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudio) {
            viewModel.startAiVoice(hasAudioPermission = true)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val visibleDestinations = remember(uiState.permissionStatus.cameraHardwareAvailable) {
        VexaraDest.all.filter { dest ->
            dest != VexaraDest.LiveCamera || uiState.permissionStatus.cameraHardwareAvailable
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        FuturisticGridBackdrop()

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding(),
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    HudPanelDockBar(
                        destinations = visibleDestinations,
                        currentRoute = currentRoute,
                        isScreenShareActive = uiState.screenShareState.isActive,
                        onSelect = ::navigateTo,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface.copy(alpha = 0.92f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        visibleDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = dest.accent,
                                    selectedTextColor = TextStarlight,
                                    indicatorColor = DeepViolet.copy(alpha = 0.45f),
                                    unselectedIconColor = TextMutedIndigo,
                                    unselectedTextColor = TextMutedIndigo,
                                ),
                                modifier = Modifier.testTag("rail_tab_${dest.route}"),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    VexaraTopDashboardBar(
                        apiKeyStatus = uiState.apiKeyStatus,
                        selectedModelId = uiState.settings.selectedModelId,
                        telemetry = uiState.telemetry,
                        voiceLanguageMode = uiState.settings.voiceLanguageMode,
                        continuousConversation = uiState.settings.continuousConversation,
                        isScreenShareActive = uiState.screenShareState.isActive,
                        onOpenSettings = { navigateTo(VexaraDest.Settings) },
                        modifier = Modifier.statusBarsPadding(),
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .imePadding(),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = VexaraDest.Chat.route,
                        ) {
                            composable(VexaraDest.Chat.route) {
                                ChatScreen(
                                    state = uiState,
                                    onInputChanged = viewModel::onInputTextChanged,
                                    onSendClick = { viewModel.sendTextMessage() },
                                    onQuickPromptClick = { prompt -> viewModel.sendTextMessage(prompt) },
                                    onStartAiClick = ::handleStartAiTrigger,
                                    onStopAiClick = viewModel::stopAiCompletely,
                                    onMicClick = ::handleMicTrigger,
                                    onStopSpeakingClick = viewModel::stopSpeaking,
                                    onContinuousToggle = viewModel::toggleContinuousConversation,
                                    onOpenSettings = { navigateTo(VexaraDest.Settings) },
                                    onSpeakMessage = viewModel::speakMessage,
                                    onConfirmAction = viewModel::confirmPendingAction,
                                    onDismissAction = viewModel::dismissPendingAction,
                                    onApproveMemory = viewModel::approvePendingMemory,
                                    onDismissMemory = viewModel::dismissPendingMemory,
                                    onClearVoiceError = viewModel::stopAiCompletely,
                                )
                            }
                            composable(VexaraDest.Transcript.route) {
                                TranscriptScreen(
                                    state = uiState,
                                    onStartAiClick = ::handleStartAiTrigger,
                                    onStopAiClick = viewModel::stopAiCompletely,
                                    onMicClick = ::handleMicTrigger,
                                    onSpeakMessage = viewModel::speakMessage,
                                )
                            }
                            composable(VexaraDest.LiveCamera.route) {
                                LiveCameraScreen(
                                    state = uiState,
                                    onRequestCameraPermission = {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    onCaptureAndAnalyze = viewModel::analyzeCameraFrame,
                                    onSpeakAnalysis = viewModel::speakMessage,
                                )
                            }
                            composable(VexaraDest.ScreenShare.route) {
                                ScreenShareScreen(
                                    state = uiState,
                                    onConsentResult = { code, data ->
                                        viewModel.onScreenShareConsentResult(context, code, data)
                                    },
                                    onStopScreenShare = { viewModel.stopScreenSharing(context) },
                                    onAnalyzeCurrentScreen = viewModel::analyzeCurrentScreenShare,
                                    onSpeakAnalysis = viewModel::speakMessage,
                                )
                            }
                            composable(VexaraDest.Tasks.route) {
                                TasksScreen(
                                    tasks = uiState.tasks,
                                    messages = uiState.messages,
                                    onToggleStep = viewModel::toggleTaskStep,
                                    onDeleteTask = viewModel::deleteTask,
                                    onCreateTask = viewModel::createManualTaskPlan,
                                )
                            }
                            composable(VexaraDest.Memory.route) {
                                MemoriesScreen(
                                    memories = uiState.memories,
                                    onSaveNewMemory = viewModel::saveCustomMemory,
                                    onUpdateMemory = viewModel::updateMemory,
                                    onDeleteMemory = viewModel::deleteMemory,
                                    onClearConversationHistory = viewModel::clearChatHistory,
                                )
                            }
                            composable(VexaraDest.Soul.route) {
                                SoulScreen(
                                    state = uiState,
                                    onSelectPersona = viewModel::setSoulPersona,
                                    onCreativityChange = viewModel::setResponseCreativity,
                                    onSaveSoulConfig = viewModel::saveSoulConfiguration,
                                )
                            }
                            composable(VexaraDest.Settings.route) {
                                SettingsScreen(
                                    state = uiState,
                                    onSaveApiKey = viewModel::saveApiKey,
                                    onDeleteApiKey = viewModel::clearApiKey,
                                    onVerifyModels = { viewModel.verifyApiKeyAndModels(forceRefresh = true) },
                                    onSelectModel = viewModel::selectModel,
                                    onVoiceLanguageChange = viewModel::setVoiceLanguageMode,
                                    onSpeechRateChange = viewModel::setSpeechRate,
                                    onSpeechPitchChange = viewModel::setSpeechPitch,
                                    onContinuousToggle = viewModel::toggleContinuousConversation,
                                    onAutoSpeakToggle = viewModel::setAutoSpeakReplies,
                                    onTestBanglaVoice = viewModel::testBanglaVoice,
                                    onOpenTtsSettings = viewModel::openAndroidTtsSettings,
                                    onOwnerNameSave = viewModel::setOwnerPreferredName,
                                    onClearHistory = viewModel::clearChatHistory,
                                    onClearMemories = viewModel::clearAllMemories,
                                    onOpenMemoriesTab = { navigateTo(VexaraDest.Memory) },
                                    onRequestAudioPermission = {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    onRequestCameraPermission = {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onOpenWriteSettingsPermission = viewModel::openWriteSettingsPermission,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudPanelDockBar(
    destinations: List<VexaraDest>,
    currentRoute: String,
    isScreenShareActive: Boolean,
    onSelect: (VexaraDest) -> Unit,
) {
    Surface(
        color = HudGlassPanel,
        border = BorderStroke(1.dp, BorderCyanGlow),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(destinations, key = { it.route }) { dest ->
                val selected = currentRoute == dest.route
                val activeDot = dest == VexaraDest.ScreenShare && isScreenShareActive
                Surface(
                    color = if (selected) dest.accent.copy(alpha = 0.22f) else ObsidianElevated.copy(alpha = 0.85f),
                    border = BorderStroke(
                        1.dp,
                        when {
                            selected -> dest.accent
                            activeDot -> NeonGreen
                            else -> BorderVioletGlow
                        },
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSelect(dest) }
                        .testTag("nav_tab_${dest.route}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = dest.label,
                            tint = if (selected) dest.accent else TextMutedIndigo,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) TextStarlight else TextMutedIndigo,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}
