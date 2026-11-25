package com.eli.ballisticspec

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.ui.mapper.toDesignSystemPalette
import com.eli.ballisticspec.core.ui.util.AppLanguageManager
import com.eli.ballisticspec.ui.navigation.AppScreenNavigation
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainActivityViewModel = koinViewModel()
            val userSettingsNullable by viewModel.userSettings.collectAsStateWithLifecycle()
            val userSettings = userSettingsNullable ?: return@setContent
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

            LaunchedEffect(userSettings.language) {
                AppLanguageManager.applyLanguage(this@MainActivity, userSettings.language)
            }

            val startDestination = remember { viewModel.resolveDeepLink(intent) }

            BallisticSpecTheme(
                darkTheme = isDark,
                nightVision = isNightVision,
                nightVisionPalette = userSettings.nightVisionColor.toDesignSystemPalette()
            ) {
                BallisticBackground(modifier = Modifier.fillMaxSize()) {
                    AppScreenNavigation(
                        startDestination = startDestination,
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
