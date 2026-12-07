package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class BrowserFileItem(
    val id: String,
    val name: String,
    val pathOrUri: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val mimeType: String,
    val isSafUri: Boolean = false
)

data class CleanReport(
    val reclaimedBytes: Long,
    val filesRemoved: Int,
    val message: String
)

class SystemMetricsRepository(private val context: Context) {

    fun getNetworkStatus(): NetworkStatus {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkStatus(false, "Offline", "No network service")
            val active = cm.activeNetwork ?: return NetworkStatus(false, "Offline", "Disconnected")
            val caps = cm.getNetworkCapabilities(active)
                ?: return NetworkStatus(false, "Offline", "No link")
            val connected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
                    NetworkStatus(connected, "Ethernet", if (connected) "Wired LAN Active" else "LAN Local")
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                    NetworkStatus(connected, "Wi-Fi", if (connected) "Connected" else "No Internet")
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                    NetworkStatus(connected, "Cellular", if (connected) "Connected" else "Limited")
                else ->
                    NetworkStatus(connected, if (connected) "Online" else "Offline", "Network Active")
            }
        } catch (_: Exception) {
            NetworkStatus(false, "Wi-Fi", "Status Unavailable")
        }
    }

    fun getDeviceMemoryInfo(): DeviceMemoryInfo {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalMb = memInfo.totalMem / (1024L * 1024L)
            val availMb = memInfo.availMem / (1024L * 1024L)
            val isLowRam = (am?.isLowRamDevice == true) || totalMb in 1..2200

            val stat = StatFs(Environment.getDataDirectory().path)
            val totalStorageMb = (stat.blockCountLong * stat.blockSizeLong) / (1024L * 1024L)
            val availStorageMb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
            val abis = Build.SUPPORTED_ABIS.joinToString(", ")

            DeviceMemoryInfo(
                availableRamMb = availMb,
                totalRamMb = totalMb,
                isLowRamDevice = isLowRam,
                availableStorageMb = availStorageMb,
                totalStorageMb = totalStorageMb,
                abiSummary = abis
            )
        } catch (_: Exception) {
            DeviceMemoryInfo(abiSummary = Build.SUPPORTED_ABIS.joinToString(", "))
        }
    }

    suspend fun inspectSafeCacheBytes(): Long = withContext(Dispatchers.IO) {
        val dirs = listOfNotNull(
            context.cacheDir,
            context.codeCacheDir,
            context.externalCacheDir
        )
        dirs.sumOf { folderSize(it) }
    }

    suspend fun runSafeTvClean(): CleanReport = withContext(Dispatchers.IO) {
        var bytesFreed = 0L
        var filesDeleted = 0

        val safeTargets = listOfNotNull(
            context.cacheDir,
            context.externalCacheDir
        )

        for (dir in safeTargets) {
            if (!dir.exists()) continue
            val children = dir.listFiles().orEmpty()
            for (child in children) {
                // Never delete active DataStore or critical app config
                if (child.name.contains("datastore", ignoreCase = true)) continue
                val size = folderSize(child)
                val count = countFiles(child)
                if (child.deleteRecursively()) {
                    bytesFreed += size
                    filesDeleted += count
                }
            }
        }

        // Gentle GC hint for 1-2 GB TV boxes without touching system processes
        System.gc()

        val kb = bytesFreed / 1024L
        val formatted = if (kb >= 1024L) {
            String.format("%.2f MB", kb / 1024.0)
        } else {
            "$kb KB"
        }

        CleanReport(
            reclaimedBytes = bytesFreed,
            filesRemoved = filesDeleted,
            message = if (filesDeleted > 0) {
                "Cleared $filesDeleted temporary items ($formatted reclaimed). Launcher & system data untouched."
            } else {
                "TV cache is already clean. Memory buffers optimized safely."
            }
        )
    }

    fun getAccessibleLocalRoots(): List<BrowserFileItem> {
        val roots = mutableListOf<BrowserFileItem>()
        val appFiles = context.filesDir
        roots.add(
            BrowserFileItem(
                id = "root_app_files",
                name = "iHome Apple Storage (AI Wallpapers & Media)",
                pathOrUri = appFiles.absolutePath,
                isDirectory = true,
                sizeBytes = folderSize(appFiles),
                mimeType = "inode/directory"
            )
        )
        context.getExternalFilesDir(null)?.let { ext ->
            roots.add(
                BrowserFileItem(
                    id = "root_ext_files",
                    name = "TV Box App Media Folder",
                    pathOrUri = ext.absolutePath,
                    isDirectory = true,
                    sizeBytes = folderSize(ext),
                    mimeType = "inode/directory"
                )
            )
        }
        // Check mounted USB / removable volumes safely without broad storage permissions
        val storageDir = File("/storage")
        if (storageDir.exists() && storageDir.canRead()) {
            storageDir.listFiles()?.forEach { mount ->
                if (mount.isDirectory && mount.canRead() &&
                    mount.name != "self" && mount.name != "emulated"
                ) {
                    roots.add(
                        BrowserFileItem(
                            id = "usb_${mount.name}",
                            name = "USB Drive (${mount.name})",
                            pathOrUri = mount.absolutePath,
                            isDirectory = true,
                            sizeBytes = 0L,
                            mimeType = "inode/directory"
                        )
                    )
                }
            }
        }
        return roots
    }

    suspend fun listLocalDirectory(path: String): List<BrowserFileItem> = withContext(Dispatchers.IO) {
        val dir = File(path)
        if (!dir.exists() || !dir.isDirectory || !dir.canRead()) return@withContext emptyList()
        dir.listFiles().orEmpty()
            .filter { !it.name.startsWith(".") }
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { file ->
                BrowserFileItem(
                    id = file.absolutePath,
                    name = file.name,
                    pathOrUri = file.absolutePath,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isFile) file.length() else 0L,
                    mimeType = guessMimeType(file.name, file.isDirectory),
                    isSafUri = false
                )
            }
    }

    suspend fun listSafDirectory(treeUri: Uri, documentId: String? = null): List<BrowserFileItem> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<BrowserFileItem>()
            try {
                val parentDocId = documentId ?: DocumentsContract.getTreeDocumentId(treeUri)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE
                )
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    while (cursor.moveToNext()) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "Item" else "Item"
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "*/*" else "*/*"
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                        val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        result.add(
                            BrowserFileItem(
                                id = docId,
                                name = name,
                                pathOrUri = docUri.toString(),
                                isDirectory = isDir,
                                sizeBytes = size,
                                mimeType = mime,
                                isSafUri = true
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                return@withContext emptyList()
            }
            result.sortedWith(compareByDescending<BrowserFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
        }

    fun openFileExternally(item: BrowserFileItem): Result<Unit> {
        return try {
            val uri = if (item.isSafUri) {
                Uri.parse(item.pathOrUri)
            } else {
                val file = File(item.pathOrUri)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, item.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open ${item.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun guessMimeType(name: String, isDir: Boolean): String {
        if (isDir) return "inode/directory"
        val lower = name.lowercase()
        return when {
            lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm") ||
                lower.endsWith(".avi") || lower.endsWith(".mov") || lower.endsWith(".3gp") -> "video/*"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") ||
                lower.endsWith(".webp") -> "image/*"
            lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".ogg") ||
                lower.endsWith(".flac") -> "audio/*"
            lower.endsWith(".apk") -> "application/vnd.android.package-archive"
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".txt") || lower.endsWith(".log") || lower.endsWith(".json") -> "text/plain"
            else -> "*/*"
        }
    }

    private fun folderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { folderSize(it) } ?: 0L
    }

    private fun countFiles(file: File): Int {
        if (!file.exists()) return 0
        if (file.isFile) return 1
        return file.listFiles()?.sumOf { countFiles(it) } ?: 0
    }
}
