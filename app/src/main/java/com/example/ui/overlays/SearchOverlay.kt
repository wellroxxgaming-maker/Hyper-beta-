package com.example.ui.overlays

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LauncherAppItem
import com.example.ui.components.TvFocusableRowCard
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

private enum class SearchTab(val label: String) {
    ALL("All"),
    MOBILE_ONLY("Mobile Apps"),
    TV_ONLY("TV Apps")
}

/**
 * Dedicated Search overlay — mobile apps (such as WhatsApp and sideloaded phone apps)
 * are surfaced cleanly ONLY inside Search and never clutter the home screen bottom dock.
 */
@Composable
fun SearchOverlay(
    tvApps: List<LauncherAppItem>,
    mobileApps: List<LauncherAppItem>,
    iconProvider: (String) -> Bitmap?,
    onAppSelected: (LauncherAppItem) -> Unit,
    onOpenVoice: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var query by rememberSaveable { mutableStateOf("") }
    var selectedTab by rememberSaveable { mutableStateOf(SearchTab.MOBILE_ONLY) }

    val filtered = remember(query, selectedTab, tvApps, mobileApps) {
        val base = when (selectedTab) {
            SearchTab.ALL -> mobileApps + tvApps
            SearchTab.MOBILE_ONLY -> mobileApps
            SearchTab.TV_ONLY -> tvApps
        }
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) base
        else base.filter {
            it.label.lowercase().contains(trimmed) || it.packageName.lowercase().contains(trimmed)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8040915))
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
            color = Color(0xF00B142A),
            border = BorderStroke(1.dp, Color(0x35FFFFFF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("search_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = TvTextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Search TV & Mobile Apps",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TvTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.search_mobile_notice),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextSecondary
                        )
                    }
                    IconButton(
                        onClick = onOpenVoice,
                        modifier = Modifier.testTag("search_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.hud_voice_cd),
                            tint = TvCyanPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_query_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            color = TvTextSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = TvCyanPrimary)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TvCyanPrimary,
                        unfocusedBorderColor = Color(0x38FFFFFF),
                        focusedTextColor = TvTextPrimary,
                        unfocusedTextColor = TvTextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Filter tabs
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchTab.entries.forEach { tab ->
                        val count = when (tab) {
                            SearchTab.ALL -> mobileApps.size + tvApps.size
                            SearchTab.MOBILE_ONLY -> mobileApps.size
                            SearchTab.TV_ONLY -> tvApps.size
                        }
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text("${tab.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TvCyanPrimary,
                                selectedLabelColor = TvObsidian,
                                labelColor = TvTextPrimary
                            ),
                            modifier = Modifier.testTag("search_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = TvTextSecondary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No matching apps found for \"$query\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = TvTextPrimary
                            )
                            Text(
                                text = "Installed mobile apps like WhatsApp appear here automatically.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvTextSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("search_results_list")
                    ) {
                        items(filtered, key = { it.id }) { app ->
                            val bmp = if (app.isBuiltInUtility) null else remember(app.packageName) {
                                iconProvider(app.packageName)
                            }
                            TvFocusableRowCard(
                                onClick = {
                                    onClose()
                                    onAppSelected(app)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_result_${app.id}")
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(app.accentColor).copy(alpha = 0.3f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (app.isTvApp) Icons.Rounded.Tv else Icons.Rounded.Android,
                                            contentDescription = null,
                                            tint = TvTextPrimary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TvTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TvTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (app.isTvApp) TvCyanPrimary.copy(alpha = 0.22f) else TvEmeraldAccent.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = if (app.isTvApp) "TV" else "MOBILE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (app.isTvApp) TvCyanPrimary else TvEmeraldAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
