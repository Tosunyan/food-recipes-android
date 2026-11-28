package com.tosunyan.foodrecipes.main.utils

import cafe.adriel.voyager.navigator.Navigator

/** Pushes [screen] unless the same destination is already on top, e.g. after a double tap. */
fun Navigator.pushIfNotCurrent(screen: DestinationScreen) {
    val current = lastItemOrNull as? DestinationScreen
    val isSameDestination = current != null &&
        current::class == screen::class &&
        current.destinationId == screen.destinationId
    if (isSameDestination) return

    push(screen)
}
