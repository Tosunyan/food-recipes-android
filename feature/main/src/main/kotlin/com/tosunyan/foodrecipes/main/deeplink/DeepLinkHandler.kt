package com.tosunyan.foodrecipes.main.deeplink

import android.net.Uri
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
import com.tosunyan.foodrecipes.main.screens.mealdetails.MealDetailsScreen
import com.tosunyan.foodrecipes.main.utils.pushIfNotCurrent
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.ui.utils.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

private const val MealPathSegment = "meal"

/** Opens the screens [deepLinks] point to, or shows an error for unsupported links. */
@Composable
fun DeepLinkHandler(navigator: Navigator, deepLinks: Flow<Uri>) {
    val context by rememberUpdatedState(LocalContext.current)
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(lifecycleOwner, navigator, deepLinks) {
        // Links stay buffered while stopped: navigating after the state is saved would be lost
        // if the activity is recreated before it resumes. Main.immediate delivers a link sent on
        // the main thread inline, so a stop can't cancel the collector after it took the link.
        withContext(Dispatchers.Main.immediate) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                deepLinks.collect { uri ->
                    val mealId = getMealId(uri)
                    if (mealId == null) {
                        context.showToast(R.string.error_invalid_url, longDuration = true)
                        return@collect
                    }

                    navigator.pushIfNotCurrent(
                        MealDetailsScreen(mealModel = MealModel(id = mealId)),
                    )
                }
            }
        }
    }
}

/**
 * Returns the meal ID of a link, or `null` for any other link. Canonical links look like
 * `…/meal/<numeric ID>`, but any link with a `meal` path segment that ends with a numeric
 * segment is accepted as well (e.g. `…/meal/<slug>/<numeric ID>`).
 */
internal fun getMealId(uri: Uri): String? {
    if (MealPathSegment !in uri.pathSegments) return null

    return uri.lastPathSegment?.takeIf { it.toIntOrNull() != null }
}
