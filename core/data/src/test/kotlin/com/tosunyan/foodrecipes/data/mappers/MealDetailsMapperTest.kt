package com.tosunyan.foodrecipes.data.mappers

import com.tosunyan.foodrecipes.database.model.MealEntity
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.network.data.ListDto
import com.tosunyan.foodrecipes.network.data.MealDetailsDto
import io.mockk.every
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MealDetailsMapperTest {

    private val mealId = "52772"
    private val otherMealId = "52773"
    private val mealName = "Teriyaki Chicken"
    private val category = "Chicken"
    private val region = "Japanese"
    private val thumbnail = "thumbnail.jpg"
    private val instructions = "Preheat the oven."
    private val youtubeUrl = "https://www.youtube.com/watch?v=4aZr5hZXP_s"
    private val sourceUrl = "https://www.example.com/teriyaki-chicken"

    private val mealDetailsDto = mockk<MealDetailsDto>(relaxed = true) {
        every { idMeal } returns mealId
        every { strMeal } returns mealName
        every { strCategory } returns category
        every { strArea } returns region
        every { strInstructions } returns "  $instructions\r\n"
        every { strMealThumb } returns thumbnail
        every { strYoutube } returns youtubeUrl
        every { strSource } returns sourceUrl
    }

    private val otherMealDetailsDto = mockk<MealDetailsDto>(relaxed = true) {
        every { idMeal } returns otherMealId
    }

    @Test
    fun `toMealDetailsModel maps the fields and trims the instructions`() {
        val mealDetails = mealDetailsDto.toMealDetailsModel()

        assertEquals(
            MealDetailsModel(
                id = mealId,
                name = mealName,
                thumbnail = thumbnail,
                category = category,
                region = region,
                instructions = instructions,
                youtubeUrl = youtubeUrl,
                sourceUrl = sourceUrl,
            ),
            mealDetails,
        )
    }

    @Test
    fun `toMealDetailsModel uses an empty category and region when they're missing`() {
        every { mealDetailsDto.strCategory } returns null
        every { mealDetailsDto.strArea } returns null

        val mealDetails = mealDetailsDto.toMealDetailsModel()

        assertEquals("", mealDetails.category)
        assertEquals("", mealDetails.region)
    }

    @Test
    fun `toMealDetailsModel drops missing or blank video and source URLs`() {
        every { mealDetailsDto.strYoutube } returns " "
        every { mealDetailsDto.strSource } returns null

        val mealDetails = mealDetailsDto.toMealDetailsModel()

        assertNull(mealDetails.youtubeUrl)
        assertNull(mealDetails.sourceUrl)
    }

    @Test
    fun `toMealDetailsModel returns the first meal of the list`() {
        val response = ListDto(listOf(mealDetailsDto, otherMealDetailsDto))

        val mealDetails = response.toMealDetailsModel()

        assertEquals(mealId, mealDetails.id)
    }

    @Test
    fun `toMealDetailsModels maps every meal of the list`() {
        val response = ListDto(listOf(mealDetailsDto, otherMealDetailsDto))

        val mealDetailsList = response.toMealDetailsModels()

        assertEquals(listOf(mealId, otherMealId), mealDetailsList.map(MealDetailsModel::id))
    }

    @Test
    fun `toMealEntity maps the fields of the meal details`() {
        val mealDetails = MealDetailsModel(
            id = mealId,
            name = mealName,
            thumbnail = thumbnail,
            category = category,
            region = region,
            instructions = instructions,
            youtubeUrl = youtubeUrl,
            sourceUrl = sourceUrl,
        )

        val meal = mealDetails.toMealEntity()

        assertEquals(
            MealEntity(
                id = mealId,
                name = mealName,
                thumbnail = thumbnail,
                category = category,
                region = region,
                instructions = instructions,
                youtubeUrl = youtubeUrl,
                sourceUrl = sourceUrl,
            ),
            meal,
        )
    }
}
