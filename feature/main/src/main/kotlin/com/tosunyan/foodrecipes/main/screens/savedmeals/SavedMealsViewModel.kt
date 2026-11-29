package com.tosunyan.foodrecipes.main.screens.savedmeals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tosunyan.foodrecipes.data.repositories.SavedMealsRepository
import com.tosunyan.foodrecipes.main.utils.WhileUiSubscribed
import com.tosunyan.foodrecipes.model.MealDetailsModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SavedMealsViewModel(
    private val savedMealsRepository: SavedMealsRepository,
) : ViewModel() {

    val savedMeals: StateFlow<List<MealDetailsModel>> =
        savedMealsRepository.observeSavedMeals()
            .stateIn(
                scope = viewModelScope,
                started = WhileUiSubscribed,
                initialValue = emptyList(),
            )

    fun onSaveIconClick(meal: MealDetailsModel) {
        viewModelScope.launch {
            savedMealsRepository.toggleSaved(meal)
        }
    }
}
