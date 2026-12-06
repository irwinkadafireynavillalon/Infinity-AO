package com.example.ui.components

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.util.*

/**
 * SISTEMA DEL DISPOSITIVO:
 * - Mediciones en vivo de RAM y memoria/almacenamiento interno
 * - Lista filtrable de aplicaciones instaladas y aplicaciones de fábrica
 * - Detalle por app para compartir (.apk), modificar permisos y permisos especiales, deshabilitar o desinstalar
 */
@Composable
fun InfinityDeviceSystemView(
    onRunShellCommand: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var memorySnapshot by remember { mutableStateOf(DeviceSystemManager.readMemorySnapshot(context)) }
    var appsList by remember { mutableStateOf<List<DeviceAppDetail>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var filterTab by remember { mutableStateOf("Todas") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<DeviceAppDetail?>(null) }
    var refreshCounter by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshCounter) {
        isLoadingApps = true
        memorySnapshot = DeviceSystemManager.readMemorySnapshot(context)
        appsList = DeviceSystemManager.loadInstalledAndFactoryApps(context)
        isLoadingApps = false
    }

    val installedCount = remember(appsList) { appsList.count { !it.isFactoryApp } }
    val factoryCount = remember(appsList) { appsList.count { it.isFactoryApp } }

    val filteredApps = remember(appsList, filterTab, searchQuery) {
        appsList.filter { app ->
            val matchesFilter = when (filterTab) {
                "Instaladas" -> !app.isFactoryApp
                "De fábrica" -> app.isFactoryApp
                else -> true
            }
            val matchesSearch = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InfBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Mediciones de RAM y Memoria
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
                            text = "Mediciones de RAM y Memoria",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = InfCyanMint
                        )
                        Text(
                            text = "${memorySnapshot.deviceModel} • Android ${memorySnapshot.androidVersion} (SDK ${memorySnapshot.sdkInt}) • ${memorySnapshot.primaryAbi} • ${memorySnapshot.cpuCores} núcleos",
                            fontSize = 11.sp,
                            color = InfTextMuted
                        )
                    }
                    InfinityPillChip(
                        label = "↻ Medir",
                        selected = false,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            refreshCounter++
                        }
                    )
                }

                // RAM Meter
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("RAM en uso", fontSize = 11.5.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                        Text(
                            text = "${memorySnapshot.usedRamMb} / ${memorySnapshot.totalRamMb} MB (${memorySnapshot.availableRamMb} MB libres)",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = InfCyanMint
                        )
                    }
                    LinearProgressIndicator(
                        progress = { memorySnapshot.ramUsageFraction },
                        color = if (memorySnapshot.isLowMemory) Color(0xFFFF6B6B) else InfCyanMint,
                        trackColor = InfSurfaceInput,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                // Storage Meter
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Almacenamiento interno", fontSize = 11.5.sp, color = InfTextPrimary, fontWeight = FontWeight.Medium)
                        Text(
                            text = "${"%.1f".format(memorySnapshot.usedStorageGb)} / ${"%.1f".format(memorySnapshot.totalStorageGb)} GB (${"%.1f".format(memorySnapshot.freeStorageGb)} GB libres)",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = InfElectricCyan
                        )
                    }
                    LinearProgressIndicator(
                        progress = { memorySnapshot.storageUsageFraction },
                        color = InfElectricCyan,
                        trackColor = InfSurfaceInput,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        // 2. Filter Pills + Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityPillChip(
                label = "Todas (${appsList.size})",
                selected = filterTab == "Todas",
                onClick = { filterTab = "Todas" }
            )
            InfinityPillChip(
                label = "Instaladas ($installedCount)",
                selected = filterTab == "Instaladas",
                onClick = { filterTab = "Instaladas" }
            )
            InfinityPillChip(
                label = "De fábrica ($factoryCount)",
                selected = filterTab == "De fábrica",
                onClick = { filterTab = "De fábrica" }
            )
        }

        InfinityOutlinedField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = "Buscar aplicación o paquete (${filteredApps.size})...",
            modifier = Modifier.fillMaxWidth()
        )

        // 3. Apps List
        if (isLoadingApps) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                CircularProgressIndicator(color = InfCyanMint, modifier = Modifier.size(30.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfSurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedApp = app
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = app.appName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (app.isEnabled) InfTextPrimary else InfTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (app.isFactoryApp) Color(0xFF132234) else Color(0xFF0E2528)
                                    ) {
                                        Text(
                                            text = if (app.isFactoryApp) "FÁBRICA" else "INSTALADA",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (app.isFactoryApp) InfElectricCyan else InfCyanMint,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (!app.isEnabled) {
                                        Text("INACTIVA", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF6B6B))
                                    }
                                }
                                Text(
                                    text = "${app.packageName} • ${formatApkMb(app.apkSizeBytes)} • ${app.permissions.size} permisos",
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = InfTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Gestionar",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InfCyanMint
                            )
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        DeviceAppControlDialog(
            app = app,
            onDismiss = { selectedApp = null },
            onShareApk = {
                ApkShareManager.sharePackageApk(context, app.packageName, app.appName).onSuccess {
                    onShowMessage("Compartiendo ${app.appName} (.apk)")
                }.onFailure { err ->
                    onShowMessage("Error al compartir APK: ${err.message}")
                }
            },
            onOpenPermissions = {
                DeviceSystemManager.openAppDetailsAndPermissions(context, app.packageName).onFailure { err ->
                    onShowMessage("No se pudo abrir permisos: ${err.message}")
                }
            },
            onOpenSpecialPermission = { type ->
                DeviceSystemManager.openSpecialPermissionSettings(context, app.packageName, type).onFailure { err ->
                    onShowMessage("No se pudo abrir ${type.label}: ${err.message}")
                }
            },
            onToggleDisable = {
                val cmd = if (app.isEnabled) {
                    "pm disable-user --user 0 ${app.packageName}"
                } else {
                    "pm enable ${app.packageName}"
                }
                onRunShellCommand(cmd)
                DeviceSystemManager.openAppDetailsAndPermissions(context, app.packageName)
                onShowMessage(
                    if (app.isEnabled) "Deshabilitar ${app.appName} enviado y abierto en Ajustes"
                    else "Habilitar ${app.appName} enviado y abierto en Ajustes"
                )
            },
            onUninstall = {
                if (app.isFactoryApp) {
                    onRunShellCommand("pm uninstall -k --user 0 ${app.packageName}")
                    DeviceSystemManager.openAppDetailsAndPermissions(context, app.packageName)
                    onShowMessage("App de fábrica: comando pm uninstall --user 0 enviado y abierto en Ajustes")
                } else {
                    DeviceSystemManager.requestSystemUninstall(context, app.packageName).onFailure {
                        DeviceSystemManager.openAppDetailsAndPermissions(context, app.packageName)
                    }
                }
            }
        )
    }
}

@Composable
private fun DeviceAppControlDialog(
    app: DeviceAppDetail,
    onDismiss: () -> Unit,
    onShareApk: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSpecialPermission: (SpecialPermissionType) -> Unit,
    onToggleDisable: () -> Unit,
    onUninstall: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
                .border(1.dp, InfCyanMint.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.appName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                        Text(
                            text = "${app.packageName} • v${app.versionName} • ${if (app.isFactoryApp) "De fábrica" else "Instalada"}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = InfCyanMint
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = InfTextMuted)
                    }
                }

                HorizontalDivider(color = InfBorderSubtle.copy(alpha = 0.7f))

                // Main Actions (2 clean rows)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onShareApk,
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Compartir .APK", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenPermissions,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Permisos App", fontSize = 12.sp, color = InfTextPrimary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onToggleDisable,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (app.isEnabled) "Deshabilitar" else "Habilitar", fontSize = 12.sp, color = InfElectricCyan)
                    }
                    OutlinedButton(
                        onClick = onUninstall,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Desinstalar", fontSize = 12.sp, color = Color(0xFFFF6B6B))
                    }
                }

                // Permisos Especiales
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InfSurfaceInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, InfBorderSubtle, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Permisos especiales de la aplicación", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                        SpecialPermissionType.entries.forEach { sp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(InfSurfaceCard)
                                    .clickable { onOpenSpecialPermission(sp) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sp.label, fontSize = 12.sp, color = InfTextPrimary, modifier = Modifier.weight(1f))
                                Text("Modificar", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = InfCyanMint)
                            }
                        }
                    }
                }

                // Permisos Declarados
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InfSurfaceInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, InfBorderSubtle, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Permisos declarados (${app.permissions.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InfTextPrimary)
                            Text(
                                text = "Editar en Android ↗",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InfCyanMint,
                                modifier = Modifier.clickable { onOpenPermissions() }
                            )
                        }
                        if (app.permissions.isEmpty()) {
                            Text("Esta aplicación no declara permisos adicionales.", fontSize = 11.5.sp, color = InfTextMuted)
                        } else {
                            app.permissions.take(25).forEach { perm ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = perm.shortName,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = InfTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Text(
                                        text = if (perm.isGranted) "Concedido" else "Denegado",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (perm.isGranted) InfCyanMint else InfTextMuted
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

private fun formatApkMb(bytes: Long): String {
    if (bytes <= 0L) return "Sistema"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
    else String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
}
