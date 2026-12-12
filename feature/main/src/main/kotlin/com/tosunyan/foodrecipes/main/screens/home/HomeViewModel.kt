package com.tosunyan.foodrecipes.main.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tosunyan.foodrecipes.data.repositories.HomeRepository
import com.tosunyan.foodrecipes.data.repositories.SavedMealsRepository
import com.tosunyan.foodrecipes.main.utils.WhileUiSubscribed
import com.tosunyan.foodrecipes.model.CategoryModel
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.RegionModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val homeRepository: HomeRepository,
    private val savedMealsRepository: SavedMealsRepository,
) : ViewModel() {

    private val loadedRandomMeal = MutableStateFlow<MealDetailsModel?>(null)
    val randomMeal: StateFlow<MealDetailsModel?> =
        combine(
            loadedRandomMeal,
            savedMealsRepository.observeSavedMealIds(),
        ) { meal, savedIds ->
            meal?.copy(isSaved = meal.id in savedIds)
        }.stateIn(
            scope = viewModelScope,
            started = WhileUiSubscribed,
            initialValue = null,
        )

    val categories = MutableStateFlow<List<CategoryModel>>(emptyList())
    val regions = MutableStateFlow<List<RegionModel>>(emptyList())

    init {
        loadContent()
    }

    fun onSaveIconClick(meal: MealDetailsModel) {
        viewModelScope.launch {
            savedMealsRepository.toggleSaved(meal)
        }
    }

    // Loaded together so that sections don't appear one by one and push each other down
    private fun loadContent() {
        viewModelScope.launch {
            val randomMealDeferred = async { homeRepository.getRandomMeal() }
            val categoriesDeferred = async { homeRepository.getCategories() }
            val regionsDeferred = async { homeRepository.getRegions() }

            val loadedMeal = randomMealDeferred.await()
            val loadedCategories = categoriesDeferred.await()
            val loadedRegions = regionsDeferred.await()

            loadedRandomMeal.value = loadedMeal
            categories.value = loadedCategories
            regions.value = loadedRegions
        }
    }
}
