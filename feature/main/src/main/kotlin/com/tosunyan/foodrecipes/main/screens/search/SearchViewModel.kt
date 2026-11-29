package com.tosunyan.foodrecipes.main.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inconceptlabs.designsystem.components.emptyitem.EmptyItemData
import com.tosunyan.foodrecipes.common.utils.replace
import com.tosunyan.foodrecipes.data.repositories.SearchRepository
import com.tosunyan.foodrecipes.main.R
import com.tosunyan.foodrecipes.main.helpers.MealSavingHelper
import com.tosunyan.foodrecipes.model.MealDetailsModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: SearchRepository,
    private val mealSavingHelper: MealSavingHelper,
) : ViewModel() {

    private val _meals = MutableStateFlow<List<MealDetailsModel>>(emptyList())
    val meals = _meals.asStateFlow()

    private val _searchInput = MutableStateFlow("")
    val searchInput = _searchInput.asStateFlow()

    val emptyItemData: StateFlow<EmptyItemData?> =
        combine(_meals, _searchInput) { items, input ->
            when {
                input.isBlank() -> blankSearchEmptyItemData
                items.isEmpty() -> noResultsEmptyItemData
                else -> null
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = blankSearchEmptyItemData
        )

    init {
        _searchInput
            .debounce { if (it.isBlank()) 0L else SearchDebounce }
            .mapLatest { if (it.isBlank()) emptyList() else repository.searchMeals(it) }
            .onEach { _meals.value = it }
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
            mealSavingHelper.toggleSavedState(meal) { isSaved ->
                _meals.update { meals ->
                    meals.replace(meal) { it.copy(isSaved = isSaved) }
                }
            }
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
