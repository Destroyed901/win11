package com.novadesk.explorer

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novadesk.coredata.NovaFileEntry
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coremodel.BuiltInAppId
import com.novadesk.coreui.LocalNovaTokens
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private enum class ExplorerSort { NAME, SIZE, DATE }

@Composable
fun FileExplorerApp(
    storageManager: NovaStorageManager,
    initialPath: String? = null,
    onOpenFileInApp: (appId: String, filePath: String) -> Unit
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current

    var currentDir by remember {
        mutableStateOf(
            initialPath?.let { File(it) }?.takeIf { it.exists() && it.isDirectory }
                ?: storageManager.rootDir
        )
    }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(ExplorerSort.NAME) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var clipboardFiles by remember { mutableStateOf<Pair<Boolean, List<File>>?>(null) } // isMove, files
    var newFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<NovaFileEntry?>(null) }
    var propertiesTarget by remember { mutableStateOf<NovaFileEntry?>(null) }
    var statusMessage by remember { mutableStateOf("Ready") }
    var safTreeUri by remember { mutableStateOf<Uri?>(null) }

    val safLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            safTreeUri = uri
            statusMessage = "SAF External Tree granted: $uri"
        }
    }

    val entries = remember(currentDir, refreshTrigger, searchQuery, sortBy) {
        val raw = if (searchQuery.isNotBlank()) {
            storageManager.searchFiles(searchQuery, currentDir)
        } else {
            storageManager.listDirectory(currentDir)
        }
        when (sortBy) {
            ExplorerSort.NAME -> raw
            ExplorerSort.SIZE -> raw.sortedWith(compareBy<NovaFileEntry> { !it.isDirectory }.thenByDescending { it.sizeBytes })
            ExplorerSort.DATE -> raw.sortedWith(compareBy<NovaFileEntry> { !it.isDirectory }.thenByDescending { it.lastModified })
        }
    }

    val sidebarPlaces = remember {
        listOf(
            "Home" to storageManager.rootDir,
            "Desktop" to storageManager.desktopDir,
            "Documents" to storageManager.documentsDir,
            "Downloads" to storageManager.downloadsDir,
            "Pictures" to storageManager.picturesDir,
            "Videos" to storageManager.videosDir,
            "Music" to storageManager.musicDir,
            "NOVADESK Storage" to storageManager.rootDir
        )
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Navigation Sidebar
        Column(
            modifier = Modifier
                .width(195.dp)
                .fillMaxHeight()
                .background(tokens.titleBarSurface.copy(alpha = 0.6f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Quick Access", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
            sidebarPlaces.forEach { (label, dir) ->
                val active = currentDir.absolutePath == dir.absolutePath
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) tokens.accent.copy(alpha = 0.25f) else Color.Transparent)
                        .clickable {
                            currentDir = dir
                            selectedPaths = emptySet()
                            searchQuery = ""
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Folder, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, maxLines = 1)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = tokens.borderSubtle)
            Text("External Storage", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)

            storageManager.externalStorageDir?.let { ext ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            currentDir = ext
                            selectedPaths = emptySet()
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SdStorage, null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Shared Storage", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                }
            }

            OutlinedButton(
                onClick = { safLauncher.launch(null) },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Storage, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Mount SAF Folder", style = MaterialTheme.typography.bodySmall)
            }
        }

        VerticalDivider(color = tokens.borderSubtle)

        // Main File Area
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        currentDir.parentFile?.let { parent ->
                            currentDir = parent
                            selectedPaths = emptySet()
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = tokens.textPrimary)
                }

                // Address Bar
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = tokens.textPrimary.copy(alpha = 0.07f),
                    modifier = Modifier.weight(1f).height(34.dp)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                        Text(
                            text = safTreeUri?.toString() ?: currentDir.absolutePath,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.width(160.dp).height(46.dp)
                )

                IconButton(onClick = { newFolderDialog = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder", tint = tokens.textPrimary)
                }
                IconButton(onClick = { isGridView = !isGridView }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = "Toggle View",
                        tint = tokens.textPrimary
                    )
                }
            }

            // Action Strip (Copy, Move, Paste, Zip, Extract, Delete, Sort)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.textPrimary.copy(alpha = 0.04f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val selectedFiles = selectedPaths.map { File(it) }
                TextButton(
                    enabled = selectedFiles.isNotEmpty(),
                    onClick = {
                        clipboardFiles = false to selectedFiles
                        statusMessage = "Copied ${selectedFiles.size} item(s)"
                    }
                ) { Text("Copy", style = MaterialTheme.typography.bodySmall) }

                TextButton(
                    enabled = selectedFiles.isNotEmpty(),
                    onClick = {
                        clipboardFiles = true to selectedFiles
                        statusMessage = "Cut ${selectedFiles.size} item(s)"
                    }
                ) { Text("Move", style = MaterialTheme.typography.bodySmall) }

                TextButton(
                    enabled = clipboardFiles != null,
                    onClick = {
                        clipboardFiles?.let { (isMove, files) ->
                            files.forEach { f ->
                                if (isMove) storageManager.moveFileOrDir(f, currentDir)
                                else storageManager.copyFileOrDir(f, currentDir)
                            }
                            if (isMove) clipboardFiles = null
                            refreshTrigger++
                            statusMessage = "Pasted ${files.size} item(s)"
                        }
                    }
                ) { Text("Paste", style = MaterialTheme.typography.bodySmall) }

                TextButton(
                    enabled = selectedFiles.isNotEmpty(),
                    onClick = {
                        val zipOut = File(currentDir, "Archive_${System.currentTimeMillis() % 10000}.zip")
                        if (storageManager.compressToZip(selectedFiles, zipOut)) {
                            refreshTrigger++
                            statusMessage = "Created ${zipOut.name}"
                        }
                    }
                ) { Text("ZIP", style = MaterialTheme.typography.bodySmall) }

                val singleZip = selectedFiles.singleOrNull()?.takeIf { it.extension.equals("zip", true) }
                TextButton(
                    enabled = singleZip != null,
                    onClick = {
                        singleZip?.let { zf ->
                            val outDir = File(currentDir, zf.nameWithoutExtension)
                            if (storageManager.extractZip(zf, outDir)) {
                                refreshTrigger++
                                statusMessage = "Extracted to ${outDir.name}"
                            }
                        }
                    }
                ) { Text("Extract", style = MaterialTheme.typography.bodySmall) }

                TextButton(
                    enabled = selectedFiles.isNotEmpty(),
                    onClick = {
                        selectedFiles.forEach { storageManager.deleteRecursively(it) }
                        selectedPaths = emptySet()
                        refreshTrigger++
                        statusMessage = "Deleted selected items"
                    }
                ) { Text("Delete", color = Color(0xFFEF4444), style = MaterialTheme.typography.bodySmall) }

                Spacer(Modifier.weight(1f))

                TextButton(onClick = {
                    sortBy = when (sortBy) {
                        ExplorerSort.NAME -> ExplorerSort.SIZE
                        ExplorerSort.SIZE -> ExplorerSort.DATE
                        ExplorerSort.DATE -> ExplorerSort.NAME
                    }
                }) {
                    Text("Sort: ${sortBy.name}", style = MaterialTheme.typography.bodySmall)
                }
            }

            HorizontalDivider(color = tokens.borderSubtle)

            // File Listing
            if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    modifier = Modifier.weight(1f).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(entries, key = { it.path }) { item ->
                        val isSelected = selectedPaths.contains(item.path)
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) tokens.accent.copy(alpha = 0.25f) else Color.Transparent)
                                .clickable {
                                    if (isSelected) openEntry(item, { currentDir = it; selectedPaths = emptySet() }, onOpenFileInApp)
                                    else selectedPaths = setOf(item.path)
                                }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = iconForFileEntry(item),
                                contentDescription = null,
                                tint = colorForFileEntry(item),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(item.name, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, maxLines = 2)
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f).padding(8.dp)) {
                    items(entries, key = { it.path }) { item ->
                        val isSelected = selectedPaths.contains(item.path)
                        val dateStr = remember(item.lastModified) {
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(item.lastModified))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) tokens.accent.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable {
                                    if (isSelected) {
                                        openEntry(item, { currentDir = it; selectedPaths = emptySet() }, onOpenFileInApp)
                                    } else {
                                        selectedPaths = setOf(item.path)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    selectedPaths = if (checked) selectedPaths + item.path else selectedPaths - item.path
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(iconForFileEntry(item), null, tint = colorForFileEntry(item), modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(item.name, color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(
                                text = if (item.isDirectory) "Folder" else formatBytes(item.sizeBytes),
                                color = tokens.textSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(80.dp)
                            )
                            Text(
                                text = dateStr,
                                color = tokens.textSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(120.dp)
                            )
                            IconButton(onClick = { renameTarget = item }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { propertiesTarget = item }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Info, contentDescription = "Properties", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.titleBarSurface.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${entries.size} items | ${selectedPaths.size} selected", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
        }
    }

    if (newFolderDialog) {
        var name by remember { mutableStateOf("New Folder") }
        AlertDialog(
            onDismissRequest = { newFolderDialog = false },
            title = { Text("New Folder") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (storageManager.createFolder(currentDir, name)) {
                        refreshTrigger++
                        statusMessage = "Created folder $name"
                    }
                    newFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { newFolderDialog = false }) { Text("Cancel") } }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target.path) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (storageManager.renameFile(File(target.path), newName)) {
                        refreshTrigger++
                        statusMessage = "Renamed to $newName"
                    }
                    renameTarget = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    propertiesTarget?.let { prop ->
        val file = File(prop.path)
        val sha = remember(prop.path) { if (file.isFile && file.length() < 25_000_000L) storageManager.computeSha256(file) else "N/A" }
        AlertDialog(
            onDismissRequest = { propertiesTarget = null },
            title = { Text("Properties: ${prop.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Path: ${prop.path}", style = MaterialTheme.typography.bodySmall)
                    Text("Type: ${if (prop.isDirectory) "Directory" else prop.extension.uppercase()}", style = MaterialTheme.typography.bodySmall)
                    Text("Size: ${formatBytes(prop.sizeBytes)} (${prop.sizeBytes} bytes)", style = MaterialTheme.typography.bodySmall)
                    Text("SHA-256: $sha", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { Button(onClick = { propertiesTarget = null }) { Text("Close") } }
        )
    }
}

private fun openEntry(
    entry: NovaFileEntry,
    onNavigateDir: (File) -> Unit,
    onOpenFileInApp: (String, String) -> Unit
) {
    if (entry.isDirectory) {
        onNavigateDir(File(entry.path))
        return
    }
    when (entry.extension) {
        "png", "jpg", "jpeg", "webp", "bmp" -> onOpenFileInApp(BuiltInAppId.IMAGE_VIEWER.id, entry.path)
        "pdf" -> onOpenFileInApp(BuiltInAppId.PDF_READER.id, entry.path)
        "mp3", "wav", "ogg", "m4a", "mp4", "mkv", "webm" -> onOpenFileInApp(BuiltInAppId.MEDIA_PLAYER.id, entry.path)
        "zip" -> onOpenFileInApp(BuiltInAppId.ARCHIVE_MANAGER.id, entry.path)
        "kt", "java", "py", "js", "json", "xml", "html", "css", "sh", "md" -> onOpenFileInApp(BuiltInAppId.TEXT_EDITOR.id, entry.path)
        else -> onOpenFileInApp(BuiltInAppId.NOTEPAD.id, entry.path)
    }
}

private fun iconForFileEntry(entry: NovaFileEntry) = when {
    entry.isDirectory -> Icons.Rounded.Folder
    entry.extension == "pdf" -> Icons.Rounded.PictureAsPdf
    entry.extension in listOf("png", "jpg", "jpeg", "webp") -> Icons.Rounded.Image
    entry.extension in listOf("mp4", "mkv", "mp3", "wav") -> Icons.Rounded.Movie
    entry.extension == "zip" -> Icons.Rounded.FolderZip
    entry.extension == "apk" -> Icons.Rounded.Android
    else -> Icons.Rounded.Description
}

private fun colorForFileEntry(entry: NovaFileEntry) = when {
    entry.isDirectory -> Color(0xFFF59E0B)
    entry.extension == "pdf" -> Color(0xFFEF4444)
    entry.extension in listOf("png", "jpg", "jpeg", "webp") -> Color(0xFFEC4899)
    entry.extension == "zip" -> Color(0xFFD97706)
    entry.extension == "apk" -> Color(0xFF10B981)
    else -> Color(0xFF38BDF8)
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}
