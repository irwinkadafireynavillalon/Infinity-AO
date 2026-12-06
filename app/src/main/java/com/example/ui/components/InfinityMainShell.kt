package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.viewmodel.KdfUiState
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

val InfBgDeep = Color(0xFF070A12)
val InfSurfaceCard = Color(0xFF0D121F)
val InfSurfaceDrawer = Color(0xFF0A0E19)
val InfSurfaceInput = Color(0xFF101626)
val InfBorderSubtle = Color(0xFF1E2942)
val InfCyanMint = Color(0xFF00E5B8)
val InfElectricCyan = Color(0xFF00E5FF)
val InfNeonPurple = Color(0xFF8A2BE2)
val InfSoftGold = Color(0xFFFFD700)
val InfTextPrimary = Color(0xFFF3F6FA)
val InfTextMuted = Color(0xFF8E9BB0)

enum class InfinityDestination(val title: String) {
    CHAT("Infinity"),
    TERMINAL_LOCAL("Terminal local"),
    TALLER("Taller"),
    STUDIO("Studio"),
    MEDIA("Media"),
    SEGURIDAD("Seguridad"),
    SISTEMA("Sistema"),
    DISPOSITIVO("Sistema del dispositivo"),
    ARCHIVOS("Archivos"),
    MCP("Cliente y catálogo MCP"),
    PORTAL_ADMIN("Portal administrativo"),
    MEMORIA_RAG("Memoria · RAG"),
    ESTUDIOS("Estudios · Tutor y aprendizaje"),
    TERMINAL_COMPARTIDA("Terminal local compartida"),
    SETTINGS("Ajustes de Infinity")
}

data class InfinityDrawerModuleItem(
    val destination: InfinityDestination,
    val label: String,
    val icon: ImageVector,
    val statusText: String,
    val isHighlighted: Boolean = false
)

@Composable
fun InfinityLogoMark(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val a = w * 0.40f
        val path = Path()
        val steps = 90
        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * (2f * Math.PI.toFloat())
            val denom = 1f + sin(t) * sin(t)
            val x = cx + (a * cos(t)) / denom
            val y = cy + (a * sin(t) * cos(t)) / denom * 1.18f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        val glowBrush = Brush.linearGradient(
            colors = listOf(InfCyanMint, InfElectricCyan, InfNeonPurple),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                listOf(
                    InfCyanMint.copy(alpha = 0.28f),
                    InfNeonPurple.copy(alpha = 0.28f)
                )
            ),
            style = Stroke(width = size.toPx() * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            brush = glowBrush,
            style = Stroke(width = size.toPx() * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun InfinityTopBar(
    currentDestination: InfinityDestination,
    isServerOnline: Boolean,
    onOpenDrawer: () -> Unit,
    onBackToChat: () -> Unit,
    onOpenConstructor: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        color = InfBgDeep,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (currentDestination == InfinityDestination.CHAT) {
                                onOpenDrawer()
                            } else {
                                onBackToChat()
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("infinity_topbar_nav_btn")
                    ) {
                        Icon(
                            imageVector = if (currentDestination == InfinityDestination.CHAT) {
                                Icons.Default.Menu
                            } else {
                                Icons.AutoMirrored.Filled.ArrowBack
                            },
                            contentDescription = if (currentDestination == InfinityDestination.CHAT) {
                                "Abrir menú de Infinity"
                            } else {
                                "Volver al chat"
                            },
                            tint = InfTextPrimary
                        )
                    }

                    InfinityLogoMark(size = 24.dp)

                    Text(
                        text = currentDestination.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = InfTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val kdfColors = com.example.ui.theme.LocalKdfColors.current
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (currentDestination == InfinityDestination.STUDIO) {
                            Color(0xFF172736)
                        } else {
                            InfSurfaceCard
                        },
                        modifier = Modifier
                            .border(
                                width = 1.1.dp,
                                brush = kdfColors.goldSilverBorderBrush,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (currentDestination == InfinityDestination.STUDIO) {
                                    onBackToChat()
                                } else {
                                    onOpenConstructor()
                                }
                            }
                            .testTag("infinity_constructor_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoFixHigh,
                                contentDescription = "Studio",
                                tint = InfCyanMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Studio",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InfTextPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isServerOnline) InfCyanMint else InfElectricCyan.copy(alpha = 0.65f))
                    )
                }
            }
            HorizontalDivider(color = InfBorderSubtle.copy(alpha = 0.7f), thickness = 0.8.dp)
        }
    }
}

@Composable
fun InfinityNavigationDrawerContent(
    uiState: KdfUiState,
    currentDestination: InfinityDestination,
    onCloseDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (Long) -> Unit,
    onSelectDestination: (InfinityDestination) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var modulesExpanded by remember { mutableStateOf(true) }

    val modulesList = remember(uiState.isNetworkReachable, uiState.supabaseVectorStatus) {
        listOf(
            InfinityDrawerModuleItem(InfinityDestination.TERMINAL_LOCAL, "Terminal local", Icons.Default.Terminal, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.TALLER, "Taller", Icons.Default.Build, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.STUDIO, "Studio", Icons.Default.Code, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.MEDIA, "Media", Icons.Default.GraphicEq, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.SEGURIDAD, "Seguridad", Icons.Default.Shield, "En línea"),
            InfinityDrawerModuleItem(
                InfinityDestination.SISTEMA,
                "Sistema",
                Icons.Default.Dns,
                "En línea",
                isHighlighted = true
            ),
            InfinityDrawerModuleItem(InfinityDestination.DISPOSITIVO, "Sistema del dispositivo", Icons.Default.PhoneAndroid, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.ARCHIVOS, "Archivos", Icons.Default.FolderOpen, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.MCP, "Cliente y catálogo MCP", Icons.Default.Hub, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.PORTAL_ADMIN, "Portal administrativo", Icons.Default.AdminPanelSettings, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.MEMORIA_RAG, "Memoria · RAG", Icons.Default.Memory, "Supabase"),
            InfinityDrawerModuleItem(InfinityDestination.ESTUDIOS, "Estudios · Tutor y aprendizaje", Icons.Default.School, "En línea"),
            InfinityDrawerModuleItem(InfinityDestination.TERMINAL_COMPARTIDA, "Terminal local compartida", Icons.Default.Share, "En línea")
        )
    }

    ModalDrawerSheet(
        drawerContainerColor = InfSurfaceDrawer,
        drawerContentColor = InfTextPrimary,
        modifier = Modifier.width(310.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Drawer Header: ∞ INFINITY + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfinityLogoMark(size = 24.dp)
                    Text(
                        text = "INFINITY",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp,
                        color = InfTextPrimary
                    )
                }
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar menú", tint = InfTextMuted)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Prominent "+ Nueva charla" pill button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InfCyanMint,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNewChat()
                        onCloseDrawer()
                    }
                    .testTag("drawer_new_chat_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color(0xFF051314),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Nueva charla",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF051314)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Scrollable body: HISTORIAL + Módulos de Infinity (12)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "HISTORIAL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = InfTextMuted
                )

                uiState.chatSessions.forEach { session ->
                    val isSelected = uiState.activeChatSessionId == session.id && currentDestination == InfinityDestination.CHAT
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Color(0xFF142132) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSession(session.id)
                                onSelectDestination(InfinityDestination.CHAT)
                                onCloseDrawer()
                            }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                            Text(
                                text = session.title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = InfTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = session.timestamp,
                                fontSize = 11.sp,
                                color = InfTextMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Expandable "Módulos de Infinity (12)" card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = InfSurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { modulesExpanded = !modulesExpanded }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Extension,
                                    contentDescription = null,
                                    tint = InfElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Módulos de Infinity",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InfTextPrimary
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF172738)
                                ) {
                                    Text(
                                        text = "${modulesList.size}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InfCyanMint,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (modulesExpanded) "−" else "+",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = InfTextMuted
                            )
                        }

                        AnimatedVisibility(visible = modulesExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                modulesList.forEach { mod ->
                                    val isModActive = currentDestination == mod.destination
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            isModActive -> Color(0xFF132F38)
                                            mod.isHighlighted -> Color(0xFF10242B)
                                            else -> Color.Transparent
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isModActive) {
                                                    Modifier.border(0.9.dp, InfCyanMint.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                                } else Modifier
                                            )
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectDestination(mod.destination)
                                                onCloseDrawer()
                                            }
                                            .testTag("drawer_module_${mod.destination.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = mod.icon,
                                                    contentDescription = mod.label,
                                                    tint = if (isModActive || mod.isHighlighted) InfCyanMint else InfTextMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = mod.label,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (isModActive) FontWeight.Bold else FontWeight.Medium,
                                                    color = InfTextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = mod.statusText,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (mod.statusText == "Supabase") InfElectricCyan else InfTextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = InfBorderSubtle.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 8.dp))

            // Bottom pinned "Ajustes de Infinity"
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (currentDestination == InfinityDestination.SETTINGS) Color(0xFF142434) else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDestination(InfinityDestination.SETTINGS)
                        onCloseDrawer()
                    }
                    .testTag("drawer_settings_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Ajustes de Infinity",
                        tint = InfElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ajustes de Infinity",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InfTextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun InfinityChatScreen(
    uiState: KdfUiState,
    voiceRecognizedDraft: String,
    onConsumeVoiceDraft: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenFilePicker: () -> Unit,
    onOpenImagePicker: () -> Unit = onOpenFilePicker,
    onClearAttachedFile: () -> Unit,
    onStartVoiceInput: () -> Unit,
    onSpeakText: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onRetryMessage: (Long) -> Unit,
    onRunSuggestedCommand: (String) -> Unit,
    onOpenEnginesSheet: () -> Unit = {},
    onOpenTerminalShortcut: () -> Unit = {},
    onOpenPermissionsShortcut: () -> Unit = {},
    onOpenLiveShortcut: () -> Unit = {},
    onCancelInference: () -> Unit = {}
) {
    val haptics = LocalHapticFeedback.current
    val kdfColors = com.example.ui.theme.LocalKdfColors.current
    var promptText by remember { mutableStateOf("") }
    var showAttachMenu by remember { mutableStateOf(false) }

    val activeEngine = remember(uiState.selectedIntegratedEngineId) {
        InfinityIntegratedEngine.entries.find { it.id == uiState.selectedIntegratedEngineId }
            ?: InfinityIntegratedEngine.GEMINI_AI
    }

    LaunchedEffect(voiceRecognizedDraft) {
        if (voiceRecognizedDraft.isNotBlank()) {
            promptText = voiceRecognizedDraft
            onConsumeVoiceDraft()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
    ) {
        // Minimal Integrated Engine + 3 Shortcuts Strip (Terminal, Permisos, Infinity Live)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = InfSurfaceCard,
                modifier = Modifier
                    .weight(1f)
                    .border(1.1.dp, kdfColors.goldSilverBorderBrush, RoundedCornerShape(50))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenEnginesSheet()
                    }
                    .testTag("infinity_engines_selector_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    EngineBrandVectorIcon(engine = activeEngine, modifier = Modifier.size(18.dp))
                    Text(
                        text = activeEngine.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = InfTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Motores IA",
                        tint = com.example.ui.theme.KdfGoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = InfSurfaceCard,
                modifier = Modifier
                    .size(38.dp)
                    .border(1.dp, InfBorderSubtle, CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenTerminalShortcut()
                    }
                    .testTag("infinity_shortcut_terminal")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Terminal, contentDescription = "Terminal", tint = InfCyanMint, modifier = Modifier.size(18.dp))
                }
            }

            Surface(
                shape = CircleShape,
                color = InfSurfaceCard,
                modifier = Modifier
                    .size(38.dp)
                    .border(1.dp, InfBorderSubtle, CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenPermissionsShortcut()
                    }
                    .testTag("infinity_shortcut_permissions")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Shield, contentDescription = "Permisos", tint = com.example.ui.theme.KdfGoldLight, modifier = Modifier.size(18.dp))
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF10242B),
                modifier = Modifier
                    .border(1.dp, kdfColors.goldSilverBorderBrush, RoundedCornerShape(50))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenLiveShortcut()
                    }
                    .testTag("infinity_shortcut_live")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = "Infinity Live", tint = InfCyanMint, modifier = Modifier.size(15.dp))
                    Text("Live", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                }
            }
        }

        // Main Content Area (Clean Hero when empty OR Clean Message List)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (uiState.aiExchanges.isEmpty() && !uiState.isAiResponding) {
                // Clean Minimal Hero
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        modifier = Modifier
                            .size(80.dp)
                            .border(2.dp, kdfColors.goldSilverBorderBrush, CircleShape),
                        color = Color.Transparent
                    ) {
                        Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_launcher_custom),
                            contentDescription = "Logo Infinity LuX",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Infinity",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(brush = kdfColors.goldSilverTextBrush)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Orquestador central sin puertos (${uiState.hardwareState.kernelGovernor.label} • ${uiState.hardwareState.maxDisplayRefreshHz.toInt()} Hz) • Supabase pgvector.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = InfTextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Clean Conversation Feed
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    if (uiState.isAiResponding) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = InfSurfaceCard,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .border(1.dp, InfCyanMint.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        CircularProgressIndicator(
                                            color = InfCyanMint,
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Infinity orquestando (${uiState.activeLocalAiModelId})...",
                                            fontSize = 13.sp,
                                            color = InfTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "Cancelar",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFF6B6B),
                                        modifier = Modifier.clickable { onCancelInference() }
                                    )
                                }
                            }
                        }
                    }

                    items(uiState.aiExchanges, key = { it.id }) { exchange ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // User Bubble (Right)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                                    color = Color(0xFF132534),
                                    modifier = Modifier
                                        .widthIn(max = 310.dp)
                                        .border(1.dp, InfCyanMint.copy(alpha = 0.45f), RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        val bubbleBitmap = remember(exchange.attachedImagePath) {
                                            loadCachedImageBitmap(exchange.attachedImagePath)
                                        }
                                        if (bubbleBitmap != null) {
                                            Image(
                                                bitmap = bubbleBitmap,
                                                contentDescription = exchange.attachedFileName ?: "Imagen enviada",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 120.dp, max = 210.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        if (!exchange.attachedFileName.isNullOrBlank()) {
                                            Text(
                                                text = if (bubbleBitmap != null) "🖼️ ${exchange.attachedFileName}" else "📎 ${exchange.attachedFileName}",
                                                fontSize = 11.sp,
                                                color = InfCyanMint,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                        Text(
                                            text = exchange.userPrompt,
                                            fontSize = 14.sp,
                                            color = InfTextPrimary,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }

                            // Infinity AI Response Bubble (Left)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                                    color = InfSurfaceCard,
                                    modifier = Modifier
                                        .fillMaxWidth(0.94f)
                                        .border(
                                            1.dp,
                                            Brush.horizontalGradient(listOf(InfCyanMint.copy(alpha = 0.45f), InfNeonPurple.copy(alpha = 0.45f))),
                                            RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                InfinityLogoMark(size = 15.dp)
                                                Text(
                                                    text = "Infinity",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InfCyanMint
                                                )
                                            }
                                            Text(
                                                text = if (exchange.latencyMs > 0) "${exchange.latencyMs}ms" else exchange.timestamp,
                                                fontSize = 10.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = InfTextMuted
                                            )
                                        }

                                        SelectionContainer {
                                            Text(
                                                text = exchange.aiResponse,
                                                fontSize = 14.sp,
                                                color = InfTextPrimary,
                                                lineHeight = 20.sp
                                            )
                                        }

                                        if (exchange.suggestedCommand.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFF090D16),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(0.8.dp, InfBorderSubtle, RoundedCornerShape(10.dp))
                                                    .clickable { onRunSuggestedCommand(exchange.suggestedCommand) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "$ ${exchange.suggestedCommand}",
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = InfElectricCyan,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Ejecutar",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = InfCyanMint
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "🔊 Escuchar",
                                                fontSize = 11.5.sp,
                                                color = InfTextMuted,
                                                modifier = Modifier.clickable { onSpeakText(exchange.aiResponse) }
                                            )
                                            Text(
                                                text = "📋 Copiar",
                                                fontSize = 11.5.sp,
                                                color = InfTextMuted,
                                                modifier = Modifier.clickable { onCopyText(exchange.aiResponse) }
                                            )
                                            if (exchange.status == ChatMessageStatus.ERROR) {
                                                Text(
                                                    text = "↻ Reintentar",
                                                    fontSize = 11.5.sp,
                                                    color = InfCyanMint,
                                                    modifier = Modifier.clickable { onRetryMessage(exchange.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Single Clean Docked Bottom Input Bar with Quick Macros
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(InfBgDeep)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Pair("⚡ EDL 9008", "adb reboot edl && ./scripts/edl_flasher.sh"),
                    Pair("🧹 Limpiar Caché", "./scripts/memory_cleaner.sh --wipe-cache --dalvik"),
                    Pair("📊 Métricas GPU/CPU", "dumpsys gfxinfo && cat /sys/devices/system/cpu/cpu*/cpufreq/scaling_cur_freq"),
                    Pair("🤖 Setup Gemma3", "infinity setup-gemma3 --model gemma-3-270m"),
                    Pair("🔗 Sync Supabase", "infinity relay --sync-supabase --vector-embed")
                ).forEach { (label, cmd) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = InfSurfaceCard,
                        modifier = Modifier
                            .border(0.8.dp, com.example.ui.theme.LocalKdfColors.current.goldSilverBorderBrush, RoundedCornerShape(8.dp))
                            .clickable { onRunSuggestedCommand(cmd) }
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InfCyanMint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            uiState.attachedFile?.let { file ->
                val previewBitmap = remember(file.localFilePath) {
                    loadCachedImageBitmap(file.localFilePath)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfSurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.8.dp, InfCyanMint.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = file.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(0.8.dp, InfCyanMint.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${if (file.isImage) "🖼️" else "📎"} ${file.name} (${(file.sizeBytes / 1024).coerceAtLeast(1)} KB)",
                                fontSize = 11.5.sp,
                                color = InfCyanMint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (file.isImage) {
                                Text(
                                    text = "Imagen lista • escribe una pregunta o presiona Enviar",
                                    fontSize = 10.sp,
                                    color = InfTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Quitar adjunto",
                            tint = InfTextMuted,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onClearAttachedFile() }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    Surface(
                        shape = CircleShape,
                        color = InfSurfaceInput,
                        modifier = Modifier
                            .size(44.dp)
                            .border(1.dp, InfBorderSubtle, CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showAttachMenu = true
                            }
                            .testTag("infinity_attach_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AttachFile,
                                contentDescription = "Adjuntar imagen o archivo",
                                tint = InfTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showAttachMenu,
                        onDismissRequest = { showAttachMenu = false },
                        containerColor = InfSurfaceCard
                    ) {
                        DropdownMenuItem(
                            text = { Text("Elegir imagen / foto", color = InfTextPrimary, fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Image, contentDescription = null, tint = InfCyanMint)
                            },
                            onClick = {
                                showAttachMenu = false
                                onOpenImagePicker()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Adjuntar archivo o ZIP", color = InfTextPrimary, fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.AttachFile, contentDescription = null, tint = InfElectricCyan)
                            },
                            onClick = {
                                showAttachMenu = false
                                onOpenFilePicker()
                            }
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = InfSurfaceInput,
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.dp, InfBorderSubtle, CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStartVoiceInput()
                        }
                        .testTag("infinity_mic_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Dictado por voz",
                            tint = InfTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = InfSurfaceInput,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                        .border(1.dp, InfBorderSubtle, RoundedCornerShape(22.dp))
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (promptText.isEmpty()) {
                            Text(
                                text = "Escribe aquí... IA elige el modelo",
                                fontSize = 13.5.sp,
                                color = InfTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                color = InfTextPrimary
                            ),
                            cursorBrush = SolidColor(InfCyanMint),
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("infinity_prompt_input")
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = InfCyanMint,
                    modifier = Modifier
                        .size(46.dp)
                        .clickable(enabled = !uiState.isAiResponding) {
                            val msg = promptText.trim()
                            if (msg.isNotEmpty() || uiState.attachedFile != null) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSendMessage(msg.ifEmpty { "Analiza el archivo adjunto." })
                                promptText = ""
                            }
                        }
                        .testTag("infinity_send_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar",
                            tint = Color(0xFF051314),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun InfinityQuickCategoryChip(
    label: String,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfSurfaceCard,
        modifier = Modifier
            .border(1.dp, InfBorderSubtle, RoundedCornerShape(10.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = InfCyanMint,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

private fun loadCachedImageBitmap(path: String?): ImageBitmap? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    return runCatching {
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()
}
