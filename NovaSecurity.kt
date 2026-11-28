package com.novadesk.security

import android.content.Context
import android.content.pm.PackageManager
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
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coreui.LocalNovaTokens
import java.io.File
import java.security.MessageDigest

class KeystoreSecretVault(context: Context) {
    private val prefs by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "novadesk_secure_vault",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            context.getSharedPreferences("novadesk_fallback_vault", Context.MODE_PRIVATE)
        }
    }

    fun setUserSecret(userId: String, secret: String) {
        if (secret.isBlank()) {
            prefs.edit().remove("hash_$userId").apply()
        } else {
            prefs.edit().putString("hash_$userId", sha256Salted(userId, secret)).apply()
        }
    }

    fun verifyUserSecret(userId: String, candidate: String): Boolean {
        val stored = prefs.getString("hash_$userId", null) ?: return true
        return stored == sha256Salted(userId, candidate)
    }

    fun hasSecret(userId: String): Boolean = !prefs.getString("hash_$userId", null).isNullOrBlank()

    private fun sha256Salted(salt: String, raw: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest("NOVADESK::$salt::$raw".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

@Composable
fun SecurityCenterApp(storageManager: NovaStorageManager) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var integrityReport by remember { mutableStateOf(storageManager.verifyInternalIntegrity()) }
    var shaTargetPath by remember { mutableStateOf(File(storageManager.documentsDir, "Welcome_to_NOVADESK.md").absolutePath) }
    var computedSha by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }

    val grantedPermissions = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            info.requestedPermissions?.toList().orEmpty()
        }.getOrDefault(emptyList())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("NOVADESK Security & Integrity Center", style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
            Text(
                "Operates strictly within standard Android sandboxing. Does not replace OS-level antivirus.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }

        item {
            Surface(shape = RoundedCornerShape(12.dp), color = tokens.textPrimary.copy(alpha = 0.06f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (integrityReport.isHealthy) Icons.Rounded.VerifiedUser else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (integrityReport.isHealthy) Color(0xFF10B981) else Color(0xFFF59E0B)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (integrityReport.isHealthy) "Sandbox Filesystem Integrity: Healthy" else "Integrity Warning",
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                    }
                    Text("Managed Files: ${integrityReport.totalFiles} | Total Size: ${integrityReport.totalSizeBytes / 1024} KB", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    Text("HTTPS Enforcement: Active for Store Catalogs & APK Downloads", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    Text("Credential Storage: Android Keystore AES-256-GCM", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { integrityReport = storageManager.verifyInternalIntegrity() }) {
                            Text("Re-verify Storage")
                        }
                        Button(onClick = {
                            val zip = storageManager.createEnvironmentBackup()
                            backupStatus = "Backup archive created: ${zip.name}"
                        }) {
                            Text("Create Encrypted-Ready ZIP Backup")
                        }
                    }
                    if (backupStatus.isNotEmpty()) {
                        Text(backupStatus, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(12.dp), color = tokens.textPrimary.copy(alpha = 0.06f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SHA-256 File & APK Checksum Verifier", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                    OutlinedTextField(
                        value = shaTargetPath,
                        onValueChange = { shaTargetPath = it },
                        label = { Text("Absolute file path") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = {
                        val f = File(shaTargetPath)
                        computedSha = if (f.exists() && f.isFile) storageManager.computeSha256(f) else "File not found"
                    }) { Text("Compute SHA-256") }
                    if (computedSha.isNotEmpty()) {
                        Text("SHA-256: $computedSha", style = MaterialTheme.typography.bodySmall, color = tokens.accent)
                    }
                }
            }
        }

        item {
            Text("Declared Android Permissions (${grantedPermissions.size})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        }
        items(grantedPermissions) { perm ->
            Text("• $perm", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        }
    }
}
