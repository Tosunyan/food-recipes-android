package com.tosunyan.foodrecipes.main.deeplink

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.addObserver

/**
 * Feeds the activity's intents into [viewModel]. Call it in `onCreate` before setting the content,
 * so no new intent is missed.
 */
fun ComponentActivity.registerDeepLinkIntents(
    viewModel: DeepLinkEventsViewModel,
    hasSavedState: Boolean,
) {
    val adapter = DeepLinkIntentAdapter(viewModel.pendingDeepLinks)
    val listener = Consumer<Intent> { incoming ->
        intent = incoming
        adapter.onNewIntent(incoming)
    }

    addOnNewIntentListener(listener)
    lifecycle.addObserver { _, event ->
        if (event != Lifecycle.Event.ON_DESTROY) return@addObserver

        removeOnNewIntentListener(listener)
    }

    adapter.onInitialIntent(intent = intent, hasSavedState = hasSavedState)
}
