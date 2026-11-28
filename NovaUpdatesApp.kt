package com.novadesk.updates

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coreui.LocalNovaTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class NovaUpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val changelog: String,
    val apkUrl: String,
    val sha256: String
)

@Composable
fun NovaUpdatesApp(
    currentVersionCode: Int,
    currentVersionName: String,
    storageManager: NovaStorageManager
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var manifestUrl by remember { mutableStateOf("https://github.com/novadesk-project/novadesk/releases/latest/download/update.json") }
    var statusText by remember { mutableStateOf("You are running NOVADESK $currentVersionName (Build $currentVersionCode).") }
    var availableUpdate by remember { mutableStateOf<NovaUpdateManifest?>(null) }
    var backupCreated by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("NOVADESK System Updates", style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)

        Surface(shape = RoundedCornerShape(12.dp), color = tokens.textPrimary.copy(alpha = 0.06f)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Current Version: $currentVersionName (Code $currentVersionCode)", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                OutlinedTextField(
                    value = manifestUrl,
                    onValueChange = { manifestUrl = it },
                    label = { Text("HTTPS Update Manifest URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (!manifestUrl.startsWith("https://")) {
                            statusText = "Security Error: Update manifest must use HTTPS."
                            return@Button
                        }
                        scope.launch {
                            statusText = "Checking for updates..."
                            val fetched = withContext(Dispatchers.IO) {
                                runCatching {
                                    val conn = (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
                                        connectTimeout = 7000; readTimeout = 7000
                                    }
                                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                                    Json { ignoreUnknownKeys = true }.decodeFromString<NovaUpdateManifest>(text)
                                }.getOrNull()
                            }
                            if (fetched == null) {
                                statusText = "No remote release endpoint reachable. Running latest local build ($currentVersionName)."
                            } else if (fetched.versionCode > currentVersionCode) {
                                availableUpdate = fetched
                                statusText = "Update available: ${fetched.versionName}"
                            } else {
                                statusText = "NOVADESK is up to date ($currentVersionName)."
                            }
                        }
                    }) { Text("Check for Updates") }

                    OutlinedButton(onClick = {
                        val zip = storageManager.createEnvironmentBackup()
                        backupCreated = true
                        statusText = "Environment backed up to ${zip.name}"
                    }) { Text("Backup Before Update") }
                }
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
            }
        }

        availableUpdate?.let { upd ->
            Surface(shape = RoundedCornerShape(12.dp), color = tokens.accent.copy(alpha = 0.14f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Release Notes: ${upd.versionName}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Text(upd.changelog, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                    Button(onClick = {
                        scope.launch {
                            statusText = "Downloading update package..."
                            val apkFile = withContext(Dispatchers.IO) {
                                runCatching {
                                    val out = File(storageManager.downloadsDir, "NOVADESK_${upd.versionName}.apk")
                                    URL(upd.apkUrl).openStream().use { inp -> out.outputStream().use { inp.copyTo(it) } }
                                    out
                                }.getOrNull()
                            }
                            if (apkFile != null && apkFile.exists()) {
                                val sha = storageManager.computeSha256(apkFile)
                                if (sha.equals(upd.sha256, ignoreCase = true)) {
                                    installApk(context, apkFile)
                                } else {
                                    apkFile.delete()
                                    statusText = "Update aborted: SHA-256 verification failed."
                                }
                            } else {
                                statusText = "Failed to download update APK."
                            }
                        }
                    }) { Text("Download & Install via Android Installer") }
                }
            }
        }

        Surface(shape = RoundedCornerShape(12.dp), color = tokens.textPrimary.copy(alpha = 0.04f)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Changelog — NOVADESK 1.0.0-Ultimate", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                Text("• Multi-window Desktop Environment optimized for Lenovo Tab M11 (1920×1200, Helio G88, Mali-G52).", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                Text("• Snap Layouts (50/50, 70/30, 30/70, 4-quadrant), Alt+Tab switcher, and Bluetooth Mouse/Keyboard support.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                Text("• Full built-in suite: File Explorer (SAF), NovaBrowser, Terminal, PDF Reader, Media Player, Store, Security Center & RDP Profiles.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
        }
    }
}

private fun installApk(context: Context, apk: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
