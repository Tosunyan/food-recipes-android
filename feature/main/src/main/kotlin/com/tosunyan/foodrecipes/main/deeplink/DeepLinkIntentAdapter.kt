package com.tosunyan.foodrecipes.main.deeplink

import android.content.Intent
import android.net.Uri

/**
 * Turns `ACTION_VIEW` intents into deep link events. The intent's data is cleared once captured,
 * so the same intent never produces the event twice.
 */
internal class DeepLinkIntentAdapter(
    private val deepLinks: EventBuffer<Uri>,
) {

    /**
     * Handles the intent the activity was created with. It's ignored when the activity is
     * restored or relaunched from Recents, because the system then replays the original intent.
     */
    fun onInitialIntent(intent: Intent, hasSavedState: Boolean) {
        handle(intent, isReplay = hasSavedState || isLaunchedFromHistory(intent))
    }

    /** Handles an intent delivered to the running activity, unless it's replayed from Recents. */
    fun onNewIntent(intent: Intent) {
        handle(intent, isReplay = isLaunchedFromHistory(intent))
    }

    private fun handle(intent: Intent, isReplay: Boolean) {
        if (intent.action != Intent.ACTION_VIEW) return

        val uri = intent.data ?: return
        intent.data = null
        if (isReplay) return

        check(deepLinks.send(uri)) { "Deep link buffer is closed" }
    }

    private fun isLaunchedFromHistory(intent: Intent): Boolean {
        return intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    }
}
