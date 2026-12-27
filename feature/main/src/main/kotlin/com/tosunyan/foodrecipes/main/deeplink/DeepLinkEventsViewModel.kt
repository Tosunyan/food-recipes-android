package com.tosunyan.foodrecipes.main.deeplink

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.Flow

/** Keeps deep links that weren't handled yet across configuration changes. */
class DeepLinkEventsViewModel : ViewModel() {

    internal val pendingDeepLinks = EventBuffer<DeepLink>()

    val deepLinks: Flow<DeepLink> = pendingDeepLinks.events

    override fun onCleared() {
        pendingDeepLinks.close()
    }
}
