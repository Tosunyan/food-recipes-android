package com.tosunyan.foodrecipes.data.mappers

import com.tosunyan.foodrecipes.database.model.IngredientEntity
import com.tosunyan.foodrecipes.model.IngredientModel
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.network.data.MealDetailsDto
import io.mockk.every
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals

class IngredientMapperTest {

    private val mealId = "52772"
    private val ingredientId = "1"
    private val firstIngredient = "Water"
    private val firstMeasure = "1 l"
    private val lastIngredient = "Pepper"
    private val lastMeasure = "1 pinch"

    private val mealDetailsDto = mockk<MealDetailsDto>(relaxed = true) {
        every { strIngredient1 } returns firstIngredient
        every { strMeasure1 } returns firstMeasure
        every { strIngredient2 } returns "Salt"
        every { strMeasure2 } returns " "
        every { strIngredient3 } returns null
        every { strMeasure3 } returns "1 g"
        every { strIngredient20 } returns lastIngredient
        every { strMeasure20 } returns lastMeasure
    }

    @Test
    fun `toIngredientModel maps the fields of the ingredient entity`() {
        val ingredientEntity = IngredientEntity(
            id = ingredientId,
            mealId = mealId,
            name = firstIngredient,
            quantity = firstMeasure,
        )

        val ingredient = ingredientEntity.toIngredientModel()

        assertEquals(
            IngredientModel(id = ingredientId, name = firstIngredient, quantity = firstMeasure),
            ingredient,
        )
    }

    @Test
    fun `toIngredientModels keeps the ingredients that have a name and a measure`() {
        val ingredients = mealDetailsDto.toIngredientModels()

        assertEquals(
            listOf(firstIngredient to firstMeasure, lastIngredient to lastMeasure),
            ingredients.map { it.name to it.quantity },
        )
    }

    @Test
    fun `toIngredientModels creates unique IDs for ingredients across meals`() {
        val otherMealDetailsDto = mockk<MealDetailsDto>(relaxed = true) {
            every { strIngredient1 } returns firstIngredient
            every { strMeasure1 } returns firstMeasure
        }

        val ingredients =
            mealDetailsDto.toIngredientModels() + otherMealDetailsDto.toIngredientModels()

        // Ingredient IDs are primary keys shared by the ingredients of all meals
        val ingredientIds = ingredients.map(IngredientModel::id)
        assertEquals(3, ingredientIds.size)
        assertEquals(ingredientIds.size, ingredientIds.toSet().size)
    }

    @Test
    fun `toIngredientEntities links the ingredients to the meal`() {
        val ingredient = IngredientModel(
            id = ingredientId,
            name = firstIngredient,
            quantity = firstMeasure,
        )
        val mealDetails = MealDetailsModel(id = mealId, ingredients = listOf(ingredient))

        val ingredientEntities = mealDetails.toIngredientEntities()

        assertEquals(
            listOf(
                IngredientEntity(
                    id = ingredientId,
                    mealId = mealId,
                    name = firstIngredient,
                    quantity = firstMeasure,
                ),
            ),
            ingredientEntities,
        )
    }
}
