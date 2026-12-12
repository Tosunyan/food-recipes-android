package com.tosunyan.foodrecipes.data.repositories

import androidx.room.withTransaction
import com.tosunyan.foodrecipes.common.coroutines.DispatcherProvider
import com.tosunyan.foodrecipes.common.coroutines.DispatcherScope
import com.tosunyan.foodrecipes.common.coroutines.ioFlow
import com.tosunyan.foodrecipes.common.coroutines.withIOScope
import com.tosunyan.foodrecipes.common.logging.Logger
import com.tosunyan.foodrecipes.common.logging.tagged
import com.tosunyan.foodrecipes.data.mappers.toIngredientEntities
import com.tosunyan.foodrecipes.data.mappers.toMealDetailsList
import com.tosunyan.foodrecipes.data.mappers.toMealDetailsModel
import com.tosunyan.foodrecipes.data.mappers.toMealEntity
import com.tosunyan.foodrecipes.database.MealDatabase
import com.tosunyan.foodrecipes.database.model.MealWithIngredients
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.model.SaveableMeal
import com.tosunyan.foodrecipes.network.api.ApiService
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Stores saved meals in Room. A toggle shows in [observeSavedMealIds] as soon as it starts, so
 * saving a meal that needs its details loaded first doesn't keep the old state on screen.
 */
class DefaultSavedMealsRepository(
    override val dispatcherProvider: DispatcherProvider,
    private val apiService: ApiService,
    private val database: MealDatabase,
    logger: Logger,
) : SavedMealsRepository, DispatcherScope {

    private val logger = logger.tagged(this)

    // Saved states set by toggles, by meal ID. Only toggleSaved writes meals, so they always match
    // the database, while the stored IDs of each observer may lag behind a moment
    private val savedStateOverrides = MutableStateFlow(emptyMap<String, Boolean>())
    private val togglingMealIds = MutableStateFlow(emptySet<String>())

    override fun observeSavedMeals(): Flow<List<MealDetailsModel>> {
        return ioFlow {
            database.mealDao.observeMeals()
                .map(List<MealWithIngredients>::toMealDetailsList)
                .let { emitAll(it) }
        }
    }

    override fun observeSavedMealIds(): Flow<Set<String>> {
        val storedMealIds = ioFlow {
            database.mealDao.observeMealIds()
                .map(List<String>::toSet)
                .distinctUntilChanged()
                .let { emitAll(it) }
        }

        return combine(storedMealIds, savedStateOverrides) { savedIds, overrides ->
            val (savedOverrides, unsavedOverrides) = overrides.entries.partition { it.value }
            savedIds + savedOverrides.map { it.key } - unsavedOverrides.map { it.key }.toSet()
        }.distinctUntilChanged()
    }

    /**
     * Removes the [meal] if it's saved, otherwise saves it. Decides by the stored state rather
     * than [SaveableMeal.isSaved], which may be stale. A [MealModel] has no details, so they're
     * loaded first.
     */
    override suspend fun toggleSaved(meal: SaveableMeal) {
        if (!startToggling(meal.id)) return

        val previousOverride = savedStateOverrides.value[meal.id]
        var isWritten = false
        try {
            withIOScope {
                val isSaved = database.mealDao.checkMealExists(meal.id)
                savedStateOverrides.update { it + (meal.id to !isSaved) }

                val mealDetails = if (isSaved) null else loadMealDetails(meal)

                // The write below ignores cancellation, so check it before the write starts
                ensureActive()
                // Room may resume a committed write with a cancellation, which would otherwise
                // leave isWritten unset and restore an override that contradicts the database
                withContext(NonCancellable) {
                    if (mealDetails == null) {
                        database.mealDao.deleteById(meal.id)
                    } else {
                        saveMeal(mealDetails)
                    }
                    isWritten = true
                }
            }.onFailure {
                logger.error("Couldn't toggle the saved state of meal ${meal.id}", it)
            }
        } finally {
            finishToggling(meal.id, isWritten, previousOverride)
        }
    }

    private suspend fun loadMealDetails(meal: SaveableMeal): MealDetailsModel {
        return when (meal) {
            is MealDetailsModel -> meal
            is MealModel -> apiService.getMealDetails(meal.id).toMealDetailsModel()
        }
    }

    private suspend fun saveMeal(mealDetails: MealDetailsModel) {
        database.withTransaction {
            database.mealDao.insert(mealDetails.toMealEntity())
            database.ingredientDao.insert(mealDetails.toIngredientEntities())
        }
    }

    private fun startToggling(id: String): Boolean {
        var isStarted = false
        togglingMealIds.update { ids ->
            isStarted = id !in ids
            ids + id
        }

        return isStarted
    }

    /**
     * Restores the override from before a toggle whose write didn't happen, so the stored state
     * shows again. A written one stays: it matches the database, which is only written here.
     */
    private fun finishToggling(id: String, isWritten: Boolean, previousOverride: Boolean?) {
        if (!isWritten) {
            savedStateOverrides.update { overrides ->
                val restored = previousOverride?.let { overrides + (id to it) }
                restored ?: (overrides - id)
            }
        }
        togglingMealIds.update { it - id }
    }
}
