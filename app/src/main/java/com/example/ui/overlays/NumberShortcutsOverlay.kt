package com.example.ui.overlays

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LauncherAppItem
import com.example.data.NumberShortcutAction
import com.example.data.NumberShortcutEntry
import com.example.ui.components.TvActionChip

/**
 * Accessibility Number & Combo Shortcuts Setup (e.g., press `1` for Live News, `00` for Google Gemini,
 * `0` for Spoken Time & Climate, or bind any number `1`..`9` / `00` to any installed TV app!).
 */
@Composable
fun NumberShortcutsOverlay(
    shortcuts: List<NumberShortcutEntry>,
    installedApps: List<LauncherAppItem>,
    onUpdateShortcut: (NumberShortcutEntry) -> Unit,
    onTestShortcut: (NumberShortcutEntry) -> Unit,
    onResetDefaults: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val initialFocus = remember { FocusRequester() }
    var editingCode by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    val externalApps = remember(installedApps) {
        installedApps.filter { !it.isBuiltInUtility }.sortedBy { it.label.lowercase() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .focusGroup()
            .padding(horizontal = 42.dp, vertical = 28.dp)
            .testTag("number_shortcuts_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                        imageVector = Icons.Rounded.Dialpad,
                        contentDescription = "Accessibility Number Shortcuts",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    Column {
                        Text(
                            text = "Accessibility Number & Combo Shortcuts",
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Press remote digits (like 1, 2, 00, 0) from Home to jump directly to News, Apps, or Gemini AI",
                            color = Color(0xFFBDBDBD),
                            fontSize = 13.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionChip(
                        label = "Reset Defaults",
                        icon = Icons.Rounded.RestartAlt,
                        onClick = onResetDefaults,
                        testTag = "number_shortcuts_reset"
                    )
                    TvActionChip(
                        label = "Back",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onClose,
                        modifier = Modifier.focusRequester(initialFocus),
                        testTag = "number_shortcuts_close"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF161616),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = Color.White)
                    Text(
                        text = "Built for Blind, Low-Vision & Elderly TV users: every digit press announces aloud and executes cleanly after 0.9 seconds.",
                        color = Color(0xFFE0E0E0),
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(shortcuts, key = { it.code }) { entry ->
                    val isAssigningApp = editingCode == entry.code
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF141414),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White
                                    ) {
                                        Text(
                                            text = "KEY ${entry.code}",
                                            color = Color.Black,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = entry.label,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = "${entry.actionType.label}${if (entry.targetValue.isNotBlank()) " • ${entry.targetValue}" else ""}",
                                            color = Color(0xFFB5B5B5),
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TvActionChip(
                                        label = "Cycle Action",
                                        onClick = {
                                            val actions = NumberShortcutAction.entries
                                            val next = actions[(actions.indexOf(entry.actionType) + 1) % actions.size]
                                            val nextTarget = when (next) {
                                                NumberShortcutAction.YOUTUBE_SEARCH -> "Malayalam Live News"
                                                NumberShortcutAction.OPEN_APP -> externalApps.firstOrNull()?.packageName.orEmpty()
                                                else -> ""
                                            }
                                            val nextLabel = when (next) {
                                                NumberShortcutAction.OPEN_APP -> externalApps.firstOrNull()?.label ?: "Open App"
                                                else -> next.label
                                            }
                                            onUpdateShortcut(
                                                entry.copy(
                                                    actionType = next,
                                                    label = nextLabel,
                                                    targetValue = nextTarget
                                                )
                                            )
                                        },
                                        testTag = "shortcut_cycle_${entry.code}"
                                    )
                                    if (externalApps.isNotEmpty()) {
                                        TvActionChip(
                                            label = if (isAssigningApp) "Hide Apps" else "Pick App",
                                            selected = isAssigningApp,
                                            onClick = {
                                                editingCode = if (isAssigningApp) null else entry.code
                                            },
                                            testTag = "shortcut_pickapp_${entry.code}"
                                        )
                                    }
                                    TvActionChip(
                                        label = "Test",
                                        icon = Icons.Rounded.PlayArrow,
                                        onClick = { onTestShortcut(entry) },
                                        testTag = "shortcut_test_${entry.code}"
                                    )
                                }
                            }

                            if (isAssigningApp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    externalApps.take(5).forEach { app ->
                                        TvActionChip(
                                            label = app.label,
                                            selected = entry.actionType == NumberShortcutAction.OPEN_APP &&
                                                entry.targetValue == app.packageName,
                                            onClick = {
                                                onUpdateShortcut(
                                                    entry.copy(
                                                        label = "Open ${app.label}",
                                                        actionType = NumberShortcutAction.OPEN_APP,
                                                        targetValue = app.packageName
                                                    )
                                                )
                                                editingCode = null
                                            },
                                            testTag = "shortcut_app_${entry.code}_${app.packageName}"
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
