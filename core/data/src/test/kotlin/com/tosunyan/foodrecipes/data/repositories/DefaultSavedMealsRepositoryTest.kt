package com.tosunyan.foodrecipes.data.repositories

import androidx.room.withTransaction
import com.tosunyan.foodrecipes.common.logging.Logger
import com.tosunyan.foodrecipes.database.MealDatabase
import com.tosunyan.foodrecipes.database.dao.IngredientDao
import com.tosunyan.foodrecipes.database.dao.MealDao
import com.tosunyan.foodrecipes.database.model.IngredientEntity
import com.tosunyan.foodrecipes.database.model.MealEntity
import com.tosunyan.foodrecipes.database.model.MealWithIngredients
import com.tosunyan.foodrecipes.model.IngredientModel
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.network.api.ApiService
import com.tosunyan.foodrecipes.network.data.ListDto
import com.tosunyan.foodrecipes.network.data.MealDetailsDto
import com.tosunyan.foodrecipes.testing.TestDispatcherProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefaultSavedMealsRepositoryTest {

    private val mealId = "52772"
    private val ingredientId = "1"

    private val dispatcherProvider = TestDispatcherProvider()
    private val mealDao = FakeMealDao()
    private val ingredientDao = FakeIngredientDao()
    private val logger = RecordingLogger()

    private val database = mockk<MealDatabase> {
        every { mealDao } returns this@DefaultSavedMealsRepositoryTest.mealDao
        every { ingredientDao } returns this@DefaultSavedMealsRepositoryTest.ingredientDao
    }

    private val apiService = mockk<ApiService> {
        coEvery { getMealDetails(mealId) } returns ListDto(listOf(mealDetailsDto(mealId)))
    }

    private val repository = DefaultSavedMealsRepository(
        dispatcherProvider = dispatcherProvider,
        apiService = apiService,
        database = database,
        logger = logger,
    )

    // withTransaction is an extension in Room's RoomDatabaseKt facade that needs a real database,
    // so it's stubbed to run the block directly
    @BeforeTest
    fun setUp() {
        mockkStatic(RoomDatabaseFacade)
        coEvery { database.withTransaction(any<suspend () -> Unit>()) } coAnswers {
            secondArg<suspend () -> Unit>().invoke()
        }
    }

    @AfterTest
    fun tearDown() {
        unmockkStatic(RoomDatabaseFacade)
    }

    @Test
    fun `toggleSaved saves the meal with loaded details when it isn't saved`() {
        runTest(dispatcherProvider.testDispatcher) {
            val staleMeal = MealModel(id = mealId, isSaved = true)

            repository.toggleSaved(staleMeal)

            assertTrue(mealId in mealDao.meals.value)
            coVerify(exactly = 1) { apiService.getMealDetails(mealId) }
        }
    }

    @Test
    fun `toggleSaved saves meal details without loading them when they aren't saved`() {
        runTest(dispatcherProvider.testDispatcher) {
            val ingredient = IngredientModel(id = ingredientId, name = "", quantity = "")
            val mealDetails = MealDetailsModel(id = mealId, ingredients = listOf(ingredient))

            repository.toggleSaved(mealDetails)

            assertTrue(mealId in mealDao.meals.value)
            assertEquals(listOf(ingredientId), ingredientDao.ingredients.map { it.id })
            coVerify(exactly = 0) { apiService.getMealDetails(any()) }
        }
    }

    @Test
    fun `toggleSaved removes the meal when it's saved`() {
        runTest(dispatcherProvider.testDispatcher) {
            repository.toggleSaved(MealDetailsModel(id = mealId))
            val staleMeal = MealModel(id = mealId, isSaved = false)

            repository.toggleSaved(staleMeal)

            assertFalse(mealId in mealDao.meals.value)
        }
    }

    @Test
    fun `toggleSaved ignores a toggle while the meal is being toggled`() {
        runTest(dispatcherProvider.testDispatcher) {
            val meal = MealModel(id = mealId)
            val savedMealIds = collectSavedMealIds(backgroundScope)
            val mealDetailsLoad = CompletableDeferred<Unit>()
            coEvery { apiService.getMealDetails(mealId) } coAnswers {
                mealDetailsLoad.await()
                ListDto(listOf(mealDetailsDto(mealId)))
            }
            launch { repository.toggleSaved(meal) }

            launch { repository.toggleSaved(meal) }
            mealDetailsLoad.complete(Unit)

            assertEquals(1, mealDao.insertCount)
            assertTrue(mealId in mealDao.meals.value)
            assertEquals(setOf(mealId), savedMealIds.value)
        }
    }

    @Test
    fun `toggleSaved logs an error and keeps the meal unsaved when loading details fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            coEvery { apiService.getMealDetails(mealId) } throws IOException("No network")

            repository.toggleSaved(MealModel(id = mealId))

            assertFalse(mealId in mealDao.meals.value)
            assertEquals(1, logger.errors.size)
        }
    }

    @Test
    fun `observeSavedMealIds shows the meal saved while saving and reverts when saving fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            val savedMealIds = collectSavedMealIds(backgroundScope)
            val mealDetailsLoad = CompletableDeferred<Unit>()
            coEvery { apiService.getMealDetails(mealId) } coAnswers {
                mealDetailsLoad.await()
                throw IOException("No network")
            }
            launch { repository.toggleSaved(MealModel(id = mealId)) }
            assertTrue(mealId in savedMealIds.value)

            mealDetailsLoad.complete(Unit)

            assertFalse(mealId in savedMealIds.value)
        }
    }

    @Test
    fun `observeSavedMealIds reverts when saving is cancelled`() {
        runTest(dispatcherProvider.testDispatcher) {
            val savedMealIds = collectSavedMealIds(backgroundScope)
            coEvery { apiService.getMealDetails(mealId) } coAnswers {
                CompletableDeferred<Unit>().await()
                ListDto(listOf(mealDetailsDto(mealId)))
            }
            val toggling = launch { repository.toggleSaved(MealModel(id = mealId)) }
            assertTrue(mealId in savedMealIds.value)

            toggling.cancel()

            assertFalse(mealId in savedMealIds.value)
        }
    }

    @Test
    fun `observeSavedMealIds keeps a saved meal shown until the stored IDs include it`() {
        runTest(dispatcherProvider.testDispatcher) {
            val savedMealIds = collectSavedMealIds(backgroundScope)
            mealDao.isObservationPaused.value = true

            repository.toggleSaved(MealDetailsModel(id = mealId))

            assertTrue(mealId in savedMealIds.value)
        }
    }

    @Test
    fun `observeSavedMealIds keeps a saved meal shown when the stored IDs are stale`() {
        runTest(dispatcherProvider.testDispatcher) {
            val savedMealIds = collectSavedMealIds(backgroundScope)
            repository.toggleSaved(MealDetailsModel(id = mealId))
            repository.toggleSaved(MealDetailsModel(id = mealId))
            mealDao.observedMealIds.value = listOf(mealId)
            coEvery { apiService.getMealDetails(mealId) } coAnswers {
                CompletableDeferred<Unit>().await()
                ListDto(listOf(mealDetailsDto(mealId)))
            }
            backgroundScope.launch { repository.toggleSaved(MealModel(id = mealId)) }

            mealDao.observedMealIds.value = emptyList()

            assertTrue(mealId in savedMealIds.value)
        }
    }

    @Test
    fun `observeSavedMealIds keeps the previous state when a later toggle fails`() {
        runTest(dispatcherProvider.testDispatcher) {
            val savedMealIds = collectSavedMealIds(backgroundScope)
            mealDao.isObservationPaused.value = true
            repository.toggleSaved(MealDetailsModel(id = mealId))
            mealDao.deleteFailure = IOException("Disk error")

            repository.toggleSaved(MealDetailsModel(id = mealId))

            assertTrue(mealId in savedMealIds.value)
        }
    }

    @Test
    fun `observeSavedMealIds shows the written state when cancelled during the write`() {
        runTest(dispatcherProvider.testDispatcher) {
            val savedMealIds = collectSavedMealIds(backgroundScope)
            repository.toggleSaved(MealDetailsModel(id = mealId))
            mealDao.isObservationPaused.value = true
            val deleteGate = CompletableDeferred<Unit>()
            mealDao.deleteGate = deleteGate
            val toggling = launch { repository.toggleSaved(MealDetailsModel(id = mealId)) }
            toggling.cancel()

            deleteGate.complete(Unit)
            toggling.join()

            assertFalse(mealId in mealDao.meals.value)
            assertFalse(mealId in savedMealIds.value)
        }
    }

    @Test
    fun `toggleSaved skips the write when cancelled before it starts`() {
        runTest(dispatcherProvider.testDispatcher) {
            val savedMealIds = collectSavedMealIds(backgroundScope)
            val checkGate = CompletableDeferred<Unit>()
            mealDao.checkGate = checkGate
            val toggling = launch { repository.toggleSaved(MealDetailsModel(id = mealId)) }
            toggling.cancel()

            checkGate.complete(Unit)
            toggling.join()

            assertEquals(0, mealDao.insertCount)
            assertFalse(mealId in savedMealIds.value)
        }
    }

    private fun collectSavedMealIds(scope: CoroutineScope): StateFlow<Set<String>> {
        return repository.observeSavedMealIds().stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = emptySet(),
        )
    }

    private fun mealDetailsDto(id: String): MealDetailsDto {
        return mockk<MealDetailsDto>(relaxed = true) {
            every { idMeal } returns id
        }
    }

    private class FakeMealDao : MealDao {

        val meals = MutableStateFlow(emptyMap<String, MealEntity>())
        val isObservationPaused = MutableStateFlow(false)

        // Overrides the IDs the DAO emits, as a Room query that lags behind the writes
        val observedMealIds = MutableStateFlow<List<String>?>(null)
        var insertCount = 0
        var deleteFailure: Exception? = null
        var deleteGate: CompletableDeferred<Unit>? = null
        var checkGate: CompletableDeferred<Unit>? = null

        override fun observeMeals(): Flow<List<MealWithIngredients>> {
            return emptyFlow()
        }

        override fun observeMealIds(): Flow<List<String>> {
            return combine(meals, isObservationPaused, observedMealIds) { meals, isPaused, ids ->
                (ids ?: meals.keys.toList()).takeUnless { isPaused }
            }.filterNotNull()
        }

        override suspend fun checkMealExists(id: String): Boolean {
            checkGate?.let { withContext(NonCancellable) { it.await() } }
            return id in meals.value
        }

        override suspend fun insert(meal: MealEntity) {
            insertCount++
            meals.value += meal.id to meal
        }

        override suspend fun deleteById(id: String) {
            deleteFailure?.let { throw it }
            meals.value -= id
            deleteGate?.await()
        }
    }

    private class FakeIngredientDao : IngredientDao {

        val ingredients = mutableListOf<IngredientEntity>()

        override suspend fun insert(ingredients: List<IngredientEntity>) {
            this.ingredients += ingredients
        }
    }

    private class RecordingLogger : Logger {

        val errors = mutableListOf<String>()

        override fun info(tag: String, message: String) {}

        override fun error(tag: String, message: String, throwable: Throwable?) {
            errors += message
        }
    }

    private companion object {

        const val RoomDatabaseFacade = "androidx.room.RoomDatabaseKt"
    }
}
