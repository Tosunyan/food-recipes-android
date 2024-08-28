package com.tosunyan.foodrecipes.data.mappers

import com.tosunyan.foodrecipes.database.model.MealEntity
import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.network.data.ListDto
import com.tosunyan.foodrecipes.network.data.MealDetailsDto

fun ListDto<MealDetailsDto>.toMealDetailsModel(): MealDetailsModel {
    return items.first().toMealDetailsModel()
}

fun ListDto<MealDetailsDto>.toMealDetailsModels(): List<MealDetailsModel> {
    return items.map(MealDetailsDto::toMealDetailsModel)
}

fun MealDetailsDto.toMealDetailsModel(): MealDetailsModel {
    return MealDetailsModel(
        id = idMeal,
        name = strMeal,
        category = strCategory ?: "",
        region = strArea ?: "",
        instructions = strInstructions
            .trim()
            .replace("\r\n|\r\r|\n\n".toRegex(), "\n- ")
            .trimEnd { it == '\n' || it == '\r' },
        thumbnail = strMealThumb,
        youtubeUrl = strYoutube.takeIf { !it.isNullOrBlank() },
        sourceUrl = strSource.takeIf { !it.isNullOrBlank() },
        ingredients = toIngredientModels(),
    )
}

fun MealDetailsModel.toMealEntity(): MealEntity {
    return MealEntity(
        id = id,
        name = name,
        thumbnail = thumbnail,
        category = category,
        region = region,
        instructions = instructions,
        youtubeUrl = youtubeUrl,
        sourceUrl = sourceUrl
    )
}
