package com.example.mobile.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile.ConnectionTransport
import com.example.mobile.DiscoveredTvDevice
import com.example.mobile.TvConnectionUiState

@Composable
fun ConnectScreen(
    state: TvConnectionUiState,
    onSelectTransport: (ConnectionTransport) -> Unit,
    onScanWifi: () -> Unit,
    onSelectDiscoveredDevice: (DiscoveredTvDevice) -> Unit,
    onUpdateWifiFields: (String, String) -> Unit,
    onConnectWifi: () -> Unit,
    onUpdateWirelessDebugFields: (String, String, String, String) -> Unit,
    onConnectWirelessDebug: () -> Unit,
    onRefreshHardware: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenWifiSettings: () -> Unit
) {
    var wifiHostInput by rememberSaveable(state.wifiHost) { mutableStateOf(state.wifiHost) }
    var wifiPortInput by rememberSaveable(state.wifiPort) { mutableStateOf(state.wifiPort.toString()) }
    var dbgHostInput by rememberSaveable(state.wirelessDebugHost) { mutableStateOf(state.wirelessDebugHost) }
    var dbgPortInput by rememberSaveable(state.wirelessDebugPort) { mutableStateOf(state.wirelessDebugPort.toString()) }
    var dbgPairPortInput by rememberSaveable { mutableStateOf(state.wirelessPairPort) }
    var dbgPairCodeInput by rememberSaveable { mutableStateOf(state.wirelessPairCode) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshHardware()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CleanMobileCard(elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        CleanStatusDot(isLive = state.isConnected)
                        Column {
                            Text(
                                text = state.connectedLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = CleanTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Phone LAN IP: ${state.localPhoneIp}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CleanTextSecondary
                            )
                        }
                    }
                    CleanPrimaryPillButton(
                        label = "Refresh",
                        icon = Icons.Rounded.Refresh,
                        inverted = false,
                        onClick = onRefreshHardware,
                        testTag = "connect_refresh_hw"
                    )
                }

                Text(
                    text = state.statusDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD6D6D6)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ConnectionTransport.entries.forEach { t ->
                        CleanToggleChip(
                            label = when (t) {
                                ConnectionTransport.WIFI -> "Wi-Fi"
                                ConnectionTransport.BLUETOOTH -> "Bluetooth"
                                ConnectionTransport.WIRELESS_ADB -> "Debug"
                            },
                            selected = state.activeTransport == t,
                            onClick = { onSelectTransport(t) },
                            modifier = Modifier.weight(1f),
                            testTag = "connect_tab_${t.name.lowercase()}"
                        )
                    }
                }
            }
        }

        item {
            CleanMobileCard {
                CleanSectionHeader(
                    icon = Icons.Rounded.Wifi,
                    title = "Wi-Fi / Hotspot Voice & Remote",
                    subtitle = "Auto-discover Android TVs on LAN or enter TV IP"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanPrimaryPillButton(
                        label = if (state.isWifiScanning) "Scanning…" else "Scan Wi-Fi TVs",
                        icon = Icons.Rounded.Radar,
                        enabled = !state.isWifiScanning,
                        onClick = onScanWifi,
                        modifier = Modifier.weight(1f),
                        testTag = "connect_scan_wifi"
                    )
                    CleanPrimaryPillButton(
                        label = "Wi-Fi Settings",
                        inverted = false,
                        onClick = onOpenWifiSettings,
                        testTag = "connect_open_wifi_settings"
                    )
                }

                if (state.isWifiScanning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Text("Listening for mDNS Android TV endpoints…", color = CleanTextSecondary, fontSize = 12.sp)
                    }
                }

                if (state.discoveredWifiTvs.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.discoveredWifiTvs.forEach { tv ->
                            DeviceRowItem(device = tv, onClick = { onSelectDiscoveredDevice(tv) })
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanTextField(
                        value = wifiHostInput,
                        onValueChange = {
                            wifiHostInput = it
                            onUpdateWifiFields(it, wifiPortInput)
                        },
                        label = "TV Wi-Fi IP",
                        placeholder = "192.168.1.45",
                        modifier = Modifier.weight(1.7f),
                        testTag = "connect_wifi_ip"
                    )
                    CleanTextField(
                        value = wifiPortInput,
                        onValueChange = {
                            wifiPortInput = it
                            onUpdateWifiFields(wifiHostInput, it)
                        },
                        label = "Port",
                        placeholder = "7777",
                        numeric = true,
                        modifier = Modifier.weight(0.9f),
                        testTag = "connect_wifi_port"
                    )
                }

                CleanPrimaryPillButton(
                    label = if (state.isConnecting && state.activeTransport == ConnectionTransport.WIFI) "Connecting…" else "Connect Wi-Fi Voice & Remote",
                    icon = Icons.Rounded.Link,
                    onClick = {
                        onUpdateWifiFields(wifiHostInput, wifiPortInput)
                        onConnectWifi()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "connect_wifi_submit"
                )
            }
        }

        item {
            CleanMobileCard {
                CleanSectionHeader(
                    icon = Icons.Rounded.Bluetooth,
                    title = "Bluetooth Voice Bridge",
                    subtitle = if (state.bluetoothDeviceName.isNotBlank()) {
                        "Target: ${state.bluetoothDeviceName}"
                    } else {
                        "Pair your TV or Bluetooth receiver to send voice without Wi-Fi"
                    }
                )

                if (!state.bluetoothPermissionGranted) {
                    CleanPrimaryPillButton(
                        label = "Grant Bluetooth Access",
                        icon = Icons.Rounded.Bluetooth,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                btPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            } else {
                                onRefreshHardware()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "connect_bt_permission"
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CleanPrimaryPillButton(
                            label = "Pair New TV",
                            icon = Icons.Rounded.SettingsBluetooth,
                            inverted = false,
                            onClick = onOpenBluetoothSettings,
                            modifier = Modifier.weight(1f),
                            testTag = "connect_open_bt_settings"
                        )
                        CleanPrimaryPillButton(
                            label = "Reload List",
                            icon = Icons.Rounded.Refresh,
                            inverted = false,
                            onClick = onRefreshHardware,
                            testTag = "connect_reload_bt"
                        )
                    }

                    if (!state.bluetoothEnabled) {
                        Text(
                            text = "Bluetooth is turned OFF. Enable Bluetooth in settings to see paired Android TV devices.",
                            color = CleanTextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else if (state.pairedBluetoothDevices.isEmpty()) {
                        Text(
                            text = "No paired Bluetooth devices found yet. Tap Pair New TV above to bond your Android TV.",
                            color = CleanTextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.pairedBluetoothDevices.forEach { dev ->
                                DeviceRowItem(device = dev, onClick = { onSelectDiscoveredDevice(dev) })
                            }
                        }
                    }
                }
            }
        }

        item {
            CleanMobileCard {
                CleanSectionHeader(
                    icon = Icons.Rounded.DeveloperMode,
                    title = "Wireless Debugging (TV Updates)",
                    subtitle = "TV Settings > Developer Options > Wireless Debugging"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanTextField(
                        value = dbgHostInput,
                        onValueChange = {
                            dbgHostInput = it
                            onUpdateWirelessDebugFields(it, dbgPortInput, dbgPairPortInput, dbgPairCodeInput)
                        },
                        label = "TV Debug IP",
                        placeholder = "192.168.1.45",
                        modifier = Modifier.weight(1.7f),
                        testTag = "connect_adb_ip"
                    )
                    CleanTextField(
                        value = dbgPortInput,
                        onValueChange = {
                            dbgPortInput = it
                            onUpdateWirelessDebugFields(dbgHostInput, it, dbgPairPortInput, dbgPairCodeInput)
                        },
                        label = "Debug Port",
                        placeholder = "5555",
                        numeric = true,
                        modifier = Modifier.weight(0.9f),
                        testTag = "connect_adb_port"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanTextField(
                        value = dbgPairPortInput,
                        onValueChange = {
                            dbgPairPortInput = it
                            onUpdateWirelessDebugFields(dbgHostInput, dbgPortInput, it, dbgPairCodeInput)
                        },
                        label = "Pair Port (Optional)",
                        placeholder = "37123",
                        numeric = true,
                        modifier = Modifier.weight(1f),
                        testTag = "connect_adb_pair_port"
                    )
                    CleanTextField(
                        value = dbgPairCodeInput,
                        onValueChange = {
                            dbgPairCodeInput = it
                            onUpdateWirelessDebugFields(dbgHostInput, dbgPortInput, dbgPairPortInput, it)
                        },
                        label = "6-Digit Code",
                        placeholder = "123456",
                        numeric = true,
                        modifier = Modifier.weight(1f),
                        testTag = "connect_adb_pair_code"
                    )
                }

                CleanPrimaryPillButton(
                    label = "Link Wireless Debugging",
                    icon = Icons.Rounded.DeveloperMode,
                    onClick = {
                        onUpdateWirelessDebugFields(dbgHostInput, dbgPortInput, dbgPairPortInput, dbgPairCodeInput)
                        onConnectWirelessDebug()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "connect_adb_submit"
                )
            }
        }

        if (state.recentLogs.isNotEmpty()) {
            item {
                CleanMobileCard {
                    Text(
                        text = "Recent TV Signal Activity",
                        style = MaterialTheme.typography.titleSmall,
                        color = CleanTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    state.recentLogs.take(5).forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                CleanStatusDot(isLive = entry.delivered)
                                Text(
                                    text = "${entry.transport}: ${entry.message}",
                                    color = CleanTextPrimary,
                                    fontSize = 12.sp
                                )
                            }
                            Text(text = entry.timestamp, color = CleanTextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceRowItem(device: DiscoveredTvDevice, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CleanCardElevated,
        border = BorderStroke(1.dp, CleanHairline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("device_row_${device.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = when (device.transport) {
                        ConnectionTransport.BLUETOOTH -> Icons.Rounded.Bluetooth
                        ConnectionTransport.WIRELESS_ADB -> Icons.Rounded.DeveloperMode
                        ConnectionTransport.WIFI -> Icons.Rounded.Tv
                    },
                    contentDescription = device.name,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = device.name,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = device.detail,
                        color = CleanTextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Text(
                text = "Link",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CleanTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    testTag: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text(placeholder, color = CleanTextSecondary, fontSize = 13.sp) },
        singleLine = true,
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.White,
            unfocusedBorderColor = CleanHairline,
            focusedLabelColor = Color.White,
            unfocusedLabelColor = CleanTextSecondary,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.White
        ),
        modifier = modifier.then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    )
}
