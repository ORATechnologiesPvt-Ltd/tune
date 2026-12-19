package com.tune.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tune.app.ui.screens.ActionLogScreen
import com.tune.app.ui.screens.AvatarScreen
import com.tune.app.ui.screens.ConfirmSheetHost
import com.tune.app.ui.screens.GuideScreen
import com.tune.app.ui.screens.HomeScreen
import com.tune.app.ui.screens.OnboardingScreen
import com.tune.app.ui.screens.PermissionsScreen
import com.tune.app.ui.screens.ProvidersScreen
import com.tune.app.ui.screens.SettingsScreen

object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val PROVIDERS = "providers"
    const val GUIDE = "guide"
    const val LOG = "log"
    const val PERMISSIONS = "permissions"
    const val AVATAR = "avatar"
}

@Composable
fun TuneRoot(vm: TuneViewModel, onboardingDone: Boolean, onOnboardingDone: () -> Unit) {
    val nav = rememberNavController()
    val start = if (onboardingDone) Routes.HOME else Routes.ONBOARDING
    ConfirmSheetHost(vm = vm)
    NavHost(navController = nav, startDestination = start) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onDone = {
                onOnboardingDone()
                nav.navigate(Routes.PERMISSIONS) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
            })
        }
        composable(Routes.HOME) {
            HomeScreen(
                vm = vm,
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenPermissions = { nav.navigate(Routes.PERMISSIONS) },
                onOpenLog = { nav.navigate(Routes.LOG) },
                onOpenProviders = { nav.navigate(Routes.PROVIDERS) },
                onOpenAvatar = { nav.navigate(Routes.AVATAR) },
                onReplaySetup = { nav.navigate(Routes.ONBOARDING) },
                onSignOut = { /* local-only app: no account */ }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(vm = vm, onBack = { nav.popBackStack() }, onProviders = { nav.navigate(Routes.PROVIDERS) }, onGuide = { nav.navigate(Routes.GUIDE) }, onLog = { nav.navigate(Routes.LOG) }, onPermissions = { nav.navigate(Routes.PERMISSIONS) })
        }
        composable(Routes.PROVIDERS) {
            ProvidersScreen(vm = vm, onBack = { nav.popBackStack() }, onGuide = { nav.navigate(Routes.GUIDE) })
        }
        composable(Routes.GUIDE) { GuideScreen(vm = vm, onBack = { nav.popBackStack() }) }
        composable(Routes.LOG) { ActionLogScreen(vm = vm, onBack = { nav.popBackStack() }) }
        composable(Routes.PERMISSIONS) { PermissionsScreen(onBack = { if (!nav.popBackStack()) nav.navigate(Routes.HOME) }, onOpenHome = { nav.navigate(Routes.HOME) { popUpTo(0) } }) }
        composable(Routes.AVATAR) { AvatarScreen(vm = vm, onBack = { nav.popBackStack() }) }
    }
}
