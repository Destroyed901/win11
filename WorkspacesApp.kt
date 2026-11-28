package com.novadesk.workspaces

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.novadesk.coremodel.BuiltInAppId
import com.novadesk.coremodel.WorkspaceProfile
import com.novadesk.coreui.LocalNovaTokens
import java.util.UUID

@Composable
fun WorkspacesApp(
    workspaces: List<WorkspaceProfile>,
    activeWorkspaceId: String,
    onSaveWorkspaces: (List<WorkspaceProfile>) -> Unit,
    onActivateWorkspace: (WorkspaceProfile) -> Unit
) {
    val tokens = LocalNovaTokens.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("NOVADESK Workspaces", style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
                Text("Switch curated multi-window environments for Study, Work, Entertainment, or custom workflows.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            Button(onClick = { showCreateDialog = true }) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("New Workspace")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(workspaces, key = { it.id }) { ws ->
                val isCurrent = ws.id == activeWorkspaceId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) tokens.accent.copy(alpha = 0.18f) else tokens.textPrimary.copy(alpha = 0.06f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(ws.name, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                if (isCurrent) {
                                    Spacer(Modifier.width(8.dp))
                                    Badge(containerColor = tokens.accent) { Text("Active", color = Color.White) }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(ws.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Apps: " + ws.appIds.joinToString(", ") { BuiltInAppId.fromId(it)?.title ?: it },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accent
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onActivateWorkspace(ws) }) {
                                Text("Launch Workspace")
                            }
                            if (!ws.isBuiltIn) {
                                IconButton(onClick = { onSaveWorkspaces(workspaces.filterNot { it.id == ws.id }) }) {
                                    Icon(Icons.Rounded.Delete, null, tint = Color(0xFFEF4444))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var selectedApps by remember { mutableStateOf(setOf(BuiltInAppId.BROWSER.id, BuiltInAppId.NOTEPAD.id)) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Custom Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Workspace Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                    Text("Select Apps to Open:", style = MaterialTheme.typography.labelMedium)
                    BuiltInAppId.entries.take(10).forEach { app ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = selectedApps.contains(app.id),
                                onCheckedChange = { ck ->
                                    selectedApps = if (ck) selectedApps + app.id else selectedApps - app.id
                                }
                            )
                            Text(app.title, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && selectedApps.isNotEmpty()) {
                        val profile = WorkspaceProfile(
                            id = "ws_${UUID.randomUUID()}",
                            name = name.trim(),
                            description = desc.ifBlank { "Custom user workspace" },
                            appIds = selectedApps.toList(),
                            isBuiltIn = false
                        )
                        onSaveWorkspaces(workspaces + profile)
                    }
                    showCreateDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }
}
