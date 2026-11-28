package com.tosunyan.foodrecipes.network.api

import com.tosunyan.foodrecipes.common.logging.Logger
import com.tosunyan.foodrecipes.network.BuildConfig
import okhttp3.OkHttpClient

class OkHttpClientProvider(baseUrl: BaseUrl, logger: Logger) {

    val value = OkHttpClient.Builder()
        .addInterceptor(
            LoggingInterceptor(
                logger = logger,
                level = if (BuildConfig.DEBUG) LogLevel.Body else LogLevel.Basic,
                baseUrl = baseUrl.value,
                secrets = listOf(BuildConfig.MealApiKey),
            ),
        )
        .build()
}
