package com.tosunyan.foodrecipes.main.screens.savedmeals

import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.SaveableMeal
import com.tosunyan.foodrecipes.testing.FakeSavedMealsRepository
import com.tosunyan.foodrecipes.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class SavedMealsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val mealId = "52772"
    private val meal = MealDetailsModel(id = mealId)

    private val savedMealsRepository = FakeSavedMealsRepository()

    private val viewModel by lazy {
        SavedMealsViewModel(savedMealsRepository)
    }

    @Test
    fun `savedMeals shows the meals the repository emits`() {
        runTest(mainDispatcherRule.testDispatcher) {
            backgroundScope.launch { viewModel.savedMeals.collect {} }

            savedMealsRepository.savedMeals.emit(listOf(meal))

            assertEquals(listOf(meal), viewModel.savedMeals.value)
        }
    }

    @Test
    fun `onSaveIconClick toggles the saved state of the meal`() {
        runTest(mainDispatcherRule.testDispatcher) {
            viewModel.onSaveIconClick(meal)

            assertEquals<SaveableMeal>(meal, savedMealsRepository.toggledMeals.single())
        }
    }
}
