package com.novadesk.users

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.novadesk.coremodel.LocalUserProfile
import com.novadesk.coreui.FluentSurface
import com.novadesk.coreui.LocalNovaTokens
import com.novadesk.security.KeystoreSecretVault
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun NovaLockScreen(
    users: List<LocalUserProfile>,
    activeUser: LocalUserProfile,
    vault: KeystoreSecretVault,
    onSelectUser: (LocalUserProfile) -> Unit,
    onUnlocked: () -> Unit
) {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var credentialInput by remember(activeUser.id) { mutableStateOf("") }
    var errorMsg by remember(activeUser.id) { mutableStateOf("") }
    val requiresCredential = !activeUser.isGuest && vault.hasSecret(activeUser.id)

    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC090D16)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.width(420.dp)
        ) {
            Text(timeStr, fontSize = 56.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(dateStr, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.8f))

            Spacer(Modifier.height(16.dp))

            FluentSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = tokens.panelSurface
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(68.dp).clip(CircleShape).background(tokens.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(activeUser.username.take(1).uppercase(), fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text(activeUser.username, style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
                    if (activeUser.isGuest) {
                        Text("Guest Session (Sandboxed)", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }

                    if (requiresCredential) {
                        OutlinedTextField(
                            value = credentialInput,
                            onValueChange = { credentialInput = it; errorMsg = "" },
                            label = { Text("PIN or Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (errorMsg.isNotEmpty()) {
                        Text(errorMsg, color = Color(0xFFEF4444), style = MaterialTheme.typography.bodySmall)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            if (!requiresCredential || vault.verifyUserSecret(activeUser.id, credentialInput)) {
                                onUnlocked()
                            } else {
                                errorMsg = "Incorrect PIN or password"
                            }
                        }) {
                            Text("Sign In")
                        }

                        if (activeUser.biometricEnabled && context is FragmentActivity) {
                            OutlinedButton(onClick = {
                                val bm = BiometricManager.from(context)
                                if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS) {
                                    val prompt = BiometricPrompt(
                                        context,
                                        ContextCompat.getMainExecutor(context),
                                        object : BiometricPrompt.AuthenticationCallback() {
                                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                                onUnlocked()
                                            }
                                        }
                                    )
                                    val info = BiometricPrompt.PromptInfo.Builder()
                                        .setTitle("NOVADESK Unlock")
                                        .setSubtitle("Verify identity for ${activeUser.username}")
                                        .setNegativeButtonText("Cancel")
                                        .build()
                                    prompt.authenticate(info)
                                } else {
                                    errorMsg = "Biometric hardware unavailable on this device"
                                }
                            }) {
                                Icon(Icons.Rounded.Fingerprint, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Biometric")
                            }
                        }
                    }
                }
            }

            // Switch Local Profile Strip
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                users.forEach { user ->
                    FilterChip(
                        selected = user.id == activeUser.id,
                        onClick = { onSelectUser(user) },
                        label = { Text(user.username) }
                    )
                }
            }
        }
    }
}
