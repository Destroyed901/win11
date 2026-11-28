package com.novadesk.windowmanager

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.novadesk.coremodel.*
import java.util.UUID

class WindowManagerState {
    val windows = mutableStateListOf<DesktopWindow>()
    val showAltTabOverlay = mutableStateOf(false)
    val altTabSelectedIndex = mutableStateOf(0)

    private data class Bounds(val x: Float, val y: Float, val w: Float, val h: Float)
    private val previousBounds = mutableMapOf<String, Bounds>()

    private var screenWidthDp: Float = 1280f
    private var screenHeightDp: Float = 800f
    private var taskbarHeightDp: Float = 52f
    private var zCounter: Int = 10

    fun updateViewport(widthDp: Float, heightDp: Float, taskbarDp: Float) {
        if (widthDp > 0f && heightDp > 0f) {
            screenWidthDp = widthDp
            screenHeightDp = heightDp
            taskbarHeightDp = taskbarDp
        }
    }

    private fun usableHeight(): Float = (screenHeightDp - taskbarHeightDp).coerceAtLeast(320f)

    fun focusedWindow(): DesktopWindow? =
        windows.filter { it.mode != WindowStateMode.MINIMIZED }.maxByOrNull { it.zIndex }

    fun openOrFocusApp(
        appId: String,
        titleOverride: String? = null,
        launchArg: String? = null,
        forceNewInstance: Boolean = false
    ): DesktopWindow {
        val existing = if (!forceNewInstance) {
            windows.find { it.appId == appId && (launchArg == null || it.launchArg == launchArg) }
        } else null

        if (existing != null) {
            val restoredMode = if (existing.mode == WindowStateMode.MINIMIZED) {
                WindowStateMode.NORMAL
            } else {
                existing.mode
            }
            focusWindow(existing.windowId, overrideMode = restoredMode, newLaunchArg = launchArg)
            return windows.first { it.windowId == existing.windowId }
        }

        val builtIn = BuiltInAppId.fromId(appId)
        val cascadeOffset = (windows.size % 6) * 26f
        val w = (builtIn?.defaultWidthDp ?: 820f).coerceAtMost(screenWidthDp - 32f).coerceAtLeast(320f)
        val h = (builtIn?.defaultHeightDp ?: 540f).coerceAtMost(usableHeight() - 24f).coerceAtLeast(240f)
        val x = ((screenWidthDp - w) / 2f + cascadeOffset).coerceIn(12f, (screenWidthDp - w - 12f).coerceAtLeast(12f))
        val y = ((usableHeight() - h) / 2f + cascadeOffset).coerceIn(12f, (usableHeight() - h - 12f).coerceAtLeast(12f))

        unfocusAll()
        val newWin = DesktopWindow(
            windowId = "win_${UUID.randomUUID()}",
            appId = appId,
            title = titleOverride ?: builtIn?.title ?: appId,
            xDp = x,
            yDp = y,
            widthDp = w,
            heightDp = h,
            zIndex = ++zCounter,
            mode = WindowStateMode.NORMAL,
            isFocused = true,
            launchArg = launchArg
        )
        windows.add(newWin)
        return newWin
    }

    fun focusWindow(windowId: String, overrideMode: WindowStateMode? = null, newLaunchArg: String? = null) {
        val idx = windows.indexOfFirst { it.windowId == windowId }
        if (idx == -1) return
        unfocusAll()
        val current = windows[idx]
        windows[idx] = current.copy(
            isFocused = true,
            zIndex = ++zCounter,
            mode = overrideMode ?: current.mode,
            launchArg = newLaunchArg ?: current.launchArg
        )
    }

    fun closeWindow(windowId: String) {
        windows.removeAll { it.windowId == windowId }
        previousBounds.remove(windowId)
        focusedWindow()?.let { focusWindow(it.windowId) }
    }

    fun closeAllWindows() {
        windows.clear()
        previousBounds.clear()
    }

    fun minimizeWindow(windowId: String) {
        val idx = windows.indexOfFirst { it.windowId == windowId }
        if (idx == -1) return
        windows[idx] = windows[idx].copy(mode = WindowStateMode.MINIMIZED, isFocused = false)
        focusedWindow()?.let { focusWindow(it.windowId) }
    }

    fun minimizeAll() {
        for (i in windows.indices) {
            windows[i] = windows[i].copy(mode = WindowStateMode.MINIMIZED, isFocused = false)
        }
    }

    fun toggleMaximize(windowId: String) {
        val idx = windows.indexOfFirst { it.windowId == windowId }
        if (idx == -1) return
        val w = windows[idx]
        unfocusAll()
        if (w.mode == WindowStateMode.MAXIMIZED) {
            val prev = previousBounds[windowId]
            val builtIn = BuiltInAppId.fromId(w.appId)
            windows[idx] = w.copy(
                mode = WindowStateMode.NORMAL,
                xDp = prev?.x ?: 48f,
                yDp = prev?.y ?: 32f,
                widthDp = prev?.w ?: builtIn?.defaultWidthDp ?: 820f,
                heightDp = prev?.h ?: builtIn?.defaultHeightDp ?: 540f,
                isFocused = true,
                zIndex = ++zCounter
            )
        } else {
            previousBounds[windowId] = Bounds(w.xDp, w.yDp, w.widthDp, w.heightDp)
            windows[idx] = w.copy(
                mode = WindowStateMode.MAXIMIZED,
                xDp = 0f,
                yDp = 0f,
                widthDp = screenWidthDp,
                heightDp = usableHeight(),
                isFocused = true,
                zIndex = ++zCounter
            )
        }
    }

    fun applySnapMode(windowId: String, mode: WindowStateMode) {
        val idx = windows.indexOfFirst { it.windowId == windowId }
        if (idx == -1) return
        val w = windows[idx]
        val uh = usableHeight()
        val sw = screenWidthDp
        if (!previousBounds.containsKey(windowId)) {
            previousBounds[windowId] = Bounds(w.xDp, w.yDp, w.widthDp, w.heightDp)
        }
        val (nx, ny, nw, nh) = when (mode) {
            WindowStateMode.SNAPPED_LEFT_50 -> Bounds(0f, 0f, sw * 0.5f, uh)
            WindowStateMode.SNAPPED_RIGHT_50 -> Bounds(sw * 0.5f, 0f, sw * 0.5f, uh)
            WindowStateMode.SNAPPED_LEFT_70 -> Bounds(0f, 0f, sw * 0.7f, uh)
            WindowStateMode.SNAPPED_RIGHT_30 -> Bounds(sw * 0.7f, 0f, sw * 0.3f, uh)
            WindowStateMode.SNAPPED_LEFT_30 -> Bounds(0f, 0f, sw * 0.3f, uh)
            WindowStateMode.SNAPPED_RIGHT_70 -> Bounds(sw * 0.3f, 0f, sw * 0.7f, uh)
            WindowStateMode.SNAPPED_TOP_LEFT -> Bounds(0f, 0f, sw * 0.5f, uh * 0.5f)
            WindowStateMode.SNAPPED_TOP_RIGHT -> Bounds(sw * 0.5f, 0f, sw * 0.5f, uh * 0.5f)
            WindowStateMode.SNAPPED_BOTTOM_LEFT -> Bounds(0f, uh * 0.5f, sw * 0.5f, uh * 0.5f)
            WindowStateMode.SNAPPED_BOTTOM_RIGHT -> Bounds(sw * 0.5f, uh * 0.5f, sw * 0.5f, uh * 0.5f)
            WindowStateMode.MAXIMIZED -> Bounds(0f, 0f, sw, uh)
            else -> Bounds(w.xDp, w.yDp, w.widthDp, w.heightDp)
        }
        unfocusAll()
        windows[idx] = w.copy(
            xDp = nx,
            yDp = ny,
            widthDp = nw,
            heightDp = nh,
            mode = mode,
            isFocused = true,
            zIndex = ++zCounter
        )
    }

    fun moveWindowBy(windowId: String, deltaXDp: Float, deltaYDp: Float) {
        val idx = windows.indexOfFirst { it.windowId == windowId }
        if (idx == -1) return
        val w = windows[idx]
        if (w.mode == WindowStateMode.MAXIMIZED) return
        val newX = (w.xDp + deltaXDp).coerceIn(-w.widthDp + 120f, screenWidthDp - 120f)
        val newY = (w.yDp + deltaYDp).coerceIn(0f, (usableHeight() - 38f).coerceAtLeast(0f))
        windows[idx] = w.copy(xDp = newX, yDp = newY, mode = WindowStateMode.NORMAL)
    }

    fun resizeWindowBy(windowId: String, deltaWDp: Float, deltaHDp: Float) {
        val idx = windows.indexOfFirst { it.windowId == windowId }
        if (idx == -1) return
        val w = windows[idx]
        if (w.mode == WindowStateMode.MAXIMIZED) return
        val newW = (w.widthDp + deltaWDp).coerceIn(300f, screenWidthDp)
        val newH = (w.heightDp + deltaHDp).coerceIn(220f, usableHeight())
        windows[idx] = w.copy(widthDp = newW, heightDp = newH, mode = WindowStateMode.NORMAL)
    }

    fun cycleAltTab() {
        if (windows.isEmpty()) return
        if (!showAltTabOverlay.value) {
            showAltTabOverlay.value = true
            altTabSelectedIndex.value = if (windows.size > 1) 1 else 0
        } else {
            altTabSelectedIndex.value = (altTabSelectedIndex.value + 1) % windows.size
        }
    }

    fun commitAltTabSelection() {
        if (!showAltTabOverlay.value) return
        val sorted = windows.sortedByDescending { it.zIndex }
        val target = sorted.getOrNull(altTabSelectedIndex.value)
        showAltTabOverlay.value = false
        if (target != null) {
            focusWindow(target.windowId, overrideMode = WindowStateMode.NORMAL)
        }
    }

    fun applyWorkspaceLayout(profile: WorkspaceProfile) {
        closeAllWindows()
        profile.appIds.forEach { openOrFocusApp(it) }
        val current = windows.toList()
        when (current.size) {
            2 -> {
                applySnapMode(current[0].windowId, WindowStateMode.SNAPPED_LEFT_50)
                applySnapMode(current[1].windowId, WindowStateMode.SNAPPED_RIGHT_50)
            }
            3 -> {
                applySnapMode(current[0].windowId, WindowStateMode.SNAPPED_LEFT_50)
                applySnapMode(current[1].windowId, WindowStateMode.SNAPPED_TOP_RIGHT)
                applySnapMode(current[2].windowId, WindowStateMode.SNAPPED_BOTTOM_RIGHT)
            }
            4 -> {
                applySnapMode(current[0].windowId, WindowStateMode.SNAPPED_TOP_LEFT)
                applySnapMode(current[1].windowId, WindowStateMode.SNAPPED_TOP_RIGHT)
                applySnapMode(current[2].windowId, WindowStateMode.SNAPPED_BOTTOM_LEFT)
                applySnapMode(current[3].windowId, WindowStateMode.SNAPPED_BOTTOM_RIGHT)
            }
        }
    }

    private fun unfocusAll() {
        for (i in windows.indices) {
            if (windows[i].isFocused) {
                windows[i] = windows[i].copy(isFocused = false)
            }
        }
    }
}
