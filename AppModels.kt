package com.novadesk.coremodel

import kotlinx.serialization.Serializable

enum class BuiltInAppId(
    val id: String,
    val title: String,
    val category: AppCategory,
    val defaultWidthDp: Float = 860f,
    val defaultHeightDp: Float = 560f
) {
    FILE_EXPLORER("file_explorer", "File Explorer", AppCategory.UTILITIES, 940f, 600f),
    BROWSER("browser", "NovaBrowser", AppCategory.BROWSERS, 1020f, 640f),
    CALCULATOR("calculator", "Calculator", AppCategory.UTILITIES, 420f, 580f),
    NOTEPAD("notepad", "Notepad", AppCategory.OFFICE, 680f, 480f),
    TEXT_EDITOR("text_editor", "Code & Text Studio", AppCategory.DEVELOPMENT, 860f, 580f),
    CALENDAR("calendar", "Calendar", AppCategory.OFFICE, 820f, 560f),
    CLOCK("clock", "Clock & Alarms", AppCategory.UTILITIES, 560f, 480f),
    IMAGE_VIEWER("image_viewer", "Photos & Viewer", AppCategory.MULTIMEDIA, 840f, 580f),
    PDF_READER("pdf_reader", "PDF Reader", AppCategory.OFFICE, 840f, 620f),
    TASK_MANAGER("task_manager", "Task Manager", AppCategory.UTILITIES, 780f, 520f),
    TERMINAL("terminal", "NovaShell Terminal", AppCategory.DEVELOPMENT, 780f, 500f),
    SETTINGS("settings", "Settings", AppCategory.UTILITIES, 920f, 600f),
    STORE("store", "NOVADESK Store", AppCategory.UTILITIES, 980f, 620f),
    DOWNLOADS("downloads", "Downloads", AppCategory.UTILITIES, 760f, 500f),
    ARCHIVE_MANAGER("archive_manager", "Archive Manager", AppCategory.UTILITIES, 740f, 500f),
    MEDIA_PLAYER("media_player", "Media Player", AppCategory.MULTIMEDIA, 840f, 560f),
    REMOTE_WINDOWS("remote_windows", "Windows Apps & RDP", AppCategory.WINDOWS_APPS, 880f, 580f),
    SECURITY_CENTER("security_center", "Security Center", AppCategory.UTILITIES, 820f, 540f),
    WORKSPACES("workspaces", "Workspaces", AppCategory.WORK, 780f, 520f),
    UPDATES("updates", "System Updates", AppCategory.UTILITIES, 720f, 480f);

    companion object {
        fun fromId(id: String): BuiltInAppId? = entries.find { it.id == id }
    }
}

enum class AppCategory(val displayName: String) {
    BROWSERS("Browsers"),
    OFFICE("Office"),
    EDUCATION("Education"),
    MULTIMEDIA("Multimedia"),
    WORK("Work"),
    DEVELOPMENT("Development"),
    UTILITIES("Utilities"),
    LINUX("Linux"),
    WINDOWS_APPS("Windows Applications")
}

@Serializable
enum class PowerMode(val displayName: String, val description: String) {
    POWER_SAVER("Power Saver", "Disables heavy blur & animations, minimizes background polling for Mali-G52"),
    BALANCED("Balanced", "Optimal responsiveness and visual clarity for Lenovo Tab M11"),
    PERFORMANCE("Performance", "Full 60fps fluid transitions, rich shadows, and maximum UI responsiveness")
}

@Serializable
enum class AccentColorOption(val displayName: String, val hex: Long) {
    FLUENT_BLUE("Fluent Cobalt", 0xFF0078D4),
    SEQUOIA_INDIGO("Sequoia Indigo", 0xFF5E5CE6),
    EMERALD_MINT("Emerald Mint", 0xFF10B981),
    AMBER_SUNSET("Amber Sunset", 0xFFF59E0B),
    CRIMSON_ROSE("Crimson Rose", 0xFFEF4444),
    SLATE_GRAPHITE("Slate Graphite", 0xFF64748B)
}

@Serializable
enum class WallpaperPreset(val id: String, val title: String) {
    FLUENT_BLOOM("fluent_bloom", "Nova Fluent Bloom"),
    SEQUOIA_DUSK("sequoia_dusk", "Sequoia Horizon Dusk"),
    ARCTIC_GLASS("arctic_glass", "Arctic Glass Mesh"),
    MIDNIGHT_AURORA("midnight_aurora", "Midnight Aurora"),
    MINIMAL_SLATE("minimal_slate", "Minimal Matte Slate")
}

@Serializable
enum class TaskbarAlignment {
    CENTER, LEFT
}

@Serializable
enum class IconSizePreset(val dpSize: Float, val label: String) {
    SMALL(56f, "Small"),
    MEDIUM(72f, "Medium"),
    LARGE(88f, "Large")
}

@Serializable
enum class DesktopSortMode(val label: String) {
    MANUAL("Manual Grid"),
    NAME_ASC("Name (A-Z)"),
    TYPE("Item Type"),
    DATE_MODIFIED("Date Modified")
}

@Serializable
data class DesktopPreferences(
    val isDarkTheme: Boolean = true,
    val accentColor: AccentColorOption = AccentColorOption.FLUENT_BLUE,
    val wallpaper: WallpaperPreset = WallpaperPreset.FLUENT_BLOOM,
    val panelOpacity: Float = 0.84f,
    val enableBlurEffects: Boolean = true,
    val enableAnimations: Boolean = true,
    val uiScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.CENTER,
    val taskbarAutoHide: Boolean = false,
    val taskbarHeightDp: Float = 52f,
    val desktopIconSize: IconSizePreset = IconSizePreset.MEDIUM,
    val desktopSortMode: DesktopSortMode = DesktopSortMode.MANUAL,
    val powerMode: PowerMode = PowerMode.BALANCED,
    val activeWorkspaceId: String = "default",
    val pinnedAppIds: List<String> = listOf(
        BuiltInAppId.FILE_EXPLORER.id,
        BuiltInAppId.BROWSER.id,
        BuiltInAppId.NOTEPAD.id,
        BuiltInAppId.TERMINAL.id,
        BuiltInAppId.STORE.id,
        BuiltInAppId.REMOTE_WINDOWS.id,
        BuiltInAppId.SETTINGS.id
    ),
    val autoLockMinutes: Int = 10
)
