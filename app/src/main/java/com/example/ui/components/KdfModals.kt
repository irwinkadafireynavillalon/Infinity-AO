package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.KdfRepositoryData
import com.example.model.LocalDeviceTelemetry
import com.example.model.UtilityOperation
import com.example.ui.theme.*

@Composable
fun KdfThemeSelectorDialog(
    currentTheme: KdfLaunchTheme,
    onSelectTheme: (KdfLaunchTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfBorderSubtle, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InfinityLogoMark(size = 22.dp)
                        Column {
                            Text(
                                text = "Tema de Infinity",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = InfTextPrimary
                            )
                            Text(
                                text = "Personaliza el acento de la interfaz",
                                fontSize = 11.sp,
                                color = InfTextMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = InfTextMuted)
                    }
                }

                HorizontalDivider(color = InfBorderSubtle.copy(alpha = 0.7f))

                KdfLaunchTheme.entries.forEach { themeOption ->
                    val isSelected = themeOption == currentTheme
                    Surface(
                        color = if (isSelected) Color(0xFF10242B) else InfSurfaceInput,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.4.dp else 1.dp,
                                color = if (isSelected) InfCyanMint else InfBorderSubtle,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTheme(themeOption)
                            }
                            .testTag("theme_option_${themeOption.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = themeOption.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) InfCyanMint else InfTextPrimary
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Activo",
                                            tint = InfCyanMint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = themeOption.subtitle,
                                    fontSize = 11.5.sp,
                                    color = InfTextMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ColorDot(themeOption.primaryAccent)
                                ColorDot(themeOption.secondaryAccent)
                                ColorDot(themeOption.tertiaryAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape)
    )
}

@Composable
fun OperationActionModal(
    operation: UtilityOperation,
    detectedPackages: List<String>,
    telemetry: LocalDeviceTelemetry?,
    onDismiss: () -> Unit,
    onExecuteAppBlocker: (pkg: String, actionType: String, wipeUserdata: Boolean) -> Unit,
    onExecuteMemCleaner: (wipeUserdata: Boolean, includeDalvik: Boolean) -> Unit,
    onExecuteBootloaderUnlock: (method: String, disableVbmeta: Boolean) -> Unit,
    onExecuteEdlFlasher: (elf: String, bootImg: String, radioImg: String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var packageInput by remember { mutableStateOf(detectedPackages.firstOrNull() ?: "com.kdf.lockagent.blocker") }
    var blockerAction by remember { mutableStateOf("disable") }
    var wipeUserdata by remember { mutableStateOf(false) }
    var includeDalvik by remember { mutableStateOf(true) }
    var unlockMethod by remember { mutableStateOf("flashing") }
    var disableVbmeta by remember { mutableStateOf(true) }
    var firehoseElf by remember { mutableStateOf("prog_firehose_ddr.elf") }
    var bootloaderImg by remember { mutableStateOf("bootloader.img") }
    var radioImg by remember { mutableStateOf("radio.img") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfCyanMint.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = operation.visibleName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = InfCyanMint
                        )
                        Text(
                            text = "${operation.scriptPath} • ${operation.requiredPermissions}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = InfTextMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar modal", tint = InfTextMuted)
                    }
                }

                HorizontalDivider(color = InfBorderSubtle.copy(alpha = 0.7f))

                when (operation.id) {
                    "app_blocker" -> {
                        Text(
                            text = "Introduce o selecciona el paquete objetivo:",
                            fontSize = 12.5.sp,
                            color = InfTextPrimary
                        )
                        InfinityOutlinedField(
                            value = packageInput,
                            onValueChange = { packageInput = it },
                            label = "Nombre del paquete (ej. com.ejemplo.blocker)",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_package_name")
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            detectedPackages.take(8).forEach { pkg ->
                                InfinityPillChip(
                                    label = pkg,
                                    selected = packageInput == pkg,
                                    onClick = { packageInput = pkg }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                InfinityPillChip(
                                    label = "Congelar (disable-user)",
                                    selected = blockerAction == "disable",
                                    onClick = { blockerAction = "disable" }
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                InfinityPillChip(
                                    label = "Desinstalar (--user 0)",
                                    selected = blockerAction == "uninstall",
                                    onClick = { blockerAction = "uninstall" }
                                )
                            }
                        }

                        WipeUserdataConfirmationCard(
                            checked = wipeUserdata,
                            onCheckedChange = { wipeUserdata = it }
                        )

                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onExecuteAppBlocker(packageInput, blockerAction, wipeUserdata)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_app_blocker_button")
                        ) {
                            Icon(Icons.Default.SecurityUpdateGood, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ejecutar disable_blocker.sh", fontWeight = FontWeight.Bold)
                        }
                    }

                    "mem_cleaner" -> {
                        if (telemetry != null) {
                            Surface(
                                color = InfSurfaceInput,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Memoria Actual (${telemetry.model})",
                                        fontSize = 12.5.sp,
                                        color = InfCyanMint,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "RAM Libre: ${telemetry.availableRamMb} MB / ${telemetry.totalRamMb} MB\nAlmacenamiento: ${"%.2f".format(telemetry.freeStorageGb)} GB / ${"%.2f".format(telemetry.totalStorageGb)} GB",
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = InfTextMuted
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { includeDalvik = !includeDalvik }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = includeDalvik,
                                onCheckedChange = { includeDalvik = it },
                                colors = CheckboxDefaults.colors(checkedColor = InfCyanMint, checkmarkColor = Color(0xFF051314))
                            )
                            Text(
                                text = "Purgar /data/cache y optimizar perfiles ART/Dalvik",
                                fontSize = 12.5.sp,
                                color = InfTextPrimary
                            )
                        }

                        WipeUserdataConfirmationCard(
                            checked = wipeUserdata,
                            onCheckedChange = { wipeUserdata = it }
                        )

                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onExecuteMemCleaner(wipeUserdata, includeDalvik)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_mem_cleaner_button")
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ejecutar clean_memory.sh", fontWeight = FontWeight.Bold)
                        }
                    }

                    "bootloader_unlock" -> {
                        Text(
                            text = "Protocolo Fastboot para Bootloader:",
                            fontSize = 12.5.sp,
                            color = InfTextPrimary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "flashing" to "fastboot flashing unlock (Android moderno)",
                                "oem" to "fastboot oem unlock (Legacy / Motorola / Xiaomi)",
                                "critical" to "fastboot flashing unlock_critical (Bajo nivel)"
                            ).forEach { (key, label) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (unlockMethod == key) Color(0xFF10242B) else InfSurfaceInput,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            if (unlockMethod == key) InfCyanMint else InfBorderSubtle,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { unlockMethod = key }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        RadioButton(
                                            selected = unlockMethod == key,
                                            onClick = { unlockMethod = key },
                                            colors = RadioButtonDefaults.colors(selectedColor = InfCyanMint)
                                        )
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = InfTextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { disableVbmeta = !disableVbmeta }
                        ) {
                            Checkbox(
                                checked = disableVbmeta,
                                onCheckedChange = { disableVbmeta = it },
                                colors = CheckboxDefaults.colors(checkedColor = InfCyanMint, checkmarkColor = Color(0xFF051314))
                            )
                            Text(
                                text = "Parchear vbmeta (--disable-verity --disable-verification)",
                                fontSize = 12.sp,
                                color = InfTextMuted
                            )
                        }

                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onExecuteBootloaderUnlock(unlockMethod, disableVbmeta)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_bootloader_unlock_button")
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ejecutar unlock_bootloader.sh", fontWeight = FontWeight.Bold)
                        }
                    }

                    "edl_flasher" -> {
                        Text(
                            text = "Qualcomm HS-USB QDLoader 9008 (edl.py / QFIL):",
                            fontSize = 12.5.sp,
                            color = InfTextPrimary
                        )
                        InfinityOutlinedField(
                            value = firehoseElf,
                            onValueChange = { firehoseElf = it },
                            label = "Programador Firehose (.elf / .mbn)",
                            modifier = Modifier.fillMaxWidth()
                        )
                        InfinityOutlinedField(
                            value = bootloaderImg,
                            onValueChange = { bootloaderImg = it },
                            label = "Imagen Bootloader (bootloader.img / xbl.elf)",
                            modifier = Modifier.fillMaxWidth()
                        )
                        InfinityOutlinedField(
                            value = radioImg,
                            onValueChange = { radioImg = it },
                            label = "Imagen Radio / Modem (radio.img / NON-HLOS.bin)",
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onExecuteEdlFlasher(firehoseElf, bootloaderImg, radioImg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_edl_flasher_button")
                        ) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ejecutar edl_flasher.sh", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WipeUserdataConfirmationCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = if (checked) Color(0xFF2B1218) else InfSurfaceInput,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (checked) Color(0xFFFF5252) else InfBorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFF5252))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "¿Ejecutar también 'fastboot -w' (Wipe Userdata)?",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (checked) Color(0xFFFF6B6B) else InfTextPrimary
                )
                Text(
                    text = "Formatea /data y /metadata si el bloqueo persiste.",
                    fontSize = 11.sp,
                    color = InfTextMuted
                )
            }
        }
    }
}

@Composable
fun KdfNetworkConfigDialog(
    activeUrl: String,
    customUrl: String,
    isScanning: Boolean,
    onSelectEndpoint: (url: String, label: String, customUrl: String) -> Unit,
    onAutoScan: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var customInput by remember(customUrl) { mutableStateOf(customUrl.ifBlank { "https://infinity.core.local" }) }
    var selectedUrl by remember(activeUrl) { mutableStateOf(activeUrl) }
    var selectedLabel by remember { mutableStateOf("1) Servidor Propio Infinity") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = InfSurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, InfCyanMint.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Router, contentDescription = null, tint = InfCyanMint)
                        Column {
                            Text(
                                text = "Enrutamiento Infinity",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = InfTextPrimary
                            )
                            Text(
                                text = "Sin puertos • Bus AINEK + Supabase",
                                fontSize = 11.sp,
                                color = InfTextMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = InfTextMuted)
                    }
                }

                Surface(
                    color = InfSurfaceInput,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, InfBorderSubtle, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "CONEXIÓN UNIFICADA (SIN PUERTOS)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = InfCyanMint
                        )
                        Text(
                            text = "• App ID: ${KdfRepositoryData.KDF_APP_ID}\n• DNS Interno: ${KdfRepositoryData.ADGUARD_DNS_PRIMARY} / ${KdfRepositoryData.ADGUARD_DNS_SECONDARY} (AdGuard)\n• Modelos: Gemma / Qwen / Embeddings + IAs Vinculadas",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = InfTextMuted
                        )
                    }
                }

                KdfRepositoryData.defaultEndpoints.forEach { ep ->
                    val isSelected = selectedUrl == ep.baseUrl
                    Surface(
                        color = if (isSelected) Color(0xFF10242B) else InfSurfaceInput,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isSelected) InfCyanMint else InfBorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedUrl = ep.baseUrl
                                selectedLabel = "${ep.priority}) ${ep.label}"
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ep.priority}) ${ep.label}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfTextPrimary
                                )
                                Text(
                                    text = ep.baseUrl,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = InfCyanMint
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    selectedUrl = ep.baseUrl
                                    selectedLabel = "${ep.priority}) ${ep.label}"
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = InfCyanMint)
                            )
                        }
                    }
                }

                InfinityOutlinedField(
                    value = customInput,
                    onValueChange = {
                        customInput = it
                        selectedUrl = it
                        selectedLabel = "Servidor Propio Personalizado"
                    },
                    label = "Ruta personalizada (sin puertos)",
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAutoScan()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isScanning) "Escaneando..." else "Auto-Detectar", fontSize = 12.sp, color = InfTextPrimary)
                    }
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectEndpoint(selectedUrl, selectedLabel, customInput)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = InfCyanMint, contentColor = Color(0xFF051314)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar Ruta", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
