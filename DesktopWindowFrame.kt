package com.novadesk.windowmanager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novadesk.coremodel.DesktopWindow
import com.novadesk.coremodel.WindowStateMode
import com.novadesk.coreui.LocalNovaTokens
import com.novadesk.coreui.iconForApp

private val SNAP_OPTIONS = listOf(
    "Split Left (50%)" to WindowStateMode.SNAPPED_LEFT_50,
    "Split Right (50%)" to WindowStateMode.SNAPPED_RIGHT_50,
    "Focus Left (70%)" to WindowStateMode.SNAPPED_LEFT_70,
    "Side Right (30%)" to WindowStateMode.SNAPPED_RIGHT_30,
    "Side Left (30%)" to WindowStateMode.SNAPPED_LEFT_30,
    "Focus Right (70%)" to WindowStateMode.SNAPPED_RIGHT_70,
    "Quarter Top-Left" to WindowStateMode.SNAPPED_TOP_LEFT,
    "Quarter Top-Right" to WindowStateMode.SNAPPED_TOP_RIGHT,
    "Quarter Bottom-Left" to WindowStateMode.SNAPPED_BOTTOM_LEFT,
    "Quarter Bottom-Right" to WindowStateMode.SNAPPED_BOTTOM_RIGHT
)

@Composable
fun DesktopWindowFrame(
    window: DesktopWindow,
    manager: WindowManagerState,
    content: @Composable () -> Unit
) {
    if (window.mode == WindowStateMode.MINIMIZED) return

    val tokens = LocalNovaTokens.current
    val density = LocalDensity.current
    var showSnapMenu by remember { mutableStateOf(false) }

    val isFullOrMax = window.mode == WindowStateMode.MAXIMIZED
    val shape = if (isFullOrMax) RoundedCornerShape(0.dp) else RoundedCornerShape(12.dp)
    val surfaceColor = tokens.windowSurface
    val titleBg = if (window.isFocused) tokens.titleBarSurface else tokens.titleBarSurface.copy(alpha = 0.72f)
    val borderColor = if (window.isFocused) tokens.accent.copy(alpha = 0.65f) else tokens.borderSubtle
    val (appIcon, appTint) = remember(window.appId) { iconForApp(window.appId) }

    Box(
        modifier = Modifier
            .offset(x = window.xDp.dp, y = window.yDp.dp)
            .size(width = window.widthDp.dp, height = window.heightDp.dp)
            .shadow(if (tokens.enableEffects && window.isFocused) 18.dp else 4.dp, shape, clip = false)
            .clip(shape)
            .background(surfaceColor)
            .border(1.dp, borderColor, shape)
            .pointerInput(window.windowId) {
                detectTapGestures(onPress = {
                    if (!window.isFocused) manager.focusWindow(window.windowId)
                })
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(titleBg)
                    .pointerInput(window.windowId, window.mode) {
                        detectDragGestures(
                            onDragStart = { manager.focusWindow(window.windowId) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                with(density) {
                                    manager.moveWindowBy(
                                        window.windowId,
                                        dragAmount.x.toDp().value,
                                        dragAmount.y.toDp().value
                                    )
                                }
                            }
                        )
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(appIcon, contentDescription = null, tint = appTint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = window.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    IconButton(
                        onClick = { showSnapMenu = !showSnapMenu },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = "Snap Layouts",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showSnapMenu,
                        onDismissRequest = { showSnapMenu = false }
                    ) {
                        SNAP_OPTIONS.forEach { (label, snapMode) ->
                            DropdownMenuItem(
                                text = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                onClick = {
                                    showSnapMenu = false
                                    manager.applySnapMode(window.windowId, snapMode)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { manager.minimizeWindow(window.windowId) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Minimize",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = { manager.toggleMaximize(window.windowId) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (isFullOrMax) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                        contentDescription = "Maximize",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                IconButton(
                    onClick = { manager.closeWindow(window.windowId) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HorizontalDivider(color = tokens.borderSubtle, thickness = 1.dp)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                content()
            }
        }

        if (window.mode != WindowStateMode.MAXIMIZED) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .pointerInput(window.windowId) {
                        detectDragGestures(
                            onDragStart = { manager.focusWindow(window.windowId) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                with(density) {
                                    manager.resizeWindowBy(
                                        window.windowId,
                                        dragAmount.x.toDp().value,
                                        dragAmount.y.toDp().value
                                    )
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.BottomEnd
            ) {
                Icon(
                    imageVector = Icons.Rounded.SouthEast,
                    contentDescription = "Resize Window",
                    tint = tokens.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(14.dp)
                        .padding(2.dp)
                )
            }
        }
    }
}

@Composable
fun AltTabSwitcherOverlay(manager: WindowManagerState) {
    if (!manager.showAltTabOverlay.value || manager.windows.isEmpty()) return
    val sorted = manager.windows.sortedByDescending { it.zIndex }
    val selectedIdx = manager.altTabSelectedIndex.value.coerceIn(0, sorted.lastIndex)
    val tokens = LocalNovaTokens.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { manager.commitAltTabSelection() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tokens.panelSurface,
            tonalElevation = 12.dp,
            modifier = Modifier
                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Active Windows (Alt+Tab)",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    sorted.forEachIndexed { index, win ->
                        val isSelected = index == selectedIdx
                        val (iconVec, tint) = iconForApp(win.appId)
                        Column(
                            modifier = Modifier
                                .width(120.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) tokens.accent.copy(alpha = 0.25f) else Color.Transparent)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) tokens.accent else tokens.borderSubtle,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    manager.showAltTabOverlay.value = false
                                    manager.focusWindow(win.windowId, overrideMode = WindowStateMode.NORMAL)
                                }
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(iconVec, contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = win.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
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
