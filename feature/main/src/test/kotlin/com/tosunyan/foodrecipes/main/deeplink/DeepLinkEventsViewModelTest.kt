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

    private val uri = mockk<Uri>()

    private val store = ViewModelStore()

    @Test
    fun `clearing the store closes the deep link buffer`() {
        val factory = viewModelFactory { initializer { DeepLinkEventsViewModel() } }
        val viewModel = ViewModelProvider.create(store, factory)[DeepLinkEventsViewModel::class]

        store.clear()

        assertFalse(viewModel.deepLinks.send(uri))
    }
}
