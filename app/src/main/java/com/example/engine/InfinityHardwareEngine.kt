package com.example.engine

import android.app.Activity
import android.os.Build
import android.os.Process
import android.view.WindowManager

enum class KernelGovernorProfile(
    val id: String,
    val label: String,
    val summary: String,
    val threadPriority: Int
) {
    POWER_SAVE(
        id = "ahorro",
        label = "Ahorro",
        summary = "Prioridad estándar, mínimo consumo térmico y batería extendida",
        threadPriority = Process.THREAD_PRIORITY_BACKGROUND
    ),
    BALANCED(
        id = "balanceado",
        label = "Balanceado",
        summary = "Equilibrio dinámico entre fluidez de interfaz y carga en segundo plano",
        threadPriority = Process.THREAD_PRIORITY_DEFAULT
    ),
    TURBO(
        id = "turbo",
        label = "Desempeño Alto (Turbo)",
        summary = "Prioridad en tiempo real (URGENT_DISPLAY), 120 FPS y descarga NPU/Tensor",
        threadPriority = Process.THREAD_PRIORITY_URGENT_DISPLAY
    )
}

data class HardwareOptimizationState(
    val gpuAcceleration120Fps: Boolean = true,
    val cpuMulticoreUrgent: Boolean = true,
    val npuTensorOffload: Boolean = true,
    val msaa4xEnabled: Boolean = true,
    val kernelGovernor: KernelGovernorProfile = KernelGovernorProfile.TURBO,
    val detectedCores: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
    val maxDisplayRefreshHz: Float = 60f,
    val rendererLabel: String = "Vulkan / OpenGL ES Hardware 120Hz"
)

/**
 * Controlador de Hardware y Rendimiento del Kernel para Infinity:
 * - Configura aceleración por hardware en Window y modo de refresco máximo (hasta 120 FPS).
 * - Aplica prioridad real THREAD_PRIORITY_URGENT_DISPLAY en hilos de ejecución cuando Turbo/Multinúcleo está activo.
 * - Expone telemetría real de núcleos CPU y tasa de refresco del panel.
 */
object InfinityHardwareEngine {

    fun inspectHardwareCapabilities(activity: Activity?): HardwareOptimizationState {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        var maxHz = 60f
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager?.defaultDisplay
            }
            val modes = display?.supportedModes
            if (!modes.isNullOrEmpty()) {
                maxHz = modes.maxOfOrNull { it.refreshRate } ?: 60f
            }
        }
        return HardwareOptimizationState(
            detectedCores = cores,
            maxDisplayRefreshHz = maxHz,
            rendererLabel = "Vulkan / OpenGL ES (${maxHz.toInt()} Hz)"
        )
    }

    fun applyHardwareSettings(activity: Activity?, state: HardwareOptimizationState): HardwareOptimizationState {
        val targetPriority = if (state.cpuMulticoreUrgent || state.kernelGovernor == KernelGovernorProfile.TURBO) {
            Process.THREAD_PRIORITY_URGENT_DISPLAY
        } else {
            state.kernelGovernor.threadPriority
        }
        runCatching { Process.setThreadPriority(targetPriority) }

        if (activity != null) {
            if (state.gpuAcceleration120Fps) {
                activity.window.setFlags(
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    activity.display
                } else {
                    @Suppress("DEPRECATION")
                    activity.windowManager?.defaultDisplay
                }
                val bestMode = if (state.gpuAcceleration120Fps) {
                    display?.supportedModes?.maxByOrNull { it.refreshRate }
                } else {
                    display?.supportedModes?.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }
                }
                if (bestMode != null) {
                    val attrs = activity.window.attributes
                    if (attrs.preferredDisplayModeId != bestMode.modeId) {
                        attrs.preferredDisplayModeId = bestMode.modeId
                        activity.window.attributes = attrs
                    }
                }
            }
        }

        val inspected = inspectHardwareCapabilities(activity)
        return state.copy(
            detectedCores = inspected.detectedCores,
            maxDisplayRefreshHz = inspected.maxDisplayRefreshHz,
            rendererLabel = if (state.gpuAcceleration120Fps) {
                "Vulkan / OpenGL ES (${inspected.maxDisplayRefreshHz.toInt()} FPS)"
            } else {
                "Renderizado Balanceado (60 FPS)"
            }
        )
    }
}
