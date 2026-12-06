package com.example.util

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceMemorySnapshot(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val usedRamMb: Long,
    val ramUsageFraction: Float,
    val isLowMemory: Boolean,
    val lowMemThresholdMb: Long,
    val totalStorageGb: Double,
    val freeStorageGb: Double,
    val usedStorageGb: Double,
    val storageUsageFraction: Float,
    val deviceModel: String,
    val androidVersion: String,
    val sdkInt: Int,
    val primaryAbi: String,
    val cpuCores: Int
)

data class AppPermissionStatus(
    val fullName: String,
    val shortName: String,
    val isGranted: Boolean
)

data class DeviceAppDetail(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val isFactoryApp: Boolean,
    val isUpdatedFactoryApp: Boolean,
    val isEnabled: Boolean,
    val apkSizeBytes: Long,
    val targetSdk: Int,
    val permissions: List<AppPermissionStatus>
)

enum class SpecialPermissionType(val label: String) {
    OVERLAY("Superposición (Mostrar sobre otras apps)"),
    WRITE_SETTINGS("Modificar ajustes del sistema"),
    BATTERY("Batería / Segundo plano sin restricciones"),
    UNKNOWN_SOURCES("Instalar apps desconocidas"),
    USAGE_ACCESS("Acceso a datos de uso")
}

object DeviceSystemManager {

    fun readMemorySnapshot(context: Context): DeviceMemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availRamMb = (memInfo.availMem / (1024L * 1024L)).coerceIn(0L, totalRamMb)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)
        val thresholdMb = memInfo.threshold / (1024L * 1024L)
        val ramFraction = (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.totalBytes.toDouble().coerceAtLeast(1.0)
        val freeBytes = statFs.availableBytes.toDouble().coerceIn(0.0, totalBytes)
        val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0.0)
        val gbDivisor = 1024.0 * 1024.0 * 1024.0

        return DeviceMemorySnapshot(
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            usedRamMb = usedRamMb,
            ramUsageFraction = ramFraction,
            isLowMemory = memInfo.lowMemory,
            lowMemThresholdMb = thresholdMb,
            totalStorageGb = totalBytes / gbDivisor,
            freeStorageGb = freeBytes / gbDivisor,
            usedStorageGb = usedBytes / gbDivisor,
            storageUsageFraction = (usedBytes / totalBytes).toFloat().coerceIn(0f, 1f),
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = Build.VERSION.RELEASE ?: "14",
            sdkInt = Build.VERSION.SDK_INT,
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
            cpuCores = Runtime.getRuntime().availableProcessors()
        )
    }

    @Suppress("DEPRECATION")
    suspend fun loadInstalledAndFactoryApps(context: Context): List<DeviceAppDetail> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages: List<PackageInfo> = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            } else {
                pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            }
        }.getOrDefault(emptyList())

        packages.mapNotNull { pkgInfo ->
            val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
            val isFactory = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedFactory = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkgInfo.packageName)
            val apkSize = runCatching { File(appInfo.sourceDir).length() }.getOrDefault(0L)

            val reqPerms = pkgInfo.requestedPermissions ?: emptyArray()
            val permFlags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)
            val permissions = reqPerms.mapIndexed { idx, permName ->
                val granted = idx < permFlags.size && (permFlags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                AppPermissionStatus(
                    fullName = permName,
                    shortName = permName.substringAfterLast('.'),
                    isGranted = granted
                )
            }

            DeviceAppDetail(
                appName = label,
                packageName = pkgInfo.packageName,
                versionName = pkgInfo.versionName ?: "1.0",
                isFactoryApp = isFactory,
                isUpdatedFactoryApp = isUpdatedFactory,
                isEnabled = appInfo.enabled,
                apkSizeBytes = apkSize,
                targetSdk = appInfo.targetSdkVersion,
                permissions = permissions
            )
        }.sortedWith(compareBy<DeviceAppDetail> { it.isFactoryApp }.thenBy { it.appName.lowercase() })
    }

    fun openAppDetailsAndPermissions(context: Context, packageName: String): Result<Unit> {
        return runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openSpecialPermissionSettings(
        context: Context,
        packageName: String,
        type: SpecialPermissionType
    ): Result<Unit> {
        return runCatching {
            val intent = when (type) {
                SpecialPermissionType.OVERLAY -> Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                SpecialPermissionType.WRITE_SETTINGS -> Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:$packageName")
                )
                SpecialPermissionType.BATTERY -> Intent(
                    Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
                )
                SpecialPermissionType.UNKNOWN_SOURCES -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:$packageName")
                        )
                    } else {
                        Intent(Settings.ACTION_SECURITY_SETTINGS)
                    }
                }
                SpecialPermissionType.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.recoverCatching {
            openAppDetailsAndPermissions(context, packageName).getOrThrow()
        }
    }

    fun requestSystemUninstall(context: Context, packageName: String): Result<Unit> {
        return runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
