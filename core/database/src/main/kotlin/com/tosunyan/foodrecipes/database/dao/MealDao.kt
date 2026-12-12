package com.tosunyan.foodrecipes.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.tosunyan.foodrecipes.database.model.MealEntity
import com.tosunyan.foodrecipes.database.model.MealWithIngredients
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: MealEntity)

    @Query("DELETE FROM meals WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM meals WHERE id = :id)")
    suspend fun checkMealExists(id: String): Boolean

    @Transaction
    @Query("SELECT * FROM meals ORDER BY name")
    fun observeMeals(): Flow<List<MealWithIngredients>>

    @Query("SELECT id FROM meals")
    fun observeMealIds(): Flow<List<String>>
}
