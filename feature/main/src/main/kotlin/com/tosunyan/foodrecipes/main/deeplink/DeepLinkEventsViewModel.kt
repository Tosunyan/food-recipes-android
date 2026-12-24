package com.tosunyan.foodrecipes.main.deeplink

import android.net.Uri
import androidx.lifecycle.ViewModel

/** Keeps deep links that weren't handled yet across configuration changes. */
class DeepLinkEventsViewModel : ViewModel() {

    internal val deepLinks = EventBuffer<Uri>()

    override fun onCleared() {
        deepLinks.close()
    }
}
