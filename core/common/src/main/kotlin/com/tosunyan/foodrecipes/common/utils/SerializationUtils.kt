package com.tosunyan.foodrecipes.common.utils

import kotlinx.serialization.json.Json

val configuredJson = Json {
    isLenient = true
    ignoreUnknownKeys = true
    coerceInputValues = true
}
