package com.tosunyan.foodrecipes.main.deeplink

import android.net.Uri

/** A link the app was asked to open, captured from an `ACTION_VIEW` intent. */
@JvmInline
value class DeepLink(val uri: Uri)
