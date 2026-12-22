package com.tosunyan.foodrecipes.ui.utils

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyLayoutScrollScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyLayoutScrollScope
import androidx.compose.foundation.lazy.layout.LazyLayoutScrollScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.currentCoroutineContext
import kotlin.math.ceil

// TEMPORARY: tunable for trying on a device. Option B to try: ease-out quart,
// CubicBezierEasing(0.25f, 1f, 0.5f, 1f), with the same 200..350 ms and 0.25 ms/dp.
// Remove this comment once the owner picks an option.

// Option A: Material 3 MotionTokens.EasingEmphasizedCubicBezier, DurationShort4 and
// DurationMedium3, which are internal to material3.
private val ScrollEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val MinScrollDurationMillis = 200f
private const val MaxScrollDurationMillis = 350f
private const val ScrollDurationMillisPerDp = 0.25f

private val AnimatedDistance = 700.dp

private const val NanosPerMillisecond = 1_000_000f
private val SnapDistance = 1.dp

/** Smoothly scrolls to the top of the grid, or jumps there when animations are disabled. */
suspend fun LazyGridState.scrollToTopSmoothly(density: Density) {
    scrollLazyLayoutToTop(density) { LazyLayoutScrollScope(this, it) }
}

/** Smoothly scrolls to the top of the list, or jumps there when animations are disabled. */
suspend fun LazyListState.scrollToTopSmoothly(density: Density) {
    scrollLazyLayoutToTop(density) { LazyLayoutScrollScope(this, it) }
}

/**
 * Scrolls to the top with [ScrollEasing] and a duration that grows with the distance. The
 * distance is re-measured every frame, because it's only an estimate while the first item isn't
 * laid out. A user scroll cancels this one, as it runs with a lower [MutatePriority].
 */
private suspend fun ScrollableState.scrollLazyLayoutToTop(
    density: Density,
    lazyLayoutScrollScope: (ScrollScope) -> LazyLayoutScrollScope,
) {
    if (!canScrollBackward) return

    val motionDurationScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f

    scroll(MutatePriority.Default) {
        if (!canScrollBackward) return@scroll

        val scope = lazyLayoutScrollScope(this)
        if (motionDurationScale <= 0f) {
            scope.snapToItem(0)
            return@scroll
        }

        val animatedDistance = with(density) { AnimatedDistance.toPx() }
        scope.jumpCloserToTop(animatedDistance)

        val snapDistance = with(density) { SnapDistance.toPx() }
        val distanceDp = with(density) { scope.distanceToTop().toDp() }.value
        val durationNanos = (distanceDp * ScrollDurationMillisPerDp)
            .coerceIn(MinScrollDurationMillis, MaxScrollDurationMillis) *
            motionDurationScale * NanosPerMillisecond
        // The first frame after the jump starts the clock, so the easing starts as it shows.
        val startTimeNanos = withFrameNanos { it }
        var previousRemaining = 1f

        while (true) {
            val frameTimeNanos = withFrameNanos { it }
            val progress = ((frameTimeNanos - startTimeNanos) / durationNanos).coerceIn(0f, 1f)
            val remaining = 1f - ScrollEasing.transform(progress)
            val distance = scope.distanceToTop()
            if (remaining <= 0f || distance <= snapDistance) {
                scope.snapToItem(0)
                break
            }

            if (remaining >= previousRemaining) continue

            val delta = distance * (1f - remaining / previousRemaining)
            previousRemaining = remaining
            if (scope.scrollBy(-delta) == 0f) break
        }
    }
}

private fun LazyLayoutScrollScope.distanceToTop(): Float {
    return -calculateDistanceTo(0).toFloat()
}

/**
 * Snaps to the item about [animatedDistance] from the top when the top is farther, so every
 * scroll animates about the same distance and long lists don't scroll through every item. The
 * target index comes from the average item size, as the distance to unlaid items is an estimate.
 */
private fun LazyLayoutScrollScope.jumpCloserToTop(animatedDistance: Float) {
    val distance = distanceToTop()
    if (distance <= animatedDistance) return

    val averageItemSize = (distance + firstVisibleItemScrollOffset) /
        firstVisibleItemIndex.coerceAtLeast(1)
    val targetIndex = ceil(animatedDistance / averageItemSize).toInt()
        .coerceAtMost(firstVisibleItemIndex)
    snapToItem(targetIndex)
}
