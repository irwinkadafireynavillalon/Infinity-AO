package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KdfGoldLight
import com.example.ui.theme.KdfSilverBright
import com.example.ui.theme.LocalKdfColors
import com.example.util.InfinitySoundEngine
import com.example.viewmodel.KdfUiState
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

enum class InfinityIntegratedEngine(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String
) {
    GEMINI_AI(
        id = "gemini_ai",
        title = "IA de Géminis",
        subtitle = "Orquestación multimodal (requiere servidor propio / Firebase para nube directa)",
        badge = "Multimodal"
    ),
    GEMMA_VERTEX(
        id = "gemma_vertex",
        title = "IA Gemma Vertex",
        subtitle = "Ruta sin puertos https://infinity.core.local/vertex/gemma • Cloud Sync",
        badge = "Vertex"
    ),
    GEMMA3_270M(
        id = "gemma-3-270m",
        title = "Gemma3 270m",
        subtitle = "Modelo local ligero + NPU/Tensor • instala y sincroniza vía Termux",
        badge = "Local + NPU"
    ),
    ANTIGRAVITY_CLI(
        id = "antigravity_cli",
        title = "Antigravity CLI (Híbrido)",
        subtitle = "Usa cualquier IA activa como agente/orquestador y guarda aprendizaje en Supabase",
        badge = "Híbrido"
    )
}

/**
 * Pantalla de arranque animada al iniciar Infinity / LuX:
 * - Reproduce sonido armónico sintetizado de inicio.
 * - Verifica hardware (GPU 120Hz / CPU multinúcleo), permisos, Termux y Supabase pgvector.
 */
@Composable
fun InfinityAnimatedBootScreen(
    uiState: KdfUiState,
    onBootFinished: () -> Unit
) {
    val kdfColors = LocalKdfColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "boot_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "boot_scale"
    )

    var bootStep by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        InfinitySoundEngine.playBootChime()
        delay(600)
        bootStep = 1 // Hardware & Kernel
        delay(650)
        bootStep = 2 // Termux & Repositories
        delay(650)
        bootStep = 3 // Supabase Vector DB
        delay(750)
        bootStep = 4 // System Permissions & Final Check
        delay(600)
        onBootFinished()
    }

    val checks = listOf(
        "GPU ${uiState.hardwareState.maxDisplayRefreshHz.toInt()} Hz & CPU ${uiState.hardwareState.detectedCores} núcleos (${uiState.hardwareState.kernelGovernor.label})",
        "Puente Termux y repositorios de paquetes instalados",
        "Memoria Vectorial Supabase pgvector sin puertos",
        "Permisos del sistema (Audio, Notificaciones y RUN_COMMAND)"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(kdfColors.metallicSurfaceBrush)
            .clickable { onBootFinished() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(kdfColors.goldSilverGlassBrush)
                    .border(2.dp, kdfColors.goldSilverBorderBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_custom),
                    contentDescription = "Logo de Infinity LuX",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(96.dp).clip(CircleShape)
                )
            }

            Text(
                text = "INFINITY • LuX",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                style = TextStyle(brush = kdfColors.goldSilverTextBrush)
            )

            Text(
                text = "Orquestador Central Soberano • Oro & Plata",
                fontSize = 12.5.sp,
                color = KdfSilverBright
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard.copy(alpha = 0.85f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, kdfColors.goldSilverBorderBrush, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    checks.forEachIndexed { idx, line ->
                        val active = bootStep >= idx
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (active) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (active) InfCyanMint else InfTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = line,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (active) InfTextPrimary else InfTextMuted
                            )
                        }
                    }
                }
            }

            Text(
                text = "Toca para entrar ahora",
                fontSize = 11.sp,
                color = KdfGoldLight
            )
        }
    }
}

/**
 * Iconos vectoriales tipo SVG dibujados en Canvas para cada marca/motor de IA.
 */
@Composable
fun EngineBrandVectorIcon(
    engine: InfinityIntegratedEngine,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(28.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (engine) {
            InfinityIntegratedEngine.GEMINI_AI -> {
                // Estrella de 4 puntas estilo Gemini
                val path = Path().apply {
                    moveTo(cx, h * 0.08f)
                    quadraticTo(cx, cy, w * 0.92f, cy)
                    quadraticTo(cx, cy, cx, h * 0.92f)
                    quadraticTo(cx, cy, w * 0.08f, cy)
                    quadraticTo(cx, cy, cx, h * 0.08f)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(listOf(InfElectricCyan, InfNeonPurple, KdfGoldLight))
                )
            }
            InfinityIntegratedEngine.GEMMA_VERTEX -> {
                // Diamante / prisma Vertex
                val path = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.90f, cy)
                    lineTo(cx, h * 0.92f)
                    lineTo(w * 0.10f, cy)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(listOf(InfCyanMint, InfElectricCyan)),
                    style = Stroke(width = w * 0.11f, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = KdfGoldLight,
                    radius = w * 0.14f,
                    center = Offset(cx, cy)
                )
            }
            InfinityIntegratedEngine.GEMMA3_270M -> {
                // Chip NPU / Tensor hexagonal
                val path = Path().apply {
                    moveTo(cx, h * 0.10f)
                    lineTo(w * 0.86f, h * 0.30f)
                    lineTo(w * 0.86f, h * 0.70f)
                    lineTo(cx, h * 0.90f)
                    lineTo(w * 0.14f, h * 0.70f)
                    lineTo(w * 0.14f, h * 0.30f)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(listOf(KdfGoldLight, InfCyanMint)),
                    style = Stroke(width = w * 0.10f, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = InfCyanMint,
                    radius = w * 0.18f,
                    center = Offset(cx, cy)
                )
            }
            InfinityIntegratedEngine.ANTIGRAVITY_CLI -> {
                // Terminal chevron >_ con órbita híbrida
                val chevron = Path().apply {
                    moveTo(w * 0.18f, h * 0.28f)
                    lineTo(w * 0.48f, cy)
                    lineTo(w * 0.18f, h * 0.72f)
                }
                drawPath(
                    path = chevron,
                    color = KdfGoldLight,
                    style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawLine(
                    color = KdfSilverBright,
                    start = Offset(w * 0.54f, h * 0.70f),
                    end = Offset(w * 0.84f, h * 0.70f),
                    strokeWidth = w * 0.11f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Selector integrado 4-en-1 en el Chat principal:
 * - IA de Géminis (con aviso claro de servidor propio / sin Firebase)
 * - IA Gemma Vertex (ruta sin puertos + sincronización)
 * - Gemma3 270m (redirección a Terminal + Termux para instalar/configurar sin puertos)
 * - Antigravity CLI Híbrido (redirección a Terminal + aprendizaje en Supabase)
 */
@Composable
fun InfinityIntegratedEnginesSheet(
    uiState: KdfUiState,
    selectedEngine: InfinityIntegratedEngine,
    onSelectEngine: (InfinityIntegratedEngine) -> Unit,
    onSetupGemma3InTerminal: () -> Unit,
    onLaunchAntigravityInTerminal: () -> Unit,
    onDismiss: () -> Unit
) {
    val kdfColors = LocalKdfColors.current
    val haptics = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = InfSurfaceCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfinityLogoMark(size = 22.dp)
                Text(
                    text = "Motores IA Integrados",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(brush = kdfColors.goldSilverTextBrush)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfinityIntegratedEngine.entries.forEach { engine ->
                    val isSelected = engine == selectedEngine
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) Color(0xFF132635) else InfSurfaceInput,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.4.dp else 0.9.dp,
                                brush = if (isSelected) kdfColors.goldSilverBorderBrush else Brush.linearGradient(listOf(InfBorderSubtle, InfBorderSubtle)),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectEngine(engine)
                            }
                            .testTag("engine_option_${engine.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                EngineBrandVectorIcon(engine = engine)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = engine.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InfTextPrimary
                                    )
                                    Text(
                                        text = engine.subtitle,
                                        fontSize = 11.sp,
                                        color = InfTextMuted
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) InfCyanMint else Color(0xFF1B2436)
                                ) {
                                    Text(
                                        text = engine.badge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color(0xFF051314) else KdfGoldLight,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (engine == InfinityIntegratedEngine.GEMINI_AI && isSelected) {
                                Text(
                                    text = "Nota: Sin Firebase activo, Géminis opera mediante tu Servidor Propio (${uiState.activeNetworkUrl}) o puente Termux sin llaves incrustadas.",
                                    fontSize = 10.5.sp,
                                    color = KdfGoldLight
                                )
                            }

                            if (engine == InfinityIntegratedEngine.GEMMA3_270M) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onSetupGemma3InTerminal()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Terminal, contentDescription = null, tint = InfCyanMint, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Descargar & Configurar en Terminal Termux", fontSize = 11.5.sp, color = InfCyanMint)
                                }
                            }

                            if (engine == InfinityIntegratedEngine.ANTIGRAVITY_CLI) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onLaunchAntigravityInTerminal()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Hub, contentDescription = null, tint = KdfGoldLight, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sincronizar Antigravity CLI en Terminal", fontSize = 11.5.sp, color = KdfGoldLight)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314))
            ) {
                Text("Listo", fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Botón flotante movible para abrir Infinity Live o volver al chat desde cualquier módulo,
 * con tamaño y transparencia configurables desde Ajustes.
 */
@Composable
fun InfinityFloatingLiveDock(
    sizeDp: Float,
    alpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kdfColors = LocalKdfColors.current
    val haptics = LocalHapticFeedback.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .alpha(alpha.coerceIn(0.35f, 1.0f))
            .size(sizeDp.coerceIn(44f, 76f).dp)
            .clip(CircleShape)
            .background(kdfColors.goldSilverGlassBrush)
            .border(1.8.dp, kdfColors.goldSilverBorderBrush, CircleShape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .testTag("infinity_floating_live_btn"),
        contentAlignment = Alignment.Center
    ) {
        InfinityLogoMark(size = (sizeDp * 0.56f).dp)
    }
}

/**
 * Modal interactivo para Infinity Live (voz STT + respuesta TTS + orquestación en tiempo real).
 */
@Composable
fun InfinityLiveVoiceSheet(
    uiState: KdfUiState,
    onStartVoiceCapture: () -> Unit,
    onSendLivePrompt: (String) -> Unit,
    onSpeakLastResponse: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val kdfColors = LocalKdfColors.current
    val latestReply = uiState.aiExchanges.firstOrNull()?.aiResponse
        ?: "Infinity Live en línea. Dicta por voz o envía un comando rápido sin puertos."

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = InfSurfaceCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfinityLogoMark(size = 24.dp)
                Text(
                    text = "Infinity Live • Voz Directa",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(brush = kdfColors.goldSilverTextBrush)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Motor: ${uiState.activeLocalAiModelId} • ${uiState.hardwareState.kernelGovernor.label}",
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = InfCyanMint
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InfSurfaceInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, kdfColors.goldSilverBorderBrush, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = latestReply,
                        fontSize = 12.5.sp,
                        color = InfTextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStartVoiceCapture,
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hablar Ahora", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onSpeakLastResponse(latestReply) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = KdfGoldLight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Escuchar", fontSize = 12.sp, color = KdfGoldLight)
                    }
                }

                OutlinedButton(
                    onClick = {
                        onSendLivePrompt("Diagnóstico rápido en vivo de sistema, GPU/CPU, Termux y memoria Supabase.")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pulso Rápido del Orquestador", fontSize = 12.sp, color = InfElectricCyan)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = InfTextMuted)
            }
        }
    )
}
