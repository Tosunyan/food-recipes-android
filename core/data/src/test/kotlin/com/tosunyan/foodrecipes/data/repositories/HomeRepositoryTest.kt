package com.tosunyan.foodrecipes.data.repositories

import com.tosunyan.foodrecipes.common.logging.Logger
import com.tosunyan.foodrecipes.model.CategoryModel
import com.tosunyan.foodrecipes.model.RegionModel
import com.tosunyan.foodrecipes.network.api.ApiService
import com.tosunyan.foodrecipes.network.data.CategoryDto
import com.tosunyan.foodrecipes.network.data.ListDto
import com.tosunyan.foodrecipes.network.data.MealDetailsDto
import com.tosunyan.foodrecipes.network.data.RegionDto
import com.tosunyan.foodrecipes.testing.TestDispatcherProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HomeRepositoryTest {

    private val mealId = "52772"
    private val otherMealId = "52773"
    private val categoryName = "Seafood"
    private val otherCategoryName = "Beef"
    private val regionName = "British"
    private val otherRegionName = "Italian"

    private val dispatcherProvider = TestDispatcherProvider()
    private val logger = mockk<Logger>(relaxed = true)
    private val apiService = mockk<ApiService>()

    private val repository = createRepository()

    @Test
    fun `getDailySpecial returns the cached meal without loading it again`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getDailySpecial() } returns mealResponse(mealId)
            repository.getDailySpecial()

            val meal = repository.getDailySpecial()

            assertEquals(mealId, meal?.id)
            coVerify(exactly = 1) { apiService.getDailySpecial() }
        }
    }

    @Test
    fun `getDailySpecial loads the meal again in a new repository`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getDailySpecial() } returnsMany listOf(
                mealResponse(mealId),
                mealResponse(otherMealId),
            )
            repository.getDailySpecial()

            val meal = createRepository().getDailySpecial()

            assertEquals(otherMealId, meal?.id)
        }
    }

    @Test
    fun `getDailySpecial returns null when loading fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getDailySpecial() } throws IOException("No network")

            val meal = repository.getDailySpecial()

            assertNull(meal)
        }
    }

    @Test
    fun `getDailySpecial returns null when the response has no meal`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getDailySpecial() } returns ListDto(emptyList())

            val meal = repository.getDailySpecial()

            assertNull(meal)
        }
    }

    @Test
    fun `getDailySpecial loads the meal again after a failed load`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery {
                apiService.getDailySpecial()
            } throws IOException("No network") andThen mealResponse(mealId)
            repository.getDailySpecial()

            val meal = repository.getDailySpecial()

            assertEquals(mealId, meal?.id)
        }
    }

    @Test
    fun `getCategories returns the cached categories without loading them again`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getCategories() } returns categoryResponse(categoryName)
            repository.getCategories()

            val categories = repository.getCategories()

            assertEquals(listOf(categoryName), categories.map(CategoryModel::name))
            coVerify(exactly = 1) { apiService.getCategories() }
        }
    }

    @Test
    fun `getCategories loads the categories again in a new repository`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getCategories() } returnsMany listOf(
                categoryResponse(categoryName),
                categoryResponse(otherCategoryName),
            )
            repository.getCategories()

            val categories = createRepository().getCategories()

            assertEquals(listOf(otherCategoryName), categories.map(CategoryModel::name))
        }
    }

    @Test
    fun `getCategories returns the categories sorted by name`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery {
                apiService.getCategories()
            } returns categoryResponse(categoryName, otherCategoryName)

            val categories = repository.getCategories()

            assertEquals(
                listOf(otherCategoryName, categoryName),
                categories.map(CategoryModel::name),
            )
        }
    }

    @Test
    fun `getCategories returns an empty list when loading fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getCategories() } throws IOException("No network")

            val categories = repository.getCategories()

            assertEquals(emptyList(), categories)
        }
    }

    @Test
    fun `getCategories loads the categories again after a failed load`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery {
                apiService.getCategories()
            } throws IOException("No network") andThen categoryResponse(categoryName)
            repository.getCategories()

            val categories = repository.getCategories()

            assertEquals(listOf(categoryName), categories.map(CategoryModel::name))
        }
    }

    @Test
    fun `getRegions returns the cached regions without loading them again`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getAreas() } returns regionResponse(regionName)
            repository.getRegions()

            val regions = repository.getRegions()

            assertEquals(listOf(regionName), regions.map(RegionModel::name))
            coVerify(exactly = 1) { apiService.getAreas() }
        }
    }

    @Test
    fun `getRegions loads the regions again in a new repository`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getAreas() } returnsMany listOf(
                regionResponse(regionName),
                regionResponse(otherRegionName),
            )
            repository.getRegions()

            val regions = createRepository().getRegions()

            assertEquals(listOf(otherRegionName), regions.map(RegionModel::name))
        }
    }

    @Test
    fun `getRegions returns an empty list when loading fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getAreas() } throws IOException("No network")

            val regions = repository.getRegions()

            assertEquals(emptyList(), regions)
        }
    }

    @Test
    fun `getRegions loads the regions again after a failed load`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery {
                apiService.getAreas()
            } throws IOException("No network") andThen regionResponse(regionName)
            repository.getRegions()

            val regions = repository.getRegions()

            assertEquals(listOf(regionName), regions.map(RegionModel::name))
        }
    }

    private fun createRepository(): HomeRepository {
        return HomeRepository(
            dispatcherProvider = dispatcherProvider,
            apiService = apiService,
            logger = logger,
        )
    }

    private fun mealResponse(id: String): ListDto<MealDetailsDto> {
        val meal = mockk<MealDetailsDto>(relaxed = true) {
            every { idMeal } returns id
        }

        return ListDto(listOf(meal))
    }

    private fun categoryResponse(vararg names: String): ListDto<CategoryDto> {
        return ListDto(
            names.map { name ->
                CategoryDto(
                    strCategory = name,
                    strCategoryThumb = "",
                    strCategoryDescription = "",
                )
            },
        )
    }

    private fun regionResponse(vararg names: String): ListDto<RegionDto> {
        return ListDto(names.map { name -> RegionDto(strArea = name) })
    }
}
