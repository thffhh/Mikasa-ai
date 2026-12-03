package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.device.ScreenContextStore
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MikasaViewModel

@Composable
fun ScreenReaderAssistantScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val snapshot by ScreenContextStore.snapshot.collectAsStateWithLifecycle()

    CosmicBackdrop(accentColor = ElectricCyan) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader("Phone Assistant", "Screen understanding & user-approved device actions")

            GlassCard(accentColor = if (snapshot.connected) NeonEmerald else ElectricCyan) {
                Text("ACCESSIBILITY SCREEN READER", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (snapshot.connected) "Connected — screen text capture is active while this service is enabled."
                    else "Not connected. Enable Mikasa Accessibility in Android Settings to let it read visible screen text.",
                    color = if (snapshot.connected) NeonEmerald else TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Accessibility Settings")
                }
                Text(
                    "Android will show a system warning. Review it and enable the service yourself. You can disable it there at any time.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            GlassCard(accentColor = NeonEmerald) {
                Text("CURRENT SCREEN CONTEXT", color = NeonEmerald, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    snapshot.packageName.ifBlank { "No external app screen captured yet" },
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    snapshot.text.ifBlank { "Open another app after enabling Accessibility. Visible, non-password text will appear here." },
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            GlassCard(accentColor = MikasaCrimson) {
                Text("USER-INITIATED NAVIGATION", color = MikasaCrimson, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(8.dp))
                Text("These controls only run after you tap them. They do not automate purchases, messages, calls, or account actions.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { ScreenContextStore.goBack() }, modifier = Modifier.weight(1f), enabled = snapshot.connected) {
                        Text("Back")
                    }
                    OutlinedButton(onClick = { ScreenContextStore.scrollBackward() }, modifier = Modifier.weight(1f), enabled = snapshot.connected) {
                        Text("Scroll Up")
                    }
                    OutlinedButton(onClick = { ScreenContextStore.scrollForward() }, modifier = Modifier.weight(1f), enabled = snapshot.connected) {
                        Text("Scroll Down")
                    }
                }
            }

            Text(
                "Privacy: captured text is kept in temporary app memory only. This service does not save screenshots, read password fields, record audio, or upload screen contents. Some secure or protected screens cannot be read.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
