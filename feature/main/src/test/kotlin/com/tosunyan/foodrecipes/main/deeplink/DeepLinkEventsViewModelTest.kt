package com.tosunyan.foodrecipes.main.deeplink

import android.net.Uri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertFalse

class DeepLinkEventsViewModelTest {

    private val deepLink = DeepLink(mockk<Uri>())

    private val store = ViewModelStore()

    @Test
    fun `onCleared closes the deep link buffer when the store is cleared`() {
        val factory = viewModelFactory { initializer { DeepLinkEventsViewModel() } }
        val viewModel = ViewModelProvider.create(store, factory)[DeepLinkEventsViewModel::class]

        store.clear()

        assertFalse(viewModel.pendingDeepLinks.send(deepLink))
    }
}
