package com.tosunyan.foodrecipes.database.dao

import android.database.sqlite.SQLiteConstraintException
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
import kotlin.test.assertFailsWith

class IngredientDaoTest {

    private val mealId = "52772"

    private val meal = MealEntity(
        id = mealId,
        name = "Teriyaki Chicken",
        thumbnail = "",
        category = "",
        region = "",
        instructions = "",
    )
    private val ingredient = IngredientEntity(
        id = "1",
        mealId = mealId,
        name = "Water",
        quantity = "1 l",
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
    fun insertReplacesTheIngredientWhenTheIdExists() {
        runTest {
            val updatedIngredient = ingredient.copy(quantity = "2 l")
            mealDao.insert(meal)
            ingredientDao.insert(listOf(ingredient))

            ingredientDao.insert(listOf(updatedIngredient))

            assertEquals(
                listOf(updatedIngredient),
                mealDao.observeMeals().first().single().ingredients,
            )
        }
    }

    @Test
    fun insertFailsWhenTheMealIsMissing() {
        runTest {
            assertFailsWith<SQLiteConstraintException> {
                ingredientDao.insert(listOf(ingredient))
            }
        }
    }
}
