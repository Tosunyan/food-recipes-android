package com.tosunyan.foodrecipes.main.deeplink

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import cafe.adriel.voyager.navigator.Navigator
import com.tosunyan.foodrecipes.main.R
import com.tosunyan.foodrecipes.ui.utils.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/** Opens the screens [deepLinks] point to, or shows an error for invalid or unsupported links. */
@Composable
fun DeepLinkEffect(deepLinks: Flow<DeepLink>, navigator: Navigator) {
    val context by rememberUpdatedState(LocalContext.current)
    val lifecycleOwner = LocalLifecycleOwner.current
    val dispatcher = koinInject<DeepLinkDispatcher>()

    LaunchedEffect(lifecycleOwner, navigator, deepLinks, dispatcher) {
        // Links stay buffered while stopped: navigating after the state is saved would be lost
        // if the activity is recreated before it resumes. Main.immediate delivers a link sent on
        // the main thread inline, so a stop can't cancel the collector after it took the link.
        withContext(Dispatchers.Main.immediate) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                deepLinks.collect { link ->
                    when (dispatcher.dispatch(link, navigator)) {
                        DeepLinkResult.Handled -> Unit
                        DeepLinkResult.Invalid,
                        DeepLinkResult.Unsupported,
                        -> context.showToast(R.string.error_invalid_url, longDuration = true)
                    }
                }
            }
        }
    }
}
