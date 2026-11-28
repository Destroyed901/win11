package com.novadesk.coremodel

import kotlinx.serialization.Serializable

enum class WindowStateMode {
    NORMAL,
    MINIMIZED,
    MAXIMIZED,
    SNAPPED_LEFT_50,
    SNAPPED_RIGHT_50,
    SNAPPED_LEFT_70,
    SNAPPED_RIGHT_30,
    SNAPPED_LEFT_30,
    SNAPPED_RIGHT_70,
    SNAPPED_TOP_LEFT,
    SNAPPED_TOP_RIGHT,
    SNAPPED_BOTTOM_LEFT,
    SNAPPED_BOTTOM_RIGHT
}

data class DesktopWindow(
    val windowId: String,
    val appId: String,
    val title: String,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val zIndex: Int,
    val mode: WindowStateMode = WindowStateMode.NORMAL,
    val isFocused: Boolean = true,
    val launchArg: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
enum class DesktopItemType {
    BUILTIN_APP,
    ANDROID_APP,
    FOLDER,
    SHORTCUT_FILE,
    WEB_APP
}

@Serializable
data class DesktopItem(
    val id: String,
    val title: String,
    val type: DesktopItemType,
    val target: String,
    val gridX: Int,
    val gridY: Int,
    val parentFolderId: String? = null,
    val modifiedAt: Long = System.currentTimeMillis()
)

@Serializable
data class LocalUserProfile(
    val id: String,
    val username: String,
    val avatarIndex: Int = 0,
    val hasPin: Boolean = false,
    val hasPassword: Boolean = false,
    val biometricEnabled: Boolean = false,
    val isGuest: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class WorkspaceProfile(
    val id: String,
    val name: String,
    val description: String,
    val appIds: List<String>,
    val isBuiltIn: Boolean = false
)

@Serializable
data class StoreCatalogItem(
    val id: String,
    val name: String,
    val summary: String,
    val description: String,
    val version: String,
    val sizeLabel: String,
    val category: AppCategory,
    val sourceName: String,
    val sourceUrl: String,
    val downloadUrl: String,
    val sha256: String? = null,
    val packageName: String? = null,
    val isWebApp: Boolean = false
)

@Serializable
data class RdpConnectionProfile(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 3389,
    val username: String = "",
    val domain: String = "",
    val resolution: String = "1920x1200",
    val fullScreen: Boolean = true
)

@Serializable
data class CalendarEventItem(
    val id: String,
    val title: String,
    val dateIso: String,
    val timeLabel: String,
    val notes: String = ""
)

@Serializable
data class BookmarkItem(
    val id: String,
    val title: String,
    val url: String
)
