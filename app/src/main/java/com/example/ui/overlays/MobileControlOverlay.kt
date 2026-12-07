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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BluetoothSpeakerStatus
import com.example.data.CompanionBridgeState
import com.example.data.NetworkStatus
import com.example.ui.components.TvActionChip

@Composable
fun MobileControlOverlay(
    bluetoothStatus: BluetoothSpeakerStatus,
    networkStatus: NetworkStatus,
    companionBridge: CompanionBridgeState,
    bluetoothAlwaysOn: Boolean,
    onToggleBluetoothAlwaysOn: (Boolean) -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .focusGroup()
            .padding(horizontal = 48.dp, vertical = 34.dp)
            .testTag("mobile_control_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF141414),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = "Mobile & Bluetooth Control",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = "Mobile Remote & Bluetooth Speaker Hub",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Control your TV from phone via Bluetooth, Wi-Fi, or Mobile Hotspot",
                                color = Color(0xFFB5B5B5),
                                fontSize = 13.sp
                            )
                        }
                    }

                    TvActionChip(
                        label = "Back",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onClose,
                        modifier = Modifier.focusRequester(initialFocus),
                        testTag = "mobile_control_close"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1C1C1C),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Speaker, contentDescription = null, tint = Color.White)
                                Text(
                                    text = "Bluetooth Speaker & Mic",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Status: ${bluetoothStatus.connectedDeviceName}",
                                color = Color(0xFFD4D4D4),
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Auto-Monitor on Launch: ${if (bluetoothAlwaysOn) "ACTIVE (Full-Time)" else "Manual"}",
                                color = Color(0xFFB0B0B0),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "When connected during Music Mode, TV Bass & Color Contrast boost automatically.",
                                color = Color(0xFF9E9E9E),
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TvActionChip(
                                    label = "Pair Bluetooth",
                                    icon = Icons.Default.Bluetooth,
                                    onClick = onOpenBluetoothSettings,
                                    testTag = "mobile_pair_bluetooth"
                                )
                                TvActionChip(
                                    label = if (bluetoothAlwaysOn) "Auto BT: ON" else "Auto BT: OFF",
                                    icon = Icons.Default.Speaker,
                                    selected = bluetoothAlwaysOn,
                                    onClick = { onToggleBluetoothAlwaysOn(!bluetoothAlwaysOn) },
                                    testTag = "mobile_toggle_auto_bt"
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1C1C1C),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = Color.White)
                                Text(
                                    text = "Phone Wi-Fi / Hotspot Remote",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "TV Network: ${networkStatus.transportLabel} • IP: ${companionBridge.tvIpAddress}:${companionBridge.port}",
                                color = Color(0xFFE5E5E5),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (companionBridge.isServerRunning) {
                                    "iHome Remote Bridge: ONLINE (${companionBridge.connectedPhoneName})"
                                } else {
                                    "iHome Remote Bridge: Waiting for Wi-Fi / Hotspot"
                                },
                                color = Color(0xFFB5B5B5),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Last Command: ${companionBridge.lastCommandSummary}",
                                color = Color(0xFF9E9E9E),
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            TvActionChip(
                                label = "Wi-Fi / Hotspot Settings",
                                icon = Icons.Default.Wifi,
                                onClick = onOpenWifiSettings,
                                testTag = "mobile_wifi_settings"
                            )
                        }
                    }
                }
            }
        }
    }
}
