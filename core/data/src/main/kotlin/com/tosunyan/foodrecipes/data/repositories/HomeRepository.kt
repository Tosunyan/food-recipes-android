package com.tosunyan.foodrecipes.data.repositories

import com.tosunyan.foodrecipes.common.coroutines.DispatcherProvider
import com.tosunyan.foodrecipes.common.coroutines.DispatcherScope
import com.tosunyan.foodrecipes.common.coroutines.withIOResultOrDefault
import com.tosunyan.foodrecipes.common.coroutines.withIOResultOrNull
import com.tosunyan.foodrecipes.common.logging.Logger
import com.tosunyan.foodrecipes.common.logging.tagged
import com.tosunyan.foodrecipes.data.mappers.toCategoryModel
import com.tosunyan.foodrecipes.data.mappers.toMealDetailsModel
import com.tosunyan.foodrecipes.data.mappers.toRegionModels
import com.tosunyan.foodrecipes.model.CategoryModel
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.RegionModel
import com.tosunyan.foodrecipes.network.api.ApiService
import com.tosunyan.foodrecipes.network.data.CategoryDto

class HomeRepository(
    override val dispatcherProvider: DispatcherProvider,
    private val apiService: ApiService,
    logger: Logger,
): DispatcherScope {

    private val logger = logger.tagged(this)

    init {
        this.logger.info("Uses ${apiService::class.simpleName}")
    }

    suspend fun getDailySpecial(): MealDetailsModel? {
        dailySpecialResponse?.let { return it }

        dailySpecialResponse = withIOResultOrNull {
            apiService.getDailySpecial().items.firstOrNull()?.toMealDetailsModel()
        }

        return dailySpecialResponse
    }

    suspend fun getCategories(): List<CategoryModel> {
        categoriesResponse.takeIf { it.isNotEmpty() }?.let { return it }

        categoriesResponse = withIOResultOrDefault(defaultValue = emptyList()) {
            apiService.getCategories().items
                .map(CategoryDto::toCategoryModel)
                .sortedBy(CategoryModel::name)
        }

        return categoriesResponse
    }

    suspend fun getRegions(): List<RegionModel> {
        regionsResponse.takeIf { it.isNotEmpty() }?.let { return it }

        regionsResponse = withIOResultOrDefault(defaultValue = emptyList()) {
            apiService.getAreas().items.toRegionModels()
        }

        return regionsResponse
    }

    companion object {

        // Temporary solution for caching the data
        // TODO Use database or other cleaner option
        private var dailySpecialResponse: MealDetailsModel? = null
        private var categoriesResponse: List<CategoryModel> = emptyList()
        private var regionsResponse: List<RegionModel> = emptyList()
    }
}
