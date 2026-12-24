package com.tosunyan.foodrecipes.data.repositories

import com.tosunyan.foodrecipes.common.logging.Logger
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.network.api.ApiService
import com.tosunyan.foodrecipes.network.data.ListDto
import com.tosunyan.foodrecipes.network.data.MealDetailsDto
import com.tosunyan.foodrecipes.testing.TestDispatcherProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchRepositoryTest {

    private val mealId = "52772"
    private val letter = 'a'
    private val nameQuery = "Sushi"

    private val mealDetailsDto = mockk<MealDetailsDto>(relaxed = true) {
        every { idMeal } returns mealId
    }
    private val mealsResponse = ListDto(listOf(mealDetailsDto))

    private val dispatcherProvider = TestDispatcherProvider()
    private val logger = mockk<Logger>(relaxed = true)
    private val apiService = mockk<ApiService>()

    private val repository = SearchRepository(
        dispatcherProvider = dispatcherProvider,
        apiService = apiService,
        logger = logger,
    )

    @Test
    fun `searchMeals searches by first letter when the query has one character`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.searchMealByFirstLetter(letter) } returns mealsResponse

            val meals = repository.searchMeals(letter.toString())

            assertEquals(listOf(mealId), meals.map(MealDetailsModel::id))
        }
    }

    @Test
    fun `searchMeals searches by name when the query is longer`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.searchMealByName(nameQuery) } returns mealsResponse

            val meals = repository.searchMeals(nameQuery)

            assertEquals(listOf(mealId), meals.map(MealDetailsModel::id))
        }
    }

    @Test
    fun `searchMeals returns an empty list when loading fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.searchMealByName(nameQuery) } throws IOException("No network")

            val meals = repository.searchMeals(nameQuery)

            assertEquals(emptyList(), meals)
        }
    }
}
