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
        coEvery { getDailySpecial() } returns MealDetailsModel(id = mealId)
        coEvery { getCategories() } returns emptyList()
        coEvery { getRegions() } returns emptyList()
    }

    private val viewModel by lazy {
        HomeViewModel(homeRepository, savedMealsRepository)
    }

    @Test
    fun `dailySpecial updates the saved status when saved IDs change`() {
        runTest(mainDispatcherRule.testDispatcher) {
            backgroundScope.launch { viewModel.dailySpecial.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            assertEquals(false, viewModel.dailySpecial.value?.isSaved)

            savedMealsRepository.savedMealIds.emit(setOf(mealId))

            assertEquals(true, viewModel.dailySpecial.value?.isSaved)
        }
    }
}
