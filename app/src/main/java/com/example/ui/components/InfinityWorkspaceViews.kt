package com.example.ui.components

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.service.KdfForegroundOrchestratorService
import com.example.util.DeviceFileBrowserHelper
import com.example.util.DeviceFileNode
import com.example.viewmodel.KdfUiState

@Composable
internal fun InfinityPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color(0xFF102B30) else InfSurfaceInput,
        modifier = Modifier
            .border(
                width = 1.dp,
                color = if (selected) InfCyanMint else InfBorderSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) InfCyanMint else InfTextMuted,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
internal fun InfinityOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.sp, color = InfTextMuted) },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = TextStyle(fontSize = 13.sp, color = InfTextPrimary),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = InfCyanMint,
            unfocusedBorderColor = InfBorderSubtle,
            focusedContainerColor = InfSurfaceInput,
            unfocusedContainerColor = InfSurfaceInput,
            focusedTextColor = InfTextPrimary,
            unfocusedTextColor = InfTextPrimary,
            cursorColor = InfCyanMint
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}

/**
 * Constructor / Studio:
 * - Editor de código y scripts (conectado directo a la Terminal integrada, sin consola duplicada)
 * - Repositorios ZIP exportados e importados
 * - Herramientas de voz (es-MX STT/TTS) y adjuntos multimodales movidas desde Media
 */
@Composable
fun InfinityStudioView(
    uiState: KdfUiState,
    onSelectScript: (ScriptModule) -> Unit,
    onSaveScript: (ScriptModule, String) -> Unit,
    onRunScript: (ScriptModule) -> Unit,
    onCompileApk: (String) -> Unit,
    onExportZip: () -> Unit,
    onImportZip: () -> Unit,
    onOpenIntegratedTerminal: () -> Unit,
    onOpenFiles: () -> Unit,
    onToggleAutoTts: (Boolean) -> Unit,
    onTestTts: (String) -> Unit,
    onStartVoiceInput: () -> Unit,
    onAttachFile: () -> Unit,
    onClearAttachedFile: () -> Unit,
    onAskOrchestrator: (String) -> Unit
) {
    val context = LocalContext.current
    var studioTab by remember { mutableStateOf("Editor") }
    val allScripts = remember(uiState.ingestedZipScripts) {
        (uiState.ingestedZipScripts + KdfRepositoryData.coreScripts + KdfRepositoryData.deviceCategories.flatMap { it.scripts })
            .distinctBy { it.fileName }
    }
    var editorText by remember(uiState.selectedScriptForViewer) {
        mutableStateOf(uiState.selectedScriptForViewer.content)
    }
    val repoZipFiles = remember(uiState.lastGeneratedZipPath, uiState.ingestedZipScripts, studioTab) {
        DeviceFileBrowserHelper.listRepoZipFiles(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode switcher + direct link to integrated Terminal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Editor", "Repos ZIP", "Voz & Adjuntos").forEach { tab ->
                InfinityPillChip(
                    label = tab,
                    selected = studioTab == tab,
                    onClick = { studioTab = tab }
                )
            }
            InfinityPillChip(
                label = "Terminal ↗",
                selected = false,
                onClick = onOpenIntegratedTerminal
            )
        }

        when (studioTab) {
            "Editor" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allScripts.forEach { script ->
                        InfinityPillChip(
                            label = script.fileName,
                            selected = script.fileName == uiState.selectedScriptForViewer.fileName,
                            onClick = { onSelectScript(script) }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = InfSurfaceCard,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.selectedScriptForViewer.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InfTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.selectedScriptForViewer.path,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = InfTextMuted
                                )
                            }
                            InfinityPillChip(
                                label = "Guardar",
                                selected = editorText != uiState.selectedScriptForViewer.content,
                                onClick = { onSaveScript(uiState.selectedScriptForViewer, editorText) }
                            )
                        }

                        HorizontalDivider(color = InfBorderSubtle.copy(alpha = 0.7f))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(Color(0xFF090D16))
                                .padding(12.dp)
                        ) {
                            BasicTextField(
                                value = editorText,
                                onValueChange = { editorText = it },
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = InfTextPrimary
                                ),
                                cursorBrush = SolidColor(InfCyanMint),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val updated = uiState.selectedScriptForViewer.copy(content = editorText)
                            onSaveScript(uiState.selectedScriptForViewer, editorText)
                            onRunScript(updated)
                            onOpenIntegratedTerminal()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ejecutar en Terminal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onSaveScript(uiState.selectedScriptForViewer, editorText)
                            onCompileApk(uiState.selectedScriptForViewer.fileName)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Compilar APK", fontSize = 12.sp, color = InfTextPrimary)
                    }
                    IconButton(
                        onClick = {
                            onAskOrchestrator("Revisa y mejora este script (${uiState.selectedScriptForViewer.fileName}):\n${editorText.take(600)}")
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(InfSurfaceInput)
                            .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Analizar con IA", tint = InfElectricCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }

            "Repos ZIP" -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = InfSurfaceCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, InfCyanMint.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Repositorios como .ZIP en Studio", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                                Text(uiState.zipFusionSummary, fontSize = 11.5.sp, color = InfTextMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = onExportZip,
                                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Empaquetar ZIP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(onClick = onImportZip, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                        Text("Importar ZIP", fontSize = 12.sp, color = InfTextPrimary)
                                    }
                                }
                                OutlinedButton(onClick = onOpenFiles, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("Ver en Archivos del Dispositivo", fontSize = 12.sp, color = InfCyanMint)
                                }
                            }
                        }
                    }

                    items(repoZipFiles, key = { it.absolutePath }) { zipFile ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InfSurfaceCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(zipFile.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InfCyanMint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${(zipFile.length() / 1024L).coerceAtLeast(1L)} KB • Repositorio ZIP", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = InfTextMuted)
                                }
                                IconButton(
                                    onClick = {
                                        DeviceFileBrowserHelper.shareNode(
                                            context,
                                            DeviceFileNode(
                                                name = zipFile.name,
                                                path = zipFile.absolutePath,
                                                file = zipFile,
                                                isDirectory = false,
                                                sizeBytes = zipFile.length(),
                                                lastModifiedMs = zipFile.lastModified(),
                                                mimeType = "application/zip"
                                            )
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Compartir ZIP", tint = InfCyanMint, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfSurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Voz & Síntesis del Orquestador (es-MX)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Lectura automática por voz (TTS)", fontSize = 12.5.sp, color = InfTextMuted)
                                Switch(checked = uiState.autoTtsEnabled, onCheckedChange = onToggleAutoTts)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onStartVoiceInput,
                                    colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Dictar por Voz", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onTestTts("Infinity Studio operando con voz en español México y sin puertos.") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Probar Audio", fontSize = 12.sp, color = InfTextPrimary)
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfSurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Archivos Adjuntos del Proyecto", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                            Text(
                                text = uiState.attachedFile?.let { "Adjunto listo: ${it.name} (${it.sizeBytes / 1024} KB)" }
                                    ?: "Sin archivo adjunto en este espacio de trabajo.",
                                fontSize = 12.sp,
                                color = InfTextMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onAttachFile,
                                    colors = ButtonDefaults.buttonColors(containerColor = InfSurfaceInput, contentColor = InfCyanMint),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, InfCyanMint.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                ) {
                                    Text("Adjuntar Archivo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                if (uiState.attachedFile != null) {
                                    OutlinedButton(onClick = onClearAttachedFile, shape = RoundedCornerShape(12.dp)) {
                                        Text("Quitar", fontSize = 12.sp, color = InfTextPrimary)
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

/**
 * Taller Android & Dispositivos: Diagnóstico USB, Wireless ADB, FRP, NVRAM/IMEI y Bootloader/EDL
 * con diseño limpio y minimalista idéntico al Chat Infinity.
 */
@Composable
fun InfinityTallerView(
    uiState: KdfUiState,
    onSelectCategory: (DeviceCategory) -> Unit,
    onSelectFunc3Operation: (Func3RepairOperation) -> Unit,
    onExecuteFunc3: () -> Unit,
    onTriggerOperation: (UtilityOperation) -> Unit,
    onGenerateFolio: (String) -> Unit,
    onQuickWirelessConnect: (String) -> Unit
) {
    var wirelessIp by remember { mutableStateOf("192.168.100.50") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        // Device & Telemetry Summary Card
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.selectedCategory.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = InfTextPrimary
                            )
                            Text(
                                text = "${uiState.selectedBrand} • ${uiState.selectedProcessor} • ${uiState.connectionMode.label}",
                                fontSize = 11.5.sp,
                                color = InfTextMuted
                            )
                        }
                        Button(
                            onClick = { onGenerateFolio("${uiState.selectedBrand} (${uiState.selectedCategory.shortName})") },
                            colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Diagnóstico USB", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KdfRepositoryData.deviceCategories.forEach { cat ->
                            InfinityPillChip(
                                label = cat.shortName,
                                selected = uiState.selectedCategory.id == cat.id,
                                onClick = { onSelectCategory(cat) }
                            )
                        }
                    }
                }
            }
        }

        // Wireless ADB Target Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfinityOutlinedField(
                        value = wirelessIp,
                        onValueChange = { wirelessIp = it },
                        label = "IP ADB / SmartTV / WearOS",
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onQuickWirelessConnect(wirelessIp) },
                        colors = ButtonDefaults.buttonColors(containerColor = InfSurfaceInput, contentColor = InfCyanMint),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, InfCyanMint.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    ) {
                        Text("Conectar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Repair & Lab Operations (Clean list)
        items(KdfRepositoryData.func3Operations) { op ->
            val selected = uiState.selectedFunc3Operation.id == op.id
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (selected) InfCyanMint else InfBorderSubtle, RoundedCornerShape(14.dp))
                    .clickable { onSelectFunc3Operation(op) }
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(op.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InfTextPrimary)
                        Text(op.subtitle, fontSize = 11.5.sp, color = InfTextMuted)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) InfCyanMint else InfSurfaceInput,
                        modifier = Modifier
                            .border(1.dp, if (selected) InfCyanMint else InfBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable {
                                onSelectFunc3Operation(op)
                                onExecuteFunc3()
                            }
                    ) {
                        Text(
                            text = "Ejecutar",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color(0xFF051314) else InfCyanMint,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Universal Quick Operations
        items(KdfRepositoryData.utilityOperations) { utilOp ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(14.dp))
                    .clickable { onTriggerOperation(utilOp) }
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(utilOp.visibleName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InfTextPrimary)
                        Text(utilOp.description, fontSize = 11.5.sp, color = InfTextMuted)
                    }
                    Text("Abrir", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InfElectricCyan)
                }
            }
        }
    }
}

/**
 * Portal Administrativo: Cuentas vinculadas, sincronización y folios/facturación.
 */
@Composable
fun InfinityPortalAdminView(
    uiState: KdfUiState,
    onSyncAccounts: (String) -> Unit,
    onGenerateFolio: (String) -> Unit,
    onConfirmPayment: (String) -> Unit
) {
    var deviceInput by remember { mutableStateOf("Samsung Galaxy S24 Ultra") }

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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cuentas y Servicios Vinculados", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                    uiState.func4ManagedAccounts.forEach { acc ->
                        Text("• $acc", fontSize = 12.sp, color = InfTextMuted)
                    }
                    Button(
                        onClick = { onSyncAccounts("Google Drive & Supabase Backup Sync (Infinity)") },
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sincronizar Cuentas & Respaldo", fontWeight = FontWeight.Bold)
                    }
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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Folios y Facturación de Servicio", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        InfinityOutlinedField(
                            value = deviceInput,
                            onValueChange = { deviceInput = it },
                            label = "Dispositivo / Cliente",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onGenerateFolio(deviceInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Crear", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        items(uiState.clientOrders) { order ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("${order.folio} • ${order.clientDevice}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                        Text(order.diagnosisSummary, fontSize = 11.5.sp, color = InfTextMuted)
                    }
                    if (order.isPaidConfirmed) {
                        Text("PAGADO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                    } else {
                        Text(
                            text = "Confirmar",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InfElectricCyan,
                            modifier = Modifier.clickable { onConfirmPayment(order.folio) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Seguridad: AdGuard DNS, Modo Seguro, Permisos y Apagado Seguro.
 */
@Composable
fun InfinitySecurityView(
    uiState: KdfUiState,
    onVerifyDns: () -> Unit,
    onEnableSafeMode: () -> Unit,
    onVerifyPermissions: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfCyanMint.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Escudo AdGuard DNS & Red", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                Text(uiState.adGuardDnsStatusText, fontSize = 12.sp, color = InfTextPrimary)
                Text("Estado servidor propio: ${uiState.func5ServerStatusText}", fontSize = 11.5.sp, color = InfTextMuted)
                Button(
                    onClick = onVerifyDns,
                    colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Verificar DNS & Integridad", fontWeight = FontWeight.Bold)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Protección del Sistema & Bootloader", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                Text(
                    text = "Modo actual: ${uiState.connectionMode.label} • Modo seguro: ${if (uiState.isSafeModeActive) "Activo" else "En espera"}",
                    fontSize = 12.sp,
                    color = InfTextMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onEnableSafeMode, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Text("Modo Seguro", fontSize = 12.sp, color = InfTextPrimary)
                    }
                    OutlinedButton(onClick = onVerifyPermissions, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Text("Auditar Permisos", fontSize = 12.sp, color = InfTextPrimary)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1E0D14),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFFF5252).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .clickable {
                    runCatching { context.stopService(Intent(context, KdfForegroundOrchestratorService::class.java)) }
                    (context as? Activity)?.finishAffinity()
                }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kill Switch • Cerrar Servicios de Forma Segura", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF6B6B))
            }
        }
    }
}
