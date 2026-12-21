package com.tosunyan.foodrecipes.main.screens.bottomnavigation

import android.content.Context
import androidx.lifecycle.ViewModel
import cafe.adriel.voyager.navigator.tab.Tab
import com.tosunyan.foodrecipes.main.screens.home.HomeScreen
import com.tosunyan.foodrecipes.main.screens.savedmeals.SavedMealsScreen
import com.tosunyan.foodrecipes.main.R
import com.tosunyan.foodrecipes.main.screens.search.SearchScreen
import com.tosunyan.foodrecipes.ui.theme.painterResource
import com.tosunyan.foodrecipes.ui.utils.areAppLinksVerified
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class BottomNavigationViewModel : ViewModel() {

    private val defaultScreenState = NavigationScreenState(selectedItem = HomeScreen())
    private val _screenState = MutableStateFlow(defaultScreenState)
    val screenState = _screenState.asStateFlow()

    private var lastTabReselectionId = 0L

    fun onLifecycleStart(context: Context) {
        verifyAppLinkNotification(context)
    }

    fun initNavigationItems(context: Context) {
        _screenState.update {
            it.copy(
                navigationItems = listOf(
                    BottomNavigationItem(
                        icon = context.painterResource(id = R.drawable.ic_home),
                        selectedIcon = context.painterResource(id = R.drawable.ic_home_fill),
                        text = context.getString(R.string.navigation_item_home),
                        isSelected = it.selectedItem is HomeScreen,
                        onClick = { onTabClick(HomeScreen()) },
                    ),
                    BottomNavigationItem(
                        icon = context.painterResource(id = R.drawable.ic_search),
                        selectedIcon = context.painterResource(id = R.drawable.ic_search_fill),
                        text = context.getString(R.string.navigation_item_search),
                        isSelected = it.selectedItem is SearchScreen,
                        onClick = { onTabClick(SearchScreen()) },
                    ),
                    BottomNavigationItem(
                        icon = context.painterResource(id = R.drawable.ic_bookmark),
                        selectedIcon = context.painterResource(id = R.drawable.ic_bookmark_fill),
                        text = context.getString(R.string.navigation_item_saved_meals),
                        isSelected = it.selectedItem is SavedMealsScreen,
                        onClick = { onTabClick(SavedMealsScreen()) },
                    ),
                ),
            )
        }
    }

    fun onTabClick(tab: Tab) {
        _screenState.update {
            if (it.selectedItem.key == tab.key) {
                val reselection = TabReselection(tabKey = tab.key, id = ++lastTabReselectionId)
                it.copy(tabReselection = reselection)
            } else {
                it.copy(selectedItem = tab, tabReselection = null)
            }
        }
    }

    fun onTabReselectionHandled(id: Long) {
        _screenState.update {
            if (it.tabReselection?.id == id) it.copy(tabReselection = null) else it
        }
    }

    private fun verifyAppLinkNotification(context: Context) {
        _screenState.update {
            it.copy(appLinksVerified = context.areAppLinksVerified())
        }
    }
}
