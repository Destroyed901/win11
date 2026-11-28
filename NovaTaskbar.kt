package com.novadesk.taskbar

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novadesk.coremodel.*
import com.novadesk.coreui.LocalNovaTokens
import com.novadesk.coreui.iconForApp
import com.novadesk.windowmanager.WindowManagerState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NovaTaskbar(
    prefs: DesktopPreferences,
    windowManager: WindowManagerState,
    workspaces: List<WorkspaceProfile>,
    notifications: List<String>,
    isStartMenuOpen: Boolean,
    onToggleStartMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onSelectPowerMode: (PowerMode) -> Unit,
    onSelectWorkspace: (WorkspaceProfile) -> Unit,
    onClearNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalNovaTokens.current

    var currentTime by remember { mutableStateOf("") }
    var currentDate by remember { mutableStateOf("") }
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var wifiConnected by remember { mutableStateOf(false) }
    var showQuickSettings by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var pinnedMenuAppId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        while (true) {
            val now = Date()
            currentTime = timeFmt.format(now)
            currentDate = dateFmt.format(now)

            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            if (bm != null) {
                val lvl = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                if (lvl in 0..100) batteryPct = lvl
                isCharging = bm.isCharging
            }

            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

            delay(5000L)
        }
    }

    val openAppIds = windowManager.windows.map { it.appId }.distinct()
    val combinedTaskbarIds = (prefs.pinnedAppIds + openAppIds).distinct()

    Box(modifier = modifier.fillMaxWidth()) {
        if (showQuickSettings) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tokens.panelSurface,
                tonalElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = (prefs.taskbarHeightDp + 10f).dp)
                    .width(340.dp)
                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Quick Settings", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            showQuickSettings = false
                            onOpenSettings()
                        }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = wifiConnected,
                            onClick = {
                                showQuickSettings = false
                                onOpenSettings()
                            },
                            label = { Text(if (wifiConnected) "Wi-Fi Connected" else "Wi-Fi Offline") },
                            leadingIcon = { Icon(if (wifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, null, Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = prefs.isDarkTheme,
                            onClick = { onToggleTheme(!prefs.isDarkTheme) },
                            label = { Text(if (prefs.isDarkTheme) "Dark Mode" else "Light Mode") },
                            leadingIcon = { Icon(if (prefs.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, null, Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Power Mode", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PowerMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.powerMode == mode,
                                onClick = { onSelectPowerMode(mode) },
                                label = { Text(mode.displayName, fontSize = 11.sp) }
                            )
                        }
                    }

                    if (workspaces.isNotEmpty()) {
                        Text("Workspace Profile", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            workspaces.take(3).forEach { ws ->
                                FilterChip(
                                    selected = prefs.activeWorkspaceId == ws.id,
                                    onClick = {
                                        showQuickSettings = false
                                        onSelectWorkspace(ws)
                                    },
                                    label = { Text(ws.name, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.borderSubtle)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = "Battery",
                            tint = tokens.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Battery: $batteryPct% ${if (isCharging) "(Charging)" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary
                        )
                    }
                }
            }
        }

        if (showNotifications) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tokens.panelSurface,
                tonalElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = (prefs.taskbarHeightDp + 10f).dp)
                    .width(340.dp)
                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications (${notifications.size})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                        if (notifications.isNotEmpty()) {
                            TextButton(onClick = onClearNotifications) { Text("Clear all") }
                        }
                    }
                    if (notifications.isEmpty()) {
                        Text("No new notifications", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    } else {
                        notifications.take(8).forEach { msg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.textPrimary.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(prefs.taskbarHeightDp.dp)
                .background(tokens.panelSurface)
                .border(0.5.dp, tokens.borderSubtle)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (prefs.taskbarAlignment == TaskbarAlignment.CENTER) {
                Spacer(modifier = Modifier.weight(1f))
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isStartMenuOpen) tokens.accent.copy(alpha = 0.25f)
                        else Color.Transparent
                    )
                    .clickable {
                        showQuickSettings = false
                        showNotifications = false
                        onToggleStartMenu()
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(tokens.accent, Color(0xFF38BDF8))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Window,
                        contentDescription = "Start",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                modifier = Modifier
                    .height(34.dp)
                    .widthIn(min = 120.dp, max = 180.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(tokens.textPrimary.copy(alpha = 0.08f))
                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(17.dp))
                    .clickable {
                        showQuickSettings = false
                        showNotifications = false
                        onOpenSearch()
                    }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Search", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                combinedTaskbarIds.forEach { appIdStr ->
                    val matchingWindows = windowManager.windows.filter { it.appId == appIdStr }
                    val isRunning = matchingWindows.isNotEmpty()
                    val isFocused = matchingWindows.any { it.isFocused && it.mode != WindowStateMode.MINIMIZED }
                    val (iconVec, iconTint) = iconForApp(appIdStr)

                    Box(contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    when {
                                        isFocused -> tokens.accent.copy(alpha = 0.28f)
                                        isRunning -> tokens.textPrimary.copy(alpha = 0.1f)
                                        else -> Color.Transparent
                                    }
                                )
                                .combinedClickable(
                                    onClick = {
                                        val target = matchingWindows.maxByOrNull { it.zIndex }
                                        if (target == null) {
                                            windowManager.openOrFocusApp(appIdStr)
                                        } else if (target.isFocused && target.mode != WindowStateMode.MINIMIZED) {
                                            windowManager.minimizeWindow(target.windowId)
                                        } else {
                                            windowManager.focusWindow(target.windowId, overrideMode = WindowStateMode.NORMAL)
                                        }
                                    },
                                    onLongClick = {
                                        pinnedMenuAppId = appIdStr
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(iconVec, contentDescription = appIdStr, tint = iconTint, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.height(2.dp))
                            if (isRunning) {
                                Box(
                                    modifier = Modifier
                                        .width(if (isFocused) 14.dp else 6.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(if (isFocused) tokens.accent else tokens.textSecondary)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(3.dp))
                            }
                        }

                        DropdownMenu(
                            expanded = pinnedMenuAppId == appIdStr,
                            onDismissRequest = { pinnedMenuAppId = null }
                        ) {
                            val isPinned = prefs.pinnedAppIds.contains(appIdStr)
                            DropdownMenuItem(
                                text = { Text(if (isPinned) "Unpin from Taskbar" else "Pin to Taskbar") },
                                onClick = {
                                    pinnedMenuAppId = null
                                    onTogglePinApp(appIdStr)
                                }
                            )
                            if (isRunning) {
                                DropdownMenuItem(
                                    text = { Text("Close Window") },
                                    onClick = {
                                        pinnedMenuAppId = null
                                        matchingWindows.forEach { windowManager.closeWindow(it.windowId) }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        showNotifications = false
                        showQuickSettings = !showQuickSettings
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (wifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = "Wi-Fi",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Battery5Bar,
                        contentDescription = "Battery",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$batteryPct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textPrimary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        showQuickSettings = false
                        showNotifications = !showNotifications
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = currentTime,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = currentDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                if (notifications.isNotEmpty()) {
                    Badge { Text(notifications.size.toString()) }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(tokens.borderSubtle)
                    .clickable { windowManager.minimizeAll() }
            )
        }
    }
}
