package dev.yzewe.rynet.ui.chumpy.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.ui.chumpy.theme.LocalDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SnowParticle(
    val xSeed: Float,
    val ySeed: Float,
    val speed: Float,
    val swayAmpDp: Float,
    val swayFreq: Float,
    val radiusDp: Float,
    val spinSpeed: Float,
    val alpha: Float,
    val layer: Int,
)

private data class FairyBulb(
    val t: Float,
    val colorIdx: Int,
    val freq: Float,
    val phaseOffset: Float,
)

private fun buildSnowParticles(): List<SnowParticle> {
    val rng = Random(2027)
    val far = List(14) {
        SnowParticle(
            xSeed = rng.nextFloat(),
            ySeed = rng.nextFloat(),
            speed = 0.022f + rng.nextFloat() * 0.016f,
            swayAmpDp = 6f + rng.nextFloat() * 8f,
            swayFreq = 0.45f + rng.nextFloat() * 0.35f,
            radiusDp = 1.2f + rng.nextFloat() * 0.7f,
            spinSpeed = 0f,
            alpha = 0.24f + rng.nextFloat() * 0.16f,
            layer = 0,
        )
    }
    val mid = List(12) {
        SnowParticle(
            xSeed = rng.nextFloat(),
            ySeed = rng.nextFloat(),
            speed = 0.038f + rng.nextFloat() * 0.022f,
            swayAmpDp = 10f + rng.nextFloat() * 14f,
            swayFreq = 0.65f + rng.nextFloat() * 0.45f,
            radiusDp = 2.1f + rng.nextFloat() * 0.9f,
            spinSpeed = 0f,
            alpha = 0.38f + rng.nextFloat() * 0.22f,
            layer = 1,
        )
    }
    val near = List(8) {
        SnowParticle(
            xSeed = rng.nextFloat(),
            ySeed = rng.nextFloat(),
            speed = 0.052f + rng.nextFloat() * 0.026f,
            swayAmpDp = 14f + rng.nextFloat() * 16f,
            swayFreq = 0.80f + rng.nextFloat() * 0.50f,
            radiusDp = 4.6f + rng.nextFloat() * 2.4f,
            spinSpeed = (if (it % 2 == 0) 1f else -1f) * (0.35f + rng.nextFloat() * 0.45f),
            alpha = 0.46f + rng.nextFloat() * 0.22f,
            layer = 2,
        )
    }
    return far + mid + near
}

private fun buildFairyBulbs(): List<FairyBulb> {
    val count = 9
    val pattern = intArrayOf(0, 1, 2, 0, 3, 2, 1, 0, 2)
    val rng = Random(2701)
    return List(count) { i ->
        FairyBulb(
            t = 0.06f + (i / (count - 1f)) * 0.88f,
            colorIdx = pattern[i % pattern.size],
            freq = 0.85f + rng.nextFloat() * 0.65f,
            phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
        )
    }
}

internal fun DrawScope.drawSnowflakeCrystal(
    center: Offset,
    radius: Float,
    rotationRad: Float,
    color: Color,
    strokeWidth: Float,
) {
    if (radius <= 0.5f) return
    val branchAt = radius * 0.58f
    val branchLen = radius * 0.34f
    for (arm in 0 until 6) {
        val a = rotationRad + arm * (PI.toFloat() / 3f)
        val dx = cos(a)
        val dy = sin(a)
        val end = Offset(center.x + dx * radius, center.y + dy * radius)
        drawLine(
            color = color,
            start = center,
            end = end,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        if (radius >= 4f) {
            val mid = Offset(center.x + dx * branchAt, center.y + dy * branchAt)
            val b1 = a + 0.68f
            val b2 = a - 0.68f
            drawLine(
                color = color,
                start = mid,
                end = Offset(mid.x + cos(b1) * branchLen, mid.y + sin(b1) * branchLen),
                strokeWidth = strokeWidth * 0.82f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = color,
                start = mid,
                end = Offset(mid.x + cos(b2) * branchLen, mid.y + sin(b2) * branchLen),
                strokeWidth = strokeWidth * 0.82f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun NewYearAtmosphereOverlay(
    enabled: Boolean,
    vpnUp: Boolean,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
) {
    val masterAlpha by animateFloatAsState(
        targetValue = when {
            !enabled -> 0f
            dimmed -> 0.34f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 420),
        label = "new year atmosphere alpha",
    )
    if (masterAlpha <= 0.01f) return

    val dark = LocalDarkTheme.current
    val phaseState = rememberContinuousPhase(
        running = enabled,
        targetSpeed = if (vpnUp) 1.15f else 0.85f,
        onStage = true,
        damping = 3.5f,
    )
    val flakes = remember { buildSnowParticles() }
    val bulbs = remember { buildFairyBulbs() }
    val wirePath = remember { Path() }

    val bulbPalette = remember(dark) {
        if (dark) {
            listOf(
                Color(0xFFFFE29A), // warm champagne
                Color(0xFFFFF4D6), // soft ivory
                Color(0xFFBFE4FF), // frost ice
                Color(0xFFFFA3AE), // muted winter berry
            )
        } else {
            listOf(
                Color(0xFFE5A42A), // sunlit gold
                Color(0xFFD88E3C), // warm amber
                Color(0xFF5FA6DB), // crisp frost blue
                Color(0xFFD96472), // winter berry
            )
        }
    }
    val flakeTint = if (dark) Color(0xFFF2F7FF) else Color(0xFF7FA6C9)
    val wireTint = if (dark) Color.White.copy(alpha = 0.22f) else Color(0xFF475569).copy(alpha = 0.24f)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val phase = phaseState.value.toFloat()
        val mAlpha = masterAlpha

        // 1) Minimalist top fairy-lights garland (quadratic catenary curve)
        val wireStartY = 2.dp.toPx()
        val wireDrop = 19.dp.toPx()
        wirePath.rewind()
        wirePath.moveTo(0f, wireStartY)
        wirePath.quadraticTo(w * 0.5f, wireStartY + wireDrop * 2f, w, wireStartY)
        drawPath(
            path = wirePath,
            color = wireTint.copy(alpha = wireTint.alpha * mAlpha),
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
        )

        val glowBoost = if (vpnUp) 1.0f else 0.78f
        for (bulb in bulbs) {
            val t = bulb.t
            val inv = 1f - t
            val bx = w * t
            val by = inv * inv * wireStartY +
                2f * inv * t * (wireStartY + wireDrop * 2f) +
                t * t * wireStartY
            val twinkle = 0.68f + 0.32f * sin(phase * bulb.freq + bulb.phaseOffset)
            val col = bulbPalette[bulb.colorIdx]
            val haloR = (if (vpnUp) 16.dp else 13.dp).toPx() * (0.86f + 0.14f * twinkle)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        col.copy(alpha = 0.38f * twinkle * glowBoost * mAlpha),
                        col.copy(alpha = 0.10f * twinkle * glowBoost * mAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(bx, by + 3.dp.toPx()),
                    radius = haloR,
                ),
                radius = haloR,
                center = Offset(bx, by + 3.dp.toPx()),
            )
            // Tiny socket pin
            drawLine(
                color = wireTint.copy(alpha = 0.45f * mAlpha),
                start = Offset(bx, by),
                end = Offset(bx, by + 2.5.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
            // Filament core
            drawCircle(
                color = col.copy(alpha = 0.92f * twinkle * mAlpha),
                radius = 2.6.dp.toPx(),
                center = Offset(bx, by + 3.6.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f * twinkle * mAlpha),
                radius = 1.1.dp.toPx(),
                center = Offset(bx - 0.4.dp.toPx(), by + 3.1.dp.toPx()),
            )
        }

        // 2) 3-layer parallax snowfall (far dots, mid flakes, near crystalline geometry)
        val crystalStroke = 0.95.dp.toPx()
        for (flake in flakes) {
            val yFrac = ((flake.ySeed + phase * flake.speed) % 1.08f) - 0.04f
            val y = yFrac * h
            val sway = sin(phase * flake.swayFreq + flake.ySeed * 12.566f) * flake.swayAmpDp.dp.toPx()
            val x = ((flake.xSeed * w + sway) % w + w) % w
            val edgeFade = when {
                yFrac < 0.06f -> (yFrac / 0.06f).coerceIn(0f, 1f)
                yFrac > 0.90f -> ((1.04f - yFrac) / 0.14f).coerceIn(0f, 1f)
                else -> 1f
            }
            val alpha = flake.alpha * edgeFade * mAlpha
            if (alpha <= 0.01f) continue
            val col = flakeTint.copy(alpha = alpha)
            val rad = flake.radiusDp.dp.toPx()
            if (flake.layer == 2) {
                drawSnowflakeCrystal(
                    center = Offset(x, y),
                    radius = rad,
                    rotationRad = phase * flake.spinSpeed + flake.xSeed * 6.283f,
                    color = col,
                    strokeWidth = crystalStroke,
                )
            } else {
                drawCircle(color = col, radius = rad, center = Offset(x, y))
            }
        }
    }
}
