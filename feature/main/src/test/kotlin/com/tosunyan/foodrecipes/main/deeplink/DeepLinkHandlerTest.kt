package com.tosunyan.foodrecipes.main.deeplink

import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeepLinkHandlerTest {

    private val mealId = "52772"
    private val mealSegment = "meal"
    private val mealSlug = "teriyaki-chicken"
    private val otherSegment = "category"

    @Test
    fun `getMealId returns the ID when the link points to a meal`() {
        val uri = uri(listOf(mealSegment, mealId))

        val result = getMealId(uri)

        assertEquals(mealId, result)
    }

    @Test
    fun `getMealId returns the ID when the link has a slug before the ID`() {
        val uri = uri(listOf(mealSegment, mealSlug, mealId))

        val result = getMealId(uri)

        assertEquals(mealId, result)
    }

    @Test
    fun `getMealId returns null when the ID is not numeric`() {
        val uri = uri(listOf(mealSegment, mealSlug))

        val result = getMealId(uri)

        assertNull(result)
    }

    @Test
    fun `getMealId returns null when the link has no ID`() {
        val uri = uri(listOf(mealSegment))

        val result = getMealId(uri)

        assertNull(result)
    }

    @Test
    fun `getMealId returns null when the link does not point to a meal`() {
        val uri = uri(listOf(otherSegment, mealId))

        val result = getMealId(uri)

        assertNull(result)
    }

    private fun uri(pathSegments: List<String>): Uri {
        return mockk {
            every { this@mockk.pathSegments } returns pathSegments
            every { lastPathSegment } returns pathSegments.lastOrNull()
        }
    }
}
