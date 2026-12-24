package com.tosunyan.foodrecipes.data.mappers

import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.network.data.ListDto
import com.tosunyan.foodrecipes.network.data.MealDto
import kotlin.test.Test
import kotlin.test.assertEquals

class MealMapperTest {

    private val mealId = "52772"
    private val mealName = "Teriyaki Chicken"
    private val thumbnail = "thumbnail.jpg"

    @Test
    fun `toMealModels maps the meals as unsaved`() {
        val mealDto = MealDto(idMeal = mealId, strMeal = mealName, strMealThumb = thumbnail)
        val response = ListDto(listOf(mealDto))

        val meals = response.toMealModels()

        assertEquals(
            listOf(MealModel(id = mealId, isSaved = false, name = mealName, thumbnail = thumbnail)),
            meals,
        )
    }

    @Test
    fun `toMealDetailsModel keeps the fields and saved state of the meal`() {
        val meal = MealModel(id = mealId, isSaved = true, name = mealName, thumbnail = thumbnail)

        val mealDetails = meal.toMealDetailsModel()

        assertEquals(
            MealDetailsModel(id = mealId, isSaved = true, name = mealName, thumbnail = thumbnail),
            mealDetails,
        )
    }
}
