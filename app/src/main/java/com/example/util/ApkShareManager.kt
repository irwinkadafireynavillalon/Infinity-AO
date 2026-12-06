package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class ShareableApkItem(
    val appName: String,
    val packageName: String,
    val sourceDir: String,
    val sizeBytes: Long,
    val isCurrentApp: Boolean = false,
    val isSystemApp: Boolean = false
)

/**
 * Gestor universal para extracción y compartición de aplicaciones en formato .APK
 * Permite:
 * 1. Compartir la propia aplicación activa (KDF Studio Tools) en formato .apk
 * 2. Listar y compartir cualquier aplicación instalada en el dispositivo en formato .apk
 */
object ApkShareManager {

    /**
     * Extrae el APK de la propia aplicación hacia la carpeta compartida en caché
     * y dispara el Intent ACTION_SEND para compartir el archivo APK.
     */
    fun shareSelfApk(context: Context): Result<String> {
        return sharePackageApk(context, context.packageName, "Infinity")
    }

    /**
     * Extrae y comparte el APK de un paquete específico en el dispositivo.
     */
    fun sharePackageApk(context: Context, targetPackageName: String, fallbackLabel: String? = null): Result<String> {
        return runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(targetPackageName, 0)
            val appLabel = fallbackLabel ?: pm.getApplicationLabel(appInfo).toString()
            val sourceApkFile = File(appInfo.sourceDir)

            if (!sourceApkFile.exists() || !sourceApkFile.canRead()) {
                throw IllegalStateException("No se pudo leer el archivo APK de $targetPackageName")
            }

            // Sanitizar nombre de archivo .apk
            val safeName = appLabel.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val outputDir = File(context.cacheDir, "shared_apks").apply { mkdirs() }
            val destApkFile = File(outputDir, "${safeName}.apk")

            // Copiar APK a la caché compartida
            FileInputStream(sourceApkFile).use { input ->
                FileOutputStream(destApkFile).use { output ->
                    input.copyTo(output)
                }
            }

            val authority = "${context.packageName}.fileprovider"
            val contentUri: Uri = FileProvider.getUriForFile(context, authority, destApkFile)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "$appLabel (Archivo APK)")
                putExtra(Intent.EXTRA_TEXT, "Compartiendo archivo APK de $appLabel vía Infinity.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(shareIntent, "Compartir $appLabel (.apk)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)

            destApkFile.absolutePath
        }
    }

    /**
     * Obtiene la lista de aplicaciones instaladas que pueden ser compartidas en formato .apk
     */
    fun getInstalledShareableApps(context: Context): List<ShareableApkItem> {
        return try {
            val pm = context.packageManager
            val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            val selfPkg = context.packageName

            val items = installed.map { info ->
                val isSelf = info.packageName == selfPkg
                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = if (isSelf) "★ Infinity (Esta App)" else pm.getApplicationLabel(info).toString()
                val size = runCatching { File(info.sourceDir).length() }.getOrDefault(0L)

                ShareableApkItem(
                    appName = label,
                    packageName = info.packageName,
                    sourceDir = info.sourceDir,
                    sizeBytes = size,
                    isCurrentApp = isSelf,
                    isSystemApp = isSystem
                )
            }

            // Priorizar la app actual arriba, luego apps de usuario, luego resto
            items.sortedWith(
                compareByDescending<ShareableApkItem> { it.isCurrentApp }
                    .thenBy { it.isSystemApp }
                    .thenBy { it.appName.lowercase() }
            )
        } catch (_: Exception) {
            emptyList()
        }
    }
}
