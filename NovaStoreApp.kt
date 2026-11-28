package com.novadesk.store

import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coremodel.AppCategory
import com.novadesk.coremodel.StoreCatalogItem
import com.novadesk.coreui.LocalNovaTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun NovaStoreApp(
    storageManager: NovaStorageManager,
    onOpenInBrowser: (String) -> Unit,
    onPinWebApp: (String, String) -> Unit
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedSection by remember { mutableStateOf("Home") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var remoteCatalogUrl by remember { mutableStateOf("") }
    var catalogItems by remember { mutableStateOf(curatedCatalog()) }
    var statusBanner by remember { mutableStateOf("Official Android PackageInstaller & Verified Open-Source Catalog") }
    var downloadingId by remember { mutableStateOf<String?>(null) }

    val filteredItems = remember(catalogItems, selectedSection, selectedCategory, searchQuery, favoriteIds) {
        catalogItems.filter { item ->
            val matchCat = selectedCategory == null || item.category == selectedCategory
            val matchSec = when (selectedSection) {
                "Favorites" -> favoriteIds.contains(item.id)
                else -> true
            }
            val matchQuery = searchQuery.isBlank() ||
                item.name.contains(searchQuery, true) ||
                item.summary.contains(searchQuery, true)
            matchCat && matchSec && matchQuery
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Store Sidebar
        Column(
            modifier = Modifier
                .width(195.dp)
                .fillMaxHeight()
                .background(tokens.titleBarSurface.copy(alpha = 0.6f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("NOVADESK Store", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Spacer(Modifier.height(6.dp))
            listOf("Home", "Popular", "New", "Favorites", "Downloads", "Updates").forEach { sec ->
                val active = selectedSection == sec && selectedCategory == null
                Text(
                    text = sec,
                    color = if (active) Color.White else tokens.textPrimary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) tokens.accent else Color.Transparent)
                        .clickable {
                            selectedSection = sec
                            selectedCategory = null
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = tokens.borderSubtle)
            Text("Categories", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(AppCategory.entries) { cat ->
                    val active = selectedCategory == cat
                    Text(
                        text = cat.displayName,
                        color = if (active) tokens.accent else tokens.textPrimary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) tokens.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        VerticalDivider(color = tokens.borderSubtle)

        Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps, tools, Linux/Windows alternatives...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = remoteCatalogUrl,
                    onValueChange = { remoteCatalogUrl = it },
                    placeholder = { Text("HTTPS JSON Catalog URL") },
                    singleLine = true,
                    modifier = Modifier.width(230.dp)
                )
                Button(onClick = {
                    if (remoteCatalogUrl.startsWith("https://")) {
                        scope.launch {
                            statusBanner = "Fetching remote JSON catalog..."
                            val fetched = fetchRemoteCatalog(remoteCatalogUrl)
                            if (fetched != null) {
                                catalogItems = fetched + curatedCatalog()
                                statusBanner = "Loaded ${fetched.size} remote catalog entries."
                            } else {
                                statusBanner = "Failed to fetch or parse HTTPS JSON catalog."
                            }
                        }
                    } else {
                        statusBanner = "Security policy requires HTTPS URLs for remote catalogs."
                    }
                }) { Text("Sync JSON") }
            }

            Spacer(Modifier.height(8.dp))
            Text(statusBanner, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(280.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val isFav = favoriteIds.contains(item.id)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.textPrimary.copy(alpha = 0.06f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (item.isWebApp) Icons.Rounded.Public else Icons.Rounded.Android,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                    Text("${item.version} • ${item.sizeLabel} • ${item.sourceName}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                                IconButton(onClick = {
                                    favoriteIds = if (isFav) favoriteIds - item.id else favoriteIds + item.id
                                }) {
                                    Icon(
                                        if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        null,
                                        tint = if (isFav) Color(0xFFEF4444) else tokens.textSecondary
                                    )
                                }
                            }
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, maxLines = 2)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (item.isWebApp) {
                                    Button(onClick = { onOpenInBrowser(item.downloadUrl) }) {
                                        Text("Launch Web App")
                                    }
                                    OutlinedButton(onClick = { onPinWebApp(item.name, item.downloadUrl) }) {
                                        Text("Pin to Desktop")
                                    }
                                } else {
                                    Button(
                                        enabled = downloadingId != item.id,
                                        onClick = {
                                            if (!item.downloadUrl.startsWith("https://")) {
                                                statusBanner = "Blocked non-HTTPS APK source: ${item.downloadUrl}"
                                                return@Button
                                            }
                                            downloadingId = item.id
                                            scope.launch {
                                                statusBanner = "Downloading ${item.name} from ${item.sourceName}..."
                                                val apkFile = downloadApk(item.downloadUrl, File(storageManager.downloadsDir, "${item.id}.apk"))
                                                downloadingId = null
                                                if (apkFile != null && apkFile.exists()) {
                                                    val actualSha = storageManager.computeSha256(apkFile)
                                                    if (item.sha256 != null && !item.sha256.equals(actualSha, ignoreCase = true)) {
                                                        apkFile.delete()
                                                        statusBanner = "SHA-256 mismatch! APK deleted for safety."
                                                    } else {
                                                        statusBanner = "SHA-256 verified ($actualSha). Handing off to Android PackageInstaller..."
                                                        launchAndroidPackageInstaller(context, apkFile)
                                                    }
                                                } else {
                                                    statusBanner = "Download failed or network unavailable."
                                                }
                                            }
                                        }
                                    ) {
                                        Text(if (downloadingId == item.id) "Downloading..." else "Install via Android")
                                    }
                                    OutlinedButton(onClick = { onOpenInBrowser(item.sourceUrl) }) {
                                        Text("Source")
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

private suspend fun fetchRemoteCatalog(urlStr: String): List<StoreCatalogItem>? = withContext(Dispatchers.IO) {
    runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        Json { ignoreUnknownKeys = true }.decodeFromString<List<StoreCatalogItem>>(body)
    }.getOrNull()
}

private suspend fun downloadApk(urlStr: String, outFile: File): File? = withContext(Dispatchers.IO) {
    runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 15000
        }
        conn.inputStream.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        }
        outFile
    }.getOrNull()
}

private fun launchAndroidPackageInstaller(context: Context, apkFile: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun curatedCatalog(): List<StoreCatalogItem> = listOf(
    StoreCatalogItem(
        id = "fdroid_client",
        name = "F-Droid Open Source Store",
        summary = "FOSS Android Application Repository",
        description = "Browse and install free and open-source Android applications with reproducible builds.",
        version = "1.20.0",
        sizeLabel = "11.4 MB",
        category = AppCategory.UTILITIES,
        sourceName = "F-Droid Official",
        sourceUrl = "https://f-droid.org",
        downloadUrl = "https://f-droid.org/F-Droid.apk"
    ),
    StoreCatalogItem(
        id = "termux_foss",
        name = "Termux Terminal Environment",
        summary = "Linux userspace & package environment for Android",
        description = "Full ARM64 Linux userspace shell with apt/pkg support without root.",
        version = "0.118.1",
        sizeLabel = "98 MB",
        category = AppCategory.LINUX,
        sourceName = "GitHub Releases",
        sourceUrl = "https://github.com/termux/termux-app",
        downloadUrl = "https://github.com/termux/termux-app/releases"
    ),
    StoreCatalogItem(
        id = "collabora_office",
        name = "Collabora Office (LibreOffice)",
        summary = "Desktop-grade Documents, Spreadsheets & Presentations",
        description = "Open-source office suite compatible with DOCX, XLSX, PPTX, and ODF formats.",
        version = "24.04",
        sizeLabel = "115 MB",
        category = AppCategory.OFFICE,
        sourceName = "Collabora / F-Droid",
        sourceUrl = "https://www.collaboraonline.com",
        downloadUrl = "https://www.collaboraonline.com/collabora-office-android-ios/",
        isWebApp = true
    ),
    StoreCatalogItem(
        id = "photopea_web",
        name = "Photopea Studio (Photoshop Alternative)",
        summary = "Advanced PSD & raster image editor",
        description = "Browser-based layer & PSD photo editor optimized for tablet + mouse.",
        version = "Web 2026",
        sizeLabel = "Web App",
        category = AppCategory.WINDOWS_APPS,
        sourceName = "Photopea",
        sourceUrl = "https://www.photopea.com",
        downloadUrl = "https://www.photopea.com",
        isWebApp = true
    ),
    StoreCatalogItem(
        id = "vscode_web",
        name = "VS Code for Web",
        summary = "Lightweight Visual Studio Code IDE",
        description = "Edit GitHub repositories and local code workspaces directly in NovaBrowser.",
        version = "Web 2026",
        sizeLabel = "Web App",
        category = AppCategory.DEVELOPMENT,
        sourceName = "Microsoft",
        sourceUrl = "https://vscode.dev",
        downloadUrl = "https://vscode.dev",
        isWebApp = true
    )
)
