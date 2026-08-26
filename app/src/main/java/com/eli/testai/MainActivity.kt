package com.eli.testai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.core.designsystem.ui.theme.BallisticBackground
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.core.model.ThemeMode
import com.eli.testai.ui.navigation.AppScreenNavigation
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainActivityViewModel = koinViewModel()
            val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
            val isDark = when (userSettings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val startDestination = viewModel.resolveDeepLink(intent)

            TestAiTheme(darkTheme = isDark) {
                BallisticBackground(modifier = Modifier.fillMaxSize()) {
                    AppScreenNavigation(startDestination = startDestination)
                }
            }
        }
    }
}
