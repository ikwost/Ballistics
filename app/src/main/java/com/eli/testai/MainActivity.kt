package com.eli.testai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.eli.testai.ui.navigation.AppScreenNavigation
import com.eli.testai.ui.theme.TestAiTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TestAiTheme {
                AppScreenNavigation(initialIntent = intent)
            }
        }
    }
}