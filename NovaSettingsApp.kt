package com.novadesk.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.novadesk.coremodel.*
import com.novadesk.coreui.LocalNovaTokens
import com.novadesk.security.KeystoreSecretVault
import java.util.UUID

private val SETTINGS_SECTIONS = listOf(
    "System", "Personalization", "Applications", "Accounts",
    "Network", "Bluetooth", "Display", "Sound",
    "Storage", "Battery", "Security", "Privacy",
    "Updates", "Language", "Date and Time", "Accessibility"
)

@Composable
fun NovaSettingsApp(
    prefs: DesktopPreferences,
    onUpdatePrefs: ((DesktopPreferences) -> DesktopPreferences) -> Unit,
    users: List<LocalUserProfile>,
    activeUser: LocalUserProfile,
    onSaveUsers: (List<LocalUserProfile>) -> Unit,
    onSwitchUser: (LocalUserProfile) -> Unit,
    vault: KeystoreSecretVault,
    initialSection: String? = null,
    onOpenBuiltInApp: (String) -> Unit
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var selectedSection by remember {
        mutableStateOf(
            SETTINGS_SECTIONS.find { it.equals(initialSection, ignoreCase = true) } ?: "Personalization"
        )
    }

    Row(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .width(205.dp)
                .fillMaxHeight()
                .background(tokens.titleBarSurface.copy(alpha = 0.6f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(SETTINGS_SECTIONS) { sec ->
                val active = selectedSection == sec
                Text(
                    text = sec,
                    color = if (active) Color.White else tokens.textPrimary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) tokens.accent else Color.Transparent)
                        .clickable { selectedSection = sec }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        VerticalDivider(color = tokens.borderSubtle)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(selectedSection, style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            }

            when (selectedSection) {
                "Personalization" -> {
                    item {
                        SettingGroup("Theme & Accent") {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Switch(checked = prefs.isDarkTheme, onCheckedChange = { onUpdatePrefs { p -> p.copy(isDarkTheme = it) } })
                                Text(if (prefs.isDarkTheme) "Dark Mode" else "Light Mode", color = tokens.textPrimary)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AccentColorOption.entries.forEach { opt ->
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(opt.hex))
                                            .clickable { onUpdatePrefs { p -> p.copy(accentColor = opt) } }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingGroup("Wallpaper") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WallpaperPreset.entries.forEach { wp ->
                                    FilterChip(
                                        selected = prefs.wallpaper == wp,
                                        onClick = { onUpdatePrefs { p -> p.copy(wallpaper = wp) } },
                                        label = { Text(wp.title, style = MaterialTheme.typography.bodySmall) }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingGroup("Mali-G52 GPU & Transparency Tuning") {
                            Text("Panel Opacity: ${(prefs.panelOpacity * 100).toInt()}%", color = tokens.textPrimary)
                            Slider(
                                value = prefs.panelOpacity,
                                onValueChange = { onUpdatePrefs { p -> p.copy(panelOpacity = it) } },
                                valueRange = 0.65f..0.98f
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(checked = prefs.enableBlurEffects, onCheckedChange = { onUpdatePrefs { p -> p.copy(enableBlurEffects = it) } })
                                Spacer(Modifier.width(8.dp))
                                Text("Enable Elevation & Glass Effects", color = tokens.textPrimary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(checked = prefs.enableAnimations, onCheckedChange = { onUpdatePrefs { p -> p.copy(enableAnimations = it) } })
                                Spacer(Modifier.width(8.dp))
                                Text("Enable Smooth Window Transitions", color = tokens.textPrimary)
                            }
                        }
                    }
                    item {
                        SettingGroup("Desktop Icons & Taskbar") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconSizePreset.entries.forEach { sz ->
                                    FilterChip(
                                        selected = prefs.desktopIconSize == sz,
                                        onClick = { onUpdatePrefs { p -> p.copy(desktopIconSize = sz) } },
                                        label = { Text("Icons: ${sz.label}") }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TaskbarAlignment.entries.forEach { align ->
                                    FilterChip(
                                        selected = prefs.taskbarAlignment == align,
                                        onClick = { onUpdatePrefs { p -> p.copy(taskbarAlignment = align) } },
                                        label = { Text("Taskbar: ${align.name}") }
                                    )
                                }
                            }
                        }
                    }
                }

                "Accounts" -> {
                    item {
                        var newUsername by remember { mutableStateOf("") }
                        var newPin by remember { mutableStateOf("") }
                        SettingGroup("Local NOVADESK Profiles (Android Keystore Protected)") {
                            Text("Note: Local NOVADESK profiles are isolated inside this app and separate from Android system users.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            users.forEach { u ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${u.username} ${if (u.id == activeUser.id) "(Active)" else ""}", color = tokens.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (u.id != activeUser.id) {
                                            OutlinedButton(onClick = { onSwitchUser(u) }) { Text("Switch") }
                                        }
                                        if (!u.isGuest && users.size > 2) {
                                            TextButton(onClick = { onSaveUsers(users.filterNot { it.id == u.id }) }) {
                                                Text("Remove", color = Color(0xFFEF4444))
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                            OutlinedTextField(value = newUsername, onValueChange = { newUsername = it }, label = { Text("New Local Username") }, singleLine = true)
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { newPin = it },
                                label = { Text("Optional PIN / Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true
                            )
                            Button(onClick = {
                                if (newUsername.isNotBlank()) {
                                    val id = "user_${UUID.randomUUID()}"
                                    if (newPin.isNotBlank()) vault.setUserSecret(id, newPin)
                                    val created = LocalUserProfile(id = id, username = newUsername.trim(), hasPin = newPin.isNotBlank())
                                    onSaveUsers(users + created)
                                    newUsername = ""; newPin = ""
                                }
                            }) { Text("Create Local Profile") }
                        }
                    }
                }

                "System", "Battery" -> {
                    item {
                        SettingGroup("Hardware & Power Modes (Lenovo Tab M11 Optimized)") {
                            Text("Device: ${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE}", color = tokens.textPrimary)
                            PowerMode.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onUpdatePrefs { it.copy(powerMode = mode) } }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = prefs.powerMode == mode, onClick = { onUpdatePrefs { it.copy(powerMode = mode) } })
                                    Column {
                                        Text(mode.displayName, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                        Text(mode.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                    }
                                }
                            }
                            Button(onClick = {
                                context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }) { Text("Open Android Battery Settings") }
                        }
                    }
                }

                "Security", "Privacy" -> {
                    item {
                        SettingGroup("Security & Privacy Controls") {
                            Text("All credentials are hashed and stored via Android Keystore.", color = tokens.textPrimary)
                            Button(onClick = { onOpenBuiltInApp(BuiltInAppId.SECURITY_CENTER.id) }) {
                                Text("Launch NOVADESK Security Center")
                            }
                            OutlinedButton(onClick = {
                                context.startActivity(Intent(Settings.ACTION_PRIVACY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }) { Text("Open Android Privacy Settings") }
                        }
                    }
                }

                "Updates" -> {
                    item {
                        SettingGroup("NOVADESK Version & Updates") {
                            Text("Installed Build: NOVADESK Ultimate 1.0.0 (ARM64)", color = tokens.textPrimary)
                            Button(onClick = { onOpenBuiltInApp(BuiltInAppId.UPDATES.id) }) {
                                Text("Check for NOVADESK Updates")
                            }
                        }
                    }
                }

                else -> {
                    item {
                        val androidAction = when (selectedSection) {
                            "Network" -> Settings.ACTION_WIFI_SETTINGS
                            "Bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
                            "Display" -> Settings.ACTION_DISPLAY_SETTINGS
                            "Sound" -> Settings.ACTION_SOUND_SETTINGS
                            "Storage" -> Settings.ACTION_INTERNAL_STORAGE_SETTINGS
                            "Applications" -> Settings.ACTION_APPLICATION_SETTINGS
                            "Language" -> Settings.ACTION_LOCALE_SETTINGS
                            "Date and Time" -> Settings.ACTION_DATE_SETTINGS
                            "Accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
                            else -> Settings.ACTION_SETTINGS
                        }
                        SettingGroup("$selectedSection Bridge") {
                            Text("NOVADESK respects Android permissions and delegates hardware configuration to Android System Settings.", color = tokens.textSecondary)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = {
                                runCatching {
                                    context.startActivity(Intent(androidAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }) {
                                Icon(Icons.Rounded.OpenInNew, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Open Android $selectedSection Settings")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    val tokens = LocalNovaTokens.current
    Surface(shape = RoundedCornerShape(12.dp), color = tokens.textPrimary.copy(alpha = 0.05f), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            content()
        }
    }
}
