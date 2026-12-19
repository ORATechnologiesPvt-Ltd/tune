package com.tune.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.ui.TuneViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: TuneViewModel, onBack: () -> Unit, onProviders: () -> Unit, onGuide: () -> Unit, onLog: () -> Unit, onPermissions: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(20.dp).verticalScroll(rememberScrollState())) {
            Section("AI & Brain")
            NavCard("AI Providers (BYOK)", "Free keys add karo, failover priority set karo") { onProviders() }
            NavCard("API Key Guide", "Har provider ki key kaise banaye — step by step") { onGuide() }

            Section("Voice & behaviour")
            ToggleCard("Dark mode", "Muse calm dark theme", s.darkMode) { vm.updateSettings(s.copy(darkMode = it)) }
            ToggleCard("Floating pad", "Minimise par floating orb dikhana", s.floatingPadEnabled) { vm.updateSettings(s.copy(floatingPadEnabled = it)) }
            ToggleCard("Auto-listen after wake", "Wake/screen-on ke baad mic auto start", s.autoListenAfterWake) { vm.updateSettings(s.copy(autoListenAfterWake = it)) }
            ToggleCard("Wake word (best effort)", "Wake phrase support (device dependent)", s.wakeWordEnabled) { vm.updateSettings(s.copy(wakeWordEnabled = it)) }
            ToggleCard("Screen-off wake (best effort)", "Screen off se wake flow (device dependent)", s.screenOffWakeEnabled) { vm.updateSettings(s.copy(screenOffWakeEnabled = it)) }

            Section("Safety confirmations")
            ToggleCard("Confirm calls", "Call lagane se pehle confirm", s.confirmCalls) { vm.updateSettings(s.copy(confirmCalls = it)) }
            ToggleCard("Confirm messages", "Message bhejne se pehle confirm", s.confirmMessages) { vm.updateSettings(s.copy(confirmMessages = it)) }
            ToggleCard("Confirm payments", "UPI open karne se pehle confirm", s.confirmPayments) { vm.updateSettings(s.copy(confirmPayments = it)) }

            Section("App")
            NavCard("Permissions", "Mic, overlay, battery, contacts") { onPermissions() }
            NavCard("Action log", "Tune ne kya kiya — sab dikhega") { onLog() }
            Spacer(Modifier.height(8.dp))
            Text("Tune v1.0.0 • Local-first • No keys hardcoded", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable private fun Section(title: String) {
    Spacer(Modifier.height(8.dp))
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
}
@Composable private fun NavCard(title: String, body: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onClick() }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp)) { Text(title, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(2.dp)); Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
@Composable private fun ToggleCard(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(2.dp)); Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
