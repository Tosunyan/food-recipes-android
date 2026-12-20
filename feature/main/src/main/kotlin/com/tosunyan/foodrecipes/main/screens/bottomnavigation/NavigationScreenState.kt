package com.tosunyan.foodrecipes.main.screens.bottomnavigation

import cafe.adriel.voyager.navigator.tab.Tab

data class NavigationScreenState(
    val selectedItem: Tab,
    val navigationItems: List<BottomNavigationItem> = emptyList(),
    val tabReselection: TabReselection? = null,

    val appLinksVerified: Boolean = true,
) {

    val showAppLinkNotification: Boolean
        get() = !appLinksVerified
}
