package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DebloatAppCandidate
import com.example.data.DebloatSafetyTier
import com.example.data.ShizukuEnvironmentStatus
import com.example.ui.components.TvActionChip

@Composable
fun DebloaterOverlay(
    shizukuStatus: ShizukuEnvironmentStatus,
    candidates: List<DebloatAppCandidate>,
    isScanning: Boolean,
    aiGuidePackage: String?,
    aiGuideText: String?,
    isAiLoading: Boolean,
    onRefreshScan: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenWirelessDebug: () -> Unit,
    onAskAiGuide: (DebloatAppCandidate) -> Unit,
    onRemoveApp: (DebloatAppCandidate) -> Unit,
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
            .padding(horizontal = 42.dp, vertical = 28.dp)
            .testTag("debloater_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Shizuku Bloatware Remover",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    Column {
                        Text(
                            text = "Shizuku + Grant & Bloatware Remover",
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = shizukuStatus.statusHeadline,
                            color = Color(0xFFBDBDBD),
                            fontSize = 13.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionChip(
                        label = if (shizukuStatus.isShizukuInstalled) "Open Shizuku" else "Get Shizuku",
                        icon = Icons.Default.Security,
                        onClick = onOpenShizuku,
                        modifier = Modifier.focusRequester(initialFocus),
                        testTag = "debloat_open_shizuku"
                    )
                    TvActionChip(
                        label = "Grant / ADB",
                        icon = Icons.Default.DeveloperMode,
                        onClick = onOpenWirelessDebug,
                        testTag = "debloat_wireless_adb"
                    )
                    TvActionChip(
                        label = "Rescan",
                        icon = Icons.Default.Refresh,
                        onClick = onRefreshScan,
                        testTag = "debloat_rescan"
                    )
                    TvActionChip(
                        label = "Back",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onClose,
                        testTag = "debloat_close"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Shizuku + AI Safety Guide banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF141414),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    shizukuStatus.guidanceSteps.forEach { step ->
                        Text(text = step, color = Color(0xFFE0E0E0), fontSize = 13.sp)
                    }
                    if (isAiLoading) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Gemini AI analyzing package safety for $aiGuidePackage…",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (!aiGuideText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1F1F1F),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Safety Guide",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "AI Safety Summary • ${aiGuidePackage.orEmpty()}",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = aiGuideText,
                                        color = Color(0xFFE5E5E5),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isScanning) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(candidates, key = { it.packageName }) { app ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF151515),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = app.label,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = when (app.safetyTier) {
                                                DebloatSafetyTier.RECOMMENDED -> Color.White
                                                DebloatSafetyTier.CAUTION -> Color(0xFF3A3A3A)
                                                DebloatSafetyTier.SYSTEM_CORE -> Color(0xFF222222)
                                            }
                                        ) {
                                            Text(
                                                text = app.safetyTier.label,
                                                color = if (app.safetyTier == DebloatSafetyTier.RECOMMENDED) Color.Black else Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${app.packageName} • ${app.shortNote}",
                                        color = Color(0xFFA3A3A3),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TvActionChip(
                                        label = "AI Guide",
                                        icon = Icons.Default.AutoAwesome,
                                        onClick = { onAskAiGuide(app) },
                                        testTag = "debloat_ai_${app.packageName}"
                                    )
                                    if (app.safetyTier != DebloatSafetyTier.SYSTEM_CORE) {
                                        TvActionChip(
                                            label = if (app.isSystemApp) "Disable" else "Uninstall",
                                            icon = Icons.Default.DeleteSweep,
                                            onClick = { onRemoveApp(app) },
                                            testTag = "debloat_remove_${app.packageName}"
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
