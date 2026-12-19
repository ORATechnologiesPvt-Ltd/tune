package com.tune.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.data.AppPrefs
import com.tune.app.ui.TuneRoot
import com.tune.app.ui.TuneViewModel
import com.tune.app.ui.theme.TuneTheme

class MainActivity : ComponentActivity() {
    private val vm: TuneViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWakeIntent(intent)
        val prefs = AppPrefs(this)
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val dark = settings.darkMode
            TuneTheme(darkTheme = dark) {
                var onboardingDone by remember { mutableStateOf(prefs.isOnboardingDone()) }
                TuneRoot(
                    vm = vm,
                    onboardingDone = onboardingDone,
                    onOnboardingDone = {
                        prefs.setOnboardingDone(true)
                        onboardingDone = true
                    }
                )
            }
            LaunchedEffect(Unit) {
                vm.refreshPermissions()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWakeIntent(intent)
    }

    private fun handleWakeIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_WAKE_SCREEN, false) == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
            } else {
                @Suppress("DEPRECATION")
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                )
            }
            vm.onExternalWake()
        }
    }

    companion object {
        const val EXTRA_WAKE_SCREEN = "extra_wake_screen"
    }
}
