package com.tune.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.data.ProviderConfig
import com.tune.app.ui.TuneViewModel
import com.tune.app.ui.theme.Bg
import com.tune.app.ui.theme.Ink
import com.tune.app.ui.theme.Muted
import com.tune.app.ui.theme.Ok
import com.tune.app.ui.theme.SkyDeep

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersScreen(vm: TuneViewModel, onBack: () -> Unit, onGuide: () -> Unit) {
    val providers by vm.providers.collectAsStateWithLifecycle()
    val testing = remember { mutableStateMapOf<String, Boolean>() }
    val testResult = remember { mutableStateMapOf<String, String>() }
    val showKey = remember { mutableStateMapOf<String, Boolean>() }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text("AI Providers", color = Ink) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Ink) } },
                actions = { TextButton(onClick = onGuide) { Text("Guide", color = SkyDeep) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg)
            )
        }
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("Add your free API key. Tune runs on your key.", style = MaterialTheme.typography.bodyLarge, color = Muted)
                Spacer(Modifier.height(6.dp))
                Text("Your keys stay encrypted on your phone.", style = MaterialTheme.typography.bodySmall, color = Ok, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
            }
            itemsIndexed(providers, key = { _, p -> p.id }) { _, p ->
                ProviderCard(
                    provider = p,
                    testing = testing[p.id] == true,
                    testResult = testResult[p.id].orEmpty(),
                    showKey = showKey[p.id] == true,
                    onToggleShow = { showKey[p.id] = !(showKey[p.id] ?: false) },
                    onChange = { vm.updateProvider(it) },
                    onGetKey = { vm.openUrl(p.keyUrl) },
                    onTest = {
                        testing[p.id] = true
                        testResult[p.id] = "Testing connection..."
                        vm.testProvider(p) { ok, msg ->
                            testing[p.id] = false
                            testResult[p.id] = if (ok) "Connected: $msg" else msg
                        }
                    }
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ProviderCard(
    provider: ProviderConfig,
    testing: Boolean,
    testResult: String,
    showKey: Boolean,
    onToggleShow: () -> Unit,
    onChange: (ProviderConfig) -> Unit,
    onGetKey: () -> Unit,
    onTest: () -> Unit
) {
    var key by remember(provider.id) { mutableStateOf(provider.apiKey) }
    var model by remember(provider.id) { mutableStateOf(provider.model) }
    var baseUrl by remember(provider.id) { mutableStateOf(provider.baseUrl) }
    var accountId by remember(provider.id) { mutableStateOf(provider.accountId) }
    val connected = provider.enabled && provider.apiKey.isNotBlank()

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(provider.name, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Vision: Yes", style = MaterialTheme.typography.labelSmall, color = SkyDeep, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.padding(horizontal = 6.dp))
                        Text("• ${provider.freeLimit}", style = MaterialTheme.typography.labelSmall, color = Muted)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (connected) "Connected" else "Not connected", style = MaterialTheme.typography.labelSmall, color = if (connected) Ok else Muted)
                    Switch(checked = provider.enabled, onCheckedChange = { onChange(provider.copy(enabled = it, apiKey = key.trim(), model = model, baseUrl = baseUrl, accountId = accountId)) })
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it; onChange(provider.copy(baseUrl = it, apiKey = key.trim(), model = model, accountId = accountId)) }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (provider.id == "cloudflare") {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = accountId, onValueChange = { accountId = it; onChange(provider.copy(accountId = it, apiKey = key.trim(), model = model, baseUrl = baseUrl)) }, label = { Text("Account ID (Cloudflare)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = model, onValueChange = { model = it; onChange(provider.copy(model = it, apiKey = key.trim(), baseUrl = baseUrl, accountId = accountId)) }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = key, onValueChange = { key = it; onChange(provider.copy(apiKey = it.trim(), model = model, baseUrl = baseUrl, accountId = accountId)) },
                label = { Text("Paste your API key here") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { TextButton(onClick = onToggleShow) { Text(if (showKey) "Hide" else "Show") } }
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onGetKey) { Text("Get Free Key") }
                Button(onClick = onTest, enabled = !testing) { Text("Test Connection") }
                if (testing) CircularProgressIndicator(modifier = Modifier.height(20.dp))
            }
            if (testResult.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(testResult, style = MaterialTheme.typography.bodySmall, color = if (testResult.startsWith("Connected")) Ok else MaterialTheme.colorScheme.error)
            }
        }
    }
}
