package cc.star0.wear.dirtyfrag

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.launch

private val PullRefreshThreshold = 52.dp
private val PullRefreshMaxDrag = 88.dp
private val PullRefreshIndicatorSize = 34.dp
private val PullRefreshRestingTopOffset = 22.dp
private const val PullRefreshDragMultiplier = 0.5f

@Composable
internal fun WearPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val thresholdPx = with(density) { PullRefreshThreshold.toPx() }
    val maxDragPx = with(density) { PullRefreshMaxDrag.toPx() }
    val restingOffsetPx = with(density) { PullRefreshRestingTopOffset.toPx() }
    val scope = rememberCoroutineScope()

    val animatedDistance = remember { Animatable(0f) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var releaseCount by remember { mutableIntStateOf(0) }

    val latestRefreshing by rememberUpdatedState(isRefreshing)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnRefresh by rememberUpdatedState(onRefresh)

    LaunchedEffect(isRefreshing, releaseCount) {
        if (isDragging) return@LaunchedEffect
        if (dragOffset != animatedDistance.value) {
            animatedDistance.snapTo(dragOffset)
        }
        val target = if (isRefreshing) thresholdPx else 0f
        animatedDistance.animateTo(target, spring())
        dragOffset = animatedDistance.value
    }

    val nestedScrollConnection = remember(thresholdPx, maxDragPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || latestRefreshing) return Offset.Zero
                val current = if (isDragging) dragOffset else animatedDistance.value
                if (available.y < 0f && current > 0f) {
                    if (!isDragging) {
                        isDragging = true
                        dragOffset = current
                        scope.launch { animatedDistance.stop() }
                    }
                    val consumedY = maxOf(available.y, -dragOffset / PullRefreshDragMultiplier)
                    dragOffset = (dragOffset + consumedY * PullRefreshDragMultiplier).coerceAtLeast(0f)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || latestRefreshing || !latestEnabled) {
                    return Offset.Zero
                }
                if (available.y > 0f) {
                    if (!isDragging) {
                        isDragging = true
                        dragOffset = animatedDistance.value
                        scope.launch { animatedDistance.stop() }
                    }
                    dragOffset = (dragOffset + available.y * PullRefreshDragMultiplier)
                        .coerceIn(0f, maxDragPx)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (isDragging || animatedDistance.value > 0f) {
                    val current = if (isDragging) dragOffset else animatedDistance.value
                    isDragging = false
                    if (!latestRefreshing && latestEnabled && current >= thresholdPx) {
                        latestOnRefresh()
                    }
                    releaseCount++
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().nestedScroll(nestedScrollConnection)) {
        content()
        val distance = if (isDragging) dragOffset else animatedDistance.value
        if (isRefreshing || distance > 0.5f) {
            val progress = (distance / thresholdPx).coerceIn(0f, 1f)
            val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            val contentColor = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationY = restingOffsetPx + distance * 0.45f
                        val scale = if (isRefreshing) 1f else (0.5f + 0.5f * progress)
                        scaleX = scale
                        scaleY = scale
                        alpha = if (isRefreshing) 1f else progress
                    }
                    .size(PullRefreshIndicatorSize)
                    .shadow(4.dp, CircleShape)
                    .background(containerColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier
                            .size(20.dp)
                            .padding(1.dp)
                            .graphicsLayer {
                                rotationZ = progress * 240f
                            },
                    )
                }
            }
        }
    }
}
