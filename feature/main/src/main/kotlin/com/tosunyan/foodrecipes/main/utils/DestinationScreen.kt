package com.tosunyan.foodrecipes.main.utils

import cafe.adriel.voyager.core.screen.Screen

/**
 * A screen that is identified by what it shows. Implementations should use a per-instance
 * [Screen.key] (`uniqueScreenKey`), because Voyager's default key is the class name and stacked
 * screens would share a ViewModel. [destinationId] is equal for screens showing the same content.
 */
interface DestinationScreen : Screen {

    val destinationId: String
}
