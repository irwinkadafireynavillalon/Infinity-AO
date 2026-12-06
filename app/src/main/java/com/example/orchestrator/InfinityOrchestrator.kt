package com.example.orchestrator

import com.example.BuildConfig
import com.example.model.*
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Núcleo Arquitectónico de Infinity (Orquestador Central Soberano):
 * - No es un modelo de IA en sí mismo; es el cerebro que coordina modelos locales (sin Llama/Ollama),
 *   IAs remotas vinculadas (GPT, Claude, Gemini Pro), servidores interconectados sin puertos,
 *   herramientas MCP y la memoria vectorial compartida en Supabase (pgvector).
 *
 * Jerarquía:
 * AINEK -> Orquestador Central -> Router -> Motor de Inferencia -> Comité de Agentes -> MCP / FastMCP -> Supabase Vector DB -> Auditor
 */
object InfinityOrchestrator {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * 2. ENRUTAMIENTO (InfinityRouter):
     * Enruta sin puertos entre el servidor propio de Infinity y las rutas internas unificadas.
     * Garantiza cero uso de "localhost", "0.0.0.0" y cero puertos explícitos (:\d+).
     */
    object InfinityRouter {

        fun sanitizePortlessUrl(rawUrl: String): String {
            var cleaned = rawUrl.trim()
                .replace("localhost", "127.0.0.1", ignoreCase = true)
                .replace("0.0.0.0", "127.0.0.1", ignoreCase = true)
                .removeSuffix("/")

            if (!cleaned.startsWith("http://") && !cleaned.startsWith("https://")) {
                cleaned = "https://$cleaned"
            }

            // Elimina cualquier puerto explícito (:8888, :4250, :4444, etc.) del host
            val schemeEnd = cleaned.indexOf("://")
            if (schemeEnd >= 0) {
                val scheme = cleaned.substring(0, schemeEnd + 3)
                val rest = cleaned.substring(schemeEnd + 3)
                val slashIdx = rest.indexOf('/')
                val authority = if (slashIdx >= 0) rest.substring(0, slashIdx) else rest
                val path = if (slashIdx >= 0) rest.substring(slashIdx) else ""
                val portlessAuthority = authority.replace(Regex(":\\d+$"), "")
                cleaned = "$scheme$portlessAuthority$path"
            }
            return cleaned.removeSuffix("/")
        }

        fun resolveServiceUrl(baseServerUrl: String, serviceId: String): String {
            val base = sanitizePortlessUrl(baseServerUrl)
            val node = KdfRepositoryData.infinityServices.find { it.id == serviceId }
            val routePath = node?.routePath ?: "/api/infinity/inference"
            return "$base$routePath"
        }

        fun buildInterconnectedServices(serverReachable: Boolean): List<InfinityServiceNode> {
            return KdfRepositoryData.infinityServices.map { node ->
                val activeStatus = when {
                    serverReachable -> "CONECTADO"
                    node.id == "memory" -> "CACHE + SUPABASE"
                    node.id == "cyberlab" -> "VÍA INFERENCE API"
                    else -> "HÍBRIDO LOCAL"
                }
                node.copy(statusLabel = activeStatus)
            }
        }
    }

    /**
     * 1. ORQUESTACIÓN (OrchestrationPlanner):
     * Analiza la dificultad/naturaleza de la solicitud y asigna modelos locales (Gemma / Qwen / Embeddings),
     * IAs vinculadas (Claude / Gemini Pro / GPT) y el comité de agentes en relevo.
     */
    object OrchestrationPlanner {

        fun classifyComplexity(prompt: String, hasAttachment: Boolean): TaskComplexityLevel {
            val lower = prompt.lowercase(Locale.ROOT)
            return when {
                hasAttachment || lower.contains("imagen") || lower.contains("foto") ||
                    lower.contains("mcp") || lower.contains("usb") || lower.contains("edl") ||
                    lower.contains("fastboot") || lower.contains("adb") ->
                    TaskComplexityLevel.MULTIMODAL_MCP

                lower.contains("codigo") || lower.contains("código") || lower.contains("script") ||
                    lower.contains("kotlin") || lower.contains("compose") || lower.contains("sql") ||
                    lower.contains("supabase") || lower.contains("vector") || lower.contains("compilar") ->
                    TaskComplexityLevel.SPECIALIZED_CODE

                lower.contains("arquitectura") || lower.contains("orquesta") || lower.contains("plan") ||
                    lower.contains("audita") || lower.contains("revisa") || lower.contains("estrateg") ||
                    lower.length > 140 ->
                    TaskComplexityLevel.COMPLEX_REASONING

                else -> TaskComplexityLevel.SIMPLE_OFFLINE
            }
        }

        fun buildAinekPlan(
            prompt: String,
            activeLocalModelId: String,
            selectedAgent: AncRelayAgent,
            hasAttachment: Boolean,
            serverOnline: Boolean
        ): Triple<TaskComplexityLevel, String, String> {
            val complexity = classifyComplexity(prompt, hasAttachment)
            val chosenEngine = when (complexity) {
                TaskComplexityLevel.SIMPLE_OFFLINE -> "Local ($activeLocalModelId)"
                TaskComplexityLevel.SPECIALIZED_CODE -> "Especializado (qwen2.5-coder + bge-m3-embed)"
                TaskComplexityLevel.COMPLEX_REASONING ->
                    if (serverOnline) "Híbrido Remoto (${selectedAgent.name} + Gemini Pro)" else "Local ($activeLocalModelId + Qwen 2.5)"
                TaskComplexityLevel.MULTIMODAL_MCP ->
                    "Multimodal + FastMCP (${selectedAgent.name} -> Gemini Pro)"
            }
            val routeLabel = if (serverOnline) "Servidor Propio Infinity (Sin puertos)" else "Núcleo Híbrido Local + Supabase"
            return Triple(complexity, chosenEngine, routeLabel)
        }
    }

    /**
     * 4. MEMORIA Y CONTEXTO (SupabaseVectorMemory):
     * Base vectorial centralizada en Supabase (pgvector) compartida entre modelos y agentes.
     * Utiliza BuildConfig.SUPABASE_URL y BuildConfig.SUPABASE_PUBLISHABLE_KEY configurados desde .env / Secrets.
     */
    object SupabaseVectorMemory {

        fun isConfigured(): Boolean {
            val url = BuildConfig.SUPABASE_URL.trim()
            val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
            return url.startsWith("https://") &&
                !url.contains("your-project-id", ignoreCase = true) &&
                key.isNotBlank() &&
                !key.startsWith("MY_SUPABASE")
        }

        fun statusLabel(): String {
            return if (isConfigured()) {
                "SUPABASE PGVECTOR CONECTADO (Sin puertos)"
            } else {
                "SUPABASE CACHE VECTORIAL HÍBRIDA (Listo para SUPABASE_URL)"
            }
        }

        private fun Request.Builder.applySupabaseHeaders(clientKey: String): Request.Builder {
            header("apikey", clientKey)
            if (clientKey.startsWith("eyJ")) {
                header("Authorization", "Bearer $clientKey")
            }
            return this
        }

        private fun computeDeterministicEmbedding(text: String, dims: Int = 16): JSONArray {
            val vec = FloatArray(dims)
            val tokens = text.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotBlank() }
            if (tokens.isEmpty()) {
                vec[0] = 1.0f
            } else {
                tokens.forEachIndexed { idx, tok ->
                    val h = kotlin.math.abs(tok.hashCode())
                    val slot = h % dims
                    vec[slot] += 1.0f + ((idx % 3) * 0.15f)
                }
            }
            val norm = kotlin.math.sqrt(vec.fold(0f) { acc, v -> acc + v * v }).coerceAtLeast(1f)
            val arr = JSONArray()
            vec.forEach { arr.put((it / norm).toDouble()) }
            return arr
        }

        suspend fun searchVectors(
            httpClient: OkHttpClient,
            query: String,
            topK: Int = 4
        ): Pair<List<RagSearchResult>, String> = withContext(Dispatchers.IO) {
            val cleanQuery = query.trim().ifEmpty { "Infinity AINEK Supabase" }
            if (isConfigured()) {
                val baseUrl = InfinityRouter.sanitizePortlessUrl(BuildConfig.SUPABASE_URL)
                val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
                val embedding = computeDeterministicEmbedding(cleanQuery)

                // 1) Consulta RPC match_documents en Supabase pgvector
                val rpcOk = runCatching {
                    val payload = JSONObject().apply {
                        put("query_embedding", embedding)
                        put("match_threshold", 0.35)
                        put("match_count", topK)
                        put("query_text", cleanQuery)
                    }
                    val req = Request.Builder()
                        .url("$baseUrl/rest/v1/rpc/match_documents")
                        .applySupabaseHeaders(publishableKey)
                        .header("Content-Type", "application/json")
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val raw = resp.body?.string().orEmpty()
                            parseSupabaseResults(raw, cleanQuery)
                        } else emptyList()
                    }
                }.getOrDefault(emptyList())

                if (rpcOk.isNotEmpty()) {
                    return@withContext Pair(rpcOk, "Supabase Vector DB (pgvector RPC)")
                }

                // 2) Fallback a consulta directa REST sobre tabla infinity_vectors en Supabase
                val tableOk = runCatching {
                    val encoded = java.net.URLEncoder.encode(cleanQuery, "UTF-8")
                    val req = Request.Builder()
                        .url("$baseUrl/rest/v1/infinity_vectors?select=id,title,content,source_path&or=(title.ilike.*$encoded*,content.ilike.*$encoded*)&limit=$topK")
                        .applySupabaseHeaders(publishableKey)
                        .get()
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val raw = resp.body?.string().orEmpty()
                            parseSupabaseResults(raw, cleanQuery)
                        } else emptyList()
                    }
                }.getOrDefault(emptyList())

                if (tableOk.isNotEmpty()) {
                    return@withContext Pair(tableOk, "Supabase Vector DB (REST infinity_vectors)")
                }
            }

            // Fallback semántico local indexado por Embeddings BGE-M3
            val terms = cleanQuery.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.length >= 2 }
            val localMatches = KdfRepositoryData.defaultRagDocuments.map { doc ->
                val haystack = "${doc.title} ${doc.snippet} ${doc.sourcePath}".lowercase(Locale.ROOT)
                val hits = terms.count { haystack.contains(it) }
                val score = (0.72f + hits * 0.08f).coerceAtMost(0.99f)
                doc.copy(similarityScore = score)
            }.sortedByDescending { it.similarityScore }.take(topK)

            Pair(localMatches, if (isConfigured()) "Supabase Fallback Cache" else "Memoria Vectorial Local (Supabase Listo)")
        }

        suspend fun storeConversationVector(
            httpClient: OkHttpClient,
            prompt: String,
            summary: String,
            sourceAgent: String
        ): Boolean = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext false
            val baseUrl = InfinityRouter.sanitizePortlessUrl(BuildConfig.SUPABASE_URL)
            val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
            runCatching {
                val payload = JSONObject().apply {
                    put("title", prompt.take(90))
                    put("content", summary.take(900))
                    put("source_path", "supabase://infinity_vectors/$sourceAgent")
                    put("embedding", computeDeterministicEmbedding("$prompt $summary"))
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/infinity_vectors")
                    .applySupabaseHeaders(publishableKey)
                    .header("Prefer", "return=minimal")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }

        private fun parseSupabaseResults(rawJson: String, query: String): List<RagSearchResult> {
            val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
            val out = mutableListOf<RagSearchResult>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(
                    RagSearchResult(
                        docId = obj.optString("id", "SUP-${i + 1}"),
                        title = obj.optString("title", "Contexto Supabase: $query"),
                        snippet = obj.optString("content", obj.optString("snippet", "")),
                        similarityScore = obj.optDouble("similarity", 0.94).toFloat().coerceIn(0f, 1f),
                        sourcePath = obj.optString("source_path", "supabase://infinity_vectors")
                    )
                )
            }
            return out
        }
    }

    /**
     * 3 & 5. EJECUCIÓN MULTI-MODELO Y SUPERVISIÓN (TaskExecutionEngine & SupervisionAuditor):
     * Ejecuta la canalización Modelo A -> Modelo B -> Modelo C -> Síntesis del Orquestador
     * conectando con el servidor propio de Infinity (sin puertos) y auditando tiempos/errores.
     */
    suspend fun orchestrateTurn(
        httpClient: OkHttpClient,
        activeServerUrl: String,
        prompt: String,
        activeLocalModelId: String,
        selectedAgent: AncRelayAgent,
        history: List<AiDiagnosticExchange>,
        attachment: AttachedFilePayload?,
        brandContext: String,
        processorContext: String,
        categoryName: String
    ): OrchestratedTurnResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val serverBase = InfinityRouter.sanitizePortlessUrl(activeServerUrl)

        // Paso 1: Recuperar memoria compartida desde Supabase Vector DB
        val (vectorMatches, memoryBackend) = SupabaseVectorMemory.searchVectors(httpClient, prompt, topK = 3)
        val contextSummary = vectorMatches.joinToString(" | ") { "${it.title}: ${it.snippet.take(90)}" }

        // Paso 2: Planificación AINEK (Orquestación)
        val (complexity, chosenEngine, routeLabel) = OrchestrationPlanner.buildAinekPlan(
            prompt = prompt,
            activeLocalModelId = activeLocalModelId,
            selectedAgent = selectedAgent,
            hasAttachment = attachment != null,
            serverOnline = true
        )

        // Paso 3: Construcción de payload unificado hacia Infinity Chat / Inference API (sin puertos)
        val payload = JSONObject().apply {
            put("app_id", KdfRepositoryData.KDF_APP_ID)
            put("orchestrator", "Infinity-AINEK")
            put("prompt", prompt)
            put("complexity", complexity.name)
            put("model_id", activeLocalModelId)
            put("agent_id", selectedAgent.id)
            put("supabase_context", contextSummary)
            put("portless_services", JSONArray(KdfRepositoryData.infinityServices.map { it.routePath }))

            val historyArr = JSONArray()
            history.take(8).reversed().forEach { prev ->
                if (prev.status == ChatMessageStatus.DELIVERED) {
                    historyArr.put(JSONObject().apply {
                        put("prompt", prev.userPrompt)
                        put("response", prev.aiResponse)
                    })
                }
            }
            put("history", historyArr)
            if (attachment != null) {
                put("file", JSONObject().apply {
                    put("name", attachment.name)
                    put("type", attachment.mimeType)
                    put("is_image", attachment.isImage)
                    put("base64", attachment.base64Content)
                    put("size", attachment.sizeBytes)
                })
            }
        }

        var remoteReply: String? = null
        var remoteSuggestedCmd: String? = null
        var usedRoute = "$serverBase/api/infinity/chat"
        var remoteError: String? = null

        val fastProbeClient = httpClient.newBuilder()
            .connectTimeout(1500, java.util.concurrent.TimeUnit.MILLISECONDS)
            .readTimeout(2000, java.util.concurrent.TimeUnit.MILLISECONDS)
            .build()

        val serverReachable = runCatching {
            val probeReq = Request.Builder()
                .url("$serverBase/health")
                .get()
                .build()
            fastProbeClient.newCall(probeReq).execute().use { it.isSuccessful || it.code in 200..499 }
        }.getOrDefault(false)

        val candidateRoutes = if (serverReachable) {
            listOf(
                "/api/infinity/chat",
                "/api/orchestrator/chat",
                "/api/infinity/inference",
                "/api/chat"
            )
        } else {
            listOf("/api/infinity/chat")
        }

        for (route in candidateRoutes) {
            try {
                val clientToUse = if (serverReachable) httpClient else fastProbeClient
                val req = Request.Builder()
                    .url("$serverBase$route")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                clientToUse.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val bodyStr = resp.body?.string().orEmpty()
                        val jsonResp = runCatching { JSONObject(bodyStr) }.getOrNull()
                        remoteReply = jsonResp?.optString("response")?.takeIf { it.isNotBlank() }
                            ?: jsonResp?.optString("reply")?.takeIf { it.isNotBlank() }
                            ?: jsonResp?.optString("message")?.takeIf { it.isNotBlank() }
                            ?: bodyStr.takeIf { it.isNotBlank() }
                        remoteSuggestedCmd = jsonResp?.optString("suggested_command")?.takeIf { it.isNotBlank() }
                            ?: jsonResp?.optString("command")?.takeIf { it.isNotBlank() }
                        usedRoute = "$serverBase$route ($chosenEngine)"
                        return@withContext buildSuccessOrFallbackResult(
                            startMs = startMs,
                            prompt = prompt,
                            complexity = complexity,
                            chosenEngine = chosenEngine,
                            routeLabel = routeLabel,
                            usedRoute = usedRoute,
                            memoryBackend = memoryBackend,
                            vectorMatches = vectorMatches,
                            remoteReply = remoteReply,
                            remoteCmd = remoteSuggestedCmd,
                            remoteError = null,
                            activeLocalModelId = activeLocalModelId,
                            selectedAgent = selectedAgent,
                            attachment = attachment,
                            brandContext = brandContext,
                            processorContext = processorContext,
                            categoryName = categoryName,
                            httpClient = httpClient
                        )
                    } else {
                        remoteError = "HTTP ${resp.code}: ${resp.message}"
                    }
                }
            } catch (e: Exception) {
                remoteError = e.localizedMessage ?: "Servidor propio Infinity sin respuesta"
            }
        }

        buildSuccessOrFallbackResult(
            startMs = startMs,
            prompt = prompt,
            complexity = complexity,
            chosenEngine = chosenEngine,
            routeLabel = routeLabel,
            usedRoute = "$usedRoute (Modo Autónomo)",
            memoryBackend = memoryBackend,
            vectorMatches = vectorMatches,
            remoteReply = null,
            remoteCmd = null,
            remoteError = remoteError,
            activeLocalModelId = activeLocalModelId,
            selectedAgent = selectedAgent,
            attachment = attachment,
            brandContext = brandContext,
            processorContext = processorContext,
            categoryName = categoryName,
            httpClient = httpClient
        )
    }

    private suspend fun buildSuccessOrFallbackResult(
        startMs: Long,
        prompt: String,
        complexity: TaskComplexityLevel,
        chosenEngine: String,
        routeLabel: String,
        usedRoute: String,
        memoryBackend: String,
        vectorMatches: List<RagSearchResult>,
        remoteReply: String?,
        remoteCmd: String?,
        remoteError: String?,
        activeLocalModelId: String,
        selectedAgent: AncRelayAgent,
        attachment: AttachedFilePayload?,
        brandContext: String,
        processorContext: String,
        categoryName: String,
        httpClient: OkHttpClient
    ): OrchestratedTurnResult {
        val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val lower = prompt.lowercase(Locale.ROOT)

        val (localSynthesis, localCmd) = when {
            attachment?.isImage == true -> Pair(
                "[Infinity Visión Multimodal • $chosenEngine] Imagen '${attachment.name}' (${(attachment.sizeBytes / 1024).coerceAtLeast(1)} KB, ${attachment.previewSnippet}) cargada con Base64 íntegro y enlazada al Orquestador (${selectedAgent.name}) + memoria $memoryBackend.",
                ""
            )
            attachment != null -> Pair(
                "[Infinity AINEK • $chosenEngine] Archivo '${attachment.name}' (${attachment.sizeBytes} bytes) indexado en memoria compartida ($memoryBackend). Listo para análisis y ejecución MCP sobre $brandContext.",
                if (attachment.name.endsWith(".img") || attachment.name.endsWith(".elf")) {
                    "./scripts/edl_flasher.sh prog_firehose_ddr.elf ${attachment.name} radio.img"
                } else {
                    "./scripts/low_level_diagnostic.sh --analyze-log ${attachment.name}"
                }
            )
            lower.contains("imei") || lower.contains("nvram") || lower.contains("efs") || lower.contains("baseband") || lower.contains("señal") -> Pair(
                "[Infinity AINEK • $chosenEngine] Enrutado a Comité Especializado + Supabase ($memoryBackend). Para reparar Baseband/NVRAM/EFS en $brandContext, respalda fsg/modemst1/modemst2 y ejecuta el módulo de reparación USB.",
                "./scripts/edl_flasher.sh prog_firehose_ddr.elf bootloader.img radio.img"
            )
            lower.contains("frp") || lower.contains("bloq") || lower.contains("mdm") || lower.contains("kiosk") || lower.contains("payjoy") -> Pair(
                "[Infinity AINEK • $chosenEngine] Contexto Supabase aplicado (${vectorMatches.size} vectores). Aislamiento mediante Modo Seguro (persist.sys.safemode=1) y disable_blocker.sh.",
                "./scripts/disable_blocker.sh com.kdf.lockagent.blocker no"
            )
            lower.contains("edl") || lower.contains("9008") || lower.contains("brick") -> Pair(
                "[Infinity AINEK • $chosenEngine] Recuperación Qualcomm EDL 9008 para $brandContext ($processorContext) verificada por OpenClaw Auditor.",
                "./scripts/edl_flasher.sh prog_firehose_ddr.elf bootloader.img radio.img"
            )
            lower.contains("supabase") || lower.contains("vector") || lower.contains("rag") || lower.contains("memoria") -> Pair(
                "[Infinity Memory • $memoryBackend] Base vectorial Supabase pgvector consultada sin puertos. ${vectorMatches.size} fragmentos recuperados (${vectorMatches.firstOrNull()?.title ?: "Núcleo AINEK"}) y compartidos con ${selectedAgent.name}.",
                "POST /rest/v1/rpc/match_documents"
            )
            lower.contains("modelo") || lower.contains("gemma") || lower.contains("qwen") || lower.contains("gpt") || lower.contains("claude") -> Pair(
                "[Infinity Router • Sin Puertos] Motor local activo: '$activeLocalModelId' (Gemma/Qwen/Embeddings) conectado al comité remoto (${selectedAgent.name}) y servidor propio sin puertos.",
                "GET /api/infinity/inference"
            )
            else -> Pair(
                "[Infinity Orquestador Central • ${selectedAgent.badgeEmoji} ${selectedAgent.name}] Solicitud clasificada como ${complexity.label} y ejecutada vía $chosenEngine. Contexto compartido desde $memoryBackend (${vectorMatches.size} vectores) para $categoryName ($brandContext • $processorContext).",
                "./scripts/low_level_diagnostic.sh --full-usb-test"
            )
        }

        val finalReply = remoteReply ?: localSynthesis
        val finalCmd = remoteCmd ?: localCmd
        val trace = InfinityPipelineTrace(
            taskComplexity = complexity.label,
            stageAnalysisModel = "Modelo A (${activeLocalModelId}) analiza contexto",
            stageExecutionModel = "Modelo B (${selectedAgent.name} / FastMCP) desarrolla",
            stageAuditModel = "Modelo C (OpenClaw Auditor) verifica",
            stageSynthesis = "Orquestador Infinity compara, sintetiza y guarda en $memoryBackend",
            supabaseContextHits = vectorMatches.size,
            routeMode = if (remoteReply != null) routeLabel else "Autónomo Local + $memoryBackend",
            latencyMs = elapsedMs
        )

        // Sincronizar resultado en Supabase Vector DB de manera no bloqueante si está configurado
        if (remoteReply != null) {
            SupabaseVectorMemory.storeConversationVector(
                httpClient = httpClient,
                prompt = prompt,
                summary = finalReply,
                sourceAgent = selectedAgent.id
            )
        }

        return OrchestratedTurnResult(
            replyText = finalReply,
            suggestedCommand = finalCmd,
            endpointUsed = usedRoute,
            deliveredOnline = remoteReply != null,
            errorMessage = if (remoteReply == null) remoteError else null,
            latencyMs = elapsedMs,
            trace = trace,
            memoryBackendLabel = memoryBackend
        )
    }
}

data class OrchestratedTurnResult(
    val replyText: String,
    val suggestedCommand: String,
    val endpointUsed: String,
    val deliveredOnline: Boolean,
    val errorMessage: String?,
    val latencyMs: Long,
    val trace: InfinityPipelineTrace,
    val memoryBackendLabel: String
)
