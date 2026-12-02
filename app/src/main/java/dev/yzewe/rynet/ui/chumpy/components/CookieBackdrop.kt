package dev.yzewe.rynet.ui.chumpy.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.MutableCubic
import kotlin.random.Random

private val CookieMorph = Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided)

@Composable
fun CookieBackdrop(selected: Boolean, color: Color, animated: Boolean) {
    val morph = CookieMorph
    val motion = MaterialTheme.motionScheme
    val progress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "cookie morph",
    )
    val shaped by remember { derivedStateOf { progress > 0.001f } }
    val restingAngle = remember { Random.nextFloat() * 360f }
    val spinAngle: State<Float>? = if (animated && (selected || shaped)) {
        val spin = rememberInfiniteTransition(label = "cookie spin")
        spin.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                tween(durationMillis = COOKIE_SPIN_MILLIS, easing = LinearEasing),
            ),
            label = "cookie spin angle",
        )
    } else {
        null
    }
    val path = remember { Path() }
    val cubic = remember { MutableCubic() }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = (spinAngle?.value ?: restingAngle) * progress }
            .drawBehind {
                if (progress < 0.001f) {
                    drawCircle(color)
                    return@drawBehind
                }
                path.rewind()
                var first = true
                morph.forEachCubic(progress, cubic) { c ->
                    if (first) {
                        path.moveTo(c.anchor0X, c.anchor0Y)
                        first = false
                    }
                    path.cubicTo(
                        c.control0X,
                        c.control0Y,
                        c.control1X,
                        c.control1Y,
                        c.anchor1X,
                        c.anchor1Y,
                    )
                }
                path.close()
                withTransform({ scale(size.width, size.height, pivot = Offset.Zero) }) {
                    drawPath(path, color)
                }
            },
    )
}

private const val COOKIE_SPIN_MILLIS = 12_000
