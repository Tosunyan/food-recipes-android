package com.tosunyan.foodrecipes.main.deeplink.handlers

import android.net.Uri
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.Navigator
import com.tosunyan.foodrecipes.main.deeplink.DeepLink
import com.tosunyan.foodrecipes.main.screens.mealdetails.MealDetailsScreen
import com.tosunyan.foodrecipes.model.MealModel
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MealDetailsDeepLinkHandlerTest {

    private val mealId = "52772"
    private val otherMealId = "53049"
    private val mealSegment = "meal"
    private val mealSlug = "teriyaki-chicken"
    private val otherSegment = "category"

    private val handler = MealDetailsDeepLinkHandler()
    private val pushedScreen = slot<Screen>()

    private lateinit var navigator: Navigator

    @BeforeTest
    fun setup() {
        navigator = mockk()

        every { navigator.push(capture(pushedScreen)) } just runs
    }

    @Test
    fun `owns returns true when the link has a meal segment`() {
        val link = link(listOf(mealSegment, mealSlug))

        val result = handler.owns(link)

        assertTrue(result)
    }

    @Test
    fun `owns returns false when the link does not point to a meal`() {
        val link = link(listOf(otherSegment, mealId))

        val result = handler.owns(link)

        assertFalse(result)
    }

    @Test
    fun `parse returns the ID when the link points to a meal`() {
        val link = link(listOf(mealSegment, mealId))

        val result = handler.parse(link)

        assertEquals(MealId(mealId), result)
    }

    @Test
    fun `parse returns the ID when the link has a slug before the ID`() {
        val link = link(listOf(mealSegment, mealSlug, mealId))

        val result = handler.parse(link)

        assertEquals(MealId(mealId), result)
    }

    @Test
    fun `parse returns null when the ID is not numeric`() {
        val link = link(listOf(mealSegment, mealSlug))

        val result = handler.parse(link)

        assertNull(result)
    }

    @Test
    fun `parse returns null when the link has no ID`() {
        val link = link(listOf(mealSegment))

        val result = handler.parse(link)

        assertNull(result)
    }

    @Test
    fun `open pushes the meal details screen when another screen is current`() {
        every { navigator.lastItemOrNull } returns MealDetailsScreen(MealModel(id = otherMealId))

        handler.open(MealId(mealId), navigator)

        val screen = assertIs<MealDetailsScreen>(pushedScreen.captured)
        assertEquals(mealId, screen.destinationId)
    }

    @Test
    fun `open does not push when the same meal is current`() {
        every { navigator.lastItemOrNull } returns MealDetailsScreen(MealModel(id = mealId))

        handler.open(MealId(mealId), navigator)

        verify(exactly = 0) { navigator.push(any<Screen>()) }
    }

    private fun link(pathSegments: List<String>): DeepLink {
        val uri = mockk<Uri> {
            every { this@mockk.pathSegments } returns pathSegments
            every { lastPathSegment } returns pathSegments.lastOrNull()
        }

        return DeepLink(uri)
    }
}
