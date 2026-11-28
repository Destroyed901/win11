package com.novadesk.app

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coredata.PreferencesRepository
import com.novadesk.coremodel.*
import com.novadesk.security.KeystoreSecretVault
import com.novadesk.windowmanager.WindowManagerState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NovaDesktopViewModel(application: Application) : AndroidViewModel(application) {
    val storageManager = NovaStorageManager(application)
    val prefsRepo = PreferencesRepository(application)
    val secretVault = KeystoreSecretVault(application)
    val windowManager = WindowManagerState()

    val preferences: StateFlow<DesktopPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, DesktopPreferences())

    val desktopItems: StateFlow<List<DesktopItem>> = prefsRepo.desktopItemsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, prefsRepo.defaultDesktopItems())

    val workspaces: StateFlow<List<WorkspaceProfile>> = prefsRepo.workspacesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, prefsRepo.defaultWorkspaces())

    val rdpProfiles: StateFlow<List<RdpConnectionProfile>> = prefsRepo.rdpProfilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val calendarEvents: StateFlow<List<CalendarEventItem>> = prefsRepo.calendarEventsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarks: StateFlow<List<BookmarkItem>> = prefsRepo.bookmarksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, prefsRepo.defaultBookmarks())

    val recentFiles: StateFlow<List<String>> = prefsRepo.recentFilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchHistory: StateFlow<List<String>> = prefsRepo.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val users: StateFlow<List<LocalUserProfile>> = prefsRepo.usersFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, prefsRepo.defaultUsers())

    val activeUserId: StateFlow<String> = prefsRepo.activeUserIdFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "admin_user")

    val notifications = mutableStateListOf<String>()

    var isLocked by mutableStateOf(false)
    var isStartMenuOpen by mutableStateOf(false)
    var isSearchOpen by mutableStateOf(false)
    var isPowerMenuOpen by mutableStateOf(false)

    fun updatePreferences(transform: (DesktopPreferences) -> DesktopPreferences) {
        viewModelScope.launch { prefsRepo.updatePreferences(transform) }
    }

    fun saveDesktopItems(items: List<DesktopItem>) {
        viewModelScope.launch { prefsRepo.saveDesktopItems(items) }
    }

    fun saveWorkspaces(items: List<WorkspaceProfile>) {
        viewModelScope.launch { prefsRepo.saveWorkspaces(items) }
    }

    fun saveRdpProfiles(items: List<RdpConnectionProfile>) {
        viewModelScope.launch { prefsRepo.saveRdpProfiles(items) }
    }

    fun saveCalendarEvents(items: List<CalendarEventItem>) {
        viewModelScope.launch { prefsRepo.saveCalendarEvents(items) }
    }

    fun saveBookmarks(items: List<BookmarkItem>) {
        viewModelScope.launch { prefsRepo.saveBookmarks(items) }
    }

    fun saveUsers(items: List<LocalUserProfile>) {
        viewModelScope.launch { prefsRepo.saveUsers(items) }
    }

    fun switchActiveUser(userId: String) {
        viewModelScope.launch { prefsRepo.setActiveUserId(userId) }
    }

    fun addSearchHistory(query: String) {
        viewModelScope.launch { prefsRepo.addSearchHistory(query) }
    }

    fun pushNotification(message: String) {
        notifications.add(0, message)
        if (notifications.size > 40) {
            notifications.removeAt(notifications.lastIndex)
        }
    }

    fun clearNotifications() {
        notifications.clear()
    }

    fun openBuiltInApp(appId: String, launchArg: String? = null, titleOverride: String? = null) {
        if (!launchArg.isNullOrBlank() && launchArg.startsWith("/")) {
            viewModelScope.launch { prefsRepo.addRecentFile(launchArg) }
        }
        windowManager.openOrFocusApp(appId = appId, titleOverride = titleOverride, launchArg = launchArg)
        closeOverlays()
    }

    fun launchDesktopItem(item: DesktopItem) {
        when (item.type) {
            DesktopItemType.BUILTIN_APP -> openBuiltInApp(item.target, titleOverride = item.title)
            DesktopItemType.WEB_APP -> openBuiltInApp(BuiltInAppId.BROWSER.id, launchArg = item.target, titleOverride = item.title)
            DesktopItemType.SHORTCUT_FILE -> openFileInAppropriateApp(item.target)
            DesktopItemType.FOLDER -> openBuiltInApp(BuiltInAppId.FILE_EXPLORER.id, launchArg = item.target, titleOverride = item.title)
            DesktopItemType.ANDROID_APP -> {
                val pm = getApplication<Application>().packageManager
                val intent = pm.getLaunchIntentForPackage(item.target)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    getApplication<Application>().startActivity(intent)
                }
            }
        }
        closeOverlays()
    }

    fun openFileInAppropriateApp(path: String) {
        val lower = path.lowercase()
        when {
            lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") ->
                openBuiltInApp(BuiltInAppId.IMAGE_VIEWER.id, launchArg = path, titleOverride = "Photos & Viewer")
            lower.endsWith(".pdf") ->
                openBuiltInApp(BuiltInAppId.PDF_READER.id, launchArg = path, titleOverride = "PDF Reader")
            lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".mp3") || lower.endsWith(".wav") ->
                openBuiltInApp(BuiltInAppId.MEDIA_PLAYER.id, launchArg = path, titleOverride = "Media Player")
            lower.endsWith(".zip") ->
                openBuiltInApp(BuiltInAppId.ARCHIVE_MANAGER.id, launchArg = path, titleOverride = "Archive Manager")
            lower.endsWith(".kt") || lower.endsWith(".java") || lower.endsWith(".py") || lower.endsWith(".json") || lower.endsWith(".xml") ->
                openBuiltInApp(BuiltInAppId.TEXT_EDITOR.id, launchArg = path, titleOverride = "Code & Text Studio")
            else ->
                openBuiltInApp(BuiltInAppId.NOTEPAD.id, launchArg = path, titleOverride = "Notepad")
        }
    }

    fun pinWebAppToDesktop(title: String, url: String) {
        val current = desktopItems.value
        val nextCol = current.size / 6
        val nextRow = current.size % 6
        val item = DesktopItem(
            id = "web_${System.currentTimeMillis()}",
            title = title.take(18),
            type = DesktopItemType.WEB_APP,
            target = url,
            gridX = nextCol,
            gridY = nextRow
        )
        saveDesktopItems(current + item)
        pushNotification("Pinned '$title' to Desktop as a Web App shortcut.")
    }

    fun togglePinApp(appId: String) {
        updatePreferences { current ->
            val updated = if (current.pinnedAppIds.contains(appId)) {
                current.pinnedAppIds - appId
            } else {
                current.pinnedAppIds + appId
            }
            current.copy(pinnedAppIds = updated)
        }
    }

    fun activateWorkspace(ws: WorkspaceProfile) {
        updatePreferences { it.copy(activeWorkspaceId = ws.id) }
        windowManager.applyWorkspaceLayout(ws)
        pushNotification("Switched to '${ws.name}' workspace.")
    }

    fun closeOverlays() {
        isStartMenuOpen = false
        isSearchOpen = false
        isPowerMenuOpen = false
    }

    fun toggleStartMenu() {
        val next = !isStartMenuOpen
        closeOverlays()
        isStartMenuOpen = next
    }

    fun toggleSearch() {
        val next = !isSearchOpen
        closeOverlays()
        isSearchOpen = next
    }

    fun lockDesktop() {
        closeOverlays()
        isLocked = true
    }

    fun closeFocusedWindow() {
        windowManager.focusedWindow()?.let { windowManager.closeWindow(it.windowId) }
    }

    fun snapFocusedWindowLeft() {
        windowManager.focusedWindow()?.let { windowManager.applySnapMode(it.windowId, WindowStateMode.SNAPPED_LEFT_50) }
    }

    fun snapFocusedWindowRight() {
        windowManager.focusedWindow()?.let { windowManager.applySnapMode(it.windowId, WindowStateMode.SNAPPED_RIGHT_50) }
    }
}
