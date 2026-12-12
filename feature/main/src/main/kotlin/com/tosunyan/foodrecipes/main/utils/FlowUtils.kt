package com.tosunyan.foodrecipes.main.utils

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

/** How long a ViewModel's derived state stays active after the UI stops collecting it. */
internal val StopTimeout = 5.seconds

/** Keeps a ViewModel's derived state active while the UI collects it, e.g. across rotation. */
internal val WhileUiSubscribed = SharingStarted.WhileSubscribed(StopTimeout)
