package com.eli.ballisticspec

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.ui.LocalAppSnackbarManager
import com.eli.ballisticspec.core.ui.LocalKeepScreenOnEnabled
import com.eli.ballisticspec.core.ui.mapper.toDesignSystemPalette
import com.eli.ballisticspec.core.ui.util.AppLanguageManager
import com.eli.ballisticspec.di.AndroidAppGraphProvider
import com.eli.ballisticspec.ui.navigation.AppScreenNavigation
import com.eli.ballisticspec.ui.navigation.toNavKey
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appGraph = (application as AndroidAppGraphProvider).appGraph
        setContent {
            CompositionLocalProvider(
                LocalMetroViewModelFactory provides appGraph.metroViewModelFactory,
                LocalAppSnackbarManager provides appGraph.appSnackbarManager,
            ) {
                MainActivityContent()
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun MainActivityContent() {
            val viewModel: MainActivityViewModel = metroViewModel()
            val userSettingsNullable by viewModel.userSettings.collectAsStateWithLifecycle()
            val userSettings = userSettingsNullable ?: return
            val isNightVision = userSettings.themeMode == ThemeMode.NIGHT_VISION
            val isDark = when (userSettings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.NIGHT_VISION -> true
            }

            DisposableEffect(viewModel) {
                val listener: (Intent) -> Unit = { newIntent ->
                    viewModel.handleNewIntent(newIntent)
                }
                this@MainActivity.addOnNewIntentListener(listener)
                onDispose {
                    this@MainActivity.removeOnNewIntentListener(listener)
                }
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        detectDarkMode = { isDark }
                    ),
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        detectDarkMode = { isDark }
                    )
                )
                onDispose {}
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            var appliedGlobalKeepScreenOn by remember { mutableStateOf(false) }
            DisposableEffect(lifecycleOwner, userSettings.keepScreenOn) {
                val applyKeepScreenOn: (Boolean) -> Unit = { enabled ->
                    if (enabled) {
                        this@MainActivity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        appliedGlobalKeepScreenOn = true
                    } else if (appliedGlobalKeepScreenOn) {
                        this@MainActivity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        appliedGlobalKeepScreenOn = false
                    }
                }
                val isForeground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                applyKeepScreenOn(userSettings.keepScreenOn && isForeground)
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> if (userSettings.keepScreenOn) applyKeepScreenOn(true)
                        Lifecycle.Event.ON_PAUSE -> applyKeepScreenOn(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    applyKeepScreenOn(false)
                }
            }

            LaunchedEffect(userSettings.language) {
                AppLanguageManager.applyLanguage(this@MainActivity, userSettings.language)
            }

            val configuredRoot = remember { userSettings.startScreen.toNavKey() }
            val startDestination = remember {
                viewModel.resolveStartDestination(intent, userSettings.startScreen)
            }

            CompositionLocalProvider(LocalKeepScreenOnEnabled provides userSettings.keepScreenOn) {
                BallisticSpecTheme(
                    darkTheme = isDark,
                    nightVision = isNightVision,
                    nightVisionPalette = userSettings.nightVisionColor.toDesignSystemPalette()
                ) {
                    BallisticBackground(modifier = Modifier.fillMaxSize()) {
                        AppScreenNavigation(
                            startDestination = startDestination,
                            rootDestination = configuredRoot,
                            deepLinkEvents = viewModel.deepLinkEvents
                        )
                    }
                }
            }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}
