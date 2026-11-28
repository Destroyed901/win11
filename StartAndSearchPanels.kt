package com.novadesk.startmenu

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novadesk.coredata.NovaFileEntry
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coremodel.*
import com.novadesk.coreui.FluentSurface
import com.novadesk.coreui.LocalNovaTokens
import com.novadesk.coreui.iconForApp
import java.io.File

data class InstalledAndroidApp(
    val label: String,
    val packageName: String
)

@Composable
fun NovaStartMenu(
    prefs: DesktopPreferences,
    activeUser: LocalUserProfile,
    recentFiles: List<String>,
    onLaunchBuiltIn: (String, String?) -> Unit,
    onTogglePin: (String) -> Unit,
    onLockEnvironment: () -> Unit,
    onRestartEnvironment: () -> Unit,
    onShutdownEnvironment: () -> Unit,
    onCloseMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showAllApps by remember { mutableStateOf(false) }

    val installedAndroidApps = remember {
        runCatching {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
                .map {
                    InstalledAndroidApp(
                        label = it.loadLabel(pm).toString(),
                        packageName = it.activityInfo.packageName
                    )
                }
                .filter { it.packageName != context.packageName }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    val builtInApps = remember { BuiltInAppId.entries }

    FluentSurface(
        modifier = modifier
            .width(640.dp)
            .height(540.dp),
        shape = RoundedCornerShape(18.dp),
        color = tokens.panelSurface,
        elevation = 20.dp
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
            // Search Bar inside Start
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search apps, files, settings, Android packages...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            if (searchQuery.isNotBlank()) {
                val matchedBuiltIn = builtInApps.filter {
                    it.title.contains(searchQuery, true) || it.category.displayName.contains(searchQuery, true)
                }
                val matchedAndroid = installedAndroidApps.filter {
                    it.label.contains(searchQuery, true) || it.packageName.contains(searchQuery, true)
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (matchedBuiltIn.isNotEmpty()) {
                        item {
                            Text("NOVADESK Applications", style = MaterialTheme.typography.labelMedium, color = tokens.accent)
                        }
                        items(matchedBuiltIn) { app ->
                            val (vec, tint) = iconForApp(app.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onLaunchBuiltIn(app.id, null)
                                        onCloseMenu()
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(vec, null, tint = tint, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(app.title, color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                    Text(app.category.displayName, color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    if (matchedAndroid.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Installed Android Apps", style = MaterialTheme.typography.labelMedium, color = tokens.accent)
                        }
                        items(matchedAndroid.take(20)) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        context.packageManager.getLaunchIntentForPackage(app.packageName)?.let {
                                            context.startActivity(it)
                                        }
                                        onCloseMenu()
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Android, null, tint = Color(0xFF10B981), modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(app.label, color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                    Text(app.packageName, color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            } else if (showAllApps) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("All Applications", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    TextButton(onClick = { showAllApps = false }) {
                        Icon(Icons.Rounded.ArrowBack, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pinned")
                    }
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        Text("Built-In Suite (${builtInApps.size})", style = MaterialTheme.typography.labelMedium, color = tokens.accent)
                    }
                    items(builtInApps) { app ->
                        val (vec, tint) = iconForApp(app.id)
                        val isPinned = prefs.pinnedAppIds.contains(app.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onLaunchBuiltIn(app.id, null)
                                    onCloseMenu()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(vec, null, tint = tint, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(app.title, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onTogglePin(app.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Rounded.Add,
                                    contentDescription = "Pin",
                                    tint = if (isPinned) tokens.accent else tokens.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("Android Applications (${installedAndroidApps.size})", style = MaterialTheme.typography.labelMedium, color = tokens.accent)
                    }
                    items(installedAndroidApps) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    context.packageManager.getLaunchIntentForPackage(app.packageName)?.let {
                                        context.startActivity(it)
                                    }
                                    onCloseMenu()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Android, null, tint = Color(0xFF10B981), modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(app.label, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                // Pinned Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pinned", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    FilledTonalButton(
                        onClick = { showAllApps = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("All apps >", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(Modifier.height(8.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.height(210.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(builtInApps.take(15)) { app ->
                        val (vec, tint) = iconForApp(app.id)
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onLaunchBuiltIn(app.id, null)
                                    onCloseMenu()
                                }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.textPrimary.copy(alpha = 0.08f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(vec, null, tint = tint, modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Recommended & Recent Files", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Spacer(Modifier.height(6.dp))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (recentFiles.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onLaunchBuiltIn(BuiltInAppId.FILE_EXPLORER.id, null)
                                    onCloseMenu()
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Description, null, tint = tokens.accent)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Welcome_to_NOVADESK.md", color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text("NOVADESK Documents", color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        recentFiles.take(3).forEach { path ->
                            val f = File(path)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onLaunchBuiltIn(BuiltInAppId.NOTEPAD.id, path)
                                        onCloseMenu()
                                    }
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.InsertDriveFile, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(f.name, color = tokens.textPrimary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = tokens.borderSubtle)
            Spacer(Modifier.height(8.dp))

            // Footer: User Profile + Quick Shortcuts + Power Actions
            var powerMenuOpen by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onLaunchBuiltIn(BuiltInAppId.SETTINGS.id, "accounts")
                            onCloseMenu()
                        }
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(tokens.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeUser.username.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(activeUser.username, color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = { onLaunchBuiltIn(BuiltInAppId.FILE_EXPLORER.id, null); onCloseMenu() }) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Explorer", tint = tokens.textPrimary)
                }
                IconButton(onClick = { onLaunchBuiltIn(BuiltInAppId.STORE.id, null); onCloseMenu() }) {
                    Icon(Icons.Rounded.ShoppingBag, contentDescription = "Store", tint = tokens.textPrimary)
                }
                IconButton(onClick = { onLaunchBuiltIn(BuiltInAppId.SETTINGS.id, null); onCloseMenu() }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.textPrimary)
                }

                Box {
                    IconButton(onClick = { powerMenuOpen = true }) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power", tint = Color(0xFFEF4444))
                    }
                    DropdownMenu(expanded = powerMenuOpen, onDismissRequest = { powerMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Lock Environment") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                            onClick = { powerMenuOpen = false; onCloseMenu(); onLockEnvironment() }
                        )
                        DropdownMenuItem(
                            text = { Text("Restart NOVADESK") },
                            leadingIcon = { Icon(Icons.Rounded.RestartAlt, null) },
                            onClick = { powerMenuOpen = false; onCloseMenu(); onRestartEnvironment() }
                        )
                        DropdownMenuItem(
                            text = { Text("Exit / Shutdown Environment") },
                            leadingIcon = { Icon(Icons.Rounded.ExitToApp, null) },
                            onClick = { powerMenuOpen = false; onCloseMenu(); onShutdownEnvironment() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NovaGlobalSearchPanel(
    storageManager: NovaStorageManager,
    bookmarks: List<BookmarkItem>,
    searchHistory: List<String>,
    onRecordHistory: (String) -> Unit,
    onLaunchBuiltIn: (String, String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var fileHits by remember { mutableStateOf<List<NovaFileEntry>>(emptyList()) }

    LaunchedEffect(query) {
        fileHits = if (query.length >= 2) storageManager.searchFiles(query) else emptyList()
    }

    val appHits = remember(query) {
        if (query.isBlank()) BuiltInAppId.entries.take(6)
        else BuiltInAppId.entries.filter { it.title.contains(query, true) }
    }

    val bookmarkHits = remember(query, bookmarks) {
        if (query.isBlank()) emptyList()
        else bookmarks.filter { it.title.contains(query, true) || it.url.contains(query, true) }
    }

    FluentSurface(
        modifier = modifier.width(560.dp).height(480.dp),
        shape = RoundedCornerShape(18.dp),
        color = tokens.panelSurface,
        elevation = 20.dp
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Global Search: Apps, Files, APK, Bookmarks, Settings...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            if (query.isBlank() && searchHistory.isNotEmpty()) {
                Text("Recent Searches", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    searchHistory.take(5).forEach { hist ->
                        AssistChip(onClick = { query = hist }, label = { Text(hist) })
                    }
                }
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (appHits.isNotEmpty()) {
                    item { Text("Applications", style = MaterialTheme.typography.labelMedium, color = tokens.accent) }
                    items(appHits) { app ->
                        val (vec, tint) = iconForApp(app.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onRecordHistory(query)
                                    onLaunchBuiltIn(app.id, null)
                                    onClose()
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(vec, null, tint = tint, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(app.title, color = tokens.textPrimary)
                        }
                    }
                }

                if (fileHits.isNotEmpty()) {
                    item { Text("Files & Folders", style = MaterialTheme.typography.labelMedium, color = tokens.accent) }
                    items(fileHits.take(12)) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onRecordHistory(query)
                                    val targetApp = when {
                                        entry.isDirectory -> BuiltInAppId.FILE_EXPLORER.id
                                        entry.extension == "pdf" -> BuiltInAppId.PDF_READER.id
                                        entry.extension in listOf("png", "jpg", "jpeg", "webp") -> BuiltInAppId.IMAGE_VIEWER.id
                                        else -> BuiltInAppId.NOTEPAD.id
                                    }
                                    onLaunchBuiltIn(targetApp, entry.path)
                                    onClose()
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(entry.name, color = tokens.textPrimary)
                                Text(entry.path, color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                }

                if (bookmarkHits.isNotEmpty()) {
                    item { Text("Web Bookmarks", style = MaterialTheme.typography.labelMedium, color = tokens.accent) }
                    items(bookmarkHits) { bm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onRecordHistory(query)
                                    onLaunchBuiltIn(BuiltInAppId.BROWSER.id, bm.url)
                                    onClose()
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Bookmark, null, tint = Color(0xFF0EA5E9), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("${bm.title} (${bm.url})", color = tokens.textPrimary)
                        }
                    }
                }

                if (query.contains("wifi", true) || query.contains("bluetooth", true) || query.contains("display", true)) {
                    item {
                        Text("Android System Settings", style = MaterialTheme.typography.labelMedium, color = tokens.accent)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    onClose()
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.SettingsApplications, null, tint = tokens.accent)
                            Spacer(Modifier.width(10.dp))
                            Text("Open Android System Settings", color = tokens.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickSettingsFlyout(
    prefs: DesktopPreferences,
    onUpdatePrefs: ((DesktopPreferences) -> DesktopPreferences) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current

    FluentSurface(
        modifier = modifier.width(340.dp),
        shape = RoundedCornerShape(16.dp),
        color = tokens.panelSurface,
        elevation = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Quick Settings", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickTile(
                    label = "Wi-Fi",
                    icon = Icons.Rounded.Wifi,
                    active = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                )
                QuickTile(
                    label = "Bluetooth",
                    icon = Icons.Rounded.Bluetooth,
                    active = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickTile(
                    label = if (prefs.isDarkTheme) "Dark Mode" else "Light Mode",
                    icon = if (prefs.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    active = prefs.isDarkTheme,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onUpdatePrefs { it.copy(isDarkTheme = !it.isDarkTheme) }
                    }
                )
                QuickTile(
                    label = if (prefs.enableBlurEffects) "Effects On" else "Mali Lite",
                    icon = Icons.Rounded.AutoAwesome,
                    active = prefs.enableBlurEffects,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onUpdatePrefs { it.copy(enableBlurEffects = !it.enableBlurEffects) }
                    }
                )
            }

            Text("Power Profile (${prefs.powerMode.displayName})", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PowerMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.powerMode == mode,
                        onClick = { onUpdatePrefs { it.copy(powerMode = mode) } },
                        label = { Text(mode.displayName, style = MaterialTheme.typography.bodySmall) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("All Settings")
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalNovaTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) tokens.accent else tokens.textPrimary.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = if (active) Color.White else tokens.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (active) Color.White else tokens.textPrimary)
    }
}

@Composable
fun NotificationCenterFlyout(
    notifications: List<String>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNovaTokens.current
    FluentSurface(
        modifier = modifier.width(340.dp).heightIn(min = 200.dp, max = 420.dp),
        shape = RoundedCornerShape(16.dp),
        color = tokens.panelSurface,
        elevation = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = onClear) { Text("Clear all") }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Text("No new notifications", color = tokens.textSecondary)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notifications) { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.textPrimary.copy(alpha = 0.07f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
