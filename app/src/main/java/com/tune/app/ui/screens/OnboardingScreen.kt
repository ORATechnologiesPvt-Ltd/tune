package com.tune.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.tune.app.agent.TuneAccessibilityService
import com.tune.app.ui.theme.Bg
import com.tune.app.ui.theme.Ink
import com.tune.app.ui.theme.Muted
import com.tune.app.ui.theme.Sky
import com.tune.app.ui.theme.SkyDeep
import com.tune.app.ui.theme.SkyLight
import com.tune.app.ui.theme.SkySoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val pages = listOf("welcome","accessibility","overlay","apikey","ready")
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val tick = remember { mutableStateOf(0) }

    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick.value++ }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    val accOn = TuneAccessibilityService.isEnabled()
    val overlayOn = Settings.canDrawOverlays(context)
    val micOn = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED

    // Auto-advance when the relevant permission becomes granted.
    LaunchedEffect(accOn, tick.value) {
        if (accOn && pager.currentPage == 1) { delay(350); scope.launch { pager.animateScrollToPage(2) } }
    }
    LaunchedEffect(overlayOn, tick.value) {
        if (overlayOn && pager.currentPage == 2) { delay(350); scope.launch { pager.animateScrollToPage(3) } }
    }

    Column(Modifier.fillMaxSize().background(Bg).padding(24.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDone) { Text("Skip", color = Muted) }
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { i ->
            when (pages[i]) {
                "welcome" -> PageShell("Welcome to Tune", "Tune listens to your command, understands the screen, and helps you get things done on your phone.", "😺")
                "accessibility" -> PermissionPage(
                    emoji = "⚙️",
                    title = "Turn on Accessibility",
                    body = "Tune needs Accessibility to read the screen and perform taps, swipes and typing.",
                    steps = listOf(
                        "Tap \"Open Accessibility Settings\" below.",
                        "Find and tap \"Tune Controls\" (or Tune).",
                        "Turn the toggle ON."
                    ),
                    extra = "If the toggle is greyed out (sideloaded APK): open App info > three dots > Allow restricted settings, then come back here and turn it ON.",
                    button = "Open Accessibility Settings",
                    done = accOn,
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                )
                "overlay" -> PermissionPage(
                    emoji = "🫧",
                    title = "Display over other apps",
                    body = "This lets Tune show the floating pad and session pill while you use other apps.",
                    steps = listOf("Tap the button below.", "Allow Tune to display over other apps.", "Come back to Tune."),
                    extra = "",
                    button = "Open overlay permission",
                    done = overlayOn,
                    onClick = { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                )
                "apikey" -> PageShell("Add your free API key", "Open AI Providers and add a free key (Gemini, OpenRouter, Mistral, NVIDIA NIM, or Cloudflare). You can skip now, but Start will ask for it later.", "🔑")
                "ready" -> PageShell("You're ready", "Tap Start and say what you need. You can replay this setup anytime from the menu.", "✅")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(pages.size) { i ->
                val active = pager.currentPage == i
                Box(Modifier.padding(4.dp).size(if (active) 10.dp else 8.dp).clip(CircleShape).background(if (active) SkyDeep else Color(0xFFD9D9D9)))
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                if (pager.currentPage < pages.lastIndex) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                else onDone()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            val label = when {
                pager.currentPage == 0 -> "Get Started"
                pager.currentPage == pages.lastIndex -> "Start Tune"
                else -> "Next"
            }
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PageShell(title: String, body: String, emoji: String) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(180.dp).clip(CircleShape).background(Brush.radialGradient(listOf(SkyLight, Sky, SkyDeep))), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 56.sp)
        }
        Spacer(Modifier.height(36.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = Ink)
        Spacer(Modifier.height(14.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = Muted, textAlign = TextAlign.Center, lineHeight = 24.sp)
    }
}

@Composable
private fun PermissionPage(emoji: String, title: String, body: String, steps: List<String>, extra: String, button: String, done: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(120.dp).clip(CircleShape).background(SkySoft), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 44.sp) }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = Ink)
        Spacer(Modifier.height(10.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().background(Color(0xFFF8F8F8), RoundedCornerShape(18.dp)).padding(16.dp)) {
            steps.forEachIndexed { i, s -> Text("${i + 1}. $s", color = Ink, style = MaterialTheme.typography.bodyMedium); if (i < steps.lastIndex) Spacer(Modifier.height(8.dp)) }
        }
        if (extra.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(extra, color = Muted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(18.dp))
        if (done) {
            Text("✅ Granted", color = Color(0xFF1F9D63), fontWeight = FontWeight.SemiBold)
        } else {
            OutlinedButton(onClick = onClick, shape = RoundedCornerShape(24.dp)) { Text(button) }
        }
    }
}
