package com.example.engine

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

enum class TermuxBridgeState(val label: String) {
    READY("Termux RUN_COMMAND listo"),
    PERMISSION_MISSING("Falta permiso RUN_COMMAND"),
    TERMUX_NOT_INSTALLED("Termux no instalado")
}

data class TermuxDiagnostics(
    val state: TermuxBridgeState,
    val isTermuxInstalled: Boolean,
    val hasRunCommandPermission: Boolean,
    val statusMessage: String,
    val setupRequirementHint: String
)

data class TermuxExecResult(
    val requestId: String,
    val succeeded: Boolean,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val errorMessage: String? = null
)

/**
 * Receptor correlacionado por requestId para respuestas de Termux RUN_COMMAND.
 * Asocia cada resultado de Termux con su solicitud específica en lugar de usar un callback global único.
 */
class TermuxResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val requestId = intent.getStringExtra(TermuxCommandBridge.EXTRA_REQUEST_ID) ?: return
        val resultBundle = intent.getBundleExtra("result")
        val stdout = resultBundle?.getString("stdout") ?: intent.getStringExtra("stdout").orEmpty()
        val stderr = resultBundle?.getString("stderr") ?: intent.getStringExtra("stderr").orEmpty()
        val exitCode = resultBundle?.getInt("exitCode", -1) ?: intent.getIntExtra("exitCode", -1)
        val errMsg = resultBundle?.getString("errmsg") ?: intent.getStringExtra("errmsg")

        val execResult = TermuxExecResult(
            requestId = requestId,
            succeeded = (errMsg.isNullOrBlank() && exitCode == 0 && stdout.isNotBlank()),
            exitCode = exitCode,
            stdout = stdout.trim(),
            stderr = stderr.trim(),
            errorMessage = errMsg
        )
        TermuxCommandBridge.completeRequest(requestId, execResult)
    }
}

/**
 * Motor de ejecución inicial sobre Termux RUN_COMMAND con correlación por requestId,
 * timeout, manejo de errores y cancelación.
 */
object TermuxCommandBridge {

    const val TERMUX_PACKAGE = "com.termux"
    const val TERMUX_RUN_SERVICE = "com.termux.app.RunCommandService"
    const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"
    const val EXTRA_REQUEST_ID = "infinity_request_id"

    private val pendingRequests = ConcurrentHashMap<String, CompletableDeferred<TermuxExecResult>>()

    fun inspectDiagnostics(context: Context): TermuxDiagnostics {
        val isInstalled = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(TERMUX_PACKAGE, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
            }
            true
        }.getOrDefault(false)

        val hasPerm = ContextCompat.checkSelfPermission(context, PERMISSION_RUN_COMMAND) ==
            PackageManager.PERMISSION_GRANTED

        val (state, msg) = when {
            !isInstalled -> TermuxBridgeState.TERMUX_NOT_INSTALLED to
                "Termux no detectado. Operando en modo híbrido nativo."
            !hasPerm -> TermuxBridgeState.PERMISSION_MISSING to
                "Termux instalado: concede el permiso RUN_COMMAND para activar el CLI."
            else -> TermuxBridgeState.READY to
                "Puente Termux RUN_COMMAND conectado y listo."
        }

        return TermuxDiagnostics(
            state = state,
            isTermuxInstalled = isInstalled,
            hasRunCommandPermission = hasPerm,
            statusMessage = msg,
            setupRequirementHint = "Requisito Termux: permite comandos externos (allow-external-apps=true en ~/.termux/termux.properties) y concede RUN_COMMAND."
        )
    }

    fun activePendingCount(): Int = pendingRequests.size

    fun completeRequest(requestId: String, result: TermuxExecResult) {
        pendingRequests.remove(requestId)?.complete(result)
    }

    fun cancelRequest(requestId: String) {
        pendingRequests.remove(requestId)?.cancel()
    }

    fun cancelAllRequests() {
        pendingRequests.keys.toList().forEach { id ->
            pendingRequests.remove(id)?.cancel()
        }
    }

    /**
     * Ejecuta un comando en Termux asociado a un requestId único con PendingIntent correlacionado.
     */
    suspend fun executeCorrelatedCommand(
        context: Context,
        shellCommand: String,
        timeoutMs: Long = 3500L,
        onRequestAssigned: (String) -> Unit = {}
    ): TermuxExecResult {
        val requestId = UUID.randomUUID().toString()
        val diag = inspectDiagnostics(context)
        if (diag.state != TermuxBridgeState.READY) {
            return TermuxExecResult(
                requestId = requestId,
                succeeded = false,
                exitCode = -1,
                stdout = "",
                stderr = "",
                errorMessage = diag.statusMessage
            )
        }

        val deferred = CompletableDeferred<TermuxExecResult>()
        pendingRequests[requestId] = deferred
        onRequestAssigned(requestId)

        deferred.invokeOnCompletion {
            pendingRequests.remove(requestId)
        }

        val dispatched = runCatching {
            val callbackIntent = Intent(context, TermuxResultReceiver::class.java).apply {
                action = "com.example.infinity.TERMUX_RESULT.$requestId"
                putExtra(EXTRA_REQUEST_ID, requestId)
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val pendingResultIntent = PendingIntent.getBroadcast(
                context,
                requestId.hashCode(),
                callbackIntent,
                pendingFlags
            )

            val runIntent = Intent().apply {
                setClassName(TERMUX_PACKAGE, TERMUX_RUN_SERVICE)
                action = ACTION_RUN_COMMAND
                putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-lc", shellCommand))
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
                putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", pendingResultIntent)
            }
            context.startService(runIntent)
            true
        }.getOrElse { err ->
            pendingRequests.remove(requestId)
            return TermuxExecResult(
                requestId = requestId,
                succeeded = false,
                exitCode = -1,
                stdout = "",
                stderr = "",
                errorMessage = "Error iniciando servicio Termux: ${err.localizedMessage}"
            )
        }

        if (!dispatched) {
            pendingRequests.remove(requestId)
            return TermuxExecResult(requestId, false, -1, "", "", "No se pudo despachar comando a Termux")
        }

        val awaited = withTimeoutOrNull(timeoutMs) {
            deferred.await()
        }
        pendingRequests.remove(requestId)

        return awaited ?: TermuxExecResult(
            requestId = requestId,
            succeeded = false,
            exitCode = -2,
            stdout = "",
            stderr = "",
            errorMessage = "Termux no devolvió respuesta a tiempo (verifica allow-external-apps=true)."
        )
    }
}
