package com.example.data

import android.content.Context
import com.example.engine.TermuxCommandBridge
import com.example.engine.TermuxDiagnostics
import com.example.engine.TermuxExecResult
import com.example.model.*
import com.example.orchestrator.InfinityModuleContract
import com.example.orchestrator.InfinityModuleRegistry
import com.example.orchestrator.InfinityOrchestrator
import com.example.orchestrator.OrchestratedTurnResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject

data class InfinityEngineSnapshot(
    val activeModule: InfinityModuleContract = InfinityModuleRegistry.getContract("chat"),
    val activeModelId: String = "gemma-2-2b",
    val termuxDiagnostics: TermuxDiagnostics = TermuxDiagnostics(
        state = com.example.engine.TermuxBridgeState.TERMUX_NOT_INSTALLED,
        isTermuxInstalled = false,
        hasRunCommandPermission = false,
        statusMessage = "Inicializando puente Infinity...",
        setupRequirementHint = "allow-external-apps=true + RUN_COMMAND"
    ),
    val supabaseStatus: String = InfinityOrchestrator.SupabaseVectorMemory.statusLabel(),
    val activeRequestsCount: Int = 0,
    val lastExecutionSource: String = "Orquestador Híbrido"
)

data class InfinityConsultResult(
    val requestId: String,
    val moduleContract: InfinityModuleContract,
    val orchestrated: OrchestratedTurnResult,
    val termuxExecResult: TermuxExecResult?
)

/**
 * Capa única de contrato entre la UI/ViewModel de Android y el ecosistema Infinity:
 * - Gestiona estado del motor (Termux RUN_COMMAND, módulo activo, modelo persistido y Supabase).
 * - Lista modelos locales/especializados compatibles (sin Llama).
 * - Persiste conversaciones y modelo seleccionado en almacenamiento local.
 * - Ejecuta consultas correlacionadas a través de InfinityModuleRegistry + TermuxCommandBridge + InfinityOrchestrator.
 */
object InfinityRepository {

    private const val PREFS_NAME = "kdf_tools_prefs"
    private const val KEY_ACTIVE_MODEL = "active_local_ai_model"
    private const val KEY_CHAT_HISTORY = "chat_history_json"

    private val _engineSnapshot = MutableStateFlow(InfinityEngineSnapshot())
    val engineSnapshot: StateFlow<InfinityEngineSnapshot> = _engineSnapshot.asStateFlow()

    fun refreshEngineStatus(
        context: Context,
        activeModuleId: String = _engineSnapshot.value.activeModule.id,
        activeModelId: String = _engineSnapshot.value.activeModelId
    ): InfinityEngineSnapshot {
        val termuxDiag = TermuxCommandBridge.inspectDiagnostics(context)
        val contract = InfinityModuleRegistry.getContract(activeModuleId)
        val snapshot = _engineSnapshot.value.copy(
            activeModule = contract,
            activeModelId = activeModelId,
            termuxDiagnostics = termuxDiag,
            supabaseStatus = InfinityOrchestrator.SupabaseVectorMemory.statusLabel(),
            activeRequestsCount = TermuxCommandBridge.activePendingCount()
        )
        _engineSnapshot.value = snapshot
        return snapshot
    }

    fun listCompatibleModels(moduleId: String? = null): List<LocalAiModelInfo> {
        val allModels = KdfRepositoryData.localAiModels
        if (moduleId.isNullOrBlank()) return allModels
        val contract = InfinityModuleRegistry.getContract(moduleId)
        val preferred = allModels.filter { it.id in contract.compatibleModels }
        val remaining = allModels.filterNot { it.id in contract.compatibleModels }
        return preferred + remaining
    }

    fun loadPersistedModelId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACTIVE_MODEL, "gemma-2-2b") ?: "gemma-2-2b"
        return if (raw.contains("llama", ignoreCase = true) || raw.contains("ollama", ignoreCase = true)) {
            "gemma-2-2b"
        } else {
            raw
        }
    }

    fun persistActiveModel(context: Context, modelId: String) {
        val safeId = if (modelId.contains("llama", ignoreCase = true) || modelId.contains("ollama", ignoreCase = true)) {
            "gemma-2-2b"
        } else {
            modelId
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_MODEL, safeId)
            .apply()
        refreshEngineStatus(context, activeModelId = safeId)
    }

    fun persistConversationHistory(context: Context, exchanges: List<AiDiagnosticExchange>) {
        val arr = JSONArray()
        exchanges.take(30).forEach { ex ->
            arr.put(
                JSONObject().apply {
                    put("id", ex.id)
                    put("userPrompt", ex.userPrompt)
                    put("aiResponse", ex.aiResponse)
                    put("suggestedCommand", ex.suggestedCommand)
                    put("timestamp", ex.timestamp)
                    put("attachedFileName", ex.attachedFileName ?: "")
                    put("attachedImagePath", ex.attachedImagePath ?: "")
                    put("endpointUsed", ex.endpointUsed)
                    put("status", ex.status.name)
                    put("errorMessage", ex.errorMessage ?: "")
                    put("latencyMs", ex.latencyMs)
                    put("agentId", ex.agentId)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CHAT_HISTORY, arr.toString())
            .apply()
    }

    fun loadConversationHistory(context: Context): List<AiDiagnosticExchange> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CHAT_HISTORY, null)
            ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<AiDiagnosticExchange>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val statusStr = obj.optString("status", ChatMessageStatus.DELIVERED.name)
                val status = runCatching { ChatMessageStatus.valueOf(statusStr) }
                    .getOrDefault(ChatMessageStatus.DELIVERED)
                list.add(
                    AiDiagnosticExchange(
                        id = obj.optLong("id", System.currentTimeMillis() - i),
                        userPrompt = obj.optString("userPrompt"),
                        aiResponse = obj.optString("aiResponse"),
                        suggestedCommand = obj.optString("suggestedCommand"),
                        timestamp = obj.optString("timestamp"),
                        attachedFileName = obj.optString("attachedFileName").takeIf { it.isNotBlank() },
                        attachedImagePath = obj.optString("attachedImagePath").takeIf { it.isNotBlank() },
                        endpointUsed = obj.optString("endpointUsed"),
                        status = status,
                        errorMessage = obj.optString("errorMessage").takeIf { it.isNotBlank() },
                        latencyMs = obj.optLong("latencyMs", 0L),
                        agentId = obj.optString("agentId", "claude_arch")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun askInfinity(
        context: Context,
        httpClient: OkHttpClient,
        activeServerUrl: String,
        currentScreenModuleId: String,
        prompt: String,
        activeLocalModelId: String,
        selectedAgent: AncRelayAgent,
        history: List<AiDiagnosticExchange>,
        attachment: AttachedFilePayload?,
        brandContext: String,
        processorContext: String,
        categoryName: String,
        onTermuxRequestAssigned: (String) -> Unit
    ): InfinityConsultResult {
        val moduleContract = InfinityModuleRegistry.resolveModuleForPrompt(prompt, currentScreenModuleId)
        val diag = TermuxCommandBridge.inspectDiagnostics(context)

        // Paso A: Intentar puente CLI correlacionado en Termux si está disponible y autorizado
        var termuxResult: TermuxExecResult? = null
        if (diag.state == com.example.engine.TermuxBridgeState.READY) {
            val sanitizedPrompt = prompt.replace("\"", "\\\"").take(400)
            val attachmentFlag = when {
                attachment == null -> ""
                attachment.isImage -> " --image \"${attachment.name.replace("\"", "\\\"")}\" --mime \"${attachment.mimeType}\""
                else -> " --attachment \"${attachment.name.replace("\"", "\\\"")}\""
            }
            val cliCmd = "infinity ${moduleContract.cliSubcommand} --model $activeLocalModelId$attachmentFlag --prompt \"$sanitizedPrompt\""
            termuxResult = TermuxCommandBridge.executeCorrelatedCommand(
                context = context,
                shellCommand = cliCmd,
                timeoutMs = 3000L,
                onRequestAssigned = onTermuxRequestAssigned
            )
        }

        // Paso B: Orquestación AINEK + Supabase Vector DB + síntesis del contrato de módulo
        val cachedModuleContext = InfinityModuleRegistry.getModuleCache(moduleContract.id)
        val enrichedPrompt = if (termuxResult != null && termuxResult.succeeded) {
            termuxResult.stdout
        } else {
            prompt
        }

        val orchestrated = InfinityOrchestrator.orchestrateTurn(
            httpClient = httpClient,
            activeServerUrl = activeServerUrl,
            prompt = if (termuxResult?.succeeded == true) "$prompt\n[Salida Termux CLI]: ${termuxResult.stdout}" else prompt,
            activeLocalModelId = activeLocalModelId,
            selectedAgent = selectedAgent,
            history = history,
            attachment = attachment,
            brandContext = brandContext,
            processorContext = processorContext,
            categoryName = categoryName
        )

        val finalReply = when {
            termuxResult?.succeeded == true ->
                "[${moduleContract.name} • Termux CLI (${activeLocalModelId})]\n${termuxResult.stdout}"
            !cachedModuleContext.isNullOrBlank() && !orchestrated.deliveredOnline ->
                "${orchestrated.replyText}\n\n[Módulo ${moduleContract.name} • Herramientas: ${moduleContract.allowedTools.joinToString(", ")}]"
            else -> orchestrated.replyText
        }

        InfinityModuleRegistry.putModuleCache(moduleContract.id, enrichedPrompt)

        val executionSource = when {
            termuxResult?.succeeded == true -> "Termux CLI (${moduleContract.cliSubcommand})"
            orchestrated.deliveredOnline -> "Servidor Propio Infinity"
            else -> "Contrato ${moduleContract.name} + Supabase"
        }

        _engineSnapshot.value = _engineSnapshot.value.copy(
            activeModule = moduleContract,
            activeModelId = activeLocalModelId,
            termuxDiagnostics = diag,
            supabaseStatus = orchestrated.memoryBackendLabel,
            activeRequestsCount = TermuxCommandBridge.activePendingCount(),
            lastExecutionSource = executionSource
        )

        return InfinityConsultResult(
            requestId = termuxResult?.requestId ?: "inf-${System.currentTimeMillis()}",
            moduleContract = moduleContract,
            orchestrated = orchestrated.copy(replyText = finalReply),
            termuxExecResult = termuxResult
        )
    }

    fun cancelActiveRequest(requestId: String?) {
        if (!requestId.isNullOrBlank()) {
            TermuxCommandBridge.cancelRequest(requestId)
        }
    }

    fun cancelAllRequests(context: Context) {
        TermuxCommandBridge.cancelAllRequests()
        refreshEngineStatus(context)
    }
}
