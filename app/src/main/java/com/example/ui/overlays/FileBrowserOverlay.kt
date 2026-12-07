package com.example.ui.overlays

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BrowserFileItem
import com.example.data.SystemMetricsRepository
import com.example.ui.components.TvFocusableRowCard
import com.example.ui.theme.TvAmberWarm
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvMonoFont
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import kotlinx.coroutines.launch
import java.io.File

private sealed interface BrowserLocation {
    data object Roots : BrowserLocation
    data class LocalDir(val path: String, val label: String) : BrowserLocation
    data class SafDir(val treeUri: Uri, val docId: String?, val label: String) : BrowserLocation
}

@Composable
fun FileBrowserOverlay(
    metricsRepository: SystemMetricsRepository,
    onPlayVideo: (uriString: String, title: String) -> Unit,
    onApplyImageWallpaper: (localPath: String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var backStack by remember { mutableStateOf<List<BrowserLocation>>(listOf(BrowserLocation.Roots)) }
    var items by remember { mutableStateOf<List<BrowserFileItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val currentLocation = backStack.last()

    fun navigateBackOrClose() {
        if (backStack.size > 1) {
            backStack = backStack.dropLast(1)
        } else {
            onClose()
        }
    }

    BackHandler(onBack = ::navigateBackOrClose)

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            backStack = backStack + BrowserLocation.SafDir(
                treeUri = treeUri,
                docId = null,
                label = "USB / Storage (${treeUri.lastPathSegment ?: "Folder"})"
            )
        }
    }

    LaunchedEffect(currentLocation) {
        isLoading = true
        items = when (currentLocation) {
            BrowserLocation.Roots -> metricsRepository.getAccessibleLocalRoots()
            is BrowserLocation.LocalDir -> metricsRepository.listLocalDirectory(currentLocation.path)
            is BrowserLocation.SafDir -> metricsRepository.listSafDirectory(currentLocation.treeUri, currentLocation.docId)
        }
        isLoading = false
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
                .widthIn(max = 860.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF20B142A),
            border = BorderStroke(1.dp, Color(0x38FFFFFF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = ::navigateBackOrClose,
                            modifier = Modifier.testTag("file_browser_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = TvTextPrimary
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.file_browser_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TvTextPrimary
                            )
                            val pathLabel = when (currentLocation) {
                                BrowserLocation.Roots -> "Storage Roots (Internal & USB)"
                                is BrowserLocation.LocalDir -> currentLocation.path
                                is BrowserLocation.SafDir -> currentLocation.label
                            }
                            Text(
                                text = pathLabel,
                                fontFamily = TvMonoFont,
                                style = MaterialTheme.typography.labelSmall,
                                color = TvCyanPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (backStack.size > 1) {
                            OutlinedButton(onClick = { backStack = listOf(BrowserLocation.Roots) }) {
                                Text("Roots", color = TvTextPrimary)
                            }
                        }
                        Button(
                            onClick = { safFolderLauncher.launch(null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TvCyanPrimary,
                                contentColor = TvObsidian
                            ),
                            modifier = Modifier.testTag("file_browser_mount_usb_button")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Browse USB / Folder")
                        }
                    }
                }

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Scanning folder…", color = TvTextSecondary)
                    }
                } else if (items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = TvTextSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "This folder is empty",
                                style = MaterialTheme.typography.titleMedium,
                                color = TvTextPrimary
                            )
                            Text(
                                text = "Use \"Browse USB / Folder\" to explore any USB drive or media folder safely.",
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
                            .testTag("file_browser_list")
                    ) {
                        items(items, key = { it.id }) { file ->
                            val (icon, tint) = when {
                                file.isDirectory -> Icons.Rounded.Folder to TvAmberWarm
                                file.mimeType.startsWith("video/") -> Icons.Rounded.Movie to TvCyanPrimary
                                file.mimeType.startsWith("image/") -> Icons.Rounded.Image to TvEmeraldAccent
                                file.mimeType.startsWith("audio/") -> Icons.Rounded.AudioFile to TvCyanPrimary
                                file.name.endsWith(".apk", ignoreCase = true) -> Icons.Rounded.Android to TvEmeraldAccent
                                else -> Icons.Rounded.Description to TvTextSecondary
                            }
                            TvFocusableRowCard(
                                onClick = {
                                    when {
                                        file.isDirectory -> {
                                            if (file.isSafUri && currentLocation is BrowserLocation.SafDir) {
                                                backStack = backStack + BrowserLocation.SafDir(
                                                    treeUri = currentLocation.treeUri,
                                                    docId = file.id,
                                                    label = "${currentLocation.label}/${file.name}"
                                                )
                                            } else {
                                                backStack = backStack + BrowserLocation.LocalDir(
                                                    path = file.pathOrUri,
                                                    label = file.name
                                                )
                                            }
                                        }
                                        file.mimeType.startsWith("video/") -> {
                                            val uriStr = if (file.isSafUri) {
                                                file.pathOrUri
                                            } else {
                                                Uri.fromFile(File(file.pathOrUri)).toString()
                                            }
                                            onPlayVideo(uriStr, file.name)
                                        }
                                        file.mimeType.startsWith("image/") && !file.isSafUri -> {
                                            onApplyImageWallpaper(file.pathOrUri)
                                        }
                                        else -> {
                                            scope.launch {
                                                val res = metricsRepository.openFileExternally(file)
                                                if (res.isFailure) {
                                                    onStatusMessage("No TV handler found for ${file.name}.")
                                                }
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("file_item_${file.name}")
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TvTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val detail = when {
                                        file.isDirectory -> "Folder"
                                        file.mimeType.startsWith("video/") -> "Video • Opens in Built-In TV Player (${formatBytes(file.sizeBytes)})"
                                        file.mimeType.startsWith("image/") && !file.isSafUri -> "Image • Tap to set as wallpaper (${formatBytes(file.sizeBytes)})"
                                        file.name.endsWith(".apk", ignoreCase = true) -> "Android Package • Opens with system handler (${formatBytes(file.sizeBytes)})"
                                        else -> "${file.mimeType} • ${formatBytes(file.sizeBytes)}"
                                    }
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TvTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.2f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}
