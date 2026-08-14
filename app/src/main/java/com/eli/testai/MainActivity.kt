package com.eli.testai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.data.repository.UserSettingsRepository
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.ui.navigation.AppScreenNavigation
import com.eli.testai.ui.theme.TestAiTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: UserSettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val userSettings by settingsRepository.userSettings.collectAsStateWithLifecycle()
            val isDark = when (userSettings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            TestAiTheme(darkTheme = isDark) {
                AppScreenNavigation(initialIntent = intent)
            }
        }
    }
}