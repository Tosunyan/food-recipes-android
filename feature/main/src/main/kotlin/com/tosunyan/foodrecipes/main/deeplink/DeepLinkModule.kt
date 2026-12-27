package com.tosunyan.foodrecipes.main.deeplink

import com.tosunyan.foodrecipes.main.deeplink.handlers.MealDetailsDeepLinkHandler
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal val DeepLinkModule = module {
    singleOf(::MealDetailsDeepLinkHandler) { bind<DeepLinkHandler<*>>() }

    single { DeepLinkDispatcher(getAll()) }
}
