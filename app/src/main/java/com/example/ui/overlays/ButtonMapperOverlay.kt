package com.example.ui.overlays

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ButtonMappingEntry
import com.example.data.LauncherAppItem
import com.example.data.MappedActionType
import com.example.data.ProtectedRemoteKeys
import com.example.ui.components.TvActionChip
import com.example.ui.theme.TvMonoFont

/**
 * Upgraded CleanYourTV B&W Button Remapper & Launch-on-Boot Manager:
 * - Detects ANY non-D-pad remote key you press live on the TV remote!
 * - Lets you assign ANY detected remote key directly to ANY installed TV/Mobile app (or launcher action) & save.
 * - Strictly protects DPAD Up/Down/Left/Right/Center, Back, and Home from breaking navigation.
 */
@Composable
fun ButtonMapperOverlay(
    mappings: List<ButtonMappingEntry>,
    launchOnBootLabel: String,
    launchOnBootPackage: String,
    installedApps: List<LauncherAppItem>,
    lastCapturedKey: Pair<Int, String>?,
    onUpdateMapping: (ButtonMappingEntry) -> Unit,
    onSetLaunchOnBoot: (String, String) -> Unit,
    onResetDefaults: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    val externalApps = remember(installedApps) {
        installedApps.filter { !it.isBuiltInUtility }.sortedBy { it.label.lowercase() }
    }
    var pickingAppForKeyCode by remember { mutableStateOf<Int?>(null) }
    var pickingBootApp by remember { mutableStateOf(false) }

    val canMapCapturedKey = lastCapturedKey != null &&
        lastCapturedKey.first > 0 &&
        lastCapturedKey.first !in ProtectedRemoteKeys.protectedKeyCodes

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .focusGroup()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("button_mapper_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF121212),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gamepad,
                            contentDescription = "Button Remapper",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.button_mapper_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Press ANY remote key to capture it, then pick which app opens when pressed",
                                color = Color(0xFFB5B5B5),
                                fontSize = 13.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvActionChip(
                            label = "Reset Defaults",
                            icon = Icons.Rounded.RestartAlt,
                            onClick = onResetDefaults,
                            testTag = "button_mapper_reset"
                        )
                        TvActionChip(
                            label = "Back",
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = onClose,
                            modifier = Modifier.focusRequester(initialFocus),
                            testTag = "button_mapper_back"
                        )
                    }
                }

                // Live Remote Key Detector Banner (Press any non-D-pad button on remote!)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1C1C1C),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White)
                            Column {
                                Text(
                                    text = if (lastCapturedKey != null) {
                                        "Detected Remote Button: ${lastCapturedKey.second} (Code ${lastCapturedKey.first})"
                                    } else {
                                        "Live Key Listener Ready — Press any Menu/Color/App/Media button on your TV remote!"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "DPAD arrows, OK, Back & Home are protected so navigation never breaks.",
                                    color = Color(0xFFA8A8A8),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (canMapCapturedKey && lastCapturedKey != null) {
                            TvActionChip(
                                label = "Map ${lastCapturedKey.second} to App",
                                icon = Icons.Rounded.AddCircleOutline,
                                selected = true,
                                onClick = {
                                    val existing = mappings.firstOrNull { it.keyCode == lastCapturedKey.first }
                                    if (existing == null) {
                                        onUpdateMapping(
                                            ButtonMappingEntry(
                                                keyCode = lastCapturedKey.first,
                                                keyName = lastCapturedKey.second,
                                                actionType = MappedActionType.LAUNCH_APP,
                                                targetPackage = externalApps.firstOrNull()?.packageName.orEmpty(),
                                                targetLabel = externalApps.firstOrNull()?.label ?: "Select App"
                                            )
                                        )
                                    }
                                    pickingAppForKeyCode = lastCapturedKey.first
                                },
                                testTag = "button_mapper_add_captured"
                            )
                        }
                    }
                }

                // Launch-on-Boot Selector
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF181818),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = Color.White)
                                Column {
                                    Text("Launch App on TV Boot", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Current: $launchOnBootLabel", color = Color(0xFFB5B5B5), fontSize = 12.sp)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (launchOnBootPackage.isNotBlank()) {
                                    TvActionChip(
                                        label = "Clear Boot App",
                                        onClick = { onSetLaunchOnBoot("", "None (Stay on iHome Apple)") }
                                    )
                                }
                                TvActionChip(
                                    label = if (pickingBootApp) "Close List" else "Choose Boot App",
                                    icon = Icons.Rounded.Apps,
                                    selected = pickingBootApp,
                                    onClick = { pickingBootApp = !pickingBootApp },
                                    testTag = "button_mapper_pick_boot"
                                )
                            }
                        }

                        if (pickingBootApp && externalApps.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                externalApps.take(5).forEach { app ->
                                    TvActionChip(
                                        label = app.label,
                                        selected = launchOnBootPackage == app.packageName,
                                        onClick = {
                                            onSetLaunchOnBoot(app.packageName, app.label)
                                            pickingBootApp = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Mapped Remote Buttons List
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(mappings, key = { it.keyCode }) { entry ->
                        val isPickingApp = pickingAppForKeyCode == entry.keyCode
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF171717),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.keyName}  •  KeyCode ${entry.keyCode}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = TvMonoFont,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = if (entry.actionType == MappedActionType.LAUNCH_APP && entry.targetLabel.isNotBlank()) {
                                                "Opens App: ${entry.targetLabel}"
                                            } else {
                                                "Action: ${entry.actionType.label}"
                                            },
                                            color = Color(0xFFC4C4C4),
                                            fontSize = 12.sp
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TvActionChip(
                                            label = "Cycle Action",
                                            onClick = {
                                                val allActions = MappedActionType.entries
                                                val next = allActions[(allActions.indexOf(entry.actionType) + 1) % allActions.size]
                                                onUpdateMapping(
                                                    entry.copy(
                                                        actionType = next,
                                                        targetPackage = if (next == MappedActionType.LAUNCH_APP) {
                                                            entry.targetPackage.ifBlank { externalApps.firstOrNull()?.packageName.orEmpty() }
                                                        } else "",
                                                        targetLabel = if (next == MappedActionType.LAUNCH_APP) {
                                                            entry.targetLabel.ifBlank { externalApps.firstOrNull()?.label.orEmpty() }
                                                        } else ""
                                                    )
                                                )
                                            },
                                            testTag = "remap_cycle_${entry.keyCode}"
                                        )
                                        if (externalApps.isNotEmpty()) {
                                            TvActionChip(
                                                label = if (isPickingApp) "Done" else "Assign App",
                                                icon = Icons.Rounded.Apps,
                                                selected = isPickingApp,
                                                onClick = {
                                                    pickingAppForKeyCode = if (isPickingApp) null else entry.keyCode
                                                },
                                                testTag = "remap_pick_app_${entry.keyCode}"
                                            )
                                        }
                                    }
                                }

                                if (isPickingApp) {
                                    Text(
                                        text = "Select which installed app opens when ${entry.keyName} is pressed:",
                                        color = Color(0xFFB5B5B5),
                                        fontSize = 12.sp
                                    )
                                    val chunked = externalApps.chunked(4)
                                    chunked.take(4).forEach { rowApps ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            rowApps.forEach { app ->
                                                TvActionChip(
                                                    label = app.label,
                                                    selected = entry.actionType == MappedActionType.LAUNCH_APP &&
                                                        entry.targetPackage == app.packageName,
                                                    onClick = {
                                                        onUpdateMapping(
                                                            entry.copy(
                                                                actionType = MappedActionType.LAUNCH_APP,
                                                                targetPackage = app.packageName,
                                                                targetLabel = app.label
                                                            )
                                                        )
                                                        pickingAppForKeyCode = null
                                                    },
                                                    testTag = "remap_app_${entry.keyCode}_${app.packageName}"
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
    }
}
