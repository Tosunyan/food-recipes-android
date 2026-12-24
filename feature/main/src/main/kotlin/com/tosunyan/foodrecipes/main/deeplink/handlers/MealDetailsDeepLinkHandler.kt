package com.tosunyan.foodrecipes.main.deeplink.handlers

import cafe.adriel.voyager.navigator.Navigator
import com.tosunyan.foodrecipes.main.deeplink.DeepLink
import com.tosunyan.foodrecipes.main.deeplink.DeepLinkHandler
import com.tosunyan.foodrecipes.main.screens.mealdetails.MealDetailsScreen
import com.tosunyan.foodrecipes.main.utils.pushIfNotCurrent
import com.tosunyan.foodrecipes.model.MealModel

private const val MealPathSegment = "meal"

/**
 * Opens meal links. Canonical links look like `…/meal/<numeric ID>`, but any link with a `meal`
 * path segment that ends with a numeric segment is accepted as well (e.g.
 * `…/meal/<slug>/<numeric ID>`).
 */
internal class MealDetailsDeepLinkHandler : DeepLinkHandler<MealId> {

    override fun owns(link: DeepLink): Boolean {
        return MealPathSegment in link.uri.pathSegments
    }

    override fun parse(link: DeepLink): MealId? {
        val lastSegment = link.uri.lastPathSegment ?: return null
        if (lastSegment.toIntOrNull() == null) return null

        return MealId(lastSegment)
    }

    override fun open(data: MealId, navigator: Navigator) {
        navigator.pushIfNotCurrent(MealDetailsScreen(mealModel = MealModel(id = data.value)))
    }
}

@JvmInline
internal value class MealId(val value: String)
