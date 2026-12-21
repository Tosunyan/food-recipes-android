package com.tosunyan.foodrecipes.main.screens.bottomnavigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import cafe.adriel.voyager.core.screen.ScreenKey
import cafe.adriel.voyager.navigator.tab.Tab

val LocalTabReselection = compositionLocalOf { TabReselectionState() }

/**
 * Runs [onReselect] when [tab] is reselected and acknowledges the event once it completes, is
 * cancelled or fails.
 */
@Composable
fun TabReselectedEffect(
    tab: Tab,
    onReselect: suspend () -> Unit,
) {
    val state = LocalTabReselection.current
    val currentOnReselect by rememberUpdatedState(onReselect)
    val currentOnHandled by rememberUpdatedState(state.onHandled)
    val event = state.reselection?.takeIf { it.tabKey == tab.key }

    LaunchedEffect(event?.id) {
        if (event == null) return@LaunchedEffect

        try {
            currentOnReselect()
        } finally {
            currentOnHandled(event.id)
        }
    }
}

/**
 * A tap on the already selected bottom navigation tab. [id] grows with every tap, so repeated
 * taps on the same tab are distinct events.
 */
data class TabReselection(
    val tabKey: ScreenKey,
    val id: Long,
)

data class TabReselectionState(
    val reselection: TabReselection? = null,
    val onHandled: (Long) -> Unit = {},
)
