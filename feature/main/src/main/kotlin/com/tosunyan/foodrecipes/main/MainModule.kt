package com.tosunyan.foodrecipes.main

import com.tosunyan.foodrecipes.main.deeplink.DeepLinkEventsViewModel
import com.tosunyan.foodrecipes.main.deeplink.DeepLinkModule
import com.tosunyan.foodrecipes.main.helpers.MealSharingHelper
import com.tosunyan.foodrecipes.main.screens.bottomnavigation.BottomNavigationViewModel
import com.tosunyan.foodrecipes.main.screens.home.HomeViewModel
import com.tosunyan.foodrecipes.main.screens.mealdetails.MealDetailsViewModel
import com.tosunyan.foodrecipes.main.screens.meals.MealsViewModel
import com.tosunyan.foodrecipes.main.screens.savedmeals.SavedMealsViewModel
import com.tosunyan.foodrecipes.main.screens.search.SearchViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val MainModule = module {
    includes(DeepLinkModule)

    viewModelOf(::BottomNavigationViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::SavedMealsViewModel)
    viewModelOf(::MealsViewModel)
    viewModelOf(::MealDetailsViewModel)
    viewModelOf(::DeepLinkEventsViewModel)

    singleOf(::MealSharingHelper)
}
