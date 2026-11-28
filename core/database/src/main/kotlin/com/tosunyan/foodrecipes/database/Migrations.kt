package com.tosunyan.foodrecipes.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.intellij.lang.annotations.Language

/**
 * Adds the `ingredients.meal_id` foreign key (with `ON DELETE CASCADE`) and its index.
 * SQLite can't add a foreign key in place, so the table is rebuilt. Ingredients without
 * a parent meal (orphans left by the old unsave bug) are dropped.
 */
val Migration1To2 = Migration(1, 2) { db: SupportSQLiteDatabase ->
    db.sql(
        """
        CREATE TABLE IF NOT EXISTS `ingredients_new` (
            `id` TEXT NOT NULL,
            `meal_id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `quantity` TEXT NOT NULL,
            PRIMARY KEY(`id`),
            FOREIGN KEY(`meal_id`) REFERENCES `meals`(`id`)
                ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """
    )
    db.sql(
        """
        INSERT INTO `ingredients_new` (`id`, `meal_id`, `name`, `quantity`)
        SELECT `id`, `meal_id`, `name`, `quantity` FROM `ingredients`
        WHERE `meal_id` IN (SELECT `id` FROM `meals`)
        """
    )
    db.sql("DROP TABLE `ingredients`")
    db.sql("ALTER TABLE `ingredients_new` RENAME TO `ingredients`")
    db.sql("CREATE INDEX IF NOT EXISTS `index_ingredients_meal_id` ON `ingredients` (`meal_id`)")
}

// "RoomSql" is Android Studio's built-in SQLite dialect, so the IDE highlights the SQL passed here.
private fun SupportSQLiteDatabase.sql(@Language("RoomSql") sql: String) = execSQL(sql)
