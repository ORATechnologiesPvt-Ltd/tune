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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.data.ProviderConfig
import com.tune.app.ui.TuneViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersScreen(vm: TuneViewModel, onBack: () -> Unit, onGuide: () -> Unit) {
    val providers by vm.providers.collectAsStateWithLifecycle()
    val testing = remember { mutableStateMapOf<String, Boolean>() }
    val testResult = remember { mutableStateMapOf<String, String>() }
    val showKey = remember { mutableStateMapOf<String, Boolean>() }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("AI Providers (BYOK)") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            actions = { TextButton(onClick = onGuide) { Text("Guide") } }
        )
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("Apni key daalo, enable karo, priority upar-neeche set karo. Limit aane par Tune next enabled provider par auto-switch karega.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text("Key sirf aapke phone me encrypted store hoti hai. Kabhi upload nahi hoti.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
            }
            itemsIndexed(providers, key = { _, p -> p.id }) { index, p ->
                ProviderCard(
                    index = index,
                    total = providers.size,
                    provider = p,
                    testing = testing[p.id] == true,
                    testResult = testResult[p.id].orEmpty(),
                    showKey = showKey[p.id] == true,
                    onToggleShow = { showKey[p.id] = !(showKey[p.id] ?: false) },
                    onChange = { vm.updateProvider(it) },
                    onMoveUp = { vm.moveProvider(index, index - 1) },
                    onMoveDown = { vm.moveProvider(index, index + 1) },
                    onTest = {
                        testing[p.id] = true
                        testResult[p.id] = "Testing..."
                        vm.testProvider(p) { ok, msg ->
                            testing[p.id] = false
                            testResult[p.id] = if (ok) "OK: $msg" else "Fail: $msg"
                        }
                    },
                    onFailoverTest = {
                        // simulate by testing current then telling user; actual failover happens in router
                        testing[p.id] = true
                        testResult[p.id] = "Simulating failover check..."
                        vm.testProvider(p.copy(apiKey = "invalid-test-key")) { _, msg ->
                            testing[p.id] = false
                            testResult[p.id] = "429/401 simulation result: $msg. Real failover auto-hoga jab ek provider fail karega aur next enabled hoga."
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
    index: Int, total: Int, provider: ProviderConfig,
    testing: Boolean, testResult: String, showKey: Boolean,
    onToggleShow: () -> Unit, onChange: (ProviderConfig) -> Unit,
    onMoveUp: () -> Unit, onMoveDown: () -> Unit, onTest: () -> Unit, onFailoverTest: () -> Unit
) {
    var key by remember(provider.id) { mutableStateOf(provider.apiKey) }
    var model by remember(provider.id) { mutableStateOf(provider.model) }
    var baseUrl by remember(provider.id) { mutableStateOf(provider.baseUrl) }

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(provider.name, fontWeight = FontWeight.Bold)
                    Text(provider.freeLimit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onMoveUp, enabled = index > 0) { Icon(Icons.Default.ArrowUpward, contentDescription = "Up") }
                IconButton(onClick = onMoveDown, enabled = index < total - 1) { Icon(Icons.Default.ArrowDownward, contentDescription = "Down") }
                Switch(checked = provider.enabled, onCheckedChange = { onChange(provider.copy(enabled = it, apiKey = key, model = model, baseUrl = baseUrl)) })
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it; onChange(provider.copy(baseUrl = it, apiKey = key, model = model)) }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = model, onValueChange = { model = it; onChange(provider.copy(model = it, apiKey = key, baseUrl = baseUrl)) }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = key, onValueChange = { key = it; onChange(provider.copy(apiKey = it, model = model, baseUrl = baseUrl)) },
                label = { Text("API Key (BYOK)") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { IconButton(onClick = onToggleShow) { Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility, null) } }
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onTest, enabled = !testing) { Text("Test") }
                OutlinedButton(onClick = onFailoverTest, enabled = !testing) { Text("Failover test") }
                if (testing) CircularProgressIndicator(modifier = Modifier.height(20.dp))
            }
            if (testResult.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(testResult, style = MaterialTheme.typography.bodySmall, color = if (testResult.startsWith("OK")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
        }
    }
}
