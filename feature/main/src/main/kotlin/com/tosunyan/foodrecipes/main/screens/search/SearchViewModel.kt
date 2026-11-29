package com.tosunyan.foodrecipes.main.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inconceptlabs.designsystem.components.emptyitem.EmptyItemData
import com.tosunyan.foodrecipes.data.repositories.SavedMealsRepository
import com.tosunyan.foodrecipes.data.repositories.SearchRepository
import com.tosunyan.foodrecipes.main.R
import com.tosunyan.foodrecipes.main.utils.WhileUiSubscribed
import com.tosunyan.foodrecipes.model.MealDetailsModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: SearchRepository,
    private val savedMealsRepository: SavedMealsRepository,
) : ViewModel() {

    private val searchResults = MutableStateFlow<List<MealDetailsModel>>(emptyList())
    val meals: StateFlow<List<MealDetailsModel>> =
        combine(
            searchResults,
            savedMealsRepository.observeSavedMealIds(),
        ) { meals, savedIds ->
            meals.map { it.copy(isSaved = it.id in savedIds) }
        }.stateIn(
            scope = viewModelScope,
            started = WhileUiSubscribed,
            initialValue = emptyList(),
        )

    private val _searchInput = MutableStateFlow("")
    val searchInput = _searchInput.asStateFlow()

    val emptyItemData: StateFlow<EmptyItemData?> =
        combine(searchResults, _searchInput) { items, input ->
            when {
                input.isBlank() -> blankSearchEmptyItemData
                items.isEmpty() -> noResultsEmptyItemData
                else -> null
            }
        }.stateIn(
            scope = viewModelScope,
            started = WhileUiSubscribed,
            initialValue = blankSearchEmptyItemData,
        )

    init {
        _searchInput
            .debounce { if (it.isBlank()) 0L else SearchDebounce }
            .mapLatest { if (it.isBlank()) emptyList() else repository.searchMeals(it) }
            .onEach { searchResults.value = it }
            .launchIn(viewModelScope)
    }

    fun onSearchInputChange(text: String = "") {
        _searchInput.value = text
    }

    fun onSearchCloseClick() {
        onSearchInputChange()
    }

    fun onSaveIconClick(meal: MealDetailsModel) {
        viewModelScope.launch {
            savedMealsRepository.toggleSaved(meal)
        }
    }

    companion object {

        private const val SearchDebounce = 400L

        private val blankSearchEmptyItemData = EmptyItemData(
            iconId = R.drawable.ic_search,
            titleId = R.string.search_get_started_title,
            descriptionId = R.string.search_get_started_description,
        )

        private val noResultsEmptyItemData = EmptyItemData(
            iconId = R.drawable.ic_file_error,
            titleId = R.string.search_no_results_title,
            descriptionId = R.string.search_no_results_description,
        )
    }
}
