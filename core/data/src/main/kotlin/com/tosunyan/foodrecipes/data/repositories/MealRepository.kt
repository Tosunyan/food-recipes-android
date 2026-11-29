package com.tosunyan.foodrecipes.data.repositories

import com.tosunyan.foodrecipes.common.coroutines.DispatcherProvider
import com.tosunyan.foodrecipes.common.coroutines.DispatcherScope
import com.tosunyan.foodrecipes.common.coroutines.withIOResultOrNull
import com.tosunyan.foodrecipes.common.logging.Logger
import com.tosunyan.foodrecipes.common.logging.tagged
import com.tosunyan.foodrecipes.data.mappers.toMealDetailsModel
import com.tosunyan.foodrecipes.data.mappers.toMealModels
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.network.api.ApiService

class MealRepository(
    override val dispatcherProvider: DispatcherProvider,
    private val apiService: ApiService,
    logger: Logger,
): DispatcherScope {

    private val logger = logger.tagged(this)

    init {
        this.logger.info("Uses ${apiService::class.simpleName}")
    }

    /** Returns the meals of the [category], or null if loading fails. */
    suspend fun filterMealsByCategory(category: String): List<MealModel>? {
        return withIOResultOrNull {
            apiService.filterMealsByCategory(category).toMealModels()
        }
    }

    /** Returns the meals of the [area], or null if loading fails. */
    suspend fun filterMealsByArea(area: String): List<MealModel>? {
        return withIOResultOrNull {
            apiService.filterMealsByArea(area).toMealModels()
        }
    }

    suspend fun getMealDetails(id: String): MealDetailsModel? {
        return withIOResultOrNull {
            apiService.getMealDetails(id).toMealDetailsModel()
        }
    }
}
