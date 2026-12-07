package com.example.mobile.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile.TvConnectionUiState
import com.example.mobile.WirelessUpdateUiState
import java.util.Locale

@Composable
fun UpdatesScreen(
    updateState: WirelessUpdateUiState,
    connectionState: TvConnectionUiState,
    onCheckUpdates: () -> Unit,
    onToggleAutoNotify: (Boolean) -> Unit,
    onSendTestUpdateNotification: () -> Unit,
    onPickLocalApk: (Uri) -> Unit,
    onPushWirelessUpdate: () -> Unit,
    onStopLanServer: () -> Unit,
    onUpdateFeedUrl: (String) -> Unit,
    onGoToConnect: () -> Unit
) {
    var feedInput by rememberSaveable(updateState.customFeedUrl) { mutableStateOf(updateState.customFeedUrl) }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickLocalApk(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CleanMobileCard(elevated = true) {
                CleanSectionHeader(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Wireless Debugging TV Updates",
                    subtitle = "${updateState.releaseTitle} • ${updateState.lastCheckedLabel}"
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0A0A0A),
                    border = BorderStroke(1.dp, CleanHairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("TV Installed", color = CleanTextSecondary, fontSize = 12.sp)
                            Text(updateState.currentTvVersion, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Latest Release", color = CleanTextSecondary, fontSize = 12.sp)
                            Text(
                                text = if (updateState.updateAvailable) "${updateState.latestAvailableVersion} (NEW)" else updateState.latestAvailableVersion,
                                color = if (updateState.updateAvailable) CleanStatusGreen else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Wireless Debug Target", color = CleanTextSecondary, fontSize = 12.sp)
                            Text(
                                text = if (connectionState.wirelessDebugHost.isNotBlank()) {
                                    "${connectionState.wirelessDebugHost}:${connectionState.wirelessDebugPort}"
                                } else {
                                    "Not linked yet"
                                },
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Text(
                    text = updateState.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanTextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanPrimaryPillButton(
                        label = if (updateState.isChecking) "Checking…" else "Check Updates",
                        icon = Icons.Rounded.CloudDownload,
                        enabled = !updateState.isChecking,
                        onClick = onCheckUpdates,
                        modifier = Modifier.weight(1f),
                        testTag = "updates_check_now"
                    )
                    CleanPrimaryPillButton(
                        label = "Debug Setup",
                        icon = Icons.Rounded.DeveloperMode,
                        inverted = false,
                        onClick = onGoToConnect,
                        testTag = "updates_goto_connect"
                    )
                }
            }
        }

        item {
            CleanMobileCard {
                CleanSectionHeader(
                    icon = Icons.Rounded.Android,
                    title = "Send APK via Wireless Debugging",
                    subtitle = "Pick a downloaded iHome Apple APK and push directly over Wi-Fi"
                )

                CleanPrimaryPillButton(
                    label = if (updateState.selectedApkName != null) {
                        "${updateState.selectedApkName} (${String.format(Locale.US, "%.1f", updateState.selectedApkSizeMb)} MB)"
                    } else {
                        "Pick TV Update .APK File"
                    },
                    icon = Icons.Rounded.FolderOpen,
                    inverted = false,
                    onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "updates_pick_apk"
                )

                if (updateState.pushProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { updateState.pushProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        trackColor = Color(0xFF2B2B2B)
                    )
                }

                Text(
                    text = updateState.pushStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFDCDCDC)
                )

                if (updateState.lanServerRunning && !updateState.lanApkDownloadUrl.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0A0A0A),
                        border = BorderStroke(1.dp, CleanHairlineStrong)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "LOCAL WI-FI UPDATE URL (ACTIVE)",
                                color = CleanStatusGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = updateState.lanApkDownloadUrl,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanPrimaryPillButton(
                        label = if (updateState.isPushingUpdate) "Sending…" else "Push Update to TV",
                        icon = Icons.Rounded.SystemUpdate,
                        enabled = !updateState.isPushingUpdate,
                        onClick = onPushWirelessUpdate,
                        modifier = Modifier.weight(1f),
                        testTag = "updates_push_wireless"
                    )
                    if (updateState.lanServerRunning) {
                        CleanPrimaryPillButton(
                            label = "Stop Server",
                            icon = Icons.Rounded.StopCircle,
                            inverted = false,
                            onClick = onStopLanServer,
                            testTag = "updates_stop_server"
                        )
                    }
                }
            }
        }

        item {
            CleanMobileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CleanSectionHeader(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Update Notifications",
                            subtitle = "Alert phone immediately when a new TV update arrives"
                        )
                    }
                    Switch(
                        checked = updateState.autoNotifyUpdates,
                        onCheckedChange = onToggleAutoNotify,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = Color.White,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFF333333)
                        ),
                        modifier = Modifier.testTag("updates_notify_toggle")
                    )
                }

                CleanPrimaryPillButton(
                    label = "Send Test Update Notification",
                    icon = Icons.Rounded.NotificationsActive,
                    inverted = false,
                    onClick = onSendTestUpdateNotification,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "updates_test_notification"
                )
            }
        }

        item {
            CleanMobileCard {
                Text(
                    text = "Release Feed URL (GitHub / Custom JSON)",
                    style = MaterialTheme.typography.titleSmall,
                    color = CleanTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = feedInput,
                    onValueChange = {
                        feedInput = it
                        onUpdateFeedUrl(it)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = CleanHairline,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("updates_feed_url_input")
                )
            }
        }
    }
}
