package com.tosunyan.foodrecipes.data.mappers

import com.tosunyan.foodrecipes.model.CategoryModel
import com.tosunyan.foodrecipes.network.data.CategoryDto
import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryMapperTest {

    private val categoryName = "Chicken"
    private val thumbnail = "thumbnail.jpg"
    private val description = "Chicken is a domesticated bird."

    @Test
    fun `toCategoryModel maps the fields and trims the description`() {
        val categoryDto = CategoryDto(
            strCategory = categoryName,
            strCategoryThumb = thumbnail,
            strCategoryDescription = "  $description\r\n",
        )

        val category = categoryDto.toCategoryModel()

        assertEquals(
            CategoryModel(name = categoryName, thumbnail = thumbnail, description = description),
            category,
        )
    }
}
