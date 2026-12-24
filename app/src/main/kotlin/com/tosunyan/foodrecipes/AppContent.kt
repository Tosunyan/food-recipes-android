package com.tosunyan.foodrecipes

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.SlideTransition
import com.tosunyan.foodrecipes.main.deeplink.DeepLinkEventsViewModel
import com.tosunyan.foodrecipes.main.deeplink.DeepLinkHandler
import com.tosunyan.foodrecipes.main.deeplink.DeepLinkProducer
import com.tosunyan.foodrecipes.main.screens.bottomnavigation.BottomNavigationScreen
import com.tosunyan.foodrecipes.ui.theme.setThemedContent

internal fun ComponentActivity.setAppContent(
    deepLinkEventsViewModel: DeepLinkEventsViewModel,
    hasSavedState: Boolean,
) {
    setupEdgeToEdge()

    val deepLinkProducer = DeepLinkProducer(
        activity = this,
        viewModel = deepLinkEventsViewModel,
        hasSavedState = hasSavedState,
    )

    setThemedContent {
        Navigator(
            screen = BottomNavigationScreen(),
        ) {
            SlideTransition(navigator = it)

            DeepLinkHandler(navigator = it, deepLinks = deepLinkProducer.deepLinks)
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
