package com.tosunyan.foodrecipes.main.deeplink

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.flow.Flow

/**
 * Feeds the activity's intents into the [DeepLinkEventsViewModel]. Create it in `onCreate` before
 * setting the content, so no new intent is missed.
 */
class DeepLinkProducer(
    activity: ComponentActivity,
    viewModel: DeepLinkEventsViewModel,
    hasSavedState: Boolean,
) {

    private val adapter = DeepLinkIntentAdapter(viewModel.deepLinks)

    val deepLinks: Flow<Uri> = viewModel.deepLinks.events

    init {
        val listener = Consumer<Intent> { incoming ->
            activity.intent = incoming
            adapter.onNewIntent(incoming)
        }
        activity.addOnNewIntentListener(listener)
        activity.lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event != Lifecycle.Event.ON_DESTROY) return@LifecycleEventObserver

                activity.removeOnNewIntentListener(listener)
            },
        )

        adapter.onInitialIntent(activity.intent, hasSavedState = hasSavedState)
    }
}
