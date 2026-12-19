package com.tune.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.data.AvatarId
import com.tune.app.ui.TuneViewModel
import com.tune.app.ui.theme.Bg
import com.tune.app.ui.theme.Ink
import com.tune.app.ui.theme.Muted
import com.tune.app.ui.theme.Sky
import com.tune.app.ui.theme.SkySoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarScreen(vm: TuneViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val selected = settings.avatarId
    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text("Choose Avatar", color = Ink) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Ink) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg)
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(20.dp)) {
            Text("Pick the character that appears on your Start button and floating pad.", color = Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(20.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(AvatarId.entries.toList()) { avatar ->
                    val isSel = avatar.id == selected
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { vm.updateSettings(settings.copy(avatarId = avatar.id)) }) {
                        Box(
                            Modifier.size(72.dp).clip(CircleShape).background(if (isSel) SkySoft else Color(0xFFF6F6F6))
                                .then(if (isSel) Modifier.border(2.dp, Sky, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center
                        ) { Text(avatar.emoji, fontSize = 30.sp) }
                        Spacer(Modifier.height(6.dp))
                        Text(avatar.label, style = MaterialTheme.typography.labelSmall, color = if (isSel) Ink else Muted, fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}
