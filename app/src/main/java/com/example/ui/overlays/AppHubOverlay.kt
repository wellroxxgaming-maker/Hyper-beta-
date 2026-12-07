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
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CreatorLinks
import com.example.data.ExternalIntegrationStatus
import com.example.ui.theme.TvCoralError
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvMonoFont
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@Composable
fun AppHubOverlay(
    integrations: List<ExternalIntegrationStatus>,
    onActionClicked: (ExternalIntegrationStatus) -> Unit,
    onOpenCreatorChannel: () -> Unit,
    onRefreshDetection: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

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
                .widthIn(max = 780.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF20B142A),
            border = BorderStroke(1.dp, Color(0x38FFFFFF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("app_hub_back")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = TvTextPrimary
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.app_hub_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TvTextPrimary
                            )
                            Text(
                                text = "Direct package launch hooks with safe fallback when not installed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvTextSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRefreshDetection,
                        modifier = Modifier.testTag("app_hub_refresh")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TvCyanPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refresh", color = TvTextPrimary)
                    }
                }

                integrations.forEach { item ->
                    val isInstalled = item.installedPackage != null
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0x22FFFFFF),
                        border = BorderStroke(1.2.dp, item.accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_hub_card_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(item.accentColor.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (item.id == "aptoide") Icons.Rounded.Storefront else Icons.Rounded.SmartDisplay,
                                    contentDescription = item.name,
                                    tint = item.accentColor,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TvTextPrimary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isInstalled) TvEmeraldAccent.copy(alpha = 0.2f) else Color(0x28FFFFFF)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            if (isInstalled) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = TvEmeraldAccent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = if (isInstalled) "Installed" else "Not Installed",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isInstalled) TvEmeraldAccent else TvTextSecondary
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.tagline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TvTextSecondary
                                )
                                Text(
                                    text = item.installedPackage ?: "Official source: ${item.fallbackUrl}",
                                    fontFamily = TvMonoFont,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TvCyanPrimary
                                )
                            }

                            Button(
                                onClick = { onActionClicked(item) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isInstalled) TvEmeraldAccent else item.accentColor,
                                    contentColor = TvObsidian
                                ),
                                modifier = Modifier.testTag("app_hub_launch_${item.id}")
                            ) {
                                Icon(
                                    imageVector = if (isInstalled) Icons.AutoMirrored.Rounded.Launch else Icons.Rounded.CloudDownload,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isInstalled) "Launch" else "Get Guide")
                            }
                        }
                    }
                }

                // Official Creator Channel Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TvCoralError.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, TvCoralError.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_hub_creator_channel_card")
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(TvCoralError.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Subscriptions,
                                contentDescription = CreatorLinks.CREATOR_CHANNEL_LABEL,
                                tint = TvCoralError,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = CreatorLinks.CREATOR_CHANNEL_LABEL,
                                style = MaterialTheme.typography.titleMedium,
                                color = TvTextPrimary
                            )
                            Text(
                                text = "Official creator channel by ${CreatorLinks.BUILDER_NAME} — updates, tutorials & TV box builds",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvTextSecondary
                            )
                            Text(
                                text = "youtube.com/@truckerofwellroxx",
                                fontFamily = TvMonoFont,
                                style = MaterialTheme.typography.labelSmall,
                                color = TvCyanPrimary
                            )
                        }
                        Button(
                            onClick = onOpenCreatorChannel,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TvCoralError,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("app_hub_subscribe_button")
                        ) {
                            Icon(Icons.Rounded.Subscriptions, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Subscribe")
                        }
                    }
                }
            }
        }
    }
}
