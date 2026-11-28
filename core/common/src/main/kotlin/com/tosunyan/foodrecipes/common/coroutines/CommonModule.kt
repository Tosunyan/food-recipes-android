package com.tosunyan.foodrecipes.common.coroutines

import com.tosunyan.foodrecipes.common.logging.AndroidLogger
import com.tosunyan.foodrecipes.common.logging.Logger
import org.koin.dsl.module

val CommonModule = module {
    single<DispatcherProvider> { DispatcherProvider() }
    single<Logger> { AndroidLogger }
}