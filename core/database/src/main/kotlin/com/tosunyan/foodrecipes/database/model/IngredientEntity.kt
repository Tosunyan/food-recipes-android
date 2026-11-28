package com.tosunyan.foodrecipes.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = MealEntity::class,
            parentColumns = ["id"],
            childColumns = ["meal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("meal_id")],
)
data class IngredientEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "meal_id")
    val mealId: String,

    val name: String,
    val quantity: String,
)