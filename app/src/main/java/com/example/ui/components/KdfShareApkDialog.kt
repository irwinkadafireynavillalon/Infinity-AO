package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.util.ApkShareManager
import com.example.util.HapticFeedbackManager
import com.example.util.ShareableApkItem

/**
 * Diálogo Infinity para compartir aplicaciones en formato .APK:
 * - Tarjeta principal para compartir la propia aplicación Infinity (.apk)
 * - Buscador y lista limpia de apps instaladas para extraer y compartir su .apk
 */
@Composable
fun KdfShareApkDialog(
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var appsList by remember { mutableStateOf<List<ShareableApkItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        appsList = ApkShareManager.getInstalledShareableApps(context)
        isLoading = false
    }

    val filteredApps = remember(searchQuery, appsList) {
        if (searchQuery.isBlank()) {
            appsList
        } else {
            appsList.filter {
                it.appName.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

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
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(InfCyanMint.copy(alpha = 0.7f), InfNeonPurple.copy(alpha = 0.55f), InfBorderSubtle)
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0E252C))
                                .border(1.dp, InfCyanMint.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Android,
                                contentDescription = null,
                                tint = InfCyanMint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Compartir aplicaciones (.APK)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = InfTextPrimary
                            )
                            Text(
                                text = "Extrae y envía cualquier app instalable",
                                fontSize = 11.sp,
                                color = InfTextMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            HapticFeedbackManager.performLightClick(context)
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = InfTextMuted)
                    }
                }

                // Tarjeta destacada: Compartir Infinity (.apk)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0A2426),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, InfCyanMint, RoundedCornerShape(14.dp))
                        .clickable {
                            HapticFeedbackManager.performMediumImpact(context)
                            ApkShareManager.shareSelfApk(context).onSuccess {
                                HapticFeedbackManager.performSuccess(context)
                                onShowMessage("Compartiendo Infinity (.apk)")
                            }.onFailure { err ->
                                onShowMessage("Error al compartir APK: ${err.message}")
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = InfCyanMint,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Compartir esta aplicación (Infinity)",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InfTextPrimary
                                )
                                Text(
                                    text = "Genera paquete .apk instalable listo para enviar",
                                    fontSize = 11.sp,
                                    color = InfCyanMint
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = InfCyanMint,
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                text = ".APK",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF051314),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Buscar app por nombre o paquete...",
                            fontSize = 12.5.sp,
                            color = InfTextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = InfCyanMint,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = InfTextPrimary,
                        unfocusedTextColor = InfTextPrimary,
                        focusedContainerColor = InfSurfaceInput,
                        unfocusedContainerColor = InfSurfaceInput,
                        focusedBorderColor = InfCyanMint,
                        unfocusedBorderColor = InfBorderSubtle,
                        cursorColor = InfCyanMint
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Aplicaciones disponibles (${filteredApps.size})",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InfTextMuted
                )

                if (isLoading) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        CircularProgressIndicator(
                            color = InfCyanMint,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredApps, key = { it.packageName }) { appItem ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (appItem.isCurrentApp) Color(0xFF10242B) else InfSurfaceInput,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = 1.dp,
                                        color = if (appItem.isCurrentApp) InfCyanMint else InfBorderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        HapticFeedbackManager.performLightClick(context)
                                        ApkShareManager.sharePackageApk(context, appItem.packageName, appItem.appName)
                                            .onSuccess {
                                                HapticFeedbackManager.performSuccess(context)
                                                onShowMessage("Compartiendo ${appItem.appName} (.apk)")
                                            }
                                            .onFailure { err ->
                                                onShowMessage("Error al extraer APK: ${err.message}")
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
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = appItem.appName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (appItem.isCurrentApp) InfCyanMint else InfTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${appItem.packageName} • ${formatFileSize(appItem.sizeBytes)}",
                                            fontSize = 10.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = InfTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (appItem.isSystemApp) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFF132234)
                                            ) {
                                                Text(
                                                    text = "SYS",
                                                    fontSize = 9.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = InfElectricCyan,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Compartir APK",
                                            tint = InfCyanMint,
                                            modifier = Modifier.size(18.dp)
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

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(java.util.Locale.US, "%.1f MB", mb)
    } else {
        String.format(java.util.Locale.US, "%.0f KB", kb)
    }
}
