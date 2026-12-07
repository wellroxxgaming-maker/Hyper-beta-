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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.foundation.focusGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NetworkStatus
import com.example.data.SpeedTestState
import com.example.ui.components.SpeedTestLargeDial
import com.example.ui.theme.TvCoralError
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import java.util.Locale

@Composable
fun SpeedTestOverlay(
    speedState: SpeedTestState,
    networkStatus: NetworkStatus,
    onRunTest: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val wifiBtnFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(50L)
        runCatching { wifiBtnFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D111A))
            .focusGroup()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .testTag("speedtest_overlay"),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xEB0B1224),
            border = BorderStroke(1.2.dp, Color(0x4000E5FF))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val netIcon = when {
                            !networkStatus.isConnected -> Icons.Rounded.WifiOff
                            networkStatus.transportLabel == "Ethernet" -> Icons.Rounded.SettingsEthernet
                            else -> Icons.Rounded.Wifi
                        }
                        Icon(
                            imageVector = netIcon,
                            contentDescription = networkStatus.transportLabel,
                            tint = if (networkStatus.isConnected) Color(0xFF00F5B8) else TvCoralError,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "SPEEDTEST",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    letterSpacing = 1.5.sp
                                ),
                                color = Color(0xFF00E5D4)
                            )
                            Text(
                                text = "${networkStatus.transportLabel} • ${networkStatus.detail} • Server: ${speedState.serverLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TvTextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("speedtest_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Speedtest",
                            tint = TvTextPrimary
                        )
                    }
                }

                // Main Gauge + Metrics side-by-side for TV landscape
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(230.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x1800F5B8), Color.Transparent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        SpeedTestLargeDial(
                            mbps = speedState.liveMbps,
                            isTesting = speedState.isRunning,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = speedState.phaseLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF00F5B8)
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            val formatted = String.format(Locale.US, "%.1f", speedState.liveMbps)
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                                color = TvTextPrimary,
                                modifier = Modifier.testTag("speedtest_mbps_value")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Mbps",
                                style = MaterialTheme.typography.titleLarge,
                                color = TvCyanPrimary,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }

                        if (speedState.isRunning) {
                            LinearProgressIndicator(
                                progress = { speedState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                color = Color(0xFF00F5B8),
                                trackColor = Color(0x28FFFFFF)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SpeedMetricChip(
                                label = "PING",
                                value = speedState.pingMs?.let { "$it ms" } ?: "--",
                                accent = Color(0xFF00F5B8),
                                modifier = Modifier.weight(1f)
                            )
                            SpeedMetricChip(
                                label = "JITTER",
                                value = speedState.jitterMs?.let { "$it ms" } ?: "--",
                                accent = TvCyanPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            SpeedMetricChip(
                                label = "PEAK",
                                value = speedState.downloadMbps?.let {
                                    String.format(Locale.US, "%.1f", it)
                                } ?: "--",
                                accent = TvEmeraldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (!speedState.errorMessage.isNullOrBlank()) {
                            Text(
                                text = speedState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvCoralError
                            )
                        }
                    }
                }

                // Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onRunTest,
                        enabled = !speedState.isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00E5C4),
                            contentColor = TvObsidian
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("speedtest_run_button")
                    ) {
                        Icon(
                            imageVector = if (speedState.downloadMbps == null) Icons.Rounded.PlayArrow else Icons.Rounded.Refresh,
                            contentDescription = "Run Speedtest",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                speedState.isRunning -> "Testing Internet..."
                                speedState.downloadMbps == null -> "Start Speed Test"
                                else -> "Test Again"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenWifiSettings,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0x45FFFFFF)),
                        modifier = Modifier
                            .height(50.dp)
                            .focusRequester(wifiBtnFocus)
                            .testTag("speedtest_wifi_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = "Open Wi-Fi Settings",
                            tint = TvCyanPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wi-Fi Settings", color = TvTextPrimary)
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = "Press Back to return to Launcher",
                        style = MaterialTheme.typography.labelSmall,
                        color = TvTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedMetricChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0x18FFFFFF),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TvTextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = TvTextPrimary
            )
        }
    }
}
