package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
 * Upgraded Updatable Multi-Press Button Remapper (v2):
 * - Captures ANY non-D-pad TV remote button live!
 * - Supports 1x Single Press, 2x Double Press, and 3x Triple Press on the SAME remote button!
 * - Map each key + press count to Inbuilt SmartTube Cinema, Cinema AI, Slow-Motion, Crash Shake FX,
 *   or ANY installed Android TV / Mobile app.
 * - Active on Home Screen AND inside Inbuilt SmartTube Cinema, with versioned JSON profile sync.
 */
@Composable
fun ButtonMapperOverlay(
    mappings: List<ButtonMappingEntry>,
    launchOnBootLabel: String,
    launchOnBootPackage: String,
    installedApps: List<LauncherAppItem>,
    lastCapturedKey: Pair<Int, String>?,
    onUpdateMapping: (ButtonMappingEntry) -> Unit,
    onDeleteMapping: (ButtonMappingEntry) -> Unit,
    onSetLaunchOnBoot: (String, String) -> Unit,
    onOpenSmartTubeCinema: () -> Unit,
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
    var pickingAppForSlotId by remember { mutableStateOf<String?>(null) }
    var pickingBootApp by remember { mutableStateOf(false) }
    var selectedCapturePressCount by remember { mutableIntStateOf(1) }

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
                .widthIn(max = 1040.dp),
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
                                text = "${stringResource(R.string.button_mapper_title)} • Multi-Press v${ProtectedRemoteKeys.REMAPPER_SCHEMA_VERSION}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Press ANY remote key, pick 1x / 2x / 3x press count, and bind it to SmartTube Cinema or ANY app",
                                color = Color(0xFFB5B5B5),
                                fontSize = 13.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TvActionChip(
                            label = "SmartTube Cinema",
                            icon = Icons.Rounded.SmartDisplay,
                            onClick = onOpenSmartTubeCinema,
                            testTag = "button_mapper_open_smarttube"
                        )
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

                // Live Remote Key Detector + Press Count Selector (1x / 2x / 3x)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1C1C1C),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White)
                                Column {
                                    Text(
                                        text = if (lastCapturedKey != null) {
                                            "Captured Key: ${lastCapturedKey.second} (KeyCode ${lastCapturedKey.first})"
                                        } else {
                                            "Live Key Listener Ready — Press any Menu / Color / Media / App button on your remote!"
                                        },
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "Same key supports 1x Single, 2x Double & 3x Triple press triggers (works on Home & SmartTube).",
                                        color = Color(0xFFA8A8A8),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1 to "1x", 2 to "2x", 3 to "3x").forEach { (count, lbl) ->
                                    TvActionChip(
                                        label = lbl,
                                        selected = selectedCapturePressCount == count,
                                        onClick = { selectedCapturePressCount = count },
                                        testTag = "capture_press_count_$count"
                                    )
                                }
                                if (canMapCapturedKey && lastCapturedKey != null) {
                                    TvActionChip(
                                        label = "+ Add ${lastCapturedKey.second} (${selectedCapturePressCount}x)",
                                        icon = Icons.Rounded.AddCircleOutline,
                                        selected = true,
                                        onClick = {
                                            val newEntry = ButtonMappingEntry(
                                                keyCode = lastCapturedKey.first,
                                                keyName = lastCapturedKey.second,
                                                pressCount = selectedCapturePressCount,
                                                actionType = if (externalApps.isNotEmpty()) MappedActionType.LAUNCH_APP else MappedActionType.OPEN_SMARTTUBE_CINEMA,
                                                targetPackage = externalApps.firstOrNull()?.packageName.orEmpty(),
                                                targetLabel = externalApps.firstOrNull()?.label.orEmpty()
                                            )
                                            onUpdateMapping(newEntry)
                                            pickingAppForSlotId = newEntry.slotId
                                        },
                                        testTag = "button_mapper_add_captured"
                                    )
                                }
                            }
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

                // Multi-Press Mapped Remote Buttons List
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(mappings, key = { it.slotId }) { entry ->
                        val isPickingApp = pickingAppForSlotId == entry.slotId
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "${entry.keyName}  •  Code ${entry.keyCode}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = TvMonoFont,
                                                fontSize = 14.sp
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color.White.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = entry.pressLabel(),
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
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

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TvActionChip(
                                            label = "${entry.pressCount}x Press",
                                            icon = Icons.Rounded.TouchApp,
                                            onClick = {
                                                val nextCount = if (entry.pressCount >= 3) 1 else entry.pressCount + 1
                                                onDeleteMapping(entry)
                                                onUpdateMapping(entry.copy(pressCount = nextCount))
                                            },
                                            testTag = "remap_press_${entry.slotId}"
                                        )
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
                                            testTag = "remap_cycle_${entry.slotId}"
                                        )
                                        if (externalApps.isNotEmpty()) {
                                            TvActionChip(
                                                label = if (isPickingApp) "Done" else "Pick App",
                                                icon = Icons.Rounded.Apps,
                                                selected = isPickingApp,
                                                onClick = {
                                                    pickingAppForSlotId = if (isPickingApp) null else entry.slotId
                                                },
                                                testTag = "remap_pick_app_${entry.slotId}"
                                            )
                                        }
                                        TvActionChip(
                                            label = "Remove",
                                            icon = Icons.Rounded.DeleteOutline,
                                            onClick = { onDeleteMapping(entry) },
                                            testTag = "remap_delete_${entry.slotId}"
                                        )
                                    }
                                }

                                if (isPickingApp) {
                                    Text(
                                        text = "Select app to launch on ${entry.keyName} (${entry.pressLabel()}):",
                                        color = Color(0xFFB5B5B5),
                                        fontSize = 12.sp
                                    )
                                    externalApps.chunked(4).take(4).forEach { rowApps ->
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
                                                        pickingAppForSlotId = null
                                                    },
                                                    testTag = "remap_app_${entry.slotId}_${app.packageName}"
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
