package com.novadesk.desktopui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novadesk.coremodel.*
import com.novadesk.coreui.LocalNovaTokens
import com.novadesk.coreui.NovaWallpaperCanvas
import com.novadesk.coreui.iconForApp
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopCanvas(
    prefs: DesktopPreferences,
    items: List<DesktopItem>,
    onUpdateItems: (List<DesktopItem>) -> Unit,
    onLaunchItem: (DesktopItem) -> Unit,
    onOpenSettingsPersonalization: () -> Unit,
    onOpenDesktopSettings: () -> Unit,
    onDismissOverlays: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNovaTokens.current
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var showDesktopMenu by remember { mutableStateOf(false) }
    var contextTargetItem by remember { mutableStateOf<DesktopItem?>(null) }
    var renameDialogItem by remember { mutableStateOf<DesktopItem?>(null) }
    var newFolderDialog by remember { mutableStateOf(false) }
    var openedFolderId by remember { mutableStateOf<String?>(null) }

    val visibleItems = remember(items, openedFolderId, prefs.desktopSortMode) {
        val filtered = items.filter { it.parentFolderId == openedFolderId }
        when (prefs.desktopSortMode) {
            DesktopSortMode.NAME_ASC -> filtered.sortedBy { it.title.lowercase() }
            DesktopSortMode.TYPE -> filtered.sortedBy { it.type.name }
            DesktopSortMode.DATE_MODIFIED -> filtered.sortedByDescending { it.modifiedAt }
            DesktopSortMode.MANUAL -> filtered
        }
    }

    val cellSizeDp = prefs.desktopIconSize.dpSize + 28f

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        selectedIds = emptySet()
                        showDesktopMenu = false
                        contextTargetItem = null
                        onDismissOverlays()
                    },
                    onLongPress = {
                        showDesktopMenu = true
                    }
                )
            }
    ) {
        NovaWallpaperCanvas(
            preset = prefs.wallpaper,
            accent = tokens.accent,
            isDark = prefs.isDarkTheme
        )

        // Top breadcrumb bar if inside a Desktop folder
        if (openedFolderId != null) {
            val folderName = items.find { it.id == openedFolderId }?.title ?: "Folder"
            Surface(
                modifier = Modifier.padding(16.dp).align(Alignment.TopStart),
                shape = RoundedCornerShape(12.dp),
                color = tokens.panelSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { openedFolderId = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Desktop / $folderName", color = tokens.textPrimary, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Desktop Icons Grid
        visibleItems.forEachIndexed { index, item ->
            val col = if (prefs.desktopSortMode == DesktopSortMode.MANUAL) item.gridX else (index / 6)
            val row = if (prefs.desktopSortMode == DesktopSortMode.MANUAL) item.gridY else (index % 6)
            var dragOffsetX by remember(item.id) { mutableFloatStateOf(0f) }
            var dragOffsetY by remember(item.id) { mutableFloatStateOf(0f) }

            val isSelected = selectedIds.contains(item.id)
            val (vec, tint) = remember(item.target, item.type) {
                when (item.type) {
                    DesktopItemType.FOLDER -> Icons.Rounded.Folder to Color(0xFFF59E0B)
                    DesktopItemType.WEB_APP -> Icons.Rounded.Language to Color(0xFF0EA5E9)
                    DesktopItemType.SHORTCUT_FILE -> Icons.Rounded.Description to Color(0xFF38BDF8)
                    else -> iconForApp(item.target)
                }
            }

            Column(
                modifier = Modifier
                    .offset(
                        x = (16f + col * cellSizeDp + dragOffsetX).dp,
                        y = ((if (openedFolderId != null) 72f else 16f) + row * (cellSizeDp + 12f) + dragOffsetY).dp
                    )
                    .width((prefs.desktopIconSize.dpSize + 20f).dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) tokens.accent.copy(alpha = 0.28f) else Color.Transparent)
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) tokens.accent else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetX += dragAmount.x / density
                                dragOffsetY += dragAmount.y / density
                            },
                            onDragEnd = {
                                val newGridX = (col + (dragOffsetX / cellSizeDp)).toInt().coerceIn(0, 14)
                                val newGridY = (row + (dragOffsetY / (cellSizeDp + 12f))).toInt().coerceIn(0, 8)
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                onUpdateItems(
                                    items.map {
                                        if (it.id == item.id) it.copy(gridX = newGridX, gridY = newGridY) else it
                                    }
                                )
                            }
                        )
                    }
                    .combinedClickable(
                        onClick = {
                            if (multiSelectMode) {
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            } else {
                                selectedIds = setOf(item.id)
                            }
                        },
                        onDoubleClick = {
                            if (item.type == DesktopItemType.FOLDER) {
                                openedFolderId = item.id
                            } else {
                                onLaunchItem(item)
                            }
                        },
                        onLongClick = {
                            selectedIds = setOf(item.id)
                            contextTargetItem = item
                        }
                    )
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size((prefs.desktopIconSize.dpSize * 0.68f).dp),
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.panelSurface
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(vec, contentDescription = item.title, tint = tint, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                DropdownMenu(
                    expanded = contextTargetItem?.id == item.id,
                    onDismissRequest = { contextTargetItem = null }
                ) {
                    DropdownMenuItem(
                        text = { Text("Open") },
                        leadingIcon = { Icon(Icons.Rounded.OpenInNew, null) },
                        onClick = {
                            contextTargetItem = null
                            if (item.type == DesktopItemType.FOLDER) openedFolderId = item.id
                            else onLaunchItem(item)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = {
                            renameDialogItem = item
                            contextTargetItem = null
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (multiSelectMode) "Exit Multi-Select" else "Multi-Select") },
                        leadingIcon = { Icon(Icons.Rounded.Checklist, null) },
                        onClick = {
                            multiSelectMode = !multiSelectMode
                            contextTargetItem = null
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFEF4444)) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = Color(0xFFEF4444)) },
                        onClick = {
                            val toRemove = if (selectedIds.contains(item.id)) selectedIds else setOf(item.id)
                            onUpdateItems(items.filterNot { toRemove.contains(it.id) })
                            selectedIds = emptySet()
                            contextTargetItem = null
                        }
                    )
                }
            }
        }

        // Desktop Context Menu (View, Sort, Refresh, New Folder, Personalization, Desktop Settings)
        Box(modifier = Modifier.align(Alignment.Center)) {
            DropdownMenu(
                expanded = showDesktopMenu,
                onDismissRequest = { showDesktopMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("View: Large Icons") },
                    leadingIcon = { Icon(Icons.Rounded.GridView, null) },
                    onClick = {
                        showDesktopMenu = false
                        onOpenDesktopSettings()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sort by Name") },
                    leadingIcon = { Icon(Icons.Rounded.SortByAlpha, null) },
                    onClick = {
                        val sorted = items.sortedBy { it.title.lowercase() }.mapIndexed { idx, it ->
                            it.copy(gridX = idx / 6, gridY = idx % 6)
                        }
                        onUpdateItems(sorted)
                        showDesktopMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Refresh Desktop") },
                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                    onClick = {
                        selectedIds = emptySet()
                        showDesktopMenu = false
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("New Folder") },
                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                    onClick = {
                        showDesktopMenu = false
                        newFolderDialog = true
                    }
                )
                DropdownMenuItem(
                    text = { Text("Personalization") },
                    leadingIcon = { Icon(Icons.Rounded.Palette, null) },
                    onClick = {
                        showDesktopMenu = false
                        onOpenSettingsPersonalization()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Desktop Settings") },
                    leadingIcon = { Icon(Icons.Rounded.DisplaySettings, null) },
                    onClick = {
                        showDesktopMenu = false
                        onOpenDesktopSettings()
                    }
                )
            }
        }

        if (newFolderDialog) {
            var folderName by remember { mutableStateOf("New Folder") }
            AlertDialog(
                onDismissRequest = { newFolderDialog = false },
                title = { Text("Create Desktop Folder") },
                text = {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        singleLine = true,
                        label = { Text("Folder name") }
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        if (folderName.isNotBlank()) {
                            val nextIdx = visibleItems.size
                            val created = DesktopItem(
                                id = "folder_${UUID.randomUUID()}",
                                title = folderName.trim(),
                                type = DesktopItemType.FOLDER,
                                target = folderName.trim(),
                                gridX = nextIdx / 6,
                                gridY = nextIdx % 6,
                                parentFolderId = openedFolderId
                            )
                            onUpdateItems(items + created)
                        }
                        newFolderDialog = false
                    }) { Text("Create") }
                },
                dismissButton = {
                    TextButton(onClick = { newFolderDialog = false }) { Text("Cancel") }
                }
            )
        }

        renameDialogItem?.let { target ->
            var updatedName by remember(target.id) { mutableStateOf(target.title) }
            AlertDialog(
                onDismissRequest = { renameDialogItem = null },
                title = { Text("Rename Item") },
                text = {
                    OutlinedTextField(
                        value = updatedName,
                        onValueChange = { updatedName = it },
                        singleLine = true
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        if (updatedName.isNotBlank()) {
                            onUpdateItems(items.map { if (it.id == target.id) it.copy(title = updatedName.trim()) else it })
                        }
                        renameDialogItem = null
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { renameDialogItem = null }) { Text("Cancel") }
                }
            )
        }
    }
}
