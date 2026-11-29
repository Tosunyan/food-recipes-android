package com.tosunyan.foodrecipes.main.screens.meals

import com.tosunyan.foodrecipes.data.repositories.MealRepository
import com.tosunyan.foodrecipes.model.CategoryModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.testing.FakeSavedMealsRepository
import com.tosunyan.foodrecipes.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MealsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val categoryName = "Seafood"
    private val category = CategoryModel(name = categoryName, thumbnail = "", description = "")
    private val meal = MealModel(id = "52772")

    private val savedMealsRepository = FakeSavedMealsRepository()
    private val mealRepository = mockk<MealRepository>()

    private val viewModel by lazy {
        MealsViewModel(mealRepository, savedMealsRepository)
    }

    @Test
    fun `onArgumentsReceive keeps the loaded meals when called again with the same arguments`() {
        runTest(mainDispatcherRule.testDispatcher) {
            var loadCount = 0
            coEvery { mealRepository.filterMealsByCategory(categoryName) } coAnswers {
                if (++loadCount > 1) awaitCancellation()
                listOf(meal)
            }
            backgroundScope.launch { viewModel.screenState.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            viewModel.onArgumentsReceive(category, null)

            viewModel.onArgumentsReceive(category, null)

            coVerify(exactly = 1) { mealRepository.filterMealsByCategory(categoryName) }
            assertFalse(viewModel.screenState.value.isLoading)
            assertEquals(listOf(meal), viewModel.screenState.value.meals)
        }
    }

    @Test
    fun `onArgumentsReceive loads the meals again after a failed load`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery {
                mealRepository.filterMealsByCategory(categoryName)
            } returnsMany listOf(null, listOf(meal))
            backgroundScope.launch { viewModel.screenState.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            viewModel.onArgumentsReceive(category, null)
            assertEquals(emptyList(), viewModel.screenState.value.meals)

            viewModel.onArgumentsReceive(category, null)

            coVerify(exactly = 2) { mealRepository.filterMealsByCategory(categoryName) }
            assertEquals(listOf(meal), viewModel.screenState.value.meals)
        }
    }

    @Test
    fun `screenState updates the saved status of meals when saved IDs change`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { mealRepository.filterMealsByCategory(categoryName) } returns listOf(meal)
            backgroundScope.launch { viewModel.screenState.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            viewModel.onArgumentsReceive(category, null)

            savedMealsRepository.savedMealIds.emit(setOf(meal.id))

            assertTrue(viewModel.screenState.value.meals.single().isSaved)
            coVerify(exactly = 1) { mealRepository.filterMealsByCategory(categoryName) }
        }
    }
}
