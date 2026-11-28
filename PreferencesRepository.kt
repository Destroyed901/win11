package com.novadesk.coredata

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.novadesk.coremodel.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "novadesk_settings")

class PreferencesRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    companion object {
        private val KEY_PREFS = stringPreferencesKey("desktop_preferences_json")
        private val KEY_DESKTOP_ITEMS = stringPreferencesKey("desktop_items_json")
        private val KEY_WORKSPACES = stringPreferencesKey("workspaces_json")
        private val KEY_RDP_PROFILES = stringPreferencesKey("rdp_profiles_json")
        private val KEY_CALENDAR_EVENTS = stringPreferencesKey("calendar_events_json")
        private val KEY_BOOKMARKS = stringPreferencesKey("bookmarks_json")
        private val KEY_RECENT_FILES = stringPreferencesKey("recent_files_json")
        private val KEY_SEARCH_HISTORY = stringPreferencesKey("search_history_json")
        private val KEY_USERS = stringPreferencesKey("local_users_json")
        private val KEY_ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
    }

    val preferencesFlow: Flow<DesktopPreferences> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_PREFS]
        if (raw.isNullOrBlank()) DesktopPreferences()
        else runCatching { json.decodeFromString<DesktopPreferences>(raw) }.getOrDefault(DesktopPreferences())
    }

    suspend fun updatePreferences(transform: (DesktopPreferences) -> DesktopPreferences) {
        context.novaDataStore.edit { prefs ->
            val current = prefs[KEY_PREFS]?.let {
                runCatching { json.decodeFromString<DesktopPreferences>(it) }.getOrNull()
            } ?: DesktopPreferences()
            prefs[KEY_PREFS] = json.encodeToString(transform(current))
        }
    }

    val desktopItemsFlow: Flow<List<DesktopItem>> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_DESKTOP_ITEMS]
        if (raw.isNullOrBlank()) defaultDesktopItems()
        else runCatching { json.decodeFromString<List<DesktopItem>>(raw) }.getOrDefault(defaultDesktopItems())
    }

    suspend fun saveDesktopItems(items: List<DesktopItem>) {
        context.novaDataStore.edit { prefs ->
            prefs[KEY_DESKTOP_ITEMS] = json.encodeToString(items)
        }
    }

    val workspacesFlow: Flow<List<WorkspaceProfile>> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_WORKSPACES]
        if (raw.isNullOrBlank()) defaultWorkspaces()
        else runCatching { json.decodeFromString<List<WorkspaceProfile>>(raw) }.getOrDefault(defaultWorkspaces())
    }

    suspend fun saveWorkspaces(list: List<WorkspaceProfile>) {
        context.novaDataStore.edit { it[KEY_WORKSPACES] = json.encodeToString(list) }
    }

    val rdpProfilesFlow: Flow<List<RdpConnectionProfile>> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_RDP_PROFILES]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<RdpConnectionProfile>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveRdpProfiles(list: List<RdpConnectionProfile>) {
        context.novaDataStore.edit { it[KEY_RDP_PROFILES] = json.encodeToString(list) }
    }

    val calendarEventsFlow: Flow<List<CalendarEventItem>> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_CALENDAR_EVENTS]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<CalendarEventItem>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveCalendarEvents(list: List<CalendarEventItem>) {
        context.novaDataStore.edit { it[KEY_CALENDAR_EVENTS] = json.encodeToString(list) }
    }

    val bookmarksFlow: Flow<List<BookmarkItem>> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_BOOKMARKS]
        if (raw.isNullOrBlank()) defaultBookmarks()
        else runCatching { json.decodeFromString<List<BookmarkItem>>(raw) }.getOrDefault(defaultBookmarks())
    }

    suspend fun saveBookmarks(list: List<BookmarkItem>) {
        context.novaDataStore.edit { it[KEY_BOOKMARKS] = json.encodeToString(list) }
    }

    val recentFilesFlow: Flow<List<String>> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_RECENT_FILES]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun addRecentFile(path: String) {
        context.novaDataStore.edit { prefs ->
            val cur = prefs[KEY_RECENT_FILES]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            } ?: emptyList()
            val updated = (listOf(path) + cur.filterNot { it == path }).take(15)
            prefs[KEY_RECENT_FILES] = json.encodeToString(updated)
        }
    }

    val searchHistoryFlow: Flow<List<String>> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_SEARCH_HISTORY]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun addSearchHistory(query: String) {
        if (query.isBlank()) return
        context.novaDataStore.edit { prefs ->
            val cur = prefs[KEY_SEARCH_HISTORY]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            } ?: emptyList()
            val updated = (listOf(query.trim()) + cur.filterNot { it.equals(query.trim(), true) }).take(12)
            prefs[KEY_SEARCH_HISTORY] = json.encodeToString(updated)
        }
    }

    val usersFlow: Flow<List<LocalUserProfile>> = context.novaDataStore.data.map { prefs ->
        val raw = prefs[KEY_USERS]
        if (raw.isNullOrBlank()) defaultUsers()
        else runCatching { json.decodeFromString<List<LocalUserProfile>>(raw) }.getOrDefault(defaultUsers())
    }

    suspend fun saveUsers(users: List<LocalUserProfile>) {
        context.novaDataStore.edit { it[KEY_USERS] = json.encodeToString(users) }
    }

    val activeUserIdFlow: Flow<String> = context.novaDataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_USER_ID] ?: "admin_user"
    }

    suspend fun setActiveUserId(userId: String) {
        context.novaDataStore.edit { it[KEY_ACTIVE_USER_ID] = userId }
    }

    fun defaultDesktopItems(): List<DesktopItem> = listOf(
        DesktopItem("desk_explorer", "File Explorer", DesktopItemType.BUILTIN_APP, BuiltInAppId.FILE_EXPLORER.id, 0, 0),
        DesktopItem("desk_browser", "NovaBrowser", DesktopItemType.BUILTIN_APP, BuiltInAppId.BROWSER.id, 0, 1),
        DesktopItem("desk_notepad", "Notepad", DesktopItemType.BUILTIN_APP, BuiltInAppId.NOTEPAD.id, 0, 2),
        DesktopItem("desk_terminal", "Terminal", DesktopItemType.BUILTIN_APP, BuiltInAppId.TERMINAL.id, 0, 3),
        DesktopItem("desk_store", "NOVADESK Store", DesktopItemType.BUILTIN_APP, BuiltInAppId.STORE.id, 1, 0),
        DesktopItem("desk_winapps", "Windows Apps", DesktopItemType.BUILTIN_APP, BuiltInAppId.REMOTE_WINDOWS.id, 1, 1),
        DesktopItem("desk_taskmgr", "Task Manager", DesktopItemType.BUILTIN_APP, BuiltInAppId.TASK_MANAGER.id, 1, 2),
        DesktopItem("desk_settings", "Settings", DesktopItemType.BUILTIN_APP, BuiltInAppId.SETTINGS.id, 1, 3),
        DesktopItem("desk_folder_projects", "Projects", DesktopItemType.FOLDER, "Projects", 2, 0)
    )

    fun defaultWorkspaces(): List<WorkspaceProfile> = listOf(
        WorkspaceProfile(
            id = "study",
            name = "Study",
            description = "PDF Reader, Notepad, NovaBrowser & Calendar",
            appIds = listOf(BuiltInAppId.PDF_READER.id, BuiltInAppId.NOTEPAD.id, BuiltInAppId.BROWSER.id, BuiltInAppId.CALENDAR.id),
            isBuiltIn = true
        ),
        WorkspaceProfile(
            id = "work",
            name = "Work",
            description = "File Explorer, Text Studio, Browser & NovaShell",
            appIds = listOf(BuiltInAppId.FILE_EXPLORER.id, BuiltInAppId.TEXT_EDITOR.id, BuiltInAppId.BROWSER.id, BuiltInAppId.TERMINAL.id),
            isBuiltIn = true
        ),
        WorkspaceProfile(
            id = "entertainment",
            name = "Entertainment",
            description = "Media Player, Photos & NovaBrowser",
            appIds = listOf(BuiltInAppId.MEDIA_PLAYER.id, BuiltInAppId.IMAGE_VIEWER.id, BuiltInAppId.BROWSER.id),
            isBuiltIn = true
        )
    )

    fun defaultBookmarks(): List<BookmarkItem> = listOf(
        BookmarkItem("bm_1", "Wikipedia", "https://en.wikipedia.org"),
        BookmarkItem("bm_2", "GitHub", "https://github.com"),
        BookmarkItem("bm_3", "Android Developers", "https://developer.android.com"),
        BookmarkItem("bm_4", "F-Droid Open Source", "https://f-droid.org")
    )

    fun defaultUsers(): List<LocalUserProfile> = listOf(
        LocalUserProfile(id = "admin_user", username = "Nova User", avatarIndex = 0, hasPin = false, hasPassword = false, isGuest = false),
        LocalUserProfile(id = "guest_user", username = "Guest", avatarIndex = 1, hasPin = false, hasPassword = false, isGuest = true)
    )
}
