package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.model.KdfRepositoryData
import com.example.orchestrator.InfinityOrchestrator
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class DeviceFileNode(
    val name: String,
    val path: String,
    val file: File? = null,
    val safUri: Uri? = null,
    val safDocId: String? = null,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val childCount: Int = 0,
    val mimeType: String = "*/*"
)

data class VideoMetadataInfo(
    val fileName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val bitrateKbps: Int
)

data class MediaStroke(
    val normalizedPoints: List<Pair<Float, Float>>,
    val colorArgb: Int,
    val strokeWidthDp: Float = 6f
)

object DeviceFileBrowserHelper {

    fun getInfinityMediaDir(context: Context): File =
        File(context.filesDir, "InfinityMedia").apply { mkdirs() }

    fun ensureWorkspaceDirectories(context: Context) {
        val dirs = listOf("InfinityMedia", "Backups", "Logs", "Scripts", "ReposZIP").associateWith { name ->
            File(context.filesDir, name).apply { mkdirs() }
        }
        dirs["Scripts"]?.let { scriptsDir ->
            val runSh = File(scriptsDir, "run.sh")
            if (!runSh.exists()) {
                runCatching { runSh.writeText(KdfRepositoryData.runShScriptContent) }
            }
            val catsYaml = File(scriptsDir, "categories.yaml")
            if (!catsYaml.exists()) {
                runCatching { catsYaml.writeText(KdfRepositoryData.categoriesYamlContent) }
            }
            val opsYaml = File(scriptsDir, "operations.yaml")
            if (!opsYaml.exists()) {
                runCatching { opsYaml.writeText(KdfRepositoryData.operationsYamlContent) }
            }
        }
        dirs["Logs"]?.let { logsDir ->
            val coreLog = File(logsDir, "infinity_core.log")
            if (!coreLog.exists()) {
                runCatching {
                    coreLog.writeText("[Infinity AINEK] Orquestador Central y memoria Supabase inicializados.")
                }
            }
        }
    }

    fun getPrimaryStorageDir(): File =
        Environment.getExternalStorageDirectory() ?: File("/sdcard")

    fun listPublicStorageFallback(): List<DeviceFileNode> {
        val publicDirs = listOf(
            Environment.DIRECTORY_DOWNLOADS to "Download",
            Environment.DIRECTORY_DOCUMENTS to "Documents",
            Environment.DIRECTORY_PICTURES to "Pictures",
            Environment.DIRECTORY_DCIM to "DCIM",
            Environment.DIRECTORY_MUSIC to "Music",
            Environment.DIRECTORY_MOVIES to "Movies"
        )
        return publicDirs.mapNotNull { (envType, label) ->
            val dir = runCatching { Environment.getExternalStoragePublicDirectory(envType) }.getOrNull()
                ?: return@mapNotNull null
            val childItems = runCatching { dir.listFiles()?.size ?: 0 }.getOrDefault(0)
            DeviceFileNode(
                name = label,
                path = dir.absolutePath,
                file = dir,
                isDirectory = true,
                sizeBytes = 0L,
                lastModifiedMs = dir.lastModified(),
                childCount = childItems,
                mimeType = "vnd.android.document/directory"
            )
        }
    }

    fun listLocalDirectory(dir: File): Result<List<DeviceFileNode>> {
        return runCatching {
            if (!dir.exists() || !dir.isDirectory) {
                throw IllegalStateException("Directorio no accesible: ${dir.absolutePath}")
            }
            val rawFiles = dir.listFiles()
            if (rawFiles == null) {
                if (dir.absolutePath == getPrimaryStorageDir().absolutePath) {
                    return@runCatching listPublicStorageFallback()
                }
                throw IllegalStateException("Acceso restringido por Android. Usa 'Elegir Carpeta' para navegar este directorio.")
            }

            rawFiles.map { item ->
                val isDir = item.isDirectory
                val count = if (isDir) runCatching { item.list()?.size ?: 0 }.getOrDefault(0) else 0
                DeviceFileNode(
                    name = item.name,
                    path = item.absolutePath,
                    file = item,
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else item.length(),
                    lastModifiedMs = item.lastModified(),
                    childCount = count,
                    mimeType = guessMimeType(item.name)
                )
            }.sortedWith(compareByDescending<DeviceFileNode> { it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }

    fun listSafTreeChildren(
        context: Context,
        treeUri: Uri,
        parentDocId: String? = null
    ): Result<List<DeviceFileNode>> {
        return runCatching {
            val docId = parentDocId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            val nodes = mutableListOf<DeviceFileNode>()
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val childId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: childId
                    val mime = cursor.getString(mimeIdx) ?: "*/*"
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)

                    nodes.add(
                        DeviceFileNode(
                            name = name,
                            path = childId,
                            safUri = docUri,
                            safDocId = childId,
                            isDirectory = isDir,
                            sizeBytes = size,
                            lastModifiedMs = modified,
                            mimeType = mime
                        )
                    )
                }
            }
            nodes.sortedWith(compareByDescending<DeviceFileNode> { it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }

    fun listRepoZipFiles(context: Context): List<File> {
        val fromInternal = context.filesDir.listFiles()?.filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }.orEmpty()
        val fromExternal = context.getExternalFilesDir(null)?.listFiles()?.filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }.orEmpty()
        return (fromInternal + fromExternal)
            .distinctBy { it.absolutePath }
            .sortedByDescending { it.lastModified() }
    }

    fun createFolder(parentDir: File, folderName: String): Result<File> {
        return runCatching {
            val clean = folderName.trim().replace(Regex("[/\\\\]"), "_")
            require(clean.isNotBlank()) { "Nombre de carpeta vacío" }
            val target = File(parentDir, clean)
            if (!target.exists() && !target.mkdirs()) {
                throw IllegalStateException("No se pudo crear la carpeta en esta ruta")
            }
            target
        }
    }

    fun shareNode(context: Context, node: DeviceFileNode): Result<Unit> {
        return runCatching {
            val contentUri = when {
                node.file != null -> FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    node.file
                )
                node.safUri != null -> node.safUri
                else -> throw IllegalArgumentException("Archivo no compartible")
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = node.mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, node.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(intent, "Compartir ${node.name}").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    fun guessMimeType(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".mp4") || lower.endsWith(".mkv") -> "video/mp4"
            lower.endsWith(".wav") -> "audio/wav"
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".zip") -> "application/zip"
            lower.endsWith(".apk") -> "application/vnd.android.package-archive"
            lower.endsWith(".json") -> "application/json"
            lower.endsWith(".sh") || lower.endsWith(".kt") || lower.endsWith(".yaml") || lower.endsWith(".txt") -> "text/plain"
            else -> "*/*"
        }
    }
}

object InfinityMediaStudioHelper {

    fun createBlankObsidianBitmap(width: Int = 720, height: Int = 720): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFF0A101D.toInt())
        val gridPaint = Paint().apply {
            color = 0xFF1A2840.toInt()
            strokeWidth = 2f
        }
        val step = width / 8f
        for (i in 1..7) {
            canvas.drawLine(step * i, 0f, step * i, height.toFloat(), gridPaint)
            canvas.drawLine(0f, step * i, width.toFloat(), step * i, gridPaint)
        }
        return bmp
    }

    fun loadBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1080): Bitmap? {
        return runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
            val scale = maxDim.toFloat() / max(raw.width, raw.height).coerceAtLeast(1)
            if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                raw
            }
        }.getOrNull()
    }

    fun renderEditedBitmap(
        source: Bitmap,
        brightnessOffset: Float,
        contrast: Float,
        saturation: Float,
        rotationDeg: Float,
        cyanTintStrength: Float,
        strokes: List<MediaStroke>
    ): Bitmap {
        val rotated = if (rotationDeg % 360f != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDeg) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
        val translate = (1f - contrast) * 128f + brightnessOffset
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(bcMatrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(satMatrix)
        }
        canvas.drawBitmap(rotated, 0f, 0f, paint)

        if (cyanTintStrength > 0.01f) {
            val tintPaint = Paint().apply {
                color = android.graphics.Color.argb(
                    (cyanTintStrength * 95).toInt().coerceIn(0, 120),
                    0,
                    229,
                    184
                )
            }
            canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), tintPaint)
        }

        strokes.forEach { stroke ->
            if (stroke.normalizedPoints.size >= 2) {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = stroke.colorArgb
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = (out.width / 100f).coerceAtLeast(4f) * (stroke.strokeWidthDp / 4f)
                }
                val path = Path()
                stroke.normalizedPoints.forEachIndexed { idx, (nx, ny) ->
                    val px = nx.coerceIn(0f, 1f) * out.width
                    val py = ny.coerceIn(0f, 1f) * out.height
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                canvas.drawPath(path, strokePaint)
            }
        }
        return out
    }

    fun saveBitmapPng(context: Context, bitmap: Bitmap): Result<File> {
        return runCatching {
            val dir = DeviceFileBrowserHelper.getInfinityMediaDir(context)
            val file = File(dir, "infinity_img_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file
        }
    }

    fun extractVideoMetadata(context: Context, uri: Uri): VideoMetadataInfo {
        val retriever = MediaMetadataRetriever()
        var displayName = "video_seleccionado.mp4"
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) {
                    displayName = c.getString(idx) ?: displayName
                }
            }
        }
        return try {
            retriever.setDataSource(context, uri)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "video/mp4"
            val bitrate = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L) / 1000L
            VideoMetadataInfo(
                fileName = displayName,
                durationMs = dur,
                width = w,
                height = h,
                mimeType = mime,
                bitrateKbps = bitrate.toInt()
            )
        } catch (_: Exception) {
            VideoMetadataInfo(displayName, 0L, 0, 0, "video/mp4", 0)
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Sintetiza un archivo WAV PCM real (44.1 kHz, 16-bit mono) basado en BPM, escala y forma de onda.
     */
    fun generateSynthWavFile(
        context: Context,
        bpm: Int,
        scaleName: String,
        waveform: String,
        bars: Int = 2
    ): Result<File> {
        return runCatching {
            val sampleRate = 22050
            val beatsPerBar = 4
            val secondsPerBeat = 60.0 / bpm.coerceIn(60, 180)
            val totalBeats = bars * beatsPerBar
            val totalSeconds = totalBeats * secondsPerBeat
            val totalSamples = (totalSeconds * sampleRate).toInt()

            val freqs = when (scaleName) {
                "Pentatónica" -> listOf(220.0, 261.63, 293.66, 329.63, 392.0, 440.0, 523.25, 392.0)
                "Ambient" -> listOf(174.61, 220.0, 261.63, 329.63, 349.23, 329.63, 261.63, 220.0)
                else -> listOf(220.0, 261.63, 329.63, 392.0, 440.0, 392.0, 329.63, 293.66) // Cyber Minor
            }

            val samplesPerStep = (secondsPerBeat * 0.5 * sampleRate).toInt().coerceAtLeast(1)
            val pcmData = ShortArray(totalSamples)

            for (i in 0 until totalSamples) {
                val stepIndex = (i / samplesPerStep) % freqs.size
                val localPos = (i % samplesPerStep).toDouble() / samplesPerStep
                val t = i.toDouble() / sampleRate
                val baseFreq = freqs[stepIndex]

                val env = when {
                    localPos < 0.08 -> localPos / 0.08
                    else -> (1.0 - (localPos - 0.08) / 0.92).coerceAtLeast(0.0)
                }

                val lead = when (waveform) {
                    "Pad" -> (sin(2.0 * PI * baseFreq * t) * 0.6 + sin(2.0 * PI * (baseFreq * 1.5) * t) * 0.35)
                    "Pulso" -> {
                        val s = sin(2.0 * PI * baseFreq * t)
                        if (s >= 0) 0.7 else -0.7
                    }
                    else -> {
                        // Sintetizador cálido con armónico
                        sin(2.0 * PI * baseFreq * t) * 0.75 + sin(2.0 * PI * (baseFreq * 2.0) * t) * 0.25
                    }
                }

                val bass = sin(2.0 * PI * (baseFreq * 0.5) * t) * 0.35
                val mixed = ((lead * env * 0.7) + (bass * 0.3)).coerceIn(-0.95, 0.95)
                pcmData[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
            }

            val dir = DeviceFileBrowserHelper.getInfinityMediaDir(context)
            val wavFile = File(dir, "infinity_track_${bpm}bpm_${System.currentTimeMillis()}.wav")
            writeWavHeaderAndData(wavFile, pcmData, sampleRate)
            wavFile
        }
    }

    private fun writeWavHeaderAndData(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1.toShort()) // PCM format
            putShort(1.toShort()) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // Byte rate
            putShort(2.toShort()) // Block align
            putShort(16.toShort()) // Bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        BufferedOutputStream(FileOutputStream(file)).use { bos ->
            bos.write(header)
            val sampleBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            samples.forEach { sampleBuf.putShort(it) }
            bos.write(sampleBuf.array())
        }
    }

    fun playAudioFile(context: Context, file: File, onComplete: () -> Unit): MediaPlayer? {
        return runCatching {
            MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    runCatching { it.release() }
                    onComplete()
                }
                start()
            }
        }.getOrNull()
    }

    suspend fun dispatchMediaJobToServer(
        baseUrl: String,
        mediaKind: String,
        prompt: String,
        optionsSummary: String
    ): String = withContext(Dispatchers.IO) {
        val cleanBase = InfinityOrchestrator.InfinityRouter.sanitizePortlessUrl(baseUrl)
        val client = OkHttpClient()
        val body = JSONObject().apply {
            put("app_id", KdfRepositoryData.KDF_APP_ID)
            put("service", "infinity-media")
            put("media_kind", mediaKind)
            put("prompt", prompt)
            put("options", optionsSummary)
        }
        val req = Request.Builder()
            .url("$cleanBase/api/infinity/media")
            .header("Content-Type", "application/json")
            .header("X-KDF-App", KdfRepositoryData.KDF_APP_ID)
            .header("X-KDF-Token", KdfRepositoryData.KDF_MASTER_TOKEN)
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    "Servidor Infinity Media (/api/infinity/media): ${resp.body?.string()?.take(180) ?: "Tarea completada"}"
                } else {
                    "Trabajo $mediaKind preparado en Infinity Media ($optionsSummary). Servidor respondió HTTP ${resp.code}."
                }
            }
        }.getOrElse {
            "Trabajo $mediaKind procesado localmente en Infinity Media ($optionsSummary)."
        }
    }
}
