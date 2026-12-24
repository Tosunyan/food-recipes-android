package com.tosunyan.foodrecipes.database.dao

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.tosunyan.foodrecipes.database.MealDatabase
import com.tosunyan.foodrecipes.database.model.IngredientEntity
import com.tosunyan.foodrecipes.database.model.MealEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MealDaoTest {

    private val mealId = "52772"
    private val otherMealId = "52773"

    private val meal = MealEntity(
        id = mealId,
        name = "Teriyaki Chicken",
        thumbnail = "",
        category = "",
        region = "",
        instructions = "",
    )
    private val otherMeal = meal.copy(id = otherMealId, name = "Beef Stew")

    private val ingredient = IngredientEntity(
        id = "1",
        mealId = mealId,
        name = "Water",
        quantity = "1 l",
    )
    private val otherIngredient = IngredientEntity(
        id = "2",
        mealId = otherMealId,
        name = "Beef",
        quantity = "1 kg",
    )

    private val database = Room.inMemoryDatabaseBuilder(
        context = InstrumentationRegistry.getInstrumentation().targetContext,
        klass = MealDatabase::class.java,
    ).build()
    private val mealDao = database.mealDao
    private val ingredientDao = database.ingredientDao

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertReplacesTheMealWhenTheIdExists() {
        runTest {
            val renamedMeal = meal.copy(name = "Chicken Teriyaki")
            mealDao.insert(meal)

            mealDao.insert(renamedMeal)

            assertEquals(listOf(renamedMeal), mealDao.observeMeals().first().map { it.meal })
        }
    }

    @Test
    fun deleteByIdRemovesOnlyTheMeal() {
        runTest {
            mealDao.insert(meal)
            mealDao.insert(otherMeal)

            mealDao.deleteById(mealId)

            assertEquals(listOf(otherMealId), mealDao.observeMealIds().first())
        }
    }

    @Test
    fun deleteByIdRemovesTheIngredientsOfTheMeal() {
        runTest {
            mealDao.insert(meal)
            ingredientDao.insert(listOf(ingredient))

            mealDao.deleteById(mealId)

            // Saving the meal again shows any ingredients left behind
            mealDao.insert(meal)
            assertEquals(emptyList(), mealDao.observeMeals().first().single().ingredients)
        }
    }

    @Test
    fun checkMealExistsReturnsTrueWhenTheMealIsSaved() {
        runTest {
            mealDao.insert(meal)

            val exists = mealDao.checkMealExists(mealId)

            assertTrue(exists)
        }
    }

    @Test
    fun checkMealExistsReturnsFalseWhenOnlyOtherMealsAreSaved() {
        runTest {
            mealDao.insert(otherMeal)

            val exists = mealDao.checkMealExists(mealId)

            assertFalse(exists)
        }
    }

    @Test
    fun observeMealsEmitsTheMealsSortedByName() {
        runTest {
            mealDao.insert(meal)
            mealDao.insert(otherMeal)

            val meals = mealDao.observeMeals().first()

            assertEquals(listOf(otherMealId, mealId), meals.map { it.meal.id })
        }
    }

    @Test
    fun observeMealsEmitsEachMealWithItsIngredients() {
        runTest {
            mealDao.insert(meal)
            mealDao.insert(otherMeal)
            ingredientDao.insert(listOf(ingredient, otherIngredient))

            val meals = mealDao.observeMeals().first()

            assertEquals(
                mapOf(mealId to listOf(ingredient), otherMealId to listOf(otherIngredient)),
                meals.associate { it.meal.id to it.ingredients },
            )
        }
    }

    @Test
    fun observeMealIdsEmitsTheIdsOfTheSavedMeals() {
        runTest {
            mealDao.insert(meal)
            mealDao.insert(otherMeal)

            val mealIds = mealDao.observeMealIds().first()

            assertEquals(setOf(mealId, otherMealId), mealIds.toSet())
        }
    }
}
