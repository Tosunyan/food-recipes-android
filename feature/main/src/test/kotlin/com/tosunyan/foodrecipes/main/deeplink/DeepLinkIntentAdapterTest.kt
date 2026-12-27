package com.tosunyan.foodrecipes.main.deeplink

import android.content.Intent
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DeepLinkIntentAdapterTest {

    private val uri = mockk<Uri>()

    private val buffer = EventBuffer<DeepLink>()
    private val adapter = DeepLinkIntentAdapter(buffer)

    @Test
    fun `onInitialIntent sends the link for a fresh launch`() {
        runTest {
            val intent = viewIntent()

            adapter.onInitialIntent(intent = intent, hasSavedState = false)

            assertEquals(listOf(DeepLink(uri)), sentLinks())
            verify(exactly = 1) { intent.setData(null) }
        }
    }

    @Test
    fun `onInitialIntent consumes the link without sending it when the state is restored`() {
        runTest {
            val intent = viewIntent()

            adapter.onInitialIntent(intent = intent, hasSavedState = true)

            assertEquals(emptyList(), sentLinks())
            verify(exactly = 1) { intent.setData(null) }
        }
    }

    @Test
    fun `onInitialIntent consumes the link without sending it when launched from Recents`() {
        runTest {
            val intent = viewIntent(flags = Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

            adapter.onInitialIntent(intent = intent, hasSavedState = false)

            assertEquals(emptyList(), sentLinks())
            verify(exactly = 1) { intent.setData(null) }
        }
    }

    @Test
    fun `onInitialIntent ignores the intent when the action is not ACTION_VIEW`() {
        runTest {
            val intent = viewIntent(action = Intent.ACTION_MAIN)

            adapter.onInitialIntent(intent = intent, hasSavedState = false)

            assertEquals(emptyList(), sentLinks())
            verify(exactly = 0) { intent.setData(any()) }
        }
    }

    @Test
    fun `onNewIntent consumes the link without sending it when launched from Recents`() {
        runTest {
            val intent = viewIntent(flags = Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

            adapter.onNewIntent(intent)

            assertEquals(emptyList(), sentLinks())
            verify(exactly = 1) { intent.setData(null) }
        }
    }

    @Test
    fun `onNewIntent sends the link once when the same intent is handled again`() {
        runTest {
            val intent = viewIntent()

            adapter.onNewIntent(intent)
            adapter.onNewIntent(intent)

            assertEquals(listOf(DeepLink(uri)), sentLinks())
            verify(exactly = 1) { intent.setData(null) }
        }
    }

    @Test
    fun `onNewIntent ignores the intent when it has no data`() {
        runTest {
            val intent = viewIntent(data = null)

            adapter.onNewIntent(intent)

            assertEquals(emptyList(), sentLinks())
        }
    }

    @Test
    fun `onNewIntent throws when the buffer is closed`() {
        val intent = viewIntent()
        buffer.close()

        assertFailsWith<IllegalStateException> { adapter.onNewIntent(intent) }
    }

    private fun viewIntent(
        action: String = Intent.ACTION_VIEW,
        data: Uri? = uri,
        flags: Int = 0,
    ): Intent {
        var currentData = data

        return mockk {
            every { this@mockk.action } returns action
            every { this@mockk.flags } returns flags
            every { this@mockk.data } answers { currentData }
            every { setData(any()) } answers {
                currentData = firstArg()
                self as Intent
            }
        }
    }

    private suspend fun sentLinks(): List<DeepLink> {
        buffer.close()

        return buffer.events.toList()
    }
}
