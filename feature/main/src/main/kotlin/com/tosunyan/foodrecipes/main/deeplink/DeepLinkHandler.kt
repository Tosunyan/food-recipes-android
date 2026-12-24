package com.tosunyan.foodrecipes.main.deeplink

import cafe.adriel.voyager.navigator.Navigator

/**
 * Validates and opens the deep links of one route. [parse] turns an owned link into the typed
 * data [open] needs, so a link is only opened once it's known to be valid.
 */
internal interface DeepLinkHandler<T : Any> {

    /** Returns `true` if [link] belongs to this handler's route, valid or not. */
    fun owns(link: DeepLink): Boolean

    /** Returns the data of an owned [link], or `null` if the link is invalid. */
    fun parse(link: DeepLink): T?

    fun open(data: T, navigator: Navigator)
}
