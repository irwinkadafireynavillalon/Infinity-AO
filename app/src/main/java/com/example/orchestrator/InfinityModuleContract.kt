package com.example.orchestrator

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Contrato común entre la App Android y los módulos reales de Infinity.
 * Define metadatos, instrucciones, subcomandos CLI, herramientas permitidas,
 * modelos compatibles y espacio de caché por módulo.
 */
data class InfinityModuleContract(
    val id: String,
    val name: String,
    val description: String,
    val instructions: String,
    val cliSubcommand: String,
    val allowedTools: List<String>,
    val compatibleModels: List<String>,
    val cacheNamespace: String
)

object InfinityModuleRegistry {

    private val moduleResultCache = ConcurrentHashMap<String, String>()

    val contracts: List<InfinityModuleContract> = listOf(
        InfinityModuleContract(
            id = "chat",
            name = "Infinity Chat",
            description = "Orquestación general, razonamiento híbrido y consulta semántica.",
            instructions = "Clasifica complejidad, consulta memoria Supabase pgvector y sintetiza respuesta consolidada.",
            cliSubcommand = "chat",
            allowedTools = listOf("supabase_rag", "router_ainek", "tts_stt"),
            compatibleModels = listOf("gemma-2-2b", "gemma-3-270m", "qwen2.5-1.5b"),
            cacheNamespace = "cache://infinity/chat"
        ),
        InfinityModuleContract(
            id = "studio",
            name = "Studio & Constructor",
            description = "Edición de código, compilación APK, repositorios ZIP y voz.",
            instructions = "Analiza código, genera parches Kotlin/Shell y coordina compilación y empaquetado ZIP.",
            cliSubcommand = "studio",
            allowedTools = listOf("code_editor", "zip_repo", "apk_builder", "qwen_coder"),
            compatibleModels = listOf("qwen2.5-coder", "qwen2.5-1.5b", "gemma-2-2b"),
            cacheNamespace = "cache://infinity/studio"
        ),
        InfinityModuleContract(
            id = "terminal",
            name = "Terminal Integrada",
            description = "Ejecución de comandos locales, Termux RUN_COMMAND y diagnóstico.",
            instructions = "Valida comandos seguros y correlaciona salida stdout/stderr por solicitud.",
            cliSubcommand = "exec",
            allowedTools = listOf("termux_run_command", "cloud_shell", "local_shell"),
            compatibleModels = listOf("qwen2.5-coder", "gemma-2-2b"),
            cacheNamespace = "cache://infinity/terminal"
        ),
        InfinityModuleContract(
            id = "taller",
            name = "Taller Android",
            description = "Diagnóstico USB ADB/Fastboot/EDL, respaldo NVRAM y mantenimiento.",
            instructions = "Prioriza flujos USB/ADB seguros y verificación cruzada antes de modificar particiones.",
            cliSubcommand = "taller",
            allowedTools = listOf("usb_adb", "fastboot_safe", "edl_9008", "adguard_dns"),
            compatibleModels = listOf("qwen2.5-coder", "gemma-2-2b"),
            cacheNamespace = "cache://infinity/taller"
        ),
        InfinityModuleContract(
            id = "media",
            name = "Infinity Media",
            description = "Creación y edición de imágenes PNG, vídeo y síntesis musical WAV.",
            instructions = "Coordina filtros de imagen, recorte/velocidad de vídeo y pistas WAV.",
            cliSubcommand = "media",
            allowedTools = listOf("bitmap_canvas", "video_metadata", "wav_synth", "media_server"),
            compatibleModels = listOf("gemma-2-2b", "qwen2.5-1.5b"),
            cacheNamespace = "cache://infinity/media"
        ),
        InfinityModuleContract(
            id = "sistema",
            name = "Sistema & Servidor",
            description = "Estado del motor Infinity, servicios interconectados y APKs generadas.",
            instructions = "Reporta estado real del puente Termux, modelos activos, métricas y APKs.",
            cliSubcommand = "status",
            allowedTools = listOf("observability", "apk_share", "termux_probe"),
            compatibleModels = listOf("gemma-3-270m", "gemma-2-2b"),
            cacheNamespace = "cache://infinity/sistema"
        ),
        InfinityModuleContract(
            id = "dispositivo",
            name = "Sistema del dispositivo",
            description = "Mediciones de RAM/almacenamiento, apps instaladas/fábrica y permisos.",
            instructions = "Inspecciona memoria física, paquetes y permisos especiales de Android.",
            cliSubcommand = "device",
            allowedTools = listOf("ram_meter", "package_manager", "app_permissions", "apk_share"),
            compatibleModels = listOf("gemma-3-270m", "gemma-2-2b"),
            cacheNamespace = "cache://infinity/device"
        ),
        InfinityModuleContract(
            id = "archivos",
            name = "Archivos",
            description = "Explorador real de carpetas locales y almacenamiento del dispositivo.",
            instructions = "Gestiona rutas locales, carpetas de trabajo y compartición vía FileProvider/SAF.",
            cliSubcommand = "files",
            allowedTools = listOf("local_fs", "saf_tree", "file_share"),
            compatibleModels = listOf("gemma-3-270m", "bge-m3-embed"),
            cacheNamespace = "cache://infinity/archivos"
        ),
        InfinityModuleContract(
            id = "memoria_rag",
            name = "Memoria · RAG",
            description = "Recuperación vectorial en Supabase pgvector y embeddings BGE-M3.",
            instructions = "Indexa y consulta embeddings compartidos en Supabase sin puertos.",
            cliSubcommand = "rag",
            allowedTools = listOf("supabase_pgvector", "bge_m3_embed"),
            compatibleModels = listOf("bge-m3-embed", "gemma-2-2b"),
            cacheNamespace = "cache://infinity/rag"
        ),
        InfinityModuleContract(
            id = "mcp",
            name = "Cliente y catálogo MCP",
            description = "Comité de agentes especializados y herramientas FastMCP.",
            instructions = "Coordina relevos entre agentes y registra bitácora auditada.",
            cliSubcommand = "mcp",
            allowedTools = listOf("fastmcp_catalog", "openclaw_audit", "relay_bus"),
            compatibleModels = listOf("qwen2.5-coder", "gemma-2-2b"),
            cacheNamespace = "cache://infinity/mcp"
        )
    )

    fun getContract(moduleId: String): InfinityModuleContract =
        contracts.find { it.id == moduleId } ?: contracts.first()

    fun resolveModuleForPrompt(prompt: String, currentScreenModuleId: String): InfinityModuleContract {
        val lower = prompt.lowercase(Locale.ROOT)
        val detectedId = when {
            lower.contains("codigo") || lower.contains("código") || lower.contains("kotlin") ||
                lower.contains("studio") || lower.contains("zip") || lower.contains("compilar") -> "studio"
            lower.contains("adb") || lower.contains("fastboot") || lower.contains("edl") ||
                lower.contains("imei") || lower.contains("nvram") -> "taller"
            lower.contains("imagen") || lower.contains("video") || lower.contains("vídeo") ||
                lower.contains("música") || lower.contains("musica") -> "media"
            lower.contains("supabase") || lower.contains("vector") || lower.contains("rag") -> "memoria_rag"
            lower.contains("mcp") || lower.contains("agente") -> "mcp"
            lower.contains("ram") || lower.contains("permiso") || lower.contains("desinstalar") -> "dispositivo"
            lower.contains("archivo") || lower.contains("carpeta") -> "archivos"
            lower.contains("terminal") || lower.contains("shell") || lower.contains("bash") -> "terminal"
            else -> currentScreenModuleId
        }
        return getContract(detectedId)
    }

    fun putModuleCache(moduleId: String, summary: String) {
        moduleResultCache[moduleId] = summary.take(400)
    }

    fun getModuleCache(moduleId: String): String? = moduleResultCache[moduleId]
}
