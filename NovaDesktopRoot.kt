package com.novadesk.app

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.novadesk.applications.*
import com.novadesk.browser.NovaBrowserApp
import com.novadesk.coremodel.*
import com.novadesk.coreui.NovaDeskTheme
import com.novadesk.desktopui.DesktopCanvas
import com.novadesk.explorer.FileExplorerApp
import com.novadesk.remotewindows.WindowsApplicationsApp
import com.novadesk.security.SecurityCenterApp
import com.novadesk.settings.NovaSettingsApp
import com.novadesk.startmenu.NovaGlobalSearchPanel
import com.novadesk.startmenu.NovaStartMenu
import com.novadesk.store.NovaStoreApp
import com.novadesk.taskbar.NovaTaskbar
import com.novadesk.updates.NovaUpdatesApp
import com.novadesk.users.NovaLockScreen
import com.novadesk.windowmanager.AltTabSwitcherOverlay
import com.novadesk.windowmanager.DesktopWindowFrame
import com.novadesk.workspaces.WorkspacesApp

@Composable
fun NovaDesktopRoot(viewModel: NovaDesktopViewModel) {
    val prefs by viewModel.preferences.collectAsState()
    val desktopItems by viewModel.desktopItems.collectAsState()
    val users by viewModel.users.collectAsState()
    val activeUserId by viewModel.activeUserId.collectAsState()
    val workspaces by viewModel.workspaces.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val calendarEvents by viewModel.calendarEvents.collectAsState()
    val rdpProfiles by viewModel.rdpProfiles.collectAsState()
    val recentFiles by viewModel.recentFiles.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()

    val activeUser = remember(users, activeUserId) {
        users.find { it.id == activeUserId } ?: users.first()
    }
    val context = LocalContext.current

    NovaDeskTheme(prefs = prefs) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            LaunchedEffect(maxWidth, maxHeight, prefs.taskbarHeightDp) {
                viewModel.windowManager.updateViewport(
                    widthDp = maxWidth.value,
                    heightDp = maxHeight.value,
                    taskbarDp = prefs.taskbarHeightDp
                )
            }

            DesktopCanvas(
                prefs = prefs,
                items = desktopItems,
                onUpdateItems = { viewModel.saveDesktopItems(it) },
                onLaunchItem = { viewModel.launchDesktopItem(it) },
                onOpenSettingsPersonalization = {
                    viewModel.openBuiltInApp(BuiltInAppId.SETTINGS.id, launchArg = "Personalization")
                },
                onOpenDesktopSettings = {
                    viewModel.openBuiltInApp(BuiltInAppId.SETTINGS.id, launchArg = "Display")
                },
                onDismissOverlays = { viewModel.closeOverlays() }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = prefs.taskbarHeightDp.dp)
            ) {
                val orderedWindows = viewModel.windowManager.windows.sortedBy { it.zIndex }
                orderedWindows.forEach { win ->
                    key(win.windowId) {
                        DesktopWindowFrame(
                            window = win,
                            manager = viewModel.windowManager
                        ) {
                            WindowAppRouter(
                                window = win,
                                viewModel = viewModel,
                                prefs = prefs,
                                users = users,
                                activeUser = activeUser,
                                workspaces = workspaces,
                                bookmarks = bookmarks,
                                calendarEvents = calendarEvents,
                                rdpProfiles = rdpProfiles
                            )
                        }
                    }
                }
            }

            if (viewModel.isStartMenuOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = (prefs.taskbarHeightDp + 8f).dp, start = 12.dp, end = 12.dp),
                    contentAlignment = if (prefs.taskbarAlignment == TaskbarAlignment.CENTER) Alignment.BottomCenter else Alignment.BottomStart
                ) {
                    NovaStartMenu(
                        prefs = prefs,
                        activeUser = activeUser,
                        recentFiles = recentFiles,
                        onLaunchBuiltIn = { appId, arg -> viewModel.openBuiltInApp(appId, launchArg = arg) },
                        onTogglePin = { appId -> viewModel.togglePinApp(appId) },
                        onLockEnvironment = { viewModel.lockDesktop() },
                        onRestartEnvironment = {
                            viewModel.windowManager.closeAllWindows()
                            viewModel.closeOverlays()
                            viewModel.pushNotification("NOVADESK workspace session restarted.")
                        },
                        onShutdownEnvironment = {
                            viewModel.closeOverlays()
                            viewModel.isPowerMenuOpen = true
                        },
                        onCloseMenu = { viewModel.isStartMenuOpen = false }
                    )
                }
            }

            if (viewModel.isSearchOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = (prefs.taskbarHeightDp + 8f).dp, start = 12.dp, end = 12.dp),
                    contentAlignment = if (prefs.taskbarAlignment == TaskbarAlignment.CENTER) Alignment.BottomCenter else Alignment.BottomStart
                ) {
                    NovaGlobalSearchPanel(
                        storageManager = viewModel.storageManager,
                        bookmarks = bookmarks,
                        searchHistory = searchHistory,
                        onRecordHistory = { viewModel.addSearchHistory(it) },
                        onLaunchBuiltIn = { appId, arg -> viewModel.openBuiltInApp(appId, launchArg = arg) },
                        onClose = { viewModel.isSearchOpen = false }
                    )
                }
            }

            AltTabSwitcherOverlay(manager = viewModel.windowManager)

            if (viewModel.isPowerMenuOpen) {
                AlertDialog(
                    onDismissRequest = { viewModel.isPowerMenuOpen = false },
                    title = { Text("NOVADESK Session & Power") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.lockDesktop() }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Lock, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Lock NOVADESK Session")
                            }
                            OutlinedButton(onClick = {
                                viewModel.isPowerMenuOpen = false
                                viewModel.openBuiltInApp(BuiltInAppId.WORKSPACES.id)
                            }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.SwitchAccount, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Switch Workspace / Profile")
                            }
                            OutlinedButton(onClick = {
                                viewModel.isPowerMenuOpen = false
                                (context as? Activity)?.finish()
                            }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.ExitToApp, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Exit NOVADESK to Android Launcher")
                            }
                            OutlinedButton(onClick = {
                                viewModel.isPowerMenuOpen = false
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.SettingsPower, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Open Android System Settings")
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.isPowerMenuOpen = false }) { Text("Cancel") }
                    }
                )
            }

            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                NovaTaskbar(
                    prefs = prefs,
                    windowManager = viewModel.windowManager,
                    workspaces = workspaces,
                    notifications = viewModel.notifications,
                    isStartMenuOpen = viewModel.isStartMenuOpen,
                    onToggleStartMenu = { viewModel.toggleStartMenu() },
                    onOpenSearch = { viewModel.toggleSearch() },
                    onTogglePinApp = { viewModel.togglePinApp(it) },
                    onToggleTheme = { dark -> viewModel.updatePreferences { it.copy(isDarkTheme = dark) } },
                    onSelectPowerMode = { mode -> viewModel.updatePreferences { it.copy(powerMode = mode) } },
                    onSelectWorkspace = { ws -> viewModel.activateWorkspace(ws) },
                    onClearNotifications = { viewModel.clearNotifications() },
                    onOpenSettings = { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS.id) }
                )
            }

            if (viewModel.isLocked) {
                NovaLockScreen(
                    users = users,
                    activeUser = activeUser,
                    vault = viewModel.secretVault,
                    onSelectUser = { user -> viewModel.switchActiveUser(user.id) },
                    onUnlocked = { viewModel.isLocked = false }
                )
            }
        }
    }
}

@Composable
private fun WindowAppRouter(
    window: DesktopWindow,
    viewModel: NovaDesktopViewModel,
    prefs: DesktopPreferences,
    users: List<LocalUserProfile>,
    activeUser: LocalUserProfile,
    workspaces: List<WorkspaceProfile>,
    bookmarks: List<BookmarkItem>,
    calendarEvents: List<CalendarEventItem>,
    rdpProfiles: List<RdpConnectionProfile>
) {
    when (window.appId) {
        BuiltInAppId.FILE_EXPLORER.id -> FileExplorerApp(
            storageManager = viewModel.storageManager,
            initialPath = window.launchArg,
            onOpenFileInApp = { appId, filePath ->
                viewModel.openBuiltInApp(appId, launchArg = filePath)
            }
        )
        BuiltInAppId.BROWSER.id -> NovaBrowserApp(
            initialUrl = window.launchArg,
            bookmarks = bookmarks,
            onSaveBookmarks = { viewModel.saveBookmarks(it) },
            onPinWebAppToDesktop = { title, url -> viewModel.pinWebAppToDesktop(title, url) },
            onQueueDownload = { url, filename ->
                viewModel.pushNotification("Download Requested: $filename ($url)")
                viewModel.openBuiltInApp(BuiltInAppId.DOWNLOADS.id)
            }
        )
        BuiltInAppId.SETTINGS.id -> NovaSettingsApp(
            prefs = prefs,
            onUpdatePrefs = { viewModel.updatePreferences(it) },
            users = users,
            activeUser = activeUser,
            onSaveUsers = { viewModel.saveUsers(it) },
            onSwitchUser = { u ->
                viewModel.switchActiveUser(u.id)
                viewModel.lockDesktop()
            },
            vault = viewModel.secretVault,
            initialSection = window.launchArg,
            onOpenBuiltInApp = { id -> viewModel.openBuiltInApp(id) }
        )
        BuiltInAppId.STORE.id -> NovaStoreApp(
            storageManager = viewModel.storageManager,
            onOpenInBrowser = { url -> viewModel.openBuiltInApp(BuiltInAppId.BROWSER.id, launchArg = url, titleOverride = "Web") },
            onPinWebApp = { title, url -> viewModel.pinWebAppToDesktop(title, url) }
        )
        BuiltInAppId.REMOTE_WINDOWS.id -> WindowsApplicationsApp(
            storageManager = viewModel.storageManager,
            profiles = rdpProfiles,
            onSaveProfiles = { viewModel.saveRdpProfiles(it) },
            onOpenWebAlternative = { url -> viewModel.openBuiltInApp(BuiltInAppId.BROWSER.id, launchArg = url, titleOverride = "Web App") }
        )
        BuiltInAppId.CALCULATOR.id -> CalculatorApp()
        BuiltInAppId.NOTEPAD.id -> NotepadAndEditorApp(
            storageManager = viewModel.storageManager,
            initialFilePath = window.launchArg,
            isCodeStudio = false
        )
        BuiltInAppId.TEXT_EDITOR.id -> NotepadAndEditorApp(
            storageManager = viewModel.storageManager,
            initialFilePath = window.launchArg,
            isCodeStudio = true
        )
        BuiltInAppId.CALENDAR.id -> CalendarApp(
            events = calendarEvents,
            onSaveEvents = { viewModel.saveCalendarEvents(it) }
        )
        BuiltInAppId.CLOCK.id -> ClockApp()
        BuiltInAppId.IMAGE_VIEWER.id -> ImageViewerApp(
            storageManager = viewModel.storageManager,
            initialPath = window.launchArg
        )
        BuiltInAppId.PDF_READER.id -> PdfReaderApp(
            storageManager = viewModel.storageManager,
            initialPath = window.launchArg
        )
        BuiltInAppId.TASK_MANAGER.id -> TaskManagerApp(
            openWindows = viewModel.windowManager.windows,
            onCloseWindow = { id -> viewModel.windowManager.closeWindow(id) }
        )
        BuiltInAppId.TERMINAL.id -> NovaTerminalApp(storageManager = viewModel.storageManager)
        BuiltInAppId.DOWNLOADS.id, BuiltInAppId.ARCHIVE_MANAGER.id -> DownloadsAndArchiveApp(
            storageManager = viewModel.storageManager,
            initialArchivePath = window.launchArg
        )
        BuiltInAppId.MEDIA_PLAYER.id -> MediaPlayerApp(initialPath = window.launchArg)
        BuiltInAppId.SECURITY_CENTER.id -> SecurityCenterApp(storageManager = viewModel.storageManager)
        BuiltInAppId.WORKSPACES.id -> WorkspacesApp(
            workspaces = workspaces,
            activeWorkspaceId = prefs.activeWorkspaceId,
            onSaveWorkspaces = { viewModel.saveWorkspaces(it) },
            onActivateWorkspace = { ws -> viewModel.activateWorkspace(ws) }
        )
        BuiltInAppId.UPDATES.id -> NovaUpdatesApp(
            currentVersionCode = 1,
            currentVersionName = "1.0.0-Ultimate",
            storageManager = viewModel.storageManager
        )
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Application ${window.title}")
        }
    }
}
