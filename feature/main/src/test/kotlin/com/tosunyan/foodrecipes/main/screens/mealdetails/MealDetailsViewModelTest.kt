package com.tosunyan.foodrecipes.main.screens.mealdetails

import com.tosunyan.foodrecipes.data.repositories.MealRepository
import com.tosunyan.foodrecipes.main.utils.StopTimeout
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.model.SaveableMeal
import com.tosunyan.foodrecipes.testing.FakeSavedMealsRepository
import com.tosunyan.foodrecipes.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class MealDetailsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val mealId = "52772"
    private val meal = MealModel(id = mealId)
    private val mealDetails = MealDetailsModel(id = mealId, instructions = "Preheat the oven.")

    private val savedMealsRepository = FakeSavedMealsRepository()
    private val mealRepository = mockk<MealRepository>()

    private val viewModel by lazy {
        MealDetailsViewModel(mealRepository, savedMealsRepository)
    }

    @Test
    fun `screenState keeps the opened saved status until saved IDs load`() {
        runTest(mainDispatcherRule.testDispatcher) {
            backgroundScope.launch { viewModel.screenState.collect {} }
            viewModel.onArgumentsReceive(null, mealDetails.copy(isSaved = true))
            assertTrue(viewModel.screenState.value.meal.isSaved)

            savedMealsRepository.savedMealIds.emit(emptySet())

            assertFalse(viewModel.screenState.value.meal.isSaved)
        }
    }

    @Test
    fun `screenState keeps the last saved IDs when collected again`() {
        runTest(mainDispatcherRule.testDispatcher) {
            val savedMealsRepository = FakeSavedMealsRepository(replay = 0)
            val viewModel = MealDetailsViewModel(mealRepository, savedMealsRepository)
            viewModel.onArgumentsReceive(null, mealDetails)
            val collection = backgroundScope.launch { viewModel.screenState.collect {} }
            savedMealsRepository.savedMealIds.emit(setOf(mealId))
            collection.cancel()
            delay(StopTimeout + 1.seconds)

            backgroundScope.launch { viewModel.screenState.collect {} }

            assertTrue(viewModel.screenState.value.meal.isSaved)
        }
    }

    @Test
    fun `onArgumentsReceive loads the details once when called again with the same meal`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { mealRepository.getMealDetails(mealId) } returns mealDetails
            backgroundScope.launch { viewModel.screenState.collect {} }
            savedMealsRepository.savedMealIds.emit(emptySet())
            viewModel.onArgumentsReceive(meal, null)

            viewModel.onArgumentsReceive(meal, null)

            coVerify(exactly = 1) { mealRepository.getMealDetails(mealId) }
            assertEquals(mealDetails, viewModel.screenState.value.meal)
        }
    }

    @Test
    fun `onSaveButtonClick toggles the opened meal when its details failed to load`() {
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { mealRepository.getMealDetails(mealId) } returns null
            viewModel.onArgumentsReceive(meal, null)

            viewModel.screenState.value.onSaveButtonClick()

            assertEquals<SaveableMeal>(meal, savedMealsRepository.toggledMeals.single())
        }
    }
}
