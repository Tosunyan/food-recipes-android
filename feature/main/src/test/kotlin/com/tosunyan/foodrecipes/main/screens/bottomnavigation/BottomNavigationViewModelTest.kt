package com.tosunyan.foodrecipes.main.screens.bottomnavigation

import com.tosunyan.foodrecipes.main.screens.home.HomeScreen
import com.tosunyan.foodrecipes.main.screens.search.SearchScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class BottomNavigationViewModelTest {

    private val viewModel = BottomNavigationViewModel()

    @Test
    fun `onTabClick emits a reselection and keeps the selected tab when the tab is active`() {
        val selectedTab = viewModel.screenState.value.selectedItem

        viewModel.onTabClick(HomeScreen())

        val state = viewModel.screenState.value
        assertSame(selectedTab, state.selectedItem)
        assertEquals(selectedTab.key, state.tabReselection?.tabKey)
    }

    @Test
    fun `onTabClick emits distinct reselection IDs when the active tab is clicked repeatedly`() {
        viewModel.onTabClick(HomeScreen())
        val firstId = viewModel.screenState.value.tabReselection?.id

        viewModel.onTabClick(HomeScreen())

        assertNotEquals(firstId, viewModel.screenState.value.tabReselection?.id)
    }

    @Test
    fun `onTabClick selects the tab and clears the reselection when another tab is clicked`() {
        viewModel.onTabClick(HomeScreen())

        viewModel.onTabClick(SearchScreen())

        val state = viewModel.screenState.value
        assertIs<SearchScreen>(state.selectedItem)
        assertNull(state.tabReselection)
    }

    @Test
    fun `onTabReselectionHandled clears the reselection when the ID matches`() {
        viewModel.onTabClick(HomeScreen())
        val id = assertNotNull(viewModel.screenState.value.tabReselection).id

        viewModel.onTabReselectionHandled(id)

        assertNull(viewModel.screenState.value.tabReselection)
    }

    @Test
    fun `onTabReselectionHandled keeps a newer reselection when the ID is stale`() {
        viewModel.onTabClick(HomeScreen())
        val staleId = assertNotNull(viewModel.screenState.value.tabReselection).id
        viewModel.onTabClick(HomeScreen())
        val newerReselection = viewModel.screenState.value.tabReselection

        viewModel.onTabReselectionHandled(staleId)

        assertEquals(newerReselection, viewModel.screenState.value.tabReselection)
    }
}
