package com.example.ui.components

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.*
import com.example.viewmodel.KdfUiState
import java.io.File
import java.util.Date
import kotlinx.coroutines.launch

/**
 * MEDIA: Creación y edición real de Imágenes, Vídeo y Música.
 * (Voz TTS/STT y archivos de proyecto viven en Studio).
 */
@Composable
fun InfinityMediaView(
    uiState: KdfUiState,
    onShowMessage: (String) -> Unit,
    onSendMediaPromptToOrchestrator: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeSection by remember { mutableStateOf("Imágenes") }

    // --- Estado: Imágenes ---
    var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var cyanTint by remember { mutableFloatStateOf(0f) }
    var drawColorArgb by remember { mutableIntStateOf(0xFF00E5B8.toInt()) }
    var strokes by remember { mutableStateOf<List<MediaStroke>>(emptyList()) }
    var activeStrokePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var imagePrompt by remember { mutableStateOf("") }
    var lastSavedImage by remember { mutableStateOf<File?>(null) }

    val renderedBitmap = remember(baseBitmap, brightness, contrast, saturation, rotationDeg, cyanTint, strokes) {
        val src = baseBitmap ?: InfinityMediaStudioHelper.createBlankObsidianBitmap()
        InfinityMediaStudioHelper.renderEditedBitmap(
            source = src,
            brightnessOffset = brightness,
            contrast = contrast,
            saturation = saturation,
            rotationDeg = rotationDeg,
            cyanTintStrength = cyanTint,
            strokes = strokes
        )
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val loaded = InfinityMediaStudioHelper.loadBitmapFromUri(context, uri)
            if (loaded != null) {
                baseBitmap = loaded
                strokes = emptyList()
                rotationDeg = 0f
                onShowMessage("Imagen cargada en editor Infinity Media")
            } else {
                onShowMessage("No se pudo decodificar la imagen seleccionada")
            }
        }
    }

    // --- Estado: Vídeo ---
    var selectedVideoMeta by remember { mutableStateOf<VideoMetadataInfo?>(null) }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoSpeed by remember { mutableStateOf("1.0x") }
    var videoFilter by remember { mutableStateOf("Cyber Teal") }
    var trimRange by remember { mutableStateOf(0f..1f) }
    var videoPrompt by remember { mutableStateOf("") }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            selectedVideoMeta = InfinityMediaStudioHelper.extractVideoMetadata(context, uri)
            onShowMessage("Vídeo cargado en Infinity Media")
        }
    }

    // --- Estado: Música ---
    var bpm by remember { mutableIntStateOf(124) }
    var musicScale by remember { mutableStateOf("Cyber Minor") }
    var musicWave by remember { mutableStateOf("Sintetizador") }
    var musicPrompt by remember { mutableStateOf("") }
    var generatedWav by remember { mutableStateOf<File?>(null) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlayingAudio by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activePlayer?.stop(); activePlayer?.release() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 3 clean mode pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Imágenes", "Vídeo", "Música").forEach { tab ->
                InfinityPillChip(
                    label = tab,
                    selected = activeSection == tab,
                    onClick = { activeSection = tab }
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeSection) {
                "Imágenes" -> {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Editor & Lienzo de Imagen", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InfinityPillChip(
                                        label = "Elegir",
                                        selected = false,
                                        onClick = {
                                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }
                                    )
                                    InfinityPillChip(
                                        label = "Lienzo",
                                        selected = false,
                                        onClick = {
                                            baseBitmap = InfinityMediaStudioHelper.createBlankObsidianBitmap()
                                            strokes = emptyList()
                                            brightness = 0f
                                            contrast = 1f
                                            saturation = 1f
                                            rotationDeg = 0f
                                            cyanTint = 0f
                                        }
                                    )
                                }
                            }

                            // Interactive Image & Drawing Canvas
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF060910))
                                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                                    .pointerInput(drawColorArgb) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                                val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                                activeStrokePoints = listOf(nx to ny)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                                                val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                                                activeStrokePoints = activeStrokePoints + (nx to ny)
                                            },
                                            onDragEnd = {
                                                if (activeStrokePoints.size >= 2) {
                                                    strokes = strokes + MediaStroke(activeStrokePoints, drawColorArgb)
                                                }
                                                activeStrokePoints = emptyList()
                                            }
                                        )
                                    }
                            ) {
                                Image(
                                    bitmap = renderedBitmap.asImageBitmap(),
                                    contentDescription = "Lienzo de edición Infinity Media",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (activeStrokePoints.size >= 2) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val path = Path()
                                        activeStrokePoints.forEachIndexed { idx, (nx, ny) ->
                                            val px = nx * size.width
                                            val py = ny * size.height
                                            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                        }
                                        drawPath(
                                            path = path,
                                            color = Color(drawColorArgb),
                                            style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                    }
                                }
                            }

                            // Brush color + quick transform actions
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    "Menta" to 0xFF00E5B8.toInt(),
                                    "Cian" to 0xFF00E5FF.toInt(),
                                    "Violeta" to 0xFF8A2BE2.toInt(),
                                    "Blanco" to 0xFFFFFFFF.toInt()
                                ).forEach { (label, colorInt) ->
                                    InfinityPillChip(
                                        label = label,
                                        selected = drawColorArgb == colorInt,
                                        onClick = { drawColorArgb = colorInt }
                                    )
                                }
                                InfinityPillChip(
                                    label = "Rotar 90°",
                                    selected = false,
                                    onClick = { rotationDeg = (rotationDeg + 90f) % 360f }
                                )
                                InfinityPillChip(
                                    label = "Deshacer",
                                    selected = false,
                                    onClick = { if (strokes.isNotEmpty()) strokes = strokes.dropLast(1) }
                                )
                            }

                            Text("Brillo", fontSize = 11.sp, color = InfTextMuted)
                            Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -80f..80f)
                            Text("Contraste / Tinte Infinity", fontSize = 11.sp, color = InfTextMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..1.8f, modifier = Modifier.weight(1f))
                                Slider(value = cyanTint, onValueChange = { cyanTint = it }, valueRange = 0f..1f, modifier = Modifier.weight(1f))
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        InfinityMediaStudioHelper.saveBitmapPng(context, renderedBitmap).onSuccess { file ->
                                            lastSavedImage = file
                                            onShowMessage("PNG guardado en Archivos/InfinityMedia: ${file.name}")
                                        }.onFailure { err ->
                                            onShowMessage("Error al guardar imagen: ${err.message}")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Guardar PNG", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val fileToShare = lastSavedImage
                                            ?: InfinityMediaStudioHelper.saveBitmapPng(context, renderedBitmap).getOrNull()
                                        if (fileToShare != null) {
                                            lastSavedImage = fileToShare
                                            DeviceFileBrowserHelper.shareNode(
                                                context,
                                                DeviceFileNode(
                                                    name = fileToShare.name,
                                                    path = fileToShare.absolutePath,
                                                    file = fileToShare,
                                                    isDirectory = false,
                                                    sizeBytes = fileToShare.length(),
                                                    lastModifiedMs = fileToShare.lastModified(),
                                                    mimeType = "image/png"
                                                )
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Compartir", fontSize = 12.sp, color = InfTextPrimary)
                                }
                            }
                        }
                    }

                    // Generative Image Dispatch
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfSurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Generación / Edición IA de Imagen", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                            InfinityOutlinedField(
                                value = imagePrompt,
                                onValueChange = { imagePrompt = it },
                                label = "Describe la imagen o edición...",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val clean = imagePrompt.trim().ifEmpty { "Arte digital futurista estilo Infinity cian y obsidiana" }
                                    scope.launch {
                                        val res = InfinityMediaStudioHelper.dispatchMediaJobToServer(
                                            baseUrl = uiState.activeNetworkUrl,
                                            mediaKind = "image",
                                            prompt = clean,
                                            optionsSummary = "PNG • contraste=${"%.2f".format(contrast)}"
                                        )
                                        onShowMessage(res)
                                        onSendMediaPromptToOrchestrator("Genera o procesa imagen en Infinity Media: $clean")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = InfSurfaceInput, contentColor = InfCyanMint),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, InfCyanMint.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            ) {
                                Text("Crear / Editar con Infinity Media", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                "Vídeo" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfSurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Edición & Timeline de Vídeo", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                                InfinityPillChip(
                                    label = "Elegir Vídeo",
                                    selected = true,
                                    onClick = {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    }
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InfSurfaceInput,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val meta = selectedVideoMeta
                                    if (meta != null) {
                                        Text(meta.fileName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                                        Text(
                                            text = "Resolución: ${meta.width}x${meta.height} • Duración: ${meta.durationMs / 1000}s • ${meta.bitrateKbps} kbps",
                                            fontSize = 11.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = InfTextMuted
                                        )
                                    } else {
                                        Text(
                                            text = "Selecciona un vídeo del dispositivo o escribe una escena para generar con Infinity Media.",
                                            fontSize = 12.sp,
                                            color = InfTextMuted
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Recorte: ${(trimRange.start * 100).toInt()}% – ${(trimRange.endInclusive * 100).toInt()}%",
                                fontSize = 11.5.sp,
                                color = InfTextMuted
                            )
                            RangeSlider(
                                value = trimRange,
                                onValueChange = { trimRange = it }
                            )

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("0.5x", "1.0x", "1.5x", "2.0x").forEach { sp ->
                                    InfinityPillChip(label = "Vel $sp", selected = videoSpeed == sp, onClick = { videoSpeed = sp })
                                }
                                listOf("Original", "Cyber Teal", "Neon Dark").forEach { flt ->
                                    InfinityPillChip(label = flt, selected = videoFilter == flt, onClick = { videoFilter = flt })
                                }
                            }

                            InfinityOutlinedField(
                                value = videoPrompt,
                                onValueChange = { videoPrompt = it },
                                label = "Instrucción de edición o generación de vídeo...",
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    val clean = videoPrompt.trim().ifEmpty {
                                        selectedVideoMeta?.let { "Editar ${it.fileName} ($videoSpeed, filtro $videoFilter)" }
                                            ?: "Generar clip cinematográfico Infinity 1080p"
                                    }
                                    scope.launch {
                                        val res = InfinityMediaStudioHelper.dispatchMediaJobToServer(
                                            baseUrl = uiState.activeNetworkUrl,
                                            mediaKind = "video",
                                            prompt = clean,
                                            optionsSummary = "trim=${(trimRange.start * 100).toInt()}-${(trimRange.endInclusive * 100).toInt()}%, speed=$videoSpeed, filter=$videoFilter"
                                        )
                                        onShowMessage(res)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Renderizar / Generar Vídeo", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                "Música" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfSurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, InfBorderSubtle, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Sintetizador & Creación Musical (.WAV)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(96, 118, 124, 140).forEach { targetBpm ->
                                    InfinityPillChip(label = "$targetBpm BPM", selected = bpm == targetBpm, onClick = { bpm = targetBpm })
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Cyber Minor", "Pentatónica", "Ambient").forEach { sc ->
                                    InfinityPillChip(label = sc, selected = musicScale == sc, onClick = { musicScale = sc })
                                }
                                listOf("Sintetizador", "Pad", "Pulso").forEach { wf ->
                                    InfinityPillChip(label = wf, selected = musicWave == wf, onClick = { musicWave = wf })
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (isPlayingAudio) {
                                            runCatching { activePlayer?.stop(); activePlayer?.release() }
                                            activePlayer = null
                                            isPlayingAudio = false
                                        } else {
                                            InfinityMediaStudioHelper.generateSynthWavFile(
                                                context = context,
                                                bpm = bpm,
                                                scaleName = musicScale,
                                                waveform = musicWave
                                            ).onSuccess { wav ->
                                                generatedWav = wav
                                                isPlayingAudio = true
                                                activePlayer = InfinityMediaStudioHelper.playAudioFile(context, wav) {
                                                    isPlayingAudio = false
                                                }
                                                onShowMessage("Pista guardada en Archivos/InfinityMedia: ${wav.name}")
                                            }.onFailure { err ->
                                                onShowMessage("Error generando audio: ${err.message}")
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isPlayingAudio) "Detener Audio" else "Crear & Reproducir .WAV", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                generatedWav?.let { wavFile ->
                                    OutlinedButton(
                                        onClick = {
                                            DeviceFileBrowserHelper.shareNode(
                                                context,
                                                DeviceFileNode(
                                                    name = wavFile.name,
                                                    path = wavFile.absolutePath,
                                                    file = wavFile,
                                                    isDirectory = false,
                                                    sizeBytes = wavFile.length(),
                                                    lastModifiedMs = wavFile.lastModified(),
                                                    mimeType = "audio/wav"
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Compartir", fontSize = 12.sp, color = InfTextPrimary)
                                    }
                                }
                            }

                            InfinityOutlinedField(
                                value = musicPrompt,
                                onValueChange = { musicPrompt = it },
                                label = "Estilo o letra para composición IA...",
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedButton(
                                onClick = {
                                    val clean = musicPrompt.trim().ifEmpty { "Pista electrónica synthwave $bpm BPM escala $musicScale" }
                                    scope.launch {
                                        val res = InfinityMediaStudioHelper.dispatchMediaJobToServer(
                                            baseUrl = uiState.activeNetworkUrl,
                                            mediaKind = "music",
                                            prompt = clean,
                                            optionsSummary = "$bpm BPM • $musicScale • $musicWave"
                                        )
                                        onShowMessage(res)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Orquestar Pista Musical en Servidor", color = InfCyanMint)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * ARCHIVOS: Explorador real de carpetas y archivos del dispositivo (Local + Storage Access Framework sin permisos invasivos).
 */
@Composable
fun InfinityArchivosView(
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedRoot by remember { mutableStateOf("App & Media") }
    var currentDir by remember { mutableStateOf(context.filesDir) }
    var safTreeUri by remember { mutableStateOf<Uri?>(null) }
    var safDocStack by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewFolderInput by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        DeviceFileBrowserHelper.ensureWorkspaceDirectories(context)
        refreshTrigger++
    }

    val safTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            safTreeUri = uri
            safDocStack = emptyList()
            selectedRoot = "Carpeta Dispositivo"
            refreshTrigger++
        }
    }

    val listingResult = remember(selectedRoot, currentDir, safTreeUri, safDocStack, refreshTrigger) {
        if (selectedRoot == "Carpeta Dispositivo" && safTreeUri != null) {
            DeviceFileBrowserHelper.listSafTreeChildren(
                context = context,
                treeUri = safTreeUri!!,
                parentDocId = safDocStack.lastOrNull()?.first
            )
        } else {
            DeviceFileBrowserHelper.listLocalDirectory(currentDir)
        }
    }

    val displayedItems = remember(listingResult, searchQuery) {
        val all = listingResult.getOrDefault(emptyList())
        if (searchQuery.isBlank()) all
        else all.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Root selector pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityPillChip(
                label = "App & Media",
                selected = selectedRoot == "App & Media",
                onClick = {
                    selectedRoot = "App & Media"
                    currentDir = context.filesDir
                }
            )
            InfinityPillChip(
                label = "Almacenamiento",
                selected = selectedRoot == "Almacenamiento",
                onClick = {
                    selectedRoot = "Almacenamiento"
                    currentDir = DeviceFileBrowserHelper.getPrimaryStorageDir()
                }
            )
            InfinityPillChip(
                label = "Caché",
                selected = selectedRoot == "Caché",
                onClick = {
                    selectedRoot = "Caché"
                    currentDir = context.cacheDir
                }
            )
            InfinityPillChip(
                label = "Elegir Carpeta",
                selected = selectedRoot == "Carpeta Dispositivo",
                onClick = { safTreePicker.launch(null) }
            )
        }

        // Breadcrumb + Up + New Folder + Search
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfBorderSubtle, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pathTitle = if (selectedRoot == "Carpeta Dispositivo") {
                        safDocStack.lastOrNull()?.second ?: safTreeUri?.lastPathSegment ?: "Carpeta externa"
                    } else {
                        currentDir.absolutePath
                    }
                    Text(
                        text = pathTitle,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = InfCyanMint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InfinityPillChip(
                            label = "↑ Subir",
                            selected = false,
                            onClick = {
                                if (selectedRoot == "Carpeta Dispositivo") {
                                    if (safDocStack.isNotEmpty()) safDocStack = safDocStack.dropLast(1)
                                } else {
                                    currentDir.parentFile?.let { parent ->
                                        currentDir = parent
                                    }
                                }
                            }
                        )
                        if (selectedRoot != "Carpeta Dispositivo") {
                            InfinityPillChip(
                                label = "+ Carpeta",
                                selected = showNewFolderInput,
                                onClick = { showNewFolderInput = !showNewFolderInput }
                            )
                        }
                    }
                }

                if (showNewFolderInput) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        InfinityOutlinedField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = "Nombre de carpeta",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                DeviceFileBrowserHelper.createFolder(currentDir, newFolderName).onSuccess { created ->
                                    newFolderName = ""
                                    showNewFolderInput = false
                                    refreshTrigger++
                                    onShowMessage("Carpeta creada: ${created.name}")
                                }.onFailure { err ->
                                    onShowMessage(err.message ?: "No se pudo crear carpeta")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Crear", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                InfinityOutlinedField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Filtrar archivos o carpetas (${displayedItems.size})...",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // File & Folder List
        listingResult.onFailure { err ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InfSurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = err.message ?: "Directorio protegido por Android.",
                        fontSize = 12.5.sp,
                        color = InfTextMuted
                    )
                    Button(
                        onClick = { safTreePicker.launch(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Abrir Carpeta del Dispositivo", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(displayedItems, key = { it.path }) { node ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfSurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                        .clickable {
                            if (node.isDirectory) {
                                if (node.file != null) {
                                    if (node.file.listFiles() != null) {
                                        currentDir = node.file
                                    } else {
                                        safTreePicker.launch(null)
                                    }
                                } else if (node.safDocId != null) {
                                    safDocStack = safDocStack + (node.safDocId to node.name)
                                }
                            } else {
                                DeviceFileBrowserHelper.shareNode(context, node).onFailure { err ->
                                    onShowMessage("Error al abrir/compartir: ${err.message}")
                                }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when {
                                    node.isDirectory -> Icons.Default.Folder
                                    node.name.endsWith(".zip", true) -> Icons.Default.FolderZip
                                    node.name.endsWith(".png", true) || node.name.endsWith(".jpg", true) -> Icons.Default.Image
                                    node.name.endsWith(".wav", true) || node.name.endsWith(".mp3", true) -> Icons.Default.MusicNote
                                    node.name.endsWith(".mp4", true) -> Icons.Default.Movie
                                    else -> Icons.Default.InsertDriveFile
                                },
                                contentDescription = null,
                                tint = if (node.isDirectory) InfCyanMint else InfElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = node.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (node.isDirectory) FontWeight.SemiBold else FontWeight.Medium,
                                    color = InfTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val dateStr = if (node.lastModifiedMs > 0L) {
                                    DateFormat.format("dd/MM HH:mm", Date(node.lastModifiedMs)).toString()
                                } else ""
                                val sub = if (node.isDirectory) {
                                    "${node.childCount} elementos $dateStr".trim()
                                } else {
                                    "${formatNodeSize(node.sizeBytes)} • $dateStr".trim()
                                }
                                Text(
                                    text = sub,
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = InfTextMuted
                                )
                            }
                        }
                        if (!node.isDirectory) {
                            IconButton(
                                onClick = {
                                    DeviceFileBrowserHelper.shareNode(context, node).onFailure { err ->
                                        onShowMessage("Error al compartir: ${err.message}")
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Compartir archivo", tint = InfCyanMint, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatNodeSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
    else String.format(java.util.Locale.US, "%.0f KB", kb)
}
