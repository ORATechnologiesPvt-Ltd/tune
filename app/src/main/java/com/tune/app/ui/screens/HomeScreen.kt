package com.tune.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.data.ActionStatus
import com.tune.app.data.ChatMessage
import com.tune.app.data.OrbState
import com.tune.app.service.FloatingPadService
import com.tune.app.service.VoiceService
import com.tune.app.ui.TuneViewModel
import com.tune.app.ui.theme.Muted
import com.tune.app.ui.theme.Teal
import com.tune.app.ui.theme.TealDark
import com.tune.app.ui.theme.TealSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: TuneViewModel, onOpenSettings: () -> Unit, onOpenPermissions: () -> Unit, onOpenLog: () -> Unit) {
    val context = LocalContext.current
    val messages by vm.messages.collectAsStateWithLifecycle()
    val orb by vm.orbState.collectAsStateWithLifecycle()
    val partial by vm.partialTranscript.collectAsStateWithLifecycle()
    val listening by vm.isListening.collectAsStateWithLifecycle()
    val status by vm.statusLine.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var typed by remember { mutableStateOf("") }
    var showType by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(settings.floatingPadEnabled) {
        if (settings.floatingPadEnabled) FloatingPadService.start(context) else FloatingPadService.stop(context)
    }
    LaunchedEffect(Unit) {
        VoiceService.start(context)
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(Color(0xFF3BB273), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text("Tune", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Text(status, style = MaterialTheme.typography.labelSmall, color = Muted)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenLog) { Icon(Icons.Default.History, contentDescription = "Log") }
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp)
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
                Orb(orbState = orb, listening = listening, onTap = { vm.onMicPressed() })
            }
            Text(
                text = when (orb) {
                    OrbState.LISTENING -> "Sun raha hoon…"
                    OrbState.THINKING -> "Soch raha hoon…"
                    OrbState.WORKING -> "Kaam kar raha hoon…"
                    OrbState.DONE -> "Ho gaya"
                    OrbState.ERROR -> "Dobara try karo"
                    OrbState.IDLE -> "Bolo, main sun raha hoon…"
                },
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = Muted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (partial.isNotBlank()) "\"$partial\"" else "Hindi · Hinglish · English",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.height(14.dp))
            Text("QUICK ACTIONS", style = MaterialTheme.typography.labelSmall, color = Muted, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(8.dp))
            QuickActionsRow(onAction = { vm.submitText(it) })

            Spacer(Modifier.height(14.dp))
            LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(messages.takeLast(30), key = { it.id }) { msg -> ChatBubble(msg) }
            }

            if (showType) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    placeholder = { Text("Type a command…") },
                    shape = RoundedCornerShape(18.dp),
                    singleLine = true
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showType = !showType }, modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))) {
                    Icon(Icons.Default.Keyboard, contentDescription = "Type", tint = Muted)
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f).height(48.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)).clickable { showType = true }.padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    Text(if (typed.isBlank()) "Type a command…" else typed, color = Muted, maxLines = 1)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(64.dp).background(Teal, CircleShape).clickable {
                        if (typed.isNotBlank()) { vm.submitText(typed); typed = ""; showType = false } else vm.onMicPressed()
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (listening && typed.isBlank()) Icons.Default.Stop else Icons.Default.Mic, contentDescription = "Mic", tint = Color.White)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun Orb(orbState: OrbState, listening: Boolean, onTap: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "orb")
    val pulse by infinite.animateFloat(
        initialValue = 1f, targetValue = if (listening || orbState == OrbState.THINKING || orbState == OrbState.WORKING) 1.08f else 1.02f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse), label = "pulse"
    )
    val ring = when (orbState) {
        OrbState.LISTENING -> Color(0xFF4DB6AC)
        OrbState.THINKING -> Color(0xFF80CBC4)
        OrbState.WORKING -> Color(0xFF26A69A)
        OrbState.ERROR -> Color(0xFFEF9A9A)
        OrbState.DONE -> Color(0xFFA5D6A7)
        else -> Color(0xFFBFE3DD)
    }
    Box(Modifier.size(190.dp).scale(pulse), contentAlignment = Alignment.Center) {
        Box(Modifier.size(190.dp).background(ring.copy(alpha = 0.18f), CircleShape))
        Box(Modifier.size(150.dp).background(ring.copy(alpha = 0.20f), CircleShape))
        Box(
            Modifier.size(122.dp).background(
                Brush.radialGradient(listOf(Color(0xFF5FC9BE), Teal, TealDark)),
                CircleShape
            ).clickable { onTap() },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row { Box(Modifier.size(8.dp).background(Color(0xFFE9FFFC), CircleShape)); Spacer(Modifier.width(18.dp)); Box(Modifier.size(8.dp).background(Color(0xFFE9FFFC), CircleShape)) }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.width(18.dp).height(8.dp).background(Color.Transparent).border(2.dp, Color(0xFFE9FFFC), RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)))
            }
        }
    }
}

@Composable
private fun QuickActionsRow(onAction: (String) -> Unit) {
    val items = listOf(
        "📞 Call" to "Maa ko call karo",
        "💬 WhatsApp" to "WhatsApp kholo",
        "⏰ Alarm" to "Subah 6 baje alarm lagao",
        "⚡ WiFi" to "WiFi on karo"
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, cmd) ->
            Box(
                Modifier.weight(1f).background(TealSoft, RoundedCornerShape(14.dp)).clickable { onAction(cmd) }.padding(vertical = 12.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) { Text(label, fontSize = 12.sp, color = TealDark, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessage) {
    val isUser = msg.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Card(
            colors = CardDefaults.cardColors(containerColor = if (isUser) TealSoft else MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(msg.text, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                val label = when (msg.status) {
                    ActionStatus.SUCCESS -> "Done"
                    ActionStatus.FAILED -> "Failed"
                    ActionStatus.NEEDS_CONFIRM -> "Confirmation"
                    ActionStatus.CANCELLED -> "Cancelled"
                    ActionStatus.INFO -> ""
                }
                if (label.isNotBlank()) Text(label, color = Muted, fontSize = 11.sp)
            }
        }
    }
}
