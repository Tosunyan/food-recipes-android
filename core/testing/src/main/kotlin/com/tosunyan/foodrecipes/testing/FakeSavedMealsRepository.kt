package com.tosunyan.foodrecipes.testing

import com.tosunyan.foodrecipes.data.repositories.SavedMealsRepository
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.SaveableMeal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Emits the meals sent to [savedMeals] and the IDs sent to [savedMealIds], and records toggled
 * meals without saving them.
 */
class FakeSavedMealsRepository(replay: Int = 1) : SavedMealsRepository {

    /** Saved meals, replayed to new collectors unless [replay] is 0. */
    val savedMeals = MutableSharedFlow<List<MealDetailsModel>>(replay)

    /** Saved meal IDs, replayed to new collectors unless [replay] is 0. */
    val savedMealIds = MutableSharedFlow<Set<String>>(replay)
    val toggledMeals = mutableListOf<SaveableMeal>()

    override fun observeSavedMeals(): Flow<List<MealDetailsModel>> {
        return savedMeals
    }

    override fun observeSavedMealIds(): Flow<Set<String>> {
        return savedMealIds
    }

    override suspend fun toggleSaved(meal: SaveableMeal) {
        toggledMeals += meal
    }
}
