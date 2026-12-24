package com.tosunyan.foodrecipes.data.repositories

import com.tosunyan.foodrecipes.common.logging.Logger
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.network.api.ApiService
import com.tosunyan.foodrecipes.network.data.ListDto
import com.tosunyan.foodrecipes.network.data.MealDetailsDto
import com.tosunyan.foodrecipes.network.data.MealDto
import com.tosunyan.foodrecipes.testing.TestDispatcherProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MealRepositoryTest {

    private val mealId = "52772"
    private val mealName = "Teriyaki Chicken"
    private val categoryName = "Chicken"
    private val areaName = "Japanese"
    private val meal = MealModel(id = mealId, name = mealName)

    private val mealsResponse = ListDto(
        listOf(MealDto(idMeal = mealId, strMeal = mealName, strMealThumb = "")),
    )

    private val dispatcherProvider = TestDispatcherProvider()
    private val logger = mockk<Logger>(relaxed = true)
    private val apiService = mockk<ApiService>()

    private val repository = MealRepository(
        dispatcherProvider = dispatcherProvider,
        apiService = apiService,
        logger = logger,
    )

    @Test
    fun `filterMealsByCategory returns the meals of the category`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.filterMealsByCategory(categoryName) } returns mealsResponse

            val meals = repository.filterMealsByCategory(categoryName)

            assertEquals(listOf(meal), meals)
        }
    }

    @Test
    fun `filterMealsByCategory returns null when loading fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery {
                apiService.filterMealsByCategory(categoryName)
            } throws IOException("No network")

            val meals = repository.filterMealsByCategory(categoryName)

            assertNull(meals)
        }
    }

    @Test
    fun `filterMealsByArea returns the meals of the area`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.filterMealsByArea(areaName) } returns mealsResponse

            val meals = repository.filterMealsByArea(areaName)

            assertEquals(listOf(meal), meals)
        }
    }

    @Test
    fun `filterMealsByArea returns null when loading fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.filterMealsByArea(areaName) } throws IOException("No network")

            val meals = repository.filterMealsByArea(areaName)

            assertNull(meals)
        }
    }

    @Test
    fun `getMealDetails returns the details of the meal`() {
        runTest(dispatcherProvider.testDispatcher) {
            val mealDetailsDto = mockk<MealDetailsDto>(relaxed = true) {
                every { idMeal } returns mealId
            }
            coEvery { apiService.getMealDetails(mealId) } returns ListDto(listOf(mealDetailsDto))

            val mealDetails = repository.getMealDetails(mealId)

            assertEquals(mealId, mealDetails?.id)
        }
    }

    @Test
    fun `getMealDetails returns null when the meal isn't found`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getMealDetails(mealId) } returns ListDto(emptyList())

            val mealDetails = repository.getMealDetails(mealId)

            assertNull(mealDetails)
        }
    }
}
