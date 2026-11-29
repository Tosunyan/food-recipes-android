package com.tosunyan.foodrecipes.data.repositories

import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.SaveableMeal
import kotlinx.coroutines.flow.Flow

interface SavedMealsRepository {

    fun observeSavedMeals(): Flow<List<MealDetailsModel>>

    /** Emits saved meal IDs, including toggles still in progress. */
    fun observeSavedMealIds(): Flow<Set<String>>

    /** Toggles the saved state of [meal], ignoring calls while it's already being toggled. */
    suspend fun toggleSaved(meal: SaveableMeal)
}
