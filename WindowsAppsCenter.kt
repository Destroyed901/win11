package com.novadesk.remotewindows

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coremodel.RdpConnectionProfile
import com.novadesk.coreui.LocalNovaTokens
import java.io.File
import java.util.UUID

@Composable
fun WindowsApplicationsApp(
    storageManager: NovaStorageManager,
    profiles: List<RdpConnectionProfile>,
    onSaveProfiles: (List<RdpConnectionProfile>) -> Unit,
    onOpenWebAlternative: (String) -> Unit
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Remote Windows (RDP)") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Experimental Runtime (Wine/Box64)") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Windows Alternatives") })
        }
        Spacer(Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                var name by remember { mutableStateOf("Workstation PC") }
                var host by remember { mutableStateOf("") }
                var port by remember { mutableStateOf("3389") }
                var user by remember { mutableStateOf("") }

                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(
                        modifier = Modifier.weight(0.9f).clip(RoundedCornerShape(12.dp)).background(tokens.textPrimary.copy(alpha = 0.05f)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Add RDP Connection Profile", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("PC Hostname / IP Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("Port") }, singleLine = true, modifier = Modifier.weight(0.4f))
                            OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Windows Username") }, singleLine = true, modifier = Modifier.weight(0.6f))
                        }
                        Button(onClick = {
                            if (host.isNotBlank()) {
                                val prof = RdpConnectionProfile(
                                    id = UUID.randomUUID().toString(),
                                    name = name.ifBlank { host },
                                    host = host.trim(),
                                    port = port.toIntOrNull() ?: 3389,
                                    username = user.trim()
                                )
                                onSaveProfiles(profiles + prof)
                                host = ""
                            }
                        }) { Text("Save RDP Profile") }
                    }

                    Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Saved Windows Desktops (${profiles.size})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        if (statusMessage.isNotEmpty()) {
                            Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(profiles, key = { it.id }) { prof ->
                                Surface(shape = RoundedCornerShape(10.dp), color = tokens.textPrimary.copy(alpha = 0.06f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(prof.name, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                            Text("${prof.host}:${prof.port} (${prof.username.ifBlank { "Prompt user" }})", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(onClick = {
                                                // Generate standard .rdp file & attempt rdp:// URI intent
                                                val rdpFile = File(storageManager.documentsDir, "${prof.name.replace(" ", "_")}.rdp")
                                                rdpFile.writeText(
                                                    """
                                                    full address:s:${prof.host}:${prof.port}
                                                    username:s:${prof.username}
                                                    desktopwidth:i:1920
                                                    desktopheight:i:1200
                                                    session bpp:i:32
                                                    """.trimIndent()
                                                )
                                                val rdpUri = Uri.parse("rdp://full%20address=s:${prof.host}:${prof.port}&username=s:${prof.username}")
                                                val intent = Intent(Intent.ACTION_VIEW, rdpUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                val launched = runCatching { context.startActivity(intent); true }.getOrDefault(false)
                                                statusMessage = if (launched) "Launched RDP session for ${prof.host}"
                                                else "Saved ${rdpFile.name}. Install Microsoft Remote Desktop / aFreeRDP to handle rdp:// URIs."
                                            }) { Text("Connect") }
                                            IconButton(onClick = { onSaveProfiles(profiles.filterNot { it.id == prof.id }) }) {
                                                Icon(Icons.Rounded.Delete, null, tint = Color(0xFFEF4444))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
                val isArm64 = Build.SUPPORTED_64_BIT_ABIS.any { it.contains("arm64") }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Experimental Runtime Readiness (Wine / Box64 Architecture Bridge)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Text(
                        "NOVADESK does NOT bundle x86_64 Windows binary translation or fake .exe execution. " +
                        "This diagnostic verifies hardware readiness for external Box64 + Wine userspace runtimes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = tokens.textPrimary.copy(alpha = 0.06f)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Primary CPU ABI: $primaryAbi", color = tokens.textPrimary)
                            Text("ARM64 64-bit Support (Required for Box64): ${if (isArm64) "SUPPORTED" else "UNSUPPORTED"}", color = if (isArm64) Color(0xFF10B981) else Color(0xFFEF4444))
                            Text("Target SoC Profile: MediaTek Helio G88 (Cortex-A75/A55) + Mali-G52 MC2", color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
                            Text("Runtime Status: Modular hook prepared (/NOVADESK_FS/runtime_hooks). Direct .exe execution is disabled until a valid Wine/Box64 userspace container is linked.", color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            2 -> {
                val alternatives = listOf(
                    Triple("Microsoft Word / Excel / PowerPoint", "Collabora Office & Office Web", "https://www.office.com"),
                    Triple("Adobe Photoshop", "Photopea Web Studio", "https://www.photopea.com"),
                    Triple("Visual Studio Code", "VS Code for Web (vscode.dev)", "https://vscode.dev"),
                    Triple("Adobe Acrobat Pro", "Built-in NOVADESK PDF Reader", ""),
                    Triple("7-Zip / WinRAR", "Built-in NOVADESK Archive Manager", "")
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(alternatives) { (winApp, altName, url) ->
                        Surface(shape = RoundedCornerShape(10.dp), color = tokens.textPrimary.copy(alpha = 0.06f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("$winApp  →  $altName", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                    Text(if (url.isNotEmpty()) url else "Included natively in NOVADESK", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                                if (url.isNotEmpty()) {
                                    Button(onClick = { onOpenWebAlternative(url) }) { Text("Open Web App") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
