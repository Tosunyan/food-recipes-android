package com.tosunyan.foodrecipes.testing

import com.tosunyan.foodrecipes.common.coroutines.DispatcherProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/**
 * Runs every dispatcher on the [testDispatcher]. Pass it to `runTest` so it controls all
 * coroutines.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TestDispatcherProvider(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : DispatcherProvider {

    override val Main = testDispatcher
    override val IO = testDispatcher
    override val Default = testDispatcher
}
