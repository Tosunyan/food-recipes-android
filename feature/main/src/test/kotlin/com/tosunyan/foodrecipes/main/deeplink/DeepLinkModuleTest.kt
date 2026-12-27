package com.tosunyan.foodrecipes.main.deeplink

import android.net.Uri
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.Navigator
import com.tosunyan.foodrecipes.main.deeplink.handlers.MealDetailsDeepLinkHandler
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DeepLinkModuleTest {

    private val mealPathSegments = listOf("meal", "52772")

    private lateinit var koinApplication: KoinApplication

    @BeforeTest
    fun setup() {
        koinApplication = koinApplication { modules(DeepLinkModule) }
    }

    @AfterTest
    fun teardown() {
        koinApplication.close()
    }

    @Test
    fun `DeepLinkModule binds the meal details handler when handlers are resolved`() {
        val handlers = koinApplication.koin.getAll<DeepLinkHandler<*>>()

        assertIs<MealDetailsDeepLinkHandler>(handlers.single())
    }

    @Test
    fun `DeepLinkModule provides a dispatcher that opens a meal link when dispatched`() {
        val uri = mockk<Uri> {
            every { pathSegments } returns mealPathSegments
            every { lastPathSegment } returns mealPathSegments.last()
        }
        val navigator = mockk<Navigator> {
            every { lastItemOrNull } returns null
            every { push(any<Screen>()) } just runs
        }
        val dispatcher = koinApplication.koin.get<DeepLinkDispatcher>()

        val result = dispatcher.dispatch(DeepLink(uri), navigator)

        assertEquals(DeepLinkResult.Handled, result)
    }
}
