package com.tosunyan.foodrecipes.main.deeplink

import android.net.Uri
import cafe.adriel.voyager.navigator.Navigator
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DeepLinkDispatcherTest {

    private val link = DeepLink(mockk<Uri>())
    private val data = "data"
    private val navigator = mockk<Navigator>()

    @Test
    fun `dispatch opens the parsed data when the owning handler parses the link`() {
        val handler = FakeHandler(owns = true, data = data)
        val dispatcher = DeepLinkDispatcher(listOf(handler))

        val result = dispatcher.dispatch(link, navigator)

        assertEquals(DeepLinkResult.Handled, result)
        assertEquals(listOf(data), handler.openedData)
        assertSame(navigator, handler.openedNavigator)
    }

    @Test
    fun `dispatch returns Invalid when the owning handler can't parse the link`() {
        val handler = FakeHandler(owns = true, data = null)
        val dispatcher = DeepLinkDispatcher(listOf(handler))

        val result = dispatcher.dispatch(link, navigator)

        assertEquals(DeepLinkResult.Invalid, result)
        assertTrue(handler.openedData.isEmpty())
    }

    @Test
    fun `dispatch returns Unsupported without parsing when no handler owns the link`() {
        val handler = FakeHandler(owns = false, data = data)
        val dispatcher = DeepLinkDispatcher(listOf(handler))

        val result = dispatcher.dispatch(link, navigator)

        assertEquals(DeepLinkResult.Unsupported, result)
        assertEquals(0, handler.parseCount)
        assertTrue(handler.openedData.isEmpty())
    }

    @Test
    fun `dispatch uses only the first owning handler when several own the link`() {
        val skippedHandler = FakeHandler(owns = false, data = data)
        val firstOwner = FakeHandler(owns = true, data = null)
        val secondOwner = FakeHandler(owns = true, data = data)
        val dispatcher = DeepLinkDispatcher(listOf(skippedHandler, firstOwner, secondOwner))

        val result = dispatcher.dispatch(link, navigator)

        assertEquals(DeepLinkResult.Invalid, result)
        assertEquals(0, skippedHandler.parseCount)
        assertEquals(1, firstOwner.parseCount)
        assertEquals(0, secondOwner.parseCount)
        assertTrue(secondOwner.openedData.isEmpty())
    }

    private class FakeHandler(
        private val owns: Boolean,
        private val data: String?,
    ) : DeepLinkHandler<String> {

        var parseCount = 0
            private set
        val openedData = mutableListOf<String>()
        var openedNavigator: Navigator? = null
            private set

        override fun owns(link: DeepLink): Boolean {
            return owns
        }

        override fun parse(link: DeepLink): String? {
            parseCount++
            return data
        }

        override fun open(data: String, navigator: Navigator) {
            openedData += data
            openedNavigator = navigator
        }
    }
}
