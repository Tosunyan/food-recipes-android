package com.tosunyan.foodrecipes.main.deeplink

import android.content.Intent

private val Intent.isLaunchedFromHistory: Boolean
    get() = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

/**
 * Turns `ACTION_VIEW` intents into deep link events. The intent's data is cleared once captured,
 * so the same intent never produces the event twice.
 */
internal class DeepLinkIntentAdapter(
    private val deepLinks: EventBuffer<DeepLink>,
) {

    /**
     * Handles the intent the activity was created with. It's ignored when the activity is
     * restored or relaunched from Recents, because the system then replays the original intent.
     */
    fun onInitialIntent(intent: Intent, hasSavedState: Boolean) {
        captureDeepLink(intent, isReplay = hasSavedState || intent.isLaunchedFromHistory)
    }

    /** Handles an intent delivered to the running activity, unless it's replayed from Recents. */
    fun onNewIntent(intent: Intent) {
        captureDeepLink(intent, isReplay = intent.isLaunchedFromHistory)
    }

    private fun captureDeepLink(intent: Intent, isReplay: Boolean) {
        if (intent.action != Intent.ACTION_VIEW) return

        val uri = intent.data ?: return

        intent.data = null
        if (isReplay) return

        val isSent = deepLinks.send(DeepLink(uri))
        check(isSent) { "Deep link buffer is closed" }
    }
}
