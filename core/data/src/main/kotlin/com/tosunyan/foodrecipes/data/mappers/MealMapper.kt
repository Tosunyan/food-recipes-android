package com.tosunyan.foodrecipes.data.mappers

import com.tosunyan.foodrecipes.model.MealDetailsModel
import com.tosunyan.foodrecipes.model.MealModel
import com.tosunyan.foodrecipes.network.data.ListDto
import com.tosunyan.foodrecipes.network.data.MealDto

fun ListDto<MealDto>.toMealModels(): List<MealModel> {
    return items.map(MealDto::toMealModel)
}

fun MealDto.toMealModel(): MealModel {
    return MealModel(
        id = idMeal,
        name = strMeal,
        thumbnail = strMealThumb,
    )
}

fun MealModel.toMealDetailsModel(): MealDetailsModel {
    return MealDetailsModel(
        id = id,
        name = name,
        thumbnail = thumbnail,
        isSaved = isSaved
    )
}
