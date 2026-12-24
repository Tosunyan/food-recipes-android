package com.tosunyan.foodrecipes.data.mappers

import com.tosunyan.foodrecipes.database.model.IngredientEntity
import com.tosunyan.foodrecipes.database.model.MealEntity
import com.tosunyan.foodrecipes.database.model.MealWithIngredients
import com.tosunyan.foodrecipes.model.IngredientModel
import com.tosunyan.foodrecipes.model.MealDetailsModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MealWithIngredientsMapperTest {

    private val mealId = "52772"
    private val otherMealId = "52773"
    private val mealName = "Teriyaki Chicken"
    private val category = "Chicken"
    private val region = "Japanese"
    private val thumbnail = "thumbnail.jpg"
    private val instructions = "Preheat the oven."
    private val youtubeUrl = "https://www.youtube.com/watch?v=4aZr5hZXP_s"
    private val sourceUrl = "https://www.example.com/teriyaki-chicken"
    private val ingredientId = "1"
    private val ingredientName = "Water"
    private val ingredientQuantity = "1 l"

    private val meal = MealEntity(
        id = mealId,
        name = mealName,
        thumbnail = thumbnail,
        category = category,
        region = region,
        instructions = instructions,
        youtubeUrl = youtubeUrl,
        sourceUrl = sourceUrl,
    )

    @Test
    fun `toMealDetailsModel maps the meal with its ingredients as saved`() {
        val ingredient = IngredientEntity(
            id = ingredientId,
            mealId = mealId,
            name = ingredientName,
            quantity = ingredientQuantity,
        )
        val mealWithIngredients = MealWithIngredients(meal = meal, ingredients = listOf(ingredient))

        val mealDetails = mealWithIngredients.toMealDetailsModel()

        assertEquals(
            MealDetailsModel(
                id = mealId,
                isSaved = true,
                name = mealName,
                thumbnail = thumbnail,
                category = category,
                region = region,
                instructions = instructions,
                youtubeUrl = youtubeUrl,
                sourceUrl = sourceUrl,
                ingredients = listOf(
                    IngredientModel(
                        id = ingredientId,
                        name = ingredientName,
                        quantity = ingredientQuantity,
                    ),
                ),
            ),
            mealDetails,
        )
    }

    @Test
    fun `toMealDetailsList maps every saved meal`() {
        val meals = listOf(
            MealWithIngredients(meal = meal, ingredients = emptyList()),
            MealWithIngredients(meal = meal.copy(id = otherMealId), ingredients = emptyList()),
        )

        val mealDetailsList = meals.toMealDetailsList()

        assertEquals(listOf(mealId, otherMealId), mealDetailsList.map(MealDetailsModel::id))
        assertTrue(mealDetailsList.all(MealDetailsModel::isSaved))
    }
}
