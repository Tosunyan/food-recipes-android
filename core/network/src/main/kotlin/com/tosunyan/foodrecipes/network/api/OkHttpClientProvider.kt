package com.tosunyan.foodrecipes.network.api

import com.tosunyan.foodrecipes.common.logging.Logger
import okhttp3.OkHttpClient

class OkHttpClientProvider(logger: Logger) {

    val value = OkHttpClient.Builder()
        .addInterceptor(LoggingInterceptor(logger))
        .build()
}