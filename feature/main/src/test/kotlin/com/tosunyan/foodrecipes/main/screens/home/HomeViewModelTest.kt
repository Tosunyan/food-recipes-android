package com.tosunyan.foodrecipes.main.screens.home

import com.tosunyan.foodrecipes.data.repositories.HomeRepository
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.testing.FakeSavedMealsRepository
import com.tosunyan.foodrecipes.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val mealId = "52772"

    private val savedMealsRepository = FakeSavedMealsRepository()

    private val homeRepository = mockk<HomeRepository> {
        coEvery { getRandomMeal() } returns MealDetailsModel(id = mealId)
        coEvery { getCategories() } returns emptyList()
        coEvery { getRegions() } returns emptyList()
    }

    private val viewModel by lazy {
        HomeViewModel(homeRepository, savedMealsRepository)
    }

    @Test
    fun `randomMeal updates the saved status when saved IDs change`() {
        runTest(mainDispatcherRule.testDispatcher) {
            backgroundScope.launch { viewModel.randomMeal.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            assertEquals(false, viewModel.randomMeal.value?.isSaved)

            savedMealsRepository.savedMealIds.emit(setOf(mealId))

            assertEquals(true, viewModel.randomMeal.value?.isSaved)
        }
    }
}
