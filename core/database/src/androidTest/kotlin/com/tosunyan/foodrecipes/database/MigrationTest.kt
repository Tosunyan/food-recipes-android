package com.tosunyan.foodrecipes.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MealDatabase::class.java,
    )

    @Test
    fun migrate1To2KeepsMealsAndLinkedIngredientsWhenIngredientsAreOrphaned() {
        helper.createDatabase(TestDb, 1).apply {
            insertMeal("m1")
            execSQL("INSERT INTO ingredients VALUES ('i1', 'm1', 'Water', '1 l')")
            execSQL("INSERT INTO ingredients VALUES ('i2', 'gone', 'Salt', '1 g')")
            close()
        }

        val db = helper.runMigrationsAndValidate(TestDb, 2, true, Migration1To2)

        assertEquals(listOf("m1"), db.queryIds("meals"))
        assertEquals(listOf("i1"), db.queryIds("ingredients"))
    }

    @Test
    fun migrate1To2CascadesIngredientsDeleteWhenMealIsDeleted() {
        helper.createDatabase(TestDb, 1).apply {
            insertMeal("m1")
            execSQL("INSERT INTO ingredients VALUES ('i1', 'm1', 'Water', '1 l')")
            close()
        }
        val db = helper.runMigrationsAndValidate(TestDb, 2, true, Migration1To2)
        db.execSQL("PRAGMA foreign_keys = ON")

        db.execSQL("DELETE FROM meals WHERE id = 'm1'")

        assertEquals(emptyList(), db.queryIds("ingredients"))
    }

    private fun SupportSQLiteDatabase.insertMeal(id: String) {
        execSQL("INSERT INTO meals VALUES ('$id', 'Soup', 't', 'c', 'r', 'i', NULL, NULL)")
    }

    private fun SupportSQLiteDatabase.queryIds(table: String): List<String> {
        return query("SELECT id FROM $table").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }
    }

    private companion object {
        const val TestDb = "migration-test"
    }
}
