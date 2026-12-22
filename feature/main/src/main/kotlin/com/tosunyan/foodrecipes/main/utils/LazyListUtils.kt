package com.tosunyan.foodrecipes.main.utils

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Scrolls [state] back to the top while its list is hidden, so the list reappears at the top.
 * [LazyListState.requestScrollToItem] just records the position for the next measure, so it
 * works while the list is out of composition.
 */
@Composable
fun ResetScrollWhileHiddenEffect(
    state: LazyListState,
    isListHidden: Boolean,
) {
    LaunchedEffect(state, isListHidden) {
        if (!isListHidden) return@LaunchedEffect

        state.requestScrollToItem(0)
    }
}
