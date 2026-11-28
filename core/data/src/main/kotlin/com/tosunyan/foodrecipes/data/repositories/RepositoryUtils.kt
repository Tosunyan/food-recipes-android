package com.tosunyan.foodrecipes.data.repositories

import com.tosunyan.foodrecipes.common.coroutines.DispatcherScope
import com.tosunyan.foodrecipes.common.coroutines.withIOResultOrNull
import com.tosunyan.foodrecipes.database.dao.MealDao
import kotlinx.coroutines.async

suspend fun <T, R> DispatcherScope.getMealsWithSavedStatus(
    mealDao: MealDao,
    apiCall: suspend () -> T,
    mapper: T.(mealIds: List<String>) -> R
): R? {
    return withIOResultOrNull {
        val apiResponseDeferred = async { apiCall() }
        val savedIdsDeferred = async { mealDao.getMealIds() }

        val apiResponse = apiResponseDeferred.await()
        val savedIds = savedIdsDeferred.await()

        apiResponse.mapper(savedIds)
    }
}
