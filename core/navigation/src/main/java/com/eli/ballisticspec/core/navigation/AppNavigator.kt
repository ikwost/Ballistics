package com.eli.ballisticspec.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

interface AppDestination

interface AppNavigator {
    fun goTo(destination: AppDestination)
    fun goBack()
}

val LocalAppNavigator = staticCompositionLocalOf<AppNavigator> { 
    error("No AppNavigator provided") 
}
