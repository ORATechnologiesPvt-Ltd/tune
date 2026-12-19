package com.tune.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.ui.TuneViewModel
import com.tune.app.ui.theme.Bg
import com.tune.app.ui.theme.Ink
import com.tune.app.ui.theme.Muted
import com.tune.app.ui.theme.SkyDeep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionLogScreen(vm: TuneViewModel, onBack: () -> Unit) {
    val logs by vm.logs.collectAsStateWithLifecycle()
    val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    Scaffold(containerColor = Bg, topBar = {
        TopAppBar(title = { Text("Action log", color = Ink) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Ink) } }, actions = {
            TextButton(onClick = { vm.clearLogs() }) { Text("Clear", color = SkyDeep) }
        }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg))
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Spacer(Modifier.height(4.dp)); Text("Everything Tune did or tried appears here.", color = Muted); Spacer(Modifier.height(6.dp)) }
            if (logs.isEmpty()) { item { Text("No actions yet.", style = MaterialTheme.typography.bodyMedium, color = Ink) } }
            items(logs, key = { it.id }) { log ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(log.action, fontWeight = FontWeight.SemiBold, color = Ink)
                        Spacer(Modifier.height(2.dp))
                        Text(log.command, style = MaterialTheme.typography.bodySmall, color = Ink)
                        Spacer(Modifier.height(4.dp))
                        Text(log.result, style = MaterialTheme.typography.bodySmall, color = Muted)
                        Spacer(Modifier.height(4.dp))
                        Text("${log.status} • ${fmt.format(Date(log.timeMs))}", style = MaterialTheme.typography.labelSmall, color = SkyDeep)
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
