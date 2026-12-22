package com.tosunyan.foodrecipes.main.components.meals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.inconceptlabs.designsystem.components.core.Divider
import com.tosunyan.foodrecipes.model.MealDetailsModel

@Composable
fun MealDetailsList(
    meals: List<MealDetailsModel>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = defaultPadding,
    lazyListState: LazyListState = rememberLazyListState(),
    onItemClick: (MealDetailsModel) -> Unit = { },
    onSaveIconClick: (MealDetailsModel) -> Unit = { },
) {
    val focusManager = LocalFocusManager.current

    val spacing = 12.dp

    LaunchedEffect(lazyListState) {
        lazyListState.interactionSource.interactions.collect {
            focusManager.clearFocus()
        }
    }

    LazyColumn(
        state = lazyListState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier = modifier.fillMaxSize()
    ) {
        items(
            key = MealDetailsModel::id,
            items = meals,
        ) {
            Column(
                modifier = Modifier.animateItem(),
            ) {
                MealDetailsItem(
                    item = it,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onItemClick,
                    onSaveIconClick = onSaveIconClick,
                )

                Divider(
                    modifier = Modifier.padding(top = spacing),
                )
            }
        }
    }
}
