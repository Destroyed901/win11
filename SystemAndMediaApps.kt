package com.novadesk.applications

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.ParcelFileDescriptor
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coremodel.DesktopWindow
import com.novadesk.coreui.LocalNovaTokens
import java.io.File

// 6. IMAGE VIEWER
@Composable
fun ImageViewerApp(storageManager: NovaStorageManager, initialPath: String? = null) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var currentPath by remember { mutableStateOf(initialPath) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val dest = File(storageManager.picturesDir, "imported_${System.currentTimeMillis()}.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { input.copyTo(it) }
            }
            currentPath = dest.absolutePath
            zoom = 1f; rotation = 0f
        }
    }

    val bitmap = remember(currentPath) {
        currentPath?.let { path ->
            File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { picker.launch("image/*") }) { Text("Open Image") }
            IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(4f) }) { Icon(Icons.Rounded.ZoomIn, null, tint = tokens.textPrimary) }
            IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.5f) }) { Icon(Icons.Rounded.ZoomOut, null, tint = tokens.textPrimary) }
            IconButton(onClick = { rotation = (rotation + 90f) % 360f }) { Icon(Icons.Rounded.RotateRight, null, tint = tokens.textPrimary) }
            IconButton(onClick = { zoom = 1f; rotation = 0f }) { Icon(Icons.Rounded.RestartAlt, null, tint = tokens.textPrimary) }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Preview",
                    modifier = Modifier.scale(zoom).rotate(rotation)
                )
            } else {
                Text("Select an image file to view, zoom, and rotate.", color = tokens.textSecondary)
            }
        }
    }
}

// 7. PDF READER (Native Android PdfRenderer)
@Composable
fun PdfReaderApp(storageManager: NovaStorageManager, initialPath: String? = null) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var pdfFile by remember { mutableStateOf(initialPath?.let { File(it) }?.takeIf { it.exists() }) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val dest = File(storageManager.documentsDir, "doc_${System.currentTimeMillis()}.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { input.copyTo(it) }
            }
            pdfFile = dest
            pageIndex = 0
        }
    }

    LaunchedEffect(pdfFile, pageIndex) {
        val f = pdfFile ?: return@LaunchedEffect
        runCatching {
            ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (pageCount > 0) {
                        val safeIdx = pageIndex.coerceIn(0, pageCount - 1)
                        renderer.openPage(safeIdx).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            renderedBitmap = bmp
                        }
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picker.launch(arrayOf("application/pdf")) }) { Text("Open PDF") }
            if (pageCount > 0) {
                IconButton(enabled = pageIndex > 0, onClick = { pageIndex-- }) { Icon(Icons.Rounded.ChevronLeft, null, tint = tokens.textPrimary) }
                Text("Page ${pageIndex + 1} / $pageCount", color = tokens.textPrimary)
                IconButton(enabled = pageIndex < pageCount - 1, onClick = { pageIndex++ }) { Icon(Icons.Rounded.ChevronRight, null, tint = tokens.textPrimary) }
                IconButton(onClick = { zoom = (zoom + 0.2f).coerceAtMost(2.5f) }) { Icon(Icons.Rounded.ZoomIn, null, tint = tokens.textPrimary) }
                IconButton(onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.6f) }) { Icon(Icons.Rounded.ZoomOut, null, tint = tokens.textPrimary) }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val bmp = renderedBitmap
            if (bmp != null) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "PDF Page", modifier = Modifier.scale(zoom))
            } else {
                Text("Open a PDF document using Android's native PDF renderer.", color = tokens.textSecondary)
            }
        }
    }
}

// 8. TASK MANAGER (Real Android Runtime, Memory, Battery & Open NOVADESK Windows)
@Composable
fun TaskManagerApp(
    openWindows: List<DesktopWindow>,
    onCloseWindow: (String) -> Unit
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var usedHeapMb by remember { mutableLongStateOf(0L) }
    var maxHeapMb by remember { mutableLongStateOf(0L) }
    var sysAvailMb by remember { mutableLongStateOf(0L) }
    var sysTotalMb by remember { mutableLongStateOf(0L) }
    var batteryTempC by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            val rt = Runtime.getRuntime()
            usedHeapMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
            maxHeapMb = rt.maxMemory() / (1024 * 1024)

            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            sysAvailMb = mi.availMem / (1024 * 1024)
            sysTotalMb = mi.totalMem / (1024 * 1024)

            val bat = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryTempC = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
            kotlinx.coroutines.delay(2500L)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Device & NOVADESK Telemetry (Real Android Metrics)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Device / SoC", "${Build.MODEL} (${Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM64"})", Modifier.weight(1f))
            MetricCard("NOVADESK Heap", "$usedHeapMb MB / $maxHeapMb MB", Modifier.weight(1f))
            MetricCard("System RAM Free", "$sysAvailMb MB / $sysTotalMb MB", Modifier.weight(1f))
            MetricCard("Battery Temp", "%.1f °C".format(batteryTempC), Modifier.weight(1f))
        }

        Text("Active NOVADESK Windows (${openWindows.size})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(openWindows, key = { it.windowId }) { win ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(tokens.textPrimary.copy(alpha = 0.06f)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(win.title, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                        Text("ID: ${win.appId} | Mode: ${win.mode.name}", color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = { onCloseWindow(win.windowId) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) { Text("End Task") }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    val tokens = LocalNovaTokens.current
    Column(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(tokens.textPrimary.copy(alpha = 0.06f)).padding(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
    }
}

// 9. TERMINAL (NovaShell Safe Sandbox Environment)
@Composable
fun NovaTerminalApp(storageManager: NovaStorageManager) {
    val tokens = LocalNovaTokens.current
    var cwd by remember { mutableStateOf(storageManager.rootDir) }
    var command by remember { mutableStateOf("") }
    var outputLines by remember {
        mutableStateOf(
            listOf(
                "NovaShell v1.0 (Sandboxed Android Userspace Environment)",
                "Type 'help' for available commands. Root/Linux kernel privileges are not simulated."
            )
        )
    }

    fun execute(rawCmd: String) {
        val trimmed = rawCmd.trim()
        if (trimmed.isEmpty()) return
        val parts = trimmed.split(Regex("\s+"))
        val cmd = parts[0].lowercase()
        val arg = parts.drop(1).joinToString(" ")

        val response: List<String> = when (cmd) {
            "help" -> listOf("Commands: help, pwd, ls, cd <dir>, mkdir <name>, cat <file>, touch <file>, rm <name>, sysinfo, clear")
            "pwd" -> listOf(cwd.absolutePath)
            "ls" -> {
                val list = cwd.listFiles()?.map { if (it.isDirectory) "[DIR] ${it.name}" else "${it.name} (${it.length()} B)" } ?: emptyList()
                if (list.isEmpty()) listOf("(empty directory)") else list
            }
            "cd" -> {
                val target = if (arg == "..") cwd.parentFile ?: cwd else File(cwd, arg)
                if (target.exists() && target.isDirectory && target.canonicalPath.startsWith(storageManager.rootDir.canonicalPath)) {
                    cwd = target
                    listOf("Changed directory to ${cwd.name}")
                } else {
                    listOf("Directory not accessible or outside NOVADESK sandbox.")
                }
            }
            "mkdir" -> {
                if (storageManager.createFolder(cwd, arg)) listOf("Created folder '$arg'") else listOf("Failed to create folder.")
            }
            "touch" -> {
                if (arg.isNotBlank()) {
                    storageManager.createTextFile(cwd, arg, "")
                    listOf("Created file '$arg'")
                } else listOf("Usage: touch <filename>")
            }
            "cat" -> {
                val f = File(cwd, arg)
                if (f.exists() && f.isFile && f.length() < 65536) f.readText().lines()
                else listOf("File not found or too large.")
            }
            "rm" -> {
                val f = File(cwd, arg)
                if (f.exists() && storageManager.deleteRecursively(f)) listOf("Removed '$arg'") else listOf("Target not found.")
            }
            "sysinfo" -> listOf(
                "OS: Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
                "Device: ${Build.MANUFACTURER} ${Build.MODEL}",
                "ABI: ${Build.SUPPORTED_ABIS.joinToString()}",
                "Storage Root: ${storageManager.rootDir.absolutePath}"
            )
            "clear" -> {
                outputLines = emptyList()
                return
            }
            else -> listOf("Unknown command '$cmd'. Type 'help'.")
        }
        outputLines = (outputLines + listOf("$ ${cwd.name}> $trimmed") + response).takeLast(120)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0F17))
            .padding(12.dp)
    ) {
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(outputLines) { line ->
                Text(line, color = Color(0xFF38BDF8), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(">", color = Color(0xFF10B981), fontFamily = FontFamily.Monospace)
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = Color.White, fontFamily = FontFamily.Monospace),
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { execute(command); command = "" }) { Text("Run") }
        }
    }
}

// 13 & 14. DOWNLOADS & ARCHIVE MANAGER
@Composable
fun DownloadsAndArchiveApp(storageManager: NovaStorageManager, initialArchivePath: String? = null) {
    val tokens = LocalNovaTokens.current
    var status by remember { mutableStateOf(initialArchivePath?.let { "Selected archive: $it" } ?: "Ready") }
    var refresh by remember { mutableIntStateOf(0) }
    val downloadFiles = remember(refresh) { storageManager.listDirectory(storageManager.downloadsDir) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Downloads & ZIP Archive Manager", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        Text("Directory: ${storageManager.downloadsDir.absolutePath}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)

        if (downloadFiles.isEmpty()) {
            Text("No files in NOVADESK Downloads yet.", color = tokens.textSecondary)
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(downloadFiles, key = { it.path }) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(tokens.textPrimary.copy(alpha = 0.06f)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.name, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                        if (item.extension == "zip") {
                            Button(onClick = {
                                val f = File(item.path)
                                val out = File(storageManager.downloadsDir, f.nameWithoutExtension)
                                status = if (storageManager.extractZip(f, out)) "Extracted to ${out.name}" else "Extraction failed"
                                refresh++
                            }) { Text("Extract ZIP") }
                        } else {
                            OutlinedButton(onClick = {
                                val f = File(item.path)
                                val zip = File(storageManager.downloadsDir, "${f.nameWithoutExtension}.zip")
                                status = if (storageManager.compressToZip(listOf(f), zip)) "Compressed to ${zip.name}" else "Zip failed"
                                refresh++
                            }) { Text("Create ZIP") }
                        }
                    }
                }
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
    }
}

// 15. MEDIA PLAYER (Local Audio & Video Playback via Android VideoView)
@Composable
fun MediaPlayerApp(initialPath: String? = null) {
    val tokens = LocalNovaTokens.current
    var mediaUri by remember { mutableStateOf(initialPath?.let { Uri.fromFile(File(it)) }) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) mediaUri = uri
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { picker.launch("*/*") }) {
                Icon(Icons.Rounded.FolderOpen, null)
                Spacer(Modifier.width(6.dp))
                Text("Open Audio / Video")
            }
            Text(mediaUri?.lastPathSegment ?: "No media loaded", color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
            val currentUri = mediaUri
            if (currentUri != null) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(currentUri)
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                start()
                            }
                        }
                    },
                    update = { view ->
                        view.setVideoURI(currentUri)
                        view.start()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("Select an MP4, MKV, MP3, or WAV file to play.", color = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}
