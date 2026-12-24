package com.tosunyan.foodrecipes.main.deeplink

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DeepLinkIntentUtilsTest {

    private val initialUri = mockk<Uri>()
    private val newUri = mockk<Uri>()
    private val lifecycleOwner = mockk<LifecycleOwner>()

    private val viewModel = DeepLinkEventsViewModel()
    private val intentListener = slot<Consumer<Intent>>()
    private val lifecycleObserver = slot<LifecycleEventObserver>()

    private lateinit var lifecycle: Lifecycle
    private lateinit var activity: ComponentActivity

    @BeforeTest
    fun setup() {
        lifecycle = mockk()
        activity = mockk()

        every { lifecycle.addObserver(capture(lifecycleObserver)) } just runs
        every { activity.lifecycle } returns lifecycle
        every { activity.intent } returns viewIntent(initialUri)
        every { activity.intent = any() } just runs
        every { activity.addOnNewIntentListener(capture(intentListener)) } just runs
        every { activity.removeOnNewIntentListener(any()) } just runs
    }

    @Test
    fun `registerDeepLinkIntents sends the link when the initial intent has one`() {
        runTest {
            activity.registerDeepLinkIntents(viewModel = viewModel, hasSavedState = false)

            assertEquals(listOf(DeepLink(initialUri)), sentLinks())
        }
    }

    @Test
    fun `registerDeepLinkIntents forwards a new intent and sends its link when it arrives`() {
        runTest {
            val newIntent = viewIntent(newUri)
            activity.registerDeepLinkIntents(viewModel = viewModel, hasSavedState = true)

            intentListener.captured.accept(newIntent)

            verify(exactly = 1) { activity.intent = newIntent }
            assertEquals(listOf(DeepLink(newUri)), sentLinks())
        }
    }

    @Test
    fun `registerDeepLinkIntents removes the new intent listener when the activity is destroyed`() {
        activity.registerDeepLinkIntents(viewModel = viewModel, hasSavedState = false)

        lifecycleObserver.captured.onStateChanged(lifecycleOwner, Lifecycle.Event.ON_STOP)

        verify(exactly = 0) { activity.removeOnNewIntentListener(any()) }

        lifecycleObserver.captured.onStateChanged(lifecycleOwner, Lifecycle.Event.ON_DESTROY)

        verify(exactly = 1) { activity.removeOnNewIntentListener(intentListener.captured) }
    }

    private fun viewIntent(data: Uri): Intent {
        var currentData: Uri? = data

        return mockk {
            every { action } returns Intent.ACTION_VIEW
            every { flags } returns 0
            every { this@mockk.data } answers { currentData }
            every { setData(any()) } answers {
                currentData = firstArg()
                self as Intent
            }
        }
    }

    private suspend fun sentLinks(): List<DeepLink> {
        viewModel.pendingDeepLinks.close()

        return viewModel.deepLinks.toList()
    }
}
