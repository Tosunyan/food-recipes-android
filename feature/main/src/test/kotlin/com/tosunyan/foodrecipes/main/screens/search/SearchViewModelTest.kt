package com.tosunyan.foodrecipes.main.screens.search

import com.tosunyan.foodrecipes.data.repositories.SearchRepository
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.SaveableMeal
import com.tosunyan.foodrecipes.testing.FakeSavedMealsRepository
import com.tosunyan.foodrecipes.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val mealId = "52772"
    private val query = "Sushi"
    private val partialQuery = "Su"
    private val meal = MealDetailsModel(id = mealId)

    // Longer than the search debounce
    private val typingPause = 1.seconds

    private val savedMealsRepository = FakeSavedMealsRepository()
    private val searchRepository = mockk<SearchRepository>()

    private val viewModel by lazy {
        SearchViewModel(searchRepository, savedMealsRepository)
    }

    @Test
    fun `onSearchInputChange shows the found meals after the input settles`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { searchRepository.searchMeals(query) } returns listOf(meal)
            backgroundScope.launch { viewModel.meals.collect {} }
            backgroundScope.launch { viewModel.emptyItemData.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())

            viewModel.onSearchInputChange(query)
            delay(typingPause)

            assertEquals(listOf(meal), viewModel.meals.value)
        }
    }

    @Test
    fun `onSearchInputChange searches only the last input when typing quickly`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { searchRepository.searchMeals(query) } returns listOf(meal)
            backgroundScope.launch { viewModel.meals.collect {} }
            backgroundScope.launch { viewModel.emptyItemData.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())

            viewModel.onSearchInputChange(partialQuery)
            viewModel.onSearchInputChange(query)
            delay(typingPause)

            coVerify(exactly = 0) { searchRepository.searchMeals(partialQuery) }
            coVerify(exactly = 1) { searchRepository.searchMeals(query) }
        }
    }

    @Test
    fun `onSearchInputChange shows the latest results while an earlier search is pending`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { searchRepository.searchMeals(partialQuery) } coAnswers { awaitCancellation() }
            coEvery { searchRepository.searchMeals(query) } returns listOf(meal)
            backgroundScope.launch { viewModel.meals.collect {} }
            backgroundScope.launch { viewModel.emptyItemData.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            viewModel.onSearchInputChange(partialQuery)
            delay(typingPause)

            viewModel.onSearchInputChange(query)
            delay(typingPause)

            assertEquals(listOf(meal), viewModel.meals.value)
        }
    }

    @Test
    fun `onSearchCloseClick clears the search and shows the get started item`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { searchRepository.searchMeals(query) } returns listOf(meal)
            backgroundScope.launch { viewModel.meals.collect {} }
            backgroundScope.launch { viewModel.emptyItemData.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            val getStartedItem = assertNotNull(viewModel.emptyItemData.value)
            viewModel.onSearchInputChange(query)
            delay(typingPause)

            viewModel.onSearchCloseClick()

            assertEquals("", viewModel.searchInput.value)
            assertEquals(emptyList(), viewModel.meals.value)
            assertSame(getStartedItem, viewModel.emptyItemData.value)
            coVerify(exactly = 1) { searchRepository.searchMeals(query) }
        }
    }

    @Test
    fun `emptyItemData replaces the get started item when the search finds nothing`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { searchRepository.searchMeals(query) } returns emptyList()
            backgroundScope.launch { viewModel.meals.collect {} }
            backgroundScope.launch { viewModel.emptyItemData.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            val getStartedItem = assertNotNull(viewModel.emptyItemData.value)

            viewModel.onSearchInputChange(query)
            delay(typingPause)

            val noResultsItem = assertNotNull(viewModel.emptyItemData.value)
            assertNotSame(getStartedItem, noResultsItem)
        }
    }

    @Test
    fun `emptyItemData hides the empty item when the search finds meals`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { searchRepository.searchMeals(query) } returns listOf(meal)
            backgroundScope.launch { viewModel.meals.collect {} }
            backgroundScope.launch { viewModel.emptyItemData.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())

            viewModel.onSearchInputChange(query)
            delay(typingPause)

            assertNull(viewModel.emptyItemData.value)
        }
    }

    @Test
    fun `meals updates the saved status when saved IDs change`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { searchRepository.searchMeals(query) } returns listOf(meal)
            backgroundScope.launch { viewModel.meals.collect {} }
            backgroundScope.launch { viewModel.emptyItemData.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            viewModel.onSearchInputChange(query)
            delay(typingPause)

            savedMealsRepository.savedMealIds.emit(setOf(mealId))

            assertTrue(viewModel.meals.value.single().isSaved)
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
