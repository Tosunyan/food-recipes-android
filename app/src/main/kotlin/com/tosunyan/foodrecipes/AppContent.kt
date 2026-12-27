package com.tosunyan.foodrecipes

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.SlideTransition
import com.tosunyan.foodrecipes.main.deeplink.DeepLink
import com.tosunyan.foodrecipes.main.deeplink.DeepLinkEffect
import com.tosunyan.foodrecipes.main.screens.bottomnavigation.BottomNavigationScreen
import com.tosunyan.foodrecipes.ui.theme.setThemedContent
import kotlinx.coroutines.flow.Flow

internal fun ComponentActivity.setAppContent(deepLinks: Flow<DeepLink>) {
    setupEdgeToEdge()

    setThemedContent {
        Navigator(
            screen = BottomNavigationScreen(),
        ) {
            SlideTransition(navigator = it)

            DeepLinkEffect(deepLinks = deepLinks, navigator = it)
        }
    }
}

private fun ComponentActivity.setupEdgeToEdge() {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.light(
            scrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
        ),
        navigationBarStyle = SystemBarStyle.light(
            scrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
        ),
    )
}
