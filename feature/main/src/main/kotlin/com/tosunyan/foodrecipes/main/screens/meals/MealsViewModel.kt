package com.tosunyan.foodrecipes.main.screens.meals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tosunyan.foodrecipes.data.repositories.MealRepository
import com.tosunyan.foodrecipes.data.repositories.SavedMealsRepository
import com.tosunyan.foodrecipes.main.utils.WhileUiSubscribed
import com.tosunyan.foodrecipes.model.CategoryModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.model.RegionModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MealsViewModel(
    private val mealRepository: MealRepository,
    private val savedMealsRepository: SavedMealsRepository,
): ViewModel() {

    /** Screen state without the live saved status. */
    private val baseScreenState = MutableStateFlow(ScreenState())
    val screenState: StateFlow<ScreenState> =
        combine(
            baseScreenState,
            savedMealsRepository.observeSavedMealIds(),
        ) { state, savedIds ->
            state.copy(meals = state.meals.map { it.copy(isSaved = it.id in savedIds) })
        }.stateIn(
            scope = viewModelScope,
            started = WhileUiSubscribed,
            initialValue = baseScreenState.value,
        )

    private var loadedArguments: Pair<String?, String?>? = null
    private var loadJob: Job? = null

    fun onArgumentsReceive(
        category: CategoryModel?,
        region: RegionModel?,
    ) {
        val arguments = category?.name to region?.name
        if (arguments == loadedArguments) return

        loadedArguments = arguments
        loadJob?.cancel()
        showLoading()

        loadJob = when {
            category != null -> getMealsByCategory(category)
            region != null -> getMealsByRegion(region)
            else -> null
        }
    }

    fun onSaveIconClick(item: MealModel) {
        viewModelScope.launch {
            savedMealsRepository.toggleSaved(item)
        }
    }

    private fun getMealsByCategory(category: CategoryModel): Job {
        return viewModelScope.launch {
            baseScreenState.update {
                it.copy(
                    title = category.name,
                    description = category.description,
                    thumbnailUrl = category.thumbnail,
                )
            }

            val meals = mealRepository.filterMealsByCategory(category.name)
            onMealsLoad(meals)
        }
    }

    private fun getMealsByRegion(region: RegionModel): Job {
        return viewModelScope.launch {
            baseScreenState.update { it.copy(title = region.name) }

            val meals = mealRepository.filterMealsByArea(region.name)
            onMealsLoad(meals)
        }
    }

    private fun onMealsLoad(meals: List<MealModel>?) {
        if (meals == null) {
            loadedArguments = null
        }

        baseScreenState.update { it.copy(meals = meals.orEmpty()) }
        hideLoading()
    }

    private fun showLoading() {
        baseScreenState.update { state ->
            state.copy(
                isLoading = true,
                meals = buildList {
                    repeat(8) {
                        add(MealModel(id = "$it"))
                    }
                }
            )
        }
    }

    private fun hideLoading() {
        baseScreenState.update {
            it.copy(isLoading = false)
        }
    }

    data class ScreenState(
        val title: String = "",
        val description: String? = null,
        val thumbnailUrl: String? = null,
        val meals: List<MealModel> = emptyList(),
        val isLoading: Boolean = true,
    )
}
