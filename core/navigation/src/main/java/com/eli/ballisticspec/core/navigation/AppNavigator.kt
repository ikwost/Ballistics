package com.eli.ballisticspec.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

interface AppNavigator {
    fun goTo(destination: Any)
    fun goBack()
}

val LocalAppNavigator = staticCompositionLocalOf<AppNavigator> { 
    error("No AppNavigator provided") 
}
