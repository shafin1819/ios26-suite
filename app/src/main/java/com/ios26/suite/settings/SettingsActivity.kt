package com.ios26.suite.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ios26.suite.core.K
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.core.WallpaperEngine
import com.ios26.suite.launcher.LauncherModel
import com.ios26.suite.service.OverlayService
import com.ios26.suite.ui.theme.IosTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SettingsActivity : ComponentActivity() {
    private val pickWallpaper = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            lifecycleScope.launch(Dispatchers.IO) {
                if (WallpaperEngine.saveCustom(this@SettingsActivity, uri)) {
                    SuiteStore.set(K.WALLPAPER_INDEX, -1)
                    SuiteStore.set(K.WALLPAPER_VERSION, SuiteStore.settings.value.wallpaperVersion + 1)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        OverlayService.ensureRunning(this)
        LauncherModel.init(this)
        setContent {
            IosTheme {
                SettingsNav(onPickWallpaper = {
                    pickWallpaper.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                })
            }
        }
    }
}

@Composable
fun SettingsNav(onPickWallpaper: () -> Unit) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(
        navController = nav,
        startDestination = "home",
        enterTransition = { slideInHorizontally(tween(300)) { it } },
        exitTransition = { slideOutHorizontally(tween(300)) { -it / 3 } },
        popEnterTransition = { slideInHorizontally(tween(300)) { -it / 3 } },
        popExitTransition = { slideOutHorizontally(tween(300)) { it } },
    ) {
        composable("home") { SettingsHomeScreen(onNavigate = { nav.navigate(it) }) }
        composable("perms") { PermissionWizardScreen(back) }
        composable("theme") { ThemeWallpaperScreen(back, onPickWallpaper) }
        composable("lock") { LockSettingsScreen(back, onSetPasscode = { nav.navigate("passcode") }) }
        composable("passcode") { PasscodeSetupScreen(back) }
        composable("island") { IslandCalibratorScreen(back) }
        composable("fp") { FingerprintCalibratorScreen(back) }
        composable("gestures") { GestureLockScreen(back) }
        composable("homescreen") { HomeLayoutScreen(back) }
    }
}
