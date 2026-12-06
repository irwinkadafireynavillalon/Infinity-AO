package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import com.example.service.KdfForegroundOrchestratorService
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.KdfRepositoryData
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.KdfViewModel
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var ttsEngine: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF070A12.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF070A12.toInt())
        )

        ttsEngine = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsEngine?.language = Locale("es", "MX")
            }
        }

        setContent {
            val kdfViewModel: KdfViewModel = viewModel()
            val uiState by kdfViewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current
            var showBootSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                kdfViewModel.initializePreferencesAndScan(context)
            }

            LaunchedEffect(uiState.pendingTtsText) {
                uiState.pendingTtsText?.let { textToRead ->
                    speakSpanishMx(textToRead)
                    kdfViewModel.clearPendingTts()
                }
            }

            MyApplicationTheme(kdfTheme = uiState.selectedTheme) {
                if (showBootSplash) {
                    InfinityAnimatedBootScreen(
                        uiState = uiState,
                        onBootFinished = { showBootSplash = false }
                    )
                } else {
                    KdfToolsAppScreen(
                        viewModel = kdfViewModel,
                        onSpeakText = ::speakSpanishMx
                    )
                }
            }
        }
    }

    private fun speakSpanishMx(text: String) {
        ttsEngine?.language = Locale("es", "MX")
        ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kdf_tts_${System.currentTimeMillis()}")
    }

    override fun onDestroy() {
        ttsEngine?.stop()
        ttsEngine?.shutdown()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KdfToolsAppScreen(
    viewModel: KdfViewModel,
    onSpeakText: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val kdfColors = LocalKdfColors.current

    var voiceRecognizedDraft by remember { mutableStateOf("") }

    // Universal File Selector (*/*) encoded to Base64
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.attachFileFromUri(context, uri)
        }
    }

    // Zero-permission Android Photo Picker for gallery images
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachFileFromUri(context, uri)
        }
    }

    // Native Speech-to-Text (es-MX) Launcher
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                voiceRecognizedDraft = spoken
            }
        }
    }

    fun launchSpeechRecognizerIntent() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla para dictar instrucción al Orquestador Infinity...")
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            scope.launch {
                snackbarHostState.showSnackbar("Reconocimiento de voz no disponible en este dispositivo.")
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeechRecognizerIntent()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Permiso de micrófono requerido para dictado por voz.")
            }
        }
    }

    val runCommandPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshEngineStatus(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Permiso Termux RUN_COMMAND concedido"
                else "Permiso RUN_COMMAND denegado; modo híbrido nativo activo"
            )
        }
    }

    BackHandler(enabled = uiState.selectedTab != 0) {
        viewModel.selectTab(0)
    }

    LaunchedEffect(uiState.lastToastMessage) {
        uiState.lastToastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    var showShareApkDialog by remember { mutableStateOf(false) }
    var showEnginesSheet by remember { mutableStateOf(false) }
    var showLiveSheet by remember { mutableStateOf(false) }
    var currentDestination by remember { mutableStateOf(InfinityDestination.CHAT) }
    var foregroundServiceActive by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (foregroundServiceActive) {
            runCatching {
                val svc = Intent(context, KdfForegroundOrchestratorService::class.java).apply {
                    putExtra(KdfForegroundOrchestratorService.EXTRA_URGENT_PRIORITY, uiState.hardwareState.cpuMulticoreUrgent)
                    putExtra(KdfForegroundOrchestratorService.EXTRA_PLAY_CHIME, false)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc)
                else context.startService(svc)
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && currentDestination != InfinityDestination.CHAT) {
        currentDestination = InfinityDestination.CHAT
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            InfinityNavigationDrawerContent(
                uiState = uiState,
                currentDestination = currentDestination,
                onCloseDrawer = { scope.launch { drawerState.close() } },
                onNewChat = {
                    viewModel.startNewChat(context)
                    currentDestination = InfinityDestination.CHAT
                },
                onSelectSession = { sessionId ->
                    viewModel.selectChatSession(sessionId)
                    currentDestination = InfinityDestination.CHAT
                },
                onSelectDestination = { dest ->
                    when (dest) {
                        InfinityDestination.ESTUDIOS -> {
                            currentDestination = InfinityDestination.CHAT
                            viewModel.refreshEngineStatus(context, "chat")
                            viewModel.askKdfDiagnosticAi(
                                context,
                                "Activa modo Tutor y aprendizaje paso a paso sobre arquitectura Android, Kotlin y orquestación Infinity.",
                                moduleId = "chat"
                            )
                        }
                        else -> {
                            val mappedModule = when (dest) {
                                InfinityDestination.STUDIO -> "studio"
                                InfinityDestination.TALLER -> "taller"
                                InfinityDestination.TERMINAL_LOCAL, InfinityDestination.TERMINAL_COMPARTIDA -> "terminal"
                                InfinityDestination.MEDIA -> "media"
                                InfinityDestination.SISTEMA -> "sistema"
                                InfinityDestination.DISPOSITIVO -> "dispositivo"
                                InfinityDestination.ARCHIVOS -> "archivos"
                                InfinityDestination.MEMORIA_RAG -> "memoria_rag"
                                InfinityDestination.MCP -> "mcp"
                                else -> "chat"
                            }
                            viewModel.refreshEngineStatus(context, mappedModule)
                            currentDestination = dest
                        }
                    }
                }
            )
        }
    ) {
        Scaffold(
            containerColor = InfBgDeep,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                InfinityTopBar(
                    currentDestination = currentDestination,
                    isServerOnline = uiState.isNetworkReachable,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onBackToChat = { currentDestination = InfinityDestination.CHAT },
                    onOpenConstructor = { currentDestination = InfinityDestination.STUDIO }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(InfBgDeep)
                    .padding(innerPadding)
            ) {
                when (currentDestination) {
                    InfinityDestination.CHAT -> InfinityChatScreen(
                        uiState = uiState,
                        voiceRecognizedDraft = voiceRecognizedDraft,
                        onConsumeVoiceDraft = { voiceRecognizedDraft = "" },
                        onSendMessage = { prompt -> viewModel.askKdfDiagnosticAi(context, prompt) },
                        onOpenFilePicker = { filePickerLauncher.launch("*/*") },
                        onOpenImagePicker = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearAttachedFile = viewModel::clearAttachedFile,
                        onStartVoiceInput = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                launchSpeechRecognizerIntent()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSpeakText = onSpeakText,
                        onCopyText = { text -> viewModel.copyChatMessage(context, text) },
                        onRetryMessage = { id -> viewModel.retryChatMessage(context, id) },
                        onRunSuggestedCommand = { cmd -> viewModel.executeCustomCommand(cmd) },
                        onOpenEnginesSheet = { showEnginesSheet = true },
                        onOpenTerminalShortcut = {
                            viewModel.refreshEngineStatus(context, "terminal")
                            currentDestination = InfinityDestination.TERMINAL_LOCAL
                        },
                        onOpenPermissionsShortcut = {
                            viewModel.refreshEngineStatus(context, "chat")
                            currentDestination = InfinityDestination.SEGURIDAD
                        },
                        onOpenLiveShortcut = { showLiveSheet = true },
                        onCancelInference = { viewModel.cancelActiveAiTurn(context) }
                    )

                    InfinityDestination.STUDIO -> InfinityStudioView(
                        uiState = uiState,
                        onSelectScript = viewModel::selectScriptForViewer,
                        onSaveScript = viewModel::saveEditedScript,
                        onRunScript = viewModel::executeScriptModule,
                        onCompileApk = { fileName -> viewModel.compileApkInTermux(context, fileName) },
                        onExportZip = { viewModel.exportKdfToolZip(context) },
                        onImportZip = { filePickerLauncher.launch("*/*") },
                        onOpenIntegratedTerminal = { currentDestination = InfinityDestination.TERMINAL_LOCAL },
                        onOpenFiles = { currentDestination = InfinityDestination.ARCHIVOS },
                        onToggleAutoTts = { enabled -> viewModel.toggleAutoTts(context, enabled) },
                        onTestTts = onSpeakText,
                        onStartVoiceInput = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                launchSpeechRecognizerIntent()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onAttachFile = { filePickerLauncher.launch("*/*") },
                        onClearAttachedFile = viewModel::clearAttachedFile,
                        onAskOrchestrator = { prompt ->
                            viewModel.askKdfDiagnosticAi(context, prompt, moduleId = "studio")
                            currentDestination = InfinityDestination.CHAT
                        }
                    )

                    InfinityDestination.PORTAL_ADMIN -> InfinityPortalAdminView(
                        uiState = uiState,
                        onSyncAccounts = viewModel::syncFunc4Accounts,
                        onGenerateFolio = viewModel::generateFunc1UsbDiagnostic,
                        onConfirmPayment = viewModel::confirmFunc1Payment
                    )

                    InfinityDestination.TALLER -> InfinityTallerView(
                        uiState = uiState,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectFunc3Operation = viewModel::selectFunc3Operation,
                        onExecuteFunc3 = viewModel::executeFunc3UsbRepair,
                        onTriggerOperation = viewModel::openOperationModal,
                        onGenerateFolio = viewModel::generateFunc1UsbDiagnostic,
                        onQuickWirelessConnect = { ip ->
                            viewModel.executeQuickLabAction(
                                "SmartTV Wi-Fi",
                                "wireless_adb_tv_wear",
                                "adb connect $ip && ./scripts/tv_debloat_optimize.sh"
                            )
                        }
                    )

                    InfinityDestination.SISTEMA -> InfinitySystemDashboardView(
                        uiState = uiState,
                        onAutoScan = { viewModel.autoDetectMultiLinkEndpoint(context) },
                        onFetchMetrics = viewModel::fetchObservabilityMetrics,
                        onSelectLocalModel = { modelId -> viewModel.setActiveLocalAiModel(context, modelId) },
                        onOpenShareApk = { showShareApkDialog = true },
                        onRequestTermuxPermission = {
                            runCommandPermissionLauncher.launch("com.termux.permission.RUN_COMMAND")
                        },
                        onRefreshEngineStatus = {
                            viewModel.refreshEngineStatus(context, "sistema")
                        },
                        onUpdateHardware = { gpu, cpu, npu, msaa, gov ->
                            viewModel.updateHardwareSettings(context, gpu, cpu, npu, msaa, gov)
                        }
                    )

                    InfinityDestination.DISPOSITIVO -> InfinityDeviceSystemView(
                        onRunShellCommand = viewModel::executeCustomCommand,
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )

                    InfinityDestination.SEGURIDAD -> InfinitySecurityView(
                        uiState = uiState,
                        onVerifyDns = viewModel::verifyFunc5AndAdGuardDns,
                        onEnableSafeMode = viewModel::executeSafeMode,
                        onVerifyPermissions = viewModel::runPermissionsPreFlightCheck
                    )

                    InfinityDestination.MEDIA -> InfinityMediaView(
                        uiState = uiState,
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onSendMediaPromptToOrchestrator = { prompt ->
                            viewModel.askKdfDiagnosticAi(context, prompt, moduleId = "media")
                            currentDestination = InfinityDestination.CHAT
                        }
                    )

                    InfinityDestination.MEMORIA_RAG -> InfinitySupabaseMemoryView(
                        uiState = uiState,
                        onSearchVectors = viewModel::searchRagVectorDb
                    )

                    InfinityDestination.MCP -> InfinityMcpCatalogView(
                        uiState = uiState,
                        onSelectAgent = viewModel::selectAncAgent,
                        onTriggerRelay = viewModel::triggerAncRelayEvent,
                        onFetchBitacora = viewModel::fetchRelayBitacora
                    )

                    InfinityDestination.TERMINAL_LOCAL -> InfinityTerminalView(
                        uiState = uiState,
                        isSharedMode = false,
                        onExecuteCustomCommand = viewModel::executeCustomCommand,
                        onExecuteCloudShell = viewModel::executeCloudShellCommand,
                        onPrepareTermuxPreset = { cmd ->
                            viewModel.prepareTerminalPresetCommand(context, cmd, executeViaTermux = true)
                        }
                    )

                    InfinityDestination.TERMINAL_COMPARTIDA -> InfinityTerminalView(
                        uiState = uiState,
                        isSharedMode = true,
                        onExecuteCustomCommand = viewModel::executeCustomCommand,
                        onExecuteCloudShell = viewModel::executeCloudShellCommand,
                        onPrepareTermuxPreset = { cmd ->
                            viewModel.prepareTerminalPresetCommand(context, cmd, executeViaTermux = true)
                        }
                    )

                    InfinityDestination.ARCHIVOS -> InfinityArchivosView(
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )

                    InfinityDestination.ESTUDIOS -> InfinityChatScreen(
                        uiState = uiState,
                        voiceRecognizedDraft = voiceRecognizedDraft,
                        onConsumeVoiceDraft = { voiceRecognizedDraft = "" },
                        onSendMessage = { prompt -> viewModel.askKdfDiagnosticAi(context, prompt) },
                        onOpenFilePicker = { filePickerLauncher.launch("*/*") },
                        onOpenImagePicker = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearAttachedFile = viewModel::clearAttachedFile,
                        onStartVoiceInput = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                launchSpeechRecognizerIntent()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSpeakText = onSpeakText,
                        onCopyText = { text -> viewModel.copyChatMessage(context, text) },
                        onRetryMessage = { id -> viewModel.retryChatMessage(context, id) },
                        onRunSuggestedCommand = { cmd -> viewModel.executeCustomCommand(cmd) },
                        onOpenEnginesSheet = { showEnginesSheet = true },
                        onOpenTerminalShortcut = {
                            viewModel.refreshEngineStatus(context, "terminal")
                            currentDestination = InfinityDestination.TERMINAL_LOCAL
                        },
                        onOpenPermissionsShortcut = {
                            viewModel.refreshEngineStatus(context, "chat")
                            currentDestination = InfinityDestination.SEGURIDAD
                        },
                        onOpenLiveShortcut = { showLiveSheet = true },
                        onCancelInference = { viewModel.cancelActiveAiTurn(context) }
                    )

                    InfinityDestination.SETTINGS -> InfinitySettingsScreen(
                        uiState = uiState,
                        foregroundServiceActive = foregroundServiceActive,
                        onToggleForegroundService = { foregroundServiceActive = it },
                        onSelectTheme = { theme -> viewModel.selectTheme(context, theme) },
                        onSelectLocalModel = { modelId -> viewModel.setActiveLocalAiModel(context, modelId) },
                        onUpdateSettings = viewModel::updateOrchestratorSettings,
                        onToggleAutoTts = { enabled -> viewModel.toggleAutoTts(context, enabled) },
                        onUpdateFloatingDock = { enabled, sizeDp, alpha ->
                            viewModel.updateFloatingDockPrefs(context, enabled, sizeDp, alpha)
                        },
                        onToggleSoundEffects = { enabled ->
                            viewModel.toggleSoundEffects(context, enabled)
                        },
                        onVerifyDnsAndServer = viewModel::verifyFunc5AndAdGuardDns,
                        onOpenNetworkConfig = { viewModel.toggleNetworkConfigModal(true) },
                        onOpenShareApk = { showShareApkDialog = true },
                        onVerifyPermissions = viewModel::runPermissionsPreFlightCheck,
                        onOpenModulesTools = { currentDestination = InfinityDestination.TALLER },
                        onOpenMcpCatalog = { currentDestination = InfinityDestination.MCP },
                        onRunCapabilityAuditPrompt = {
                            currentDestination = InfinityDestination.CHAT
                            viewModel.askKdfDiagnosticAi(
                                context,
                                "¿Qué le falta a Infinity? Analiza capacidades reales, servidor propio, memoria Supabase pgvector y muestra recomendaciones.",
                                moduleId = "sistema"
                            )
                        }
                    )
                }

                if (uiState.floatingDockEnabled && currentDestination != InfinityDestination.CHAT) {
                    InfinityFloatingLiveDock(
                        sizeDp = uiState.floatingDockSizeDp,
                        alpha = uiState.floatingDockAlpha,
                        onClick = { showLiveSheet = true },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 16.dp, bottom = 84.dp)
                    )
                }

                if (showEnginesSheet) {
                    val selectedEngine = InfinityIntegratedEngine.entries.find {
                        it.id == uiState.selectedIntegratedEngineId
                    } ?: InfinityIntegratedEngine.GEMINI_AI
                    InfinityIntegratedEnginesSheet(
                        uiState = uiState,
                        selectedEngine = selectedEngine,
                        onSelectEngine = { engine ->
                            viewModel.selectIntegratedEngine(context, engine.id)
                        },
                        onSetupGemma3InTerminal = {
                            viewModel.selectIntegratedEngine(context, "gemma-3-270m")
                            viewModel.prepareTerminalPresetCommand(
                                context,
                                "pkg install -y python git clang cmake curl && infinity setup-gemma3 --model gemma-3-270m --endpoint https://infinity.core.local/gemma3",
                                executeViaTermux = true
                            )
                            currentDestination = InfinityDestination.TERMINAL_LOCAL
                        },
                        onLaunchAntigravityInTerminal = {
                            viewModel.selectIntegratedEngine(context, "antigravity_cli")
                            viewModel.prepareTerminalPresetCommand(
                                context,
                                "infinity antigravity --hybrid --sync-memory supabase",
                                executeViaTermux = true
                            )
                            currentDestination = InfinityDestination.TERMINAL_LOCAL
                        },
                        onDismiss = { showEnginesSheet = false }
                    )
                }

                if (showLiveSheet) {
                    InfinityLiveVoiceSheet(
                        uiState = uiState,
                        onStartVoiceCapture = {
                            showLiveSheet = false
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                launchSpeechRecognizerIntent()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSendLivePrompt = { livePrompt ->
                            showLiveSheet = false
                            viewModel.askKdfDiagnosticAi(context, livePrompt, moduleId = "chat")
                            currentDestination = InfinityDestination.CHAT
                        },
                        onSpeakLastResponse = onSpeakText,
                        onDismiss = { showLiveSheet = false }
                    )
                }

                if (showShareApkDialog) {
                    KdfShareApkDialog(
                        onDismiss = { showShareApkDialog = false },
                        onShowMessage = { msg ->
                            scope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        }
                    )
                }

                if (uiState.showThemeSelectorModal) {
                    KdfThemeSelectorDialog(
                        currentTheme = uiState.selectedTheme,
                        onSelectTheme = { theme -> viewModel.selectTheme(context, theme) },
                        onDismiss = { viewModel.toggleThemeSelector(false) }
                    )
                }

                if (uiState.showNetworkConfigModal) {
                    KdfNetworkConfigDialog(
                        activeUrl = uiState.activeNetworkUrl,
                        customUrl = uiState.customEndpointUrl,
                        isScanning = uiState.isScanningNetwork,
                        onSelectEndpoint = { url, label, custom ->
                            viewModel.selectNetworkEndpoint(context, url, label, custom)
                        },
                        onAutoScan = { viewModel.autoDetectMultiLinkEndpoint(context) },
                        onDismiss = { viewModel.toggleNetworkConfigModal(false) }
                    )
                }

                uiState.activeModalOperation?.let { modalOp ->
                    OperationActionModal(
                        operation = modalOp,
                        detectedPackages = uiState.detectedPackages,
                        telemetry = uiState.deviceTelemetry,
                        onDismiss = viewModel::dismissOperationModal,
                        onExecuteAppBlocker = viewModel::executeAppBlocker,
                        onExecuteMemCleaner = { wipe, dalvik ->
                            viewModel.executeMemoryCleaner(context, wipe, dalvik)
                        },
                        onExecuteBootloaderUnlock = viewModel::executeBootloaderUnlock,
                        onExecuteEdlFlasher = viewModel::executeEdlFlasher
                    )
                }
            }
        }
    }
}

