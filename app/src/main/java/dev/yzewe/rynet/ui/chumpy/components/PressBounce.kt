package dev.yzewe.rynet.ui.chumpy.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings

@Composable
fun Modifier.pressBounce(pressed: Boolean, taps: Int): Modifier {
    val slow = LocalUiSettings.current.slowAnimations
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed, slow) {
        if (pressed) {
            scale.animateTo(
                targetValue = PRESS_SCALE,
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = if (slow) 1500f else 3000f,
                ),
            )
        } else if (scale.value < 1f) {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 1f,
                    stiffness = if (slow) 500f else 1000f,
                ),
            )
        }
    }
    LaunchedEffect(taps, slow) {
        if (taps == 0) return@LaunchedEffect
        scale.animateTo(
            targetValue = PRESS_SCALE,
            animationSpec = spring(
                dampingRatio = 0.75f,
                stiffness = if (slow) 1500f else 3000f,
            ),
        )
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.5f,
                stiffness = if (slow) 260f else 520f,
            ),
            initialVelocity = POP_VELOCITY,
        )
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private const val PRESS_SCALE = 0.85f
private const val POP_VELOCITY = 5f
