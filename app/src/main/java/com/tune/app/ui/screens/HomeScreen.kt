package com.tune.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.data.AvatarId
import com.tune.app.data.OrbState
import com.tune.app.service.FloatingPadService
import com.tune.app.service.VoiceService
import com.tune.app.ui.TuneViewModel
import com.tune.app.ui.theme.Bg
import com.tune.app.ui.theme.Ink
import com.tune.app.ui.theme.Muted
import com.tune.app.ui.theme.Sky
import com.tune.app.ui.theme.SkyDeep
import com.tune.app.ui.theme.SkyLight
import com.tune.app.ui.theme.SkySoft

@Composable
fun HomeScreen(
    vm: TuneViewModel,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenProviders: () -> Unit = onOpenSettings,
    onOpenAvatar: () -> Unit = onOpenSettings,
    onReplaySetup: () -> Unit = onOpenPermissions,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val orb by vm.orbState.collectAsStateWithLifecycle()
    val listening by vm.isListening.collectAsStateWithLifecycle()
    val status by vm.statusLine.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val lastMsg by vm.messages.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }
    val avatar = AvatarId.fromId(settings.avatarId)

    LaunchedEffect(settings.floatingPadEnabled) {
        if (settings.floatingPadEnabled) FloatingPadService.start(context) else FloatingPadService.stop(context)
    }
    LaunchedEffect(Unit) { VoiceService.start(context) }

    Scaffold(containerColor = Bg) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).background(Bg)) {
            // top-right 3-dot menu
            Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 6.dp)) {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = Ink)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = Color.White) {
                    DropdownMenuItem(text = { Text("Add Widget to Home", color = Ink) }, onClick = { menuOpen = false; vm.addWidgetRequest(context) })
                    DropdownMenuItem(text = { Text("AI Providers", color = Ink) }, onClick = { menuOpen = false; onOpenProviders() })
                    DropdownMenuItem(text = { Text("Choose Avatar", color = Ink) }, onClick = { menuOpen = false; onOpenAvatar() })
                    DropdownMenuItem(text = { Text("Replay setup", color = Ink) }, onClick = { menuOpen = false; onReplaySetup() })
                    DropdownMenuItem(text = { Text("Sign out", color = Ink) }, onClick = { menuOpen = false; onSignOut() })
                }
            }

            // Center content
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val active = orb == OrbState.LISTENING || orb == OrbState.THINKING || orb == OrbState.WORKING
                StartCircle(
                    active = active,
                    avatar = avatar,
                    onTap = { vm.onMicPressed() }
                )
                Spacer(Modifier.height(28.dp))
                Text(
                    text = "Tune",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Ink,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (orb) {
                        OrbState.LISTENING -> "Listening..."
                        OrbState.THINKING -> "Thinking..."
                        OrbState.WORKING -> "Working..."
                        OrbState.ERROR -> "Something went wrong. Tap to try again."
                        OrbState.DONE -> "Done. Tap to start again."
                        OrbState.IDLE -> "Tap Start and say what you need."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 40.dp)
                )
            }

            // Active session pill (Dynamic Island style) when running
            if (orb == OrbState.LISTENING || orb == OrbState.THINKING || orb == OrbState.WORKING) {
                SessionPill(
                    orb = orb,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp),
                    onStop = { vm.stopSession() }
                )
            }

            // Floating avatar hint bubble
            val last = lastMsg.lastOrNull { it.role == "assistant" }?.text ?: "How can I help?"
            Column(Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 54.dp), horizontalAlignment = Alignment.End) {
                Box(Modifier.background(Color.White, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(last.take(42), color = Ink, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.size(52.dp).clip(CircleShape).background(SkySoft), contentAlignment = Alignment.Center) {
                    Text(avatar.emoji, fontSize = 24.sp)
                }
            }

            // Footer
            Text(
                text = "Made by ORA Technologies",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9A9A9A),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StartCircle(active: Boolean, avatar: AvatarId, onTap: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "breath")
    val breath by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (active) 1.06f else 1.025f,
        animationSpec = infiniteRepeatable(tween(if (active) 900 else 1800), RepeatMode.Reverse),
        label = "breath"
    )
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "press"
    )

    Box(
        modifier = Modifier
            .size(280.dp)
            .scale(breath * pressScale)
            .shadow(24.dp, CircleShape, ambientColor = SkyLight, spotColor = Sky)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(SkyLight, Sky, SkyDeep)))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onTap() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Avatar placeholder (cute cat default). Real art can replace this drawable later.
            Box(
                Modifier.size(120.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = avatar.emoji, fontSize = 64.sp)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Start",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
private fun SessionPill(orb: OrbState, modifier: Modifier = Modifier, onStop: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "wave")
    val bars = List(5) { i ->
        infinite.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(420, delayMillis = i * 90), RepeatMode.Reverse),
            label = "b$i"
        )
    }
    Row(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(28.dp))
            .background(Color(0xFF111111), RoundedCornerShape(28.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            bars.forEach { h ->
                Box(Modifier.width(4.dp).height((6 + (18 * h.value)).dp).background(Sky, RoundedCornerShape(2.dp)))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = when (orb) { OrbState.LISTENING -> "Listening" ; OrbState.THINKING -> "Thinking"; else -> "Working" },
            color = Color.White,
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.width(12.dp))
        Box(Modifier.width(1.dp).height(20.dp).background(Color(0xFF3A3A3A)))
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.size(22.dp).background(Color(0xFFE24B4B), RoundedCornerShape(5.dp)).clickable { onStop() }
        )
    }
}
