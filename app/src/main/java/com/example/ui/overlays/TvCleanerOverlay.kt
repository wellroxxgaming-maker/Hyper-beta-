package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeviceMemoryInfo
import com.example.data.StoragePerformanceReport
import com.example.ui.theme.TvMonoFont
import com.example.viewmodel.TvCleanerUiState

/**
 * Clear Storage TV and Performance Overlay (B&W High-Contrast).
 * Features System Tracing lag protection for 1-2 GB TV boxes, automatic unused/temp file cleanup,
 * and automatic detection & deletion of older Beta APK installers when updating versions.
 */
@Composable
fun TvCleanerOverlay(
    memoryInfo: DeviceMemoryInfo,
    cleanerState: TvCleanerUiState,
    performanceReport: StoragePerformanceReport?,
    onRescan: () -> Unit,
    onRunClean: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    val ramUsedFraction = if (memoryInfo.totalRamMb > 0) {
        ((memoryInfo.totalRamMb - memoryInfo.availableRamMb).toFloat() / memoryInfo.totalRamMb.toFloat())
            .coerceIn(0f, 1f)
    } else 0f

    val storageUsedFraction = if (memoryInfo.totalStorageMb > 0) {
        ((memoryInfo.totalStorageMb - memoryInfo.availableStorageMb).toFloat() / memoryInfo.totalStorageMb.toFloat())
            .coerceIn(0f, 1f)
    } else 0f

    val cacheKb = cleanerState.cacheBytes / 1024L
    val cacheLabel = if (cacheKb >= 1024L) {
        String.format("%.2f MB", cacheKb / 1024.0)
    } else {
        "$cacheKb KB"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080808))
            .focusGroup()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF121212),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.30f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("cleaner_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "Clear Storage TV and Performance",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "System Tracing Lag Shield • Auto Temp Cleaner • Old Beta APK Auto-Remover",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB5B5B5)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRescan,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("cleaner_rescan_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan", color = Color.White)
                    }
                }

                // System Tracing & Lag Shield Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1B1B1B),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = performanceReport?.tracedStatus ?: "System Tracing Ready • Protects TV Box from Overload & Lag",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (performanceReport != null) {
                                    "Old Beta APKs cleaned: ${performanceReport.deletedOldBetaApks} • Temp freed: ${performanceReport.freedTempBytes / 1024} KB"
                                } else {
                                    "Automatically deletes leftover older Beta APK files & unused temporary cache on boost."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB8B8B8)
                            )
                        }
                    }
                }

                // Live RAM Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF191919),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Memory, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("System RAM", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Text(
                                text = "${memoryInfo.availableRamMb} MB free / ${memoryInfo.totalRamMb} MB total",
                                fontFamily = TvMonoFont,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ramUsedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = Color.White,
                            trackColor = Color(0xFF333333)
                        )
                        Text(
                            text = "Device ABIs: ${memoryInfo.abiSummary.ifBlank { "Universal arm64/arm7" }} • " +
                                if (memoryInfo.isLowRamDevice) "Low-RAM Lag Shield Active" else "Standard TV Memory Profile",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA8A8A8)
                        )
                    }
                }

                // Live Storage Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF191919),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Internal Storage", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Text(
                                text = "${memoryInfo.availableStorageMb} MB free / ${memoryInfo.totalStorageMb} MB",
                                fontFamily = TvMonoFont,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { storageUsedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = Color.White,
                            trackColor = Color(0xFF333333)
                        )
                    }
                }

                // Clean Storage, Old Beta APKs & Performance Boost Action
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF1F1F1F),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoDelete, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Temp Files + Old Beta APK Cleaner",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = if (cleanerState.isScanning) "Tracing storage & cache…" else "$cacheLabel reclaimable cache + auto Beta APK sweep",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCFCFCF)
                            )
                        }
                        Button(
                            onClick = onRunClean,
                            enabled = !cleanerState.isCleaning && !cleanerState.isScanning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier
                                .focusRequester(initialFocus)
                                .testTag("cleaner_run_button")
                        ) {
                            if (cleanerState.isCleaning) {
                                CircularProgressIndicator(
                                    color = Color.Black,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Optimizing…")
                            } else {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Boost & Clear Storage")
                            }
                        }
                    }
                }

                cleanerState.lastReport?.let { report ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1D1D1D),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White)
                            Text(
                                text = report.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
