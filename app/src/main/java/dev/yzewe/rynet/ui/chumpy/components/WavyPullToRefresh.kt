package dev.yzewe.rynet.ui.chumpy.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.exp

@Composable
fun WavyPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: PullToRefreshState = rememberPullToRefreshState(),
    enabled: Boolean = true,
    threshold: Dp = PullToRefreshDefaults.PositionalThreshold,
    contentAlignment: Alignment = Alignment.TopStart,
    onRefreshDenied: (() -> Unit)? = null,
    content: @Composable BoxScope.(pullShift: () -> Dp) -> Unit,
) {
    val hapticsOn = LocalUiSettings.current.hapticFeedback
    val deniedKicks = rememberHapticDeniedKicks()
    val thresholdPoke = rememberHapticSoftPoke()
    val slow = LocalUiSettings.current.slowAnimations
    val density = LocalDensity.current
    val isRefreshingState = rememberUpdatedState(isRefreshing)

    val shift = remember { Animatable(0f) }
    val fingerDown = remember { mutableStateOf(false) }
    LaunchedEffect(state, density) {
        val restingRefresh = with(density) { PullRefreshingShift.toPx() }
        val stretch = with(density) { PullStretchReach.toPx() }
        snapshotFlow {
            val fraction = state.distanceFraction
            val refreshing = isRefreshingState.value
            if (fingerDown.value && !refreshing && fraction > 0f) {
                true to stretch * (1f - exp(-fraction * PULL_STRETCH_RATE))
            } else {
                false to if (refreshing) restingRefresh else 0f
            }
        }.collectLatest { (following, px) ->
            if (following) {
                shift.snapTo(px)
            } else {
                shift.animateTo(
                    targetValue = px,
                    animationSpec = spring(
                        dampingRatio = PULL_RELEASE_DAMPING,
                        stiffness = if (slow) PULL_RELEASE_STIFFNESS / 2f else PULL_RELEASE_STIFFNESS,
                    ),
                )
            }
        }
    }
    val pullShift = remember(shift, density) { { with(density) { shift.value.toDp() } } }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        enabled = true,
        onRefresh = {
            if (enabled) onRefresh()
            else {
                onRefreshDenied?.invoke()
                deniedKicks()
            }
        },
        modifier = modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    fingerDown.value = event.changes.any { it.pressed }
                }
            }
        },
        state = state,
        contentAlignment = contentAlignment,
        indicator = {
            WavyPullIndicator(
                state = state,
                isRefreshing = isRefreshing,
                enabled = enabled,
                shiftPx = { shift.value },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        threshold = threshold,
        content = { content(pullShift) },
    )

    LaunchedEffect(state, enabled, hapticsOn) {
        var pastThreshold = false
        snapshotFlow { state.distanceFraction >= 1f && !state.isAnimating }
            .collect { crossed ->
                if (crossed && !pastThreshold && enabled && hapticsOn) {
                    thresholdPoke()
                }
                pastThreshold = crossed
            }
    }
}

@Composable
private fun WavyPullIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    enabled: Boolean,
    shiftPx: () -> Float,
    modifier: Modifier = Modifier,
) {
    val visible by remember(state) { derivedStateOf { state.distanceFraction > 0.001f } }
    if (!visible) return
    val motion = MaterialTheme.motionScheme
    Box(
        modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp)
            .graphicsLayer {
                alpha = state.distanceFraction.coerceIn(0f, 1f)
                translationY = (shiftPx() / 2f).coerceAtLeast(0f)
            },
    ) {
        AnimatedContent(
            targetState = isRefreshing,
            transitionSpec = {
                fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.defaultEffectsSpec())
            },
            label = "pull indicator phase",
        ) { refreshing ->
            if (refreshing) {
                LinearWavyProgressIndicator()
            } else {
                LinearWavyProgressIndicator(
                    progress = { state.distanceFraction },
                    amplitude = { if (enabled) state.distanceFraction.coerceIn(0f, 1f) else 0f },
                )
            }
        }
    }
}

fun pullShiftedPadding(top: Dp, bottom: Dp, shift: () -> Dp): PaddingValues =
    PullShiftedPadding(top, bottom, shift)

@Stable
private class PullShiftedPadding(
    private val top: Dp,
    private val bottom: Dp,
    private val shift: () -> Dp,
) : PaddingValues {
    override fun calculateTopPadding(): Dp = (top + shift()).coerceAtLeast(0.dp)
    override fun calculateBottomPadding(): Dp = bottom
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp
}

private val PullRefreshingShift = 16.dp
private val PullStretchReach = 120.dp
private const val PULL_STRETCH_RATE = 0.6f
private const val PULL_RELEASE_DAMPING = 0.5f
private const val PULL_RELEASE_STIFFNESS = 380f
