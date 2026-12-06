package com.example.ui.components

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.KernelGovernorProfile
import com.example.model.*
import com.example.service.KdfForegroundOrchestratorService
import com.example.ui.theme.KdfGoldLight
import com.example.ui.theme.KdfLaunchTheme
import com.example.ui.theme.LocalKdfColors
import com.example.viewmodel.KdfUiState

@Composable
fun InfinitySettingsScreen(
    uiState: KdfUiState,
    foregroundServiceActive: Boolean,
    onToggleForegroundService: (Boolean) -> Unit,
    onSelectTheme: (KdfLaunchTheme) -> Unit,
    onSelectLocalModel: (String) -> Unit,
    onUpdateSettings: (provider: String?, mode: String?, temp: String?, tokens: String?, sysPrompt: String?) -> Unit,
    onToggleAutoTts: (Boolean) -> Unit,
    onUpdateFloatingDock: (enabled: Boolean?, sizeDp: Float?, alpha: Float?) -> Unit = { _, _, _ -> },
    onToggleSoundEffects: (Boolean) -> Unit = {},
    onVerifyDnsAndServer: () -> Unit,
    onOpenNetworkConfig: () -> Unit,
    onOpenShareApk: () -> Unit,
    onVerifyPermissions: () -> Unit,
    onOpenModulesTools: () -> Unit,
    onOpenMcpCatalog: () -> Unit,
    onRunCapabilityAuditPrompt: () -> Unit
) {
    val context = LocalContext.current
    var tempDraft by remember(uiState.temperatureSetting) { mutableStateOf(uiState.temperatureSetting) }
    var tokensDraft by remember(uiState.maxTokensSetting) { mutableStateOf(uiState.maxTokensSetting) }
    var systemPromptDraft by remember(uiState.systemPromptSetting) { mutableStateOf(uiState.systemPromptSetting) }

    val providers = listOf("Orquestador Infinity", "Local (Sin Llama)", "Comité Multi-IA")
    val modes = listOf("Híbrido (Sin puertos)", "Servidor Propio", "Offline (Local)")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Herramientas y conexiones (Exact match to Video Frame 00:15)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Herramientas y conexiones",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = InfTextPrimary
                )

                InfinitySettingsActionCard(
                    title = "Caja de herramientas - extensiones y módulos",
                    subtitle = "Administrar módulos de Infinity (Taller, Studio, Supabase)",
                    onClick = onOpenModulesTools
                )

                InfinitySettingsActionCard(
                    title = "Conexiones MCP - Skills - Tools",
                    subtitle = "Consultar FastMCP, Comité de Agentes y herramientas activas",
                    onClick = onOpenMcpCatalog
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A2426),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, InfCyanMint, RoundedCornerShape(12.dp))
                        .clickable { onRunCapabilityAuditPrompt() }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "¿Qué le falta a Infinity?",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InfCyanMint
                        )
                        Text(
                            text = "Analiza capacidades reales y muestra recomendaciones.",
                            fontSize = 11.5.sp,
                            color = InfTextMuted
                        )
                    }
                }
            }
        }

        // 2. Proveedor / Modelo / Modo + Temperatura & Max Tokens
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Orquestación y Motor Único (Sin Puertos)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = InfTextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfinityCycleField(
                        label = "Proveedor de IA:",
                        value = uiState.aiProviderMode,
                        onClick = {
                            val next = providers[(providers.indexOf(uiState.aiProviderMode) + 1) % providers.size]
                            onUpdateSettings(next, null, null, null, null)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    InfinityCycleField(
                        label = "Modelo:",
                        value = uiState.activeLocalAiModelId,
                        onClick = {
                            val models = KdfRepositoryData.localAiModels.map { it.id }
                            val next = models[(models.indexOf(uiState.activeLocalAiModelId) + 1) % models.size]
                            onSelectLocalModel(next)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    InfinityCycleField(
                        label = "Modo:",
                        value = uiState.routingModeLabel,
                        onClick = {
                            val next = modes[(modes.indexOf(uiState.routingModeLabel) + 1) % modes.size]
                            onUpdateSettings(null, next, null, null, null)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Inferencia unificada sin puertos (Sin Llama). Puente Termux: ${uiState.engineSnapshot.termuxDiagnostics.statusMessage}",
                    fontSize = 11.sp,
                    color = InfTextMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfinityOutlinedField(
                        value = tempDraft,
                        onValueChange = {
                            tempDraft = it
                            onUpdateSettings(null, null, it, null, null)
                        },
                        label = "Temperatura",
                        modifier = Modifier.weight(1f)
                    )
                    InfinityOutlinedField(
                        value = tokensDraft,
                        onValueChange = {
                            tokensDraft = it
                            onUpdateSettings(null, null, null, it, null)
                        },
                        label = "Max Tokens",
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InfSurfaceInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, InfBorderSubtle, RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Servidor Propio: ${uiState.activeNetworkUrl}",
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = InfCyanMint
                        )
                        Text(
                            text = uiState.supabaseVectorStatus,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = InfTextMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenNetworkConfig,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Rutas Servidor", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onOpenShareApk,
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Compartir APK", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Apariencia global · Infinity / LuX & Sistema
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Apariencia global · Infinity / LuX",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = InfCyanMint
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KdfLaunchTheme.entries.forEach { theme ->
                        InfinityPillChip(
                            label = theme.title,
                            selected = uiState.selectedTheme == theme,
                            onClick = { onSelectTheme(theme) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Voz automática (TTS es-MX)", fontSize = 13.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                        Text("Lee respuestas del orquestador en voz alta", fontSize = 11.sp, color = InfTextMuted)
                    }
                    Switch(checked = uiState.autoTtsEnabled, onCheckedChange = onToggleAutoTts)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sonidos propios (Arranque y Alertas)", fontSize = 13.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                        Text("Audio sintetizado al iniciar animación y en notificaciones", fontSize = 11.sp, color = InfTextMuted)
                    }
                    Switch(checked = uiState.soundEffectsEnabled, onCheckedChange = onToggleSoundEffects)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Botón Flotante Infinity Live", fontSize = 13.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                        Text("Acceso rápido movible sobre otros módulos", fontSize = 11.sp, color = InfTextMuted)
                    }
                    Switch(
                        checked = uiState.floatingDockEnabled,
                        onCheckedChange = { onUpdateFloatingDock(it, null, null) }
                    )
                }

                if (uiState.floatingDockEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Tamaño botón flotante: ${uiState.floatingDockSizeDp.toInt()} dp",
                            fontSize = 11.5.sp,
                            color = KdfGoldLight
                        )
                        Slider(
                            value = uiState.floatingDockSizeDp,
                            onValueChange = { onUpdateFloatingDock(null, it, null) },
                            valueRange = 44f..76f
                        )
                        Text(
                            text = "Transparencia: ${(uiState.floatingDockAlpha * 100).toInt()}%",
                            fontSize = 11.5.sp,
                            color = InfCyanMint
                        )
                        Slider(
                            value = uiState.floatingDockAlpha,
                            onValueChange = { onUpdateFloatingDock(null, null, it) },
                            valueRange = 0.35f..1.0f
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Servicio Persistente AINEK", fontSize = 13.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                        Text("Ejecución en segundo plano (START_STICKY • URGENT_DISPLAY)", fontSize = 11.sp, color = InfTextMuted)
                    }
                    Switch(
                        checked = foregroundServiceActive,
                        onCheckedChange = { enabled ->
                            onToggleForegroundService(enabled)
                            val svc = Intent(context, KdfForegroundOrchestratorService::class.java).apply {
                                putExtra(KdfForegroundOrchestratorService.EXTRA_URGENT_PRIORITY, uiState.hardwareState.cpuMulticoreUrgent)
                                putExtra(KdfForegroundOrchestratorService.EXTRA_PLAY_CHIME, enabled)
                            }
                            runCatching {
                                if (enabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc)
                                    else context.startService(svc)
                                } else {
                                    context.stopService(svc)
                                }
                            }
                        }
                    )
                }

                InfinityOutlinedField(
                    value = systemPromptDraft,
                    onValueChange = {
                        systemPromptDraft = it
                        onUpdateSettings(null, null, null, null, it)
                    },
                    label = "System Prompt del Orquestador",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onVerifyPermissions,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Auditar Permisos", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            onVerifyDnsAndServer()
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = android.net.Uri.fromParts("package", context.packageName, null)
                                })
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ajustes Android", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfinitySettingsActionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfSurfaceInput,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InfTextPrimary)
            Text(text = subtitle, fontSize = 11.sp, color = InfTextMuted)
        }
    }
}

@Composable
private fun InfinityCycleField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, fontSize = 10.5.sp, color = InfTextMuted)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = InfSurfaceInput,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfBorderSubtle, RoundedCornerShape(10.dp))
                .clickable { onClick() }
        ) {
            Text(
                text = value,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = InfTextPrimary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun InfinitySystemDashboardView(
    uiState: KdfUiState,
    onAutoScan: () -> Unit,
    onFetchMetrics: () -> Unit,
    onSelectLocalModel: (String) -> Unit,
    onOpenShareApk: () -> Unit,
    onRequestTermuxPermission: () -> Unit = {},
    onRefreshEngineStatus: () -> Unit = {},
    onUpdateHardware: (gpu120: Boolean?, cpuMulticore: Boolean?, npuTensor: Boolean?, msaa4x: Boolean?, governor: KernelGovernorProfile?) -> Unit = { _, _, _, _, _ -> }
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfCyanMint.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Jerarquía AINEK", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                        Text(
                            text = "↻ Escaneo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = InfElectricCyan,
                            modifier = Modifier.clickable {
                                onAutoScan()
                                onFetchMetrics()
                            }
                        )
                    }
                    Text(
                        text = uiState.ainekSnapshot.hierarchyPath,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = InfTextPrimary
                    )
                    Text(
                        text = "Disponibilidad: ${uiState.ainekSnapshot.availabilityMode}",
                        fontSize = 11.5.sp,
                        color = InfTextMuted
                    )
                    Text(
                        text = uiState.supabaseVectorStatus,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = InfElectricCyan
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Servicios Interconectados (Sin Puertos)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = InfTextPrimary
                    )
                    uiState.infinityServices.forEach { svc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(InfSurfaceInput)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(svc.name, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = InfTextPrimary)
                                Text("${svc.routePath} • ${svc.responsibility}", fontSize = 10.5.sp, color = InfTextMuted)
                            }
                            Text(svc.statusLabel, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                        }
                    }
                }
            }
        }

        item {
            val snap = uiState.engineSnapshot
            val termuxDiag = snap.termuxDiagnostics
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Motor y Modelos Infinity", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                        Text(
                            text = "↻ Verificar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = InfElectricCyan,
                            modifier = Modifier.clickable { onRefreshEngineStatus() }
                        )
                    }
                    Text(
                        text = "Puente Termux: ${termuxDiag.statusMessage}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (termuxDiag.hasRunCommandPermission) InfCyanMint else InfElectricCyan
                    )
                    Text(
                        text = termuxDiag.setupRequirementHint,
                        fontSize = 11.sp,
                        color = InfTextMuted
                    )
                    if (!termuxDiag.hasRunCommandPermission) {
                        OutlinedButton(
                            onClick = onRequestTermuxPermission,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Conceder permiso RUN_COMMAND", fontSize = 12.sp, color = InfCyanMint)
                        }
                    }
                    Text(
                        text = "Contrato activo: ${snap.activeModule.name} (${snap.activeModule.cliSubcommand}) • ${snap.lastExecutionSource}",
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = InfTextPrimary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KdfRepositoryData.localAiModels.forEach { model ->
                            InfinityPillChip(
                                label = model.id,
                                selected = uiState.activeLocalAiModelId == model.id,
                                onClick = { onSelectLocalModel(model.id) }
                            )
                        }
                    }
                }
            }
        }

        item {
            val hw = uiState.hardwareState
            val kdfColors = LocalKdfColors.current
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.1.dp, kdfColors.goldSilverBorderBrush, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Hardware & Gobernador del Kernel",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = KdfGoldLight
                    )
                    Text(
                        text = "${hw.rendererLabel} • ${hw.detectedCores} núcleos CPU",
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = InfCyanMint
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aceleración GPU (Vulkan / OpenGL ES)", fontSize = 12.5.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                            Text("Renderizado por hardware hasta 120 FPS", fontSize = 10.5.sp, color = InfTextMuted)
                        }
                        Switch(checked = hw.gpuAcceleration120Fps, onCheckedChange = { onUpdateHardware(it, null, null, null, null) })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Asignación Multinúcleo CPU", fontSize = 12.5.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                            Text("Prioridad THREAD_PRIORITY_URGENT_DISPLAY", fontSize = 10.5.sp, color = InfTextMuted)
                        }
                        Switch(checked = hw.cpuMulticoreUrgent, onCheckedChange = { onUpdateHardware(null, it, null, null, null) })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Inferencia NPU / Tensor (Gemma3 270m)", fontSize = 12.5.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                            Text("Descarga matemática local sin puertos", fontSize = 10.5.sp, color = InfTextMuted)
                        }
                        Switch(checked = hw.npuTensorOffload, onCheckedChange = { onUpdateHardware(null, null, it, null, null) })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anti-Aliasing 4x MSAA (Oro y Plata)", fontSize = 12.5.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                            Text("Suavizado de bordes metálicos en Compose", fontSize = 10.5.sp, color = InfTextMuted)
                        }
                        Switch(checked = hw.msaa4xEnabled, onCheckedChange = { onUpdateHardware(null, null, null, it, null) })
                    }
                    Text(
                        text = "Perfil del Kernel:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InfTextPrimary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KernelGovernorProfile.entries.forEach { profile ->
                            InfinityPillChip(
                                label = profile.label,
                                selected = hw.kernelGovernor == profile,
                                onClick = { onUpdateHardware(null, null, null, null, profile) }
                            )
                        }
                    }
                    Text(
                        text = hw.kernelGovernor.summary,
                        fontSize = 10.5.sp,
                        color = InfTextMuted
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfCyanMint.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "APKs creadas e instaladas (.apk)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = InfTextPrimary
                    )
                    Text(
                        text = "Compilaciones listas en el servidor: ${uiState.termuxBuildStatus}",
                        fontSize = 11.5.sp,
                        color = InfTextMuted
                    )
                    Button(
                        onClick = onOpenShareApk,
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Gestionar y Compartir APKs (.apk)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun InfinitySupabaseMemoryView(
    uiState: KdfUiState,
    onSearchVectors: (String) -> Unit
) {
    var query by remember { mutableStateOf("Infinity AINEK Supabase") }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfCyanMint.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Memoria Vectorial • Supabase pgvector", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                    Text(uiState.supabaseVectorStatus, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, color = InfTextMuted)
                    InfinityOutlinedField(
                        value = query,
                        onValueChange = { query = it },
                        label = "Consulta semántica en Supabase",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSearchVectors(query) },
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buscar en Memoria Vectorial", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        items(uiState.ragSearchResults) { doc ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${doc.docId} • ${doc.title}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary, modifier = Modifier.weight(1f))
                        Text("Score ${doc.similarityScore}", fontSize = 11.sp, color = InfCyanMint, fontFamily = FontFamily.Monospace)
                    }
                    Text(doc.snippet, fontSize = 12.sp, color = InfTextMuted)
                    Text(doc.sourcePath, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, color = InfElectricCyan)
                }
            }
        }
    }
}

@Composable
fun InfinityMcpCatalogView(
    uiState: KdfUiState,
    onSelectAgent: (AncRelayAgent) -> Unit,
    onTriggerRelay: (String) -> Unit,
    onFetchBitacora: () -> Unit
) {
    var missionDraft by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Comité de Agentes & Catálogo FastMCP", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KdfRepositoryData.ancRelayAgents.forEach { agent ->
                            InfinityPillChip(
                                label = "${agent.badgeEmoji} ${agent.name}",
                                selected = uiState.selectedAncAgent.id == agent.id,
                                onClick = { onSelectAgent(agent) }
                            )
                        }
                    }
                    Text(
                        text = "${uiState.selectedAncAgent.role}: ${uiState.selectedAncAgent.description}",
                        fontSize = 12.sp,
                        color = InfTextMuted
                    )
                    InfinityOutlinedField(
                        value = missionDraft,
                        onValueChange = { missionDraft = it },
                        label = "Misión MCP / Relevo de Agentes",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onTriggerRelay(
                                    missionDraft.ifBlank {
                                        "Relevo MCP (${uiState.selectedAncAgent.name}) con auditoría OpenClaw"
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Iniciar Relevo", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onFetchBitacora, modifier = Modifier.weight(1f)) {
                            Text("Actualizar Bitácora")
                        }
                    }
                }
            }
        }
        items(uiState.relayBitacora) { entry ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${entry.id} • ${entry.agentName}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                        Text(entry.status, fontSize = 10.5.sp, color = InfElectricCyan)
                    }
                    Text(entry.mission, fontSize = 12.sp, color = InfTextPrimary)
                    Text(entry.crossApprovedBy, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, color = InfTextMuted)
                }
            }
        }
    }
}

@Composable
fun InfinityTerminalView(
    uiState: KdfUiState,
    isSharedMode: Boolean = false,
    onExecuteCustomCommand: (String) -> Unit,
    onExecuteCloudShell: (String) -> Unit,
    onPrepareTermuxPreset: (String) -> Unit = {}
) {
    var cmdInput by remember(uiState.terminalDraftCommand, isSharedMode) {
        mutableStateOf(
            if (isSharedMode) "infinity relay --sync-supabase --cloud-shell"
            else uiState.terminalDraftCommand
        )
    }
    val virtualKeys = listOf("ESC", "TAB", "CTRL", "ALT", "|", "~", "/")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isSharedMode) "Terminal Compartida & Cloud Shell" else "Terminal Local & Termux Sin Puertos",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSharedMode) InfElectricCyan else InfCyanMint
                    )
                    Text(
                        text = if (isSharedMode) {
                            "Sesión multi-agente compartida vía Servidor Propio (/api/v1/func4/cloud-shell)"
                        } else {
                            "Puente Termux: ${uiState.engineSnapshot.termuxDiagnostics.statusMessage}"
                        },
                        fontSize = 11.sp,
                        color = InfTextMuted
                    )

                    InfinityOutlinedField(
                        value = cmdInput,
                        onValueChange = { cmdInput = it },
                        label = "Comando a ejecutar",
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!isSharedMode) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            virtualKeys.forEach { keyLabel ->
                                InfinityPillChip(
                                    label = keyLabel,
                                    selected = false,
                                    onClick = {
                                        val token = when (keyLabel) {
                                            "TAB" -> "  "
                                            "|" -> " | "
                                            "~" -> "~/"
                                            "/" -> "/"
                                            else -> ""
                                        }
                                        if (token.isNotEmpty()) cmdInput += token
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            InfinityPillChip(
                                label = "Paquetes Base",
                                selected = false,
                                onClick = {
                                    val cmd = "pkg update -y && pkg install -y python git openjdk-17 nodejs clang curl"
                                    cmdInput = cmd
                                    onPrepareTermuxPreset(cmd)
                                }
                            )
                            InfinityPillChip(
                                label = "Setup Gemma3 270m",
                                selected = false,
                                onClick = {
                                    val cmd = "pkg install -y python git clang cmake curl && infinity setup-gemma3 --model gemma-3-270m --endpoint https://infinity.core.local/gemma3"
                                    cmdInput = cmd
                                    onPrepareTermuxPreset(cmd)
                                }
                            )
                            InfinityPillChip(
                                label = "Sync Antigravity CLI",
                                selected = false,
                                onClick = {
                                    val cmd = "infinity antigravity --hybrid --sync-memory supabase"
                                    cmdInput = cmd
                                    onPrepareTermuxPreset(cmd)
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (!isSharedMode) {
                            Button(
                                onClick = { onExecuteCustomCommand(cmdInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ejecutar Local", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onPrepareTermuxPreset(cmdInput) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Enviar a Termux")
                            }
                        } else {
                            Button(
                                onClick = { onExecuteCloudShell(cmdInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = InfElectricCyan, contentColor = Color(0xFF051314)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Ejecutar en Cloud Shell Compartida", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if (isSharedMode) {
            items(uiState.cloudShellLogs) { line ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A0F1A),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.8.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = line,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = InfElectricCyan,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        } else {
            items(uiState.consoleLogs.take(15)) { entry ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A0F1A),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.8.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("[${entry.timestamp}] ${entry.module} $ ${entry.command}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = InfCyanMint)
                        entry.outputLines.forEach { line ->
                            Text(line, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, color = InfTextMuted)
                        }
                    }
                }
            }
        }
    }
}
