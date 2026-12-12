package com.tosunyan.foodrecipes.main.screens.mealdetails

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cafe.adriel.voyager.navigator.Navigator
import com.tosunyan.foodrecipes.data.mappers.toMealDetailsModel
import com.tosunyan.foodrecipes.data.repositories.MealRepository
import com.tosunyan.foodrecipes.data.repositories.SavedMealsRepository
import com.tosunyan.foodrecipes.model.CategoryModel
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.model.RegionModel
import com.tosunyan.foodrecipes.model.SaveableMeal
import com.tosunyan.foodrecipes.main.screens.meals.MealsScreen
import com.tosunyan.foodrecipes.main.utils.WhileUiSubscribed
import com.tosunyan.foodrecipes.main.utils.pushIfNotCurrent
import com.tosunyan.foodrecipes.ui.utils.openLink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MealDetailsViewModel(
    private val repository: MealRepository,
    private val savedMealsRepository: SavedMealsRepository,
) : ViewModel() {

    /** Screen state without the live saved status. */
    private val baseScreenState = MutableStateFlow(
        MealDetailsScreenState(
            onSaveButtonClick = ::onSaveButtonClick,
            onShareButtonClick = ::onShareButtonClick,
            onSharingOptionsDialogDismiss = ::onSharingOptionsDialogDismiss,
        ),
    )

    private var lastSavedMealIds: Set<String>? = null

    // Starts from the last saved IDs, so a restart doesn't show the meal's own (stale) state. On
    // the first start there are none (null), so the meal keeps the state it was opened with.
    val screenState: StateFlow<MealDetailsScreenState> =
        combine(
            baseScreenState,
            savedMealsRepository.observeSavedMealIds()
                .onEach { lastSavedMealIds = it }
                .onStart<Set<String>?> { emit(lastSavedMealIds) },
        ) { state, savedIds ->
            if (savedIds == null) return@combine state

            state.copy(meal = state.meal.copy(isSaved = state.meal.id in savedIds))
        }.stateIn(
            scope = viewModelScope,
            started = WhileUiSubscribed,
            initialValue = baseScreenState.value,
        )

    private var loadedMealId: String? = null
    private var mealToSave: SaveableMeal? = null

    fun setNavigator(navigator: Navigator) {
        baseScreenState.update { state ->
            state.copy(
                onBackButtonClick = navigator::pop,
                onCategoryClick = {
                    MealsScreen(category = CategoryModel(it, "", ""))
                        .let(navigator::pushIfNotCurrent)
                },
                onRegionClick = {
                    MealsScreen(region = RegionModel(it))
                        .let(navigator::pushIfNotCurrent)
                },
            )
        }
    }

    fun setContext(context: Context) {
        baseScreenState.update {
            it.copy(
                onYoutubeClick = context::openLink,
                onSourceClick = context::openLink,
            )
        }
    }

    fun onArgumentsReceive(
        mealModel: MealModel?,
        mealDetailsModel: MealDetailsModel?,
    ) {
        val mealId = mealModel?.id ?: mealDetailsModel?.id
        if (mealId == loadedMealId) return

        loadedMealId = mealId

        when {
            mealModel != null -> onMealModelReceive(mealModel)
            mealDetailsModel != null -> onMealDetailsReceive(mealDetailsModel)
        }
    }

    private fun onSharingOptionsDialogDismiss() {
        baseScreenState.update { it.copy(isSharingOptionsDialogVisible = false) }
    }

    private fun onShareButtonClick() {
        baseScreenState.update { it.copy(isSharingOptionsDialogVisible = true) }
    }

    private fun onSaveButtonClick() {
        val meal = mealToSave ?: return

        viewModelScope.launch {
            savedMealsRepository.toggleSaved(meal)
        }
    }

    // Saving a MealModel loads its details first, so it's kept until the details are loaded here
    private fun onMealModelReceive(meal: MealModel) {
        mealToSave = meal
        setMealDetails(meal.toMealDetailsModel())
        getMealDetailsFromApi(meal.id)
    }

    private fun onMealDetailsReceive(mealDetails: MealDetailsModel) {
        mealToSave = mealDetails
        setMealDetails(mealDetails)
    }

    private fun setMealDetails(mealDetails: MealDetailsModel) {
        baseScreenState.update { it.copy(meal = mealDetails) }
    }

    private fun getMealDetailsFromApi(id: String) {
        viewModelScope.launch {
            val result = repository.getMealDetails(id)
            if (result == null) {
                loadedMealId = null
                return@launch
            }

            mealToSave = result
            setMealDetails(result)
        }
    }
}
