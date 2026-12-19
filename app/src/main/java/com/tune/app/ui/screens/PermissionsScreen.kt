package com.tune.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tune.app.ui.theme.Bg
import com.tune.app.ui.theme.Ink
import com.tune.app.ui.theme.Muted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(onBack: () -> Unit, onOpenHome: () -> Unit) {
    val context = LocalContext.current
    val mic = remember { mutableStateOf(has(context, Manifest.permission.RECORD_AUDIO)) }
    val notif = remember { mutableStateOf(if (Build.VERSION.SDK_INT >= 33) has(context, Manifest.permission.POST_NOTIFICATIONS) else true) }
    val contacts = remember { mutableStateOf(has(context, Manifest.permission.READ_CONTACTS)) }
    val phone = remember { mutableStateOf(has(context, Manifest.permission.CALL_PHONE)) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { mic.value = it }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notif.value = it }
    val contactLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { contacts.value = it }
    val phoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { phone.value = it }

    Scaffold(containerColor = Bg, topBar = {
        TopAppBar(title = { Text("Permissions", color = Ink) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Ink) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg))
    }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(20.dp).verticalScroll(rememberScrollState())) {
            Text("Tune needs a few permissions to work well. Each one is explained below.", color = Muted)
            Spacer(Modifier.height(16.dp))

            PermCard("Microphone (required)", "So Tune can hear your voice commands.", if (mic.value) "Allowed" else "Allow") { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            if (Build.VERSION.SDK_INT >= 33) {
                PermCard("Notifications", "To show listening/working status.", if (notif.value) "Allowed" else "Allow") { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
            PermCard("Contacts (optional)", "So you can say things like \"Call Mom\".", if (contacts.value) "Allowed" else "Allow") { contactLauncher.launch(Manifest.permission.READ_CONTACTS) }
            PermCard("Phone (optional)", "For direct calling. If not allowed, Tune opens the dialer.", if (phone.value) "Allowed" else "Allow") { phoneLauncher.launch(Manifest.permission.CALL_PHONE) }
            PermCard("Display over other apps (optional)", "For the floating pad when Tune is minimised.", "Open settings") {
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PermCard("Accessibility (required for agent)", "Turn on Tune Controls so Tune can see the screen and tap/swipe/type for you. If the toggle is greyed out: App info > three dots > Allow restricted settings, then come back.", "Open Accessibility Settings") {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PermCard("Battery optimisation (optional)", "Helps Tune stay responsive in the background.", "Open settings") {
                try { context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (_: Exception) { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }

            Spacer(Modifier.height(20.dp))
            Button(onClick = onOpenHome, modifier = Modifier.fillMaxWidth().height(56.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)) { Text("Continue") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(52.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)) { Text("Back") }
        }
    }
}

@Composable
private fun PermCard(title: String, body: String, button: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = Color.White), shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = Muted)
            Spacer(Modifier.height(10.dp))
            Row { OutlinedButton(onClick = onClick) { Text(button) } }
        }
    }
}

private fun has(context: Context, perm: String): Boolean =
    ContextCompat.checkSelfPermission(context, perm) == android.content.pm.PackageManager.PERMISSION_GRANTED
