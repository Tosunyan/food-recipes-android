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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val homeRepository: HomeRepository,
    private val savedMealsRepository: SavedMealsRepository,
) : ViewModel() {

    private val loadedDailySpecial = MutableStateFlow<MealDetailsModel?>(null)
    val dailySpecial: StateFlow<MealDetailsModel?> =
        combine(
            loadedDailySpecial,
            savedMealsRepository.observeSavedMealIds(),
        ) { meal, savedIds ->
            meal?.copy(isSaved = meal.id in savedIds)
        }.stateIn(
            scope = viewModelScope,
            started = WhileUiSubscribed,
            initialValue = null,
        )

    private val _categories = MutableStateFlow<List<CategoryModel>>(emptyList())
    val categories = _categories.asStateFlow()

    private val _regions = MutableStateFlow<List<RegionModel>>(emptyList())
    val regions = _regions.asStateFlow()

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
            val dailySpecialDeferred = async { homeRepository.getDailySpecial() }
            val categoriesDeferred = async { homeRepository.getCategories() }
            val regionsDeferred = async { homeRepository.getRegions() }

            val loadedMeal = dailySpecialDeferred.await()
            val loadedCategories = categoriesDeferred.await()
            val loadedRegions = regionsDeferred.await()

            loadedDailySpecial.value = loadedMeal
            _categories.value = loadedCategories
            _regions.value = loadedRegions
        }
    }
}
