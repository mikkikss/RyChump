@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.yzewe.rynet.ui.chumpy.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.MutableCubic
import dev.yzewe.rynet.R
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.ui.chumpy.data.ConnectAnimationStyle
import dev.yzewe.rynet.ui.chumpy.data.ConnectButtonStyle
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalPageOnStage
import dev.yzewe.rynet.ui.chumpy.wallpapers.withSurfaceOpacity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val TAU_DOUBLE = 2.0 * PI
private const val CONTINUOUS_STOP_EPS = 0.004

private class ContinuousSpeedHolder(var value: Double = 0.0)

internal fun advanceContinuousPhase(
    phase: Double,
    speed: Double,
    targetSpeed: Double,
    dtSeconds: Double,
    damping: Double,
): Pair<Double, Double> {
    val clampedDt = dtSeconds.coerceIn(0.0, 0.05)
    val blend = 1.0 - exp(-clampedDt * damping)
    val nextSpeed = speed + (targetSpeed - speed) * blend
    val nextPhase = phase + clampedDt * nextSpeed
    return nextPhase to nextSpeed
}

@Composable
internal fun rememberContinuousPhase(
    running: Boolean,
    targetSpeed: Float,
    onStage: Boolean = true,
    initialPhase: Double = 0.0,
    damping: Float = 4.5f,
): State<Double> {
    val slow = LocalUiSettings.current.slowAnimations
    val phase = remember { mutableDoubleStateOf(initialPhase) }
    val speed = remember { ContinuousSpeedHolder() }
    val effectiveTarget = if (running) {
        targetSpeed.toDouble() * (if (slow) 0.55 else 1.0)
    } else {
        0.0
    }
    val latestTarget by rememberUpdatedState(effectiveTarget)
    val latestDamping by rememberUpdatedState(damping.toDouble())

    LaunchedEffect(running, onStage) {
        if (!onStage) {
            speed.value = 0.0
            return@LaunchedEffect
        }
        if (!running && abs(speed.value) <= CONTINUOUS_STOP_EPS) {
            speed.value = 0.0
            return@LaunchedEffect
        }
        var lastNs = 0L
        while (true) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = (nowNs - lastNs) / 1_000_000_000.0
                    val (nextPhase, nextSpeed) = advanceContinuousPhase(
                        phase = phase.doubleValue,
                        speed = speed.value,
                        targetSpeed = latestTarget,
                        dtSeconds = dt,
                        damping = latestDamping,
                    )
                    speed.value = nextSpeed
                    phase.doubleValue = nextPhase
                }
                lastNs = nowNs
            }
            if (!running && abs(latestTarget) < 1e-4 && abs(speed.value) <= CONTINUOUS_STOP_EPS) {
                speed.value = 0.0
                break
            }
        }
    }
    return phase
}

val LocalConnectEffectTrigger = compositionLocalOf<((Offset) -> Unit)?> { null }

private const val LIQUID_WAVE_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float2 origin;
uniform float progress;
uniform float maxRadius;

half4 main(float2 fragCoord) {
    float2 delta = fragCoord - origin;
    float dist = length(delta);
    float eased = 1.0 - pow(1.0 - clamp(progress, 0.0, 1.0), 1.65);
    float radius = eased * maxRadius;
    float thickness = max(resolution.x, resolution.y) * 0.145;
    float diff = dist - radius;
    float band = exp(-(diff * diff) / (2.0 * thickness * thickness));
    float envelope = smoothstep(0.0, 0.14, progress) * (1.0 - smoothstep(0.45, 1.0, progress));
    float2 dir = dist > 0.001 ? (delta / dist) : float2(0.0, 0.0);
    float wave = sin((diff / thickness) * 3.14159) * band * envelope;
    float strength = min(resolution.x, resolution.y) * 0.032;
    float2 displaced = fragCoord - dir * (wave * strength);
    float chroma = wave * 2.2;
    half4 rSample = content.eval(displaced + dir * chroma);
    half4 gSample = content.eval(displaced);
    half4 bSample = content.eval(displaced - dir * chroma);
    half4 col = half4(rSample.r, gSample.g, bSample.b, gSample.a);
    float sheen = max(0.0, band * envelope) * 0.09;
    col.rgb += half3(sheen);
    return col;
}
"""

private data class ExplosionParticle(
    val angle: Float,
    val speed: Float,
    val radiusDp: Float,
    val kind: Int,
    val colorIdx: Int,
    val driftDp: Float,
)

private fun buildExplosionParticles(): List<ExplosionParticle> {
    val rng = Random(4207)
    return List(44) { idx ->
        val sector = (idx / 44f) * (2f * PI.toFloat())
        val angle = sector + (rng.nextFloat() - 0.5f) * 0.24f
        ExplosionParticle(
            angle = angle,
            speed = 0.28f + rng.nextFloat() * 0.72f,
            radiusDp = 2.5f + rng.nextFloat() * 4.8f,
            kind = idx % 3,
            colorIdx = idx % 4,
            driftDp = 12f + rng.nextFloat() * 34f,
        )
    }
}

private data class AuroraMote(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val colorIdx: Int,
)

private fun buildAuroraMotes(): List<AuroraMote> {
    val rng = Random(9137)
    return List(24) { idx ->
        AuroraMote(
            xFraction = 0.06f + rng.nextFloat() * 0.88f,
            yOffset = rng.nextFloat() * 0.35f,
            speed = 0.75f + rng.nextFloat() * 0.65f,
            radiusDp = 2f + rng.nextFloat() * 3.5f,
            colorIdx = idx % 3,
        )
    }
}

private data class FineMistMote(
    val xSpread: Float,
    val startYOffset: Float,
    val riseSpeed: Float,
    val swayAmpDp: Float,
    val swayFreq: Float,
    val radiusDp: Float,
    val delay: Float,
    val colorIdx: Int,
)

private fun buildFineMistMotes(): List<FineMistMote> {
    val rng = Random(7741)
    return List(14) { idx ->
        FineMistMote(
            xSpread = (rng.nextFloat() - 0.5f) * 0.86f,
            startYOffset = (rng.nextFloat() - 0.5f) * 0.14f,
            riseSpeed = 0.42f + rng.nextFloat() * 0.46f,
            swayAmpDp = 6f + rng.nextFloat() * 14f,
            swayFreq = 2.4f + rng.nextFloat() * 2.2f,
            radiusDp = 1.6f + rng.nextFloat() * 1.6f,
            delay = rng.nextFloat() * 0.24f,
            colorIdx = idx % 3,
        )
    }
}

private data class WinterFlurryFlake(
    val angle: Float,
    val speed: Float,
    val radiusDp: Float,
    val curl: Float,
    val spin: Float,
    val delay: Float,
)

private fun buildWinterFlurryFlakes(): List<WinterFlurryFlake> {
    val rng = Random(20270)
    return List(22) { idx ->
        val spread = (idx / 22f) * (2f * PI.toFloat())
        WinterFlurryFlake(
            angle = spread + (rng.nextFloat() - 0.5f) * 0.25f,
            speed = 0.28f + rng.nextFloat() * 0.62f,
            radiusDp = 3.8f + rng.nextFloat() * 4.4f,
            curl = (if (idx % 2 == 0) 1f else -1f) * (0.2f + rng.nextFloat() * 0.4f),
            spin = (if (idx % 2 == 0) 1f else -1f) * (1.2f + rng.nextFloat() * 1.4f),
            delay = rng.nextFloat() * 0.14f,
        )
    }
}

private data class SaluteBurst(
    val xFrac: Float,
    val yFrac: Float,
    val start: Float,
    val radiusFrac: Float,
    val colorIdx: Int,
    val sparks: List<SaluteSpark>,
)

private data class SaluteSpark(
    val angle: Float,
    val speed: Float,
    val droopDp: Float,
)

private fun buildSaluteBursts(): List<SaluteBurst> {
    val specs = listOf(
        Triple(0.26f, 0.28f, 0.00f) to (0.23f to 0),
        Triple(0.74f, 0.24f, 0.16f) to (0.25f to 1),
        Triple(0.50f, 0.36f, 0.32f) to (0.29f to 2),
    )
    return specs.mapIndexed { bi, (pos, rc) ->
        val rng = Random(20271 + bi * 97)
        val (xf, yf, start) = pos
        val (radF, colIdx) = rc
        val sparks = List(18) { si ->
            val a = (si / 18f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.16f
            SaluteSpark(
                angle = a,
                speed = 0.68f + rng.nextFloat() * 0.34f,
                droopDp = 16f + rng.nextFloat() * 18f,
            )
        }
        SaluteBurst(xf, yf, start, radF, colIdx, sparks)
    }
}

private data class GlobeFlake(
    val xFrac: Float,
    val ySeed: Float,
    val speed: Float,
    val radiusDp: Float,
    val sway: Float,
    val alpha: Float,
)

private fun buildGlobeFlakes(): List<GlobeFlake> {
    val rng = Random(20279)
    return List(18) {
        GlobeFlake(
            xFrac = 0.12f + rng.nextFloat() * 0.76f,
            ySeed = rng.nextFloat(),
            speed = 0.14f + rng.nextFloat() * 0.16f,
            radiusDp = 1.4f + rng.nextFloat() * 1.7f,
            sway = 0.03f + rng.nextFloat() * 0.05f,
            alpha = 0.48f + rng.nextFloat() * 0.42f,
        )
    }
}

@Composable
fun ConnectEffectContainer(
    style: ConnectAnimationStyle,
    modifier: Modifier = Modifier,
    externalTriggerKey: Int = 0,
    externalOriginFraction: Offset = Offset(0.5f, 0.8f),
    onTriggered: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var containerPosInRoot by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var effectEpoch by remember { mutableIntStateOf(0) }
    var originPx by remember { mutableStateOf(Offset.Zero) }
    var activeStyle by remember { mutableStateOf(style) }
    val progress = remember { Animatable(1f) }
    val running by remember { derivedStateOf { progress.value in 0.001f..0.999f } }

    val liquidShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_WAVE_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val currentStyle by rememberUpdatedState(style)
    val currentOnTriggered by rememberUpdatedState(onTriggered)
    val currentOriginFraction by rememberUpdatedState(externalOriginFraction)

    val triggerEffect: (Offset) -> Unit = remember {
        { rootOrigin ->
            val target = currentStyle
            if (target != ConnectAnimationStyle.NONE) {
                activeStyle = target
                val resolved = if (rootOrigin == Offset.Unspecified) {
                    Offset(
                        x = containerSize.width * currentOriginFraction.x,
                        y = containerSize.height * currentOriginFraction.y,
                    )
                } else {
                    rootOrigin - containerPosInRoot
                }
                originPx = resolved
                effectEpoch++
                currentOnTriggered?.invoke()
            }
        }
    }

    LaunchedEffect(style) {
        if (style == ConnectAnimationStyle.NONE) {
            activeStyle = ConnectAnimationStyle.NONE
            progress.snapTo(1f)
        }
    }

    LaunchedEffect(externalTriggerKey) {
        if (externalTriggerKey > 0) {
            triggerEffect(Offset.Unspecified)
        }
    }

    LaunchedEffect(effectEpoch) {
        if (effectEpoch == 0) return@LaunchedEffect
        val durationMs = when (activeStyle) {
            ConnectAnimationStyle.LIQUID_WAVE -> 1550
            ConnectAnimationStyle.EXPLOSION -> 1250
            ConnectAnimationStyle.RIPPLE_RINGS -> 1400
            ConnectAnimationStyle.AURORA_SWEEP -> 1450
            ConnectAnimationStyle.STARBURST -> 1200
            ConnectAnimationStyle.SILK_VEIL -> 1350
            ConnectAnimationStyle.HORIZON_GLOW -> 1400
            ConnectAnimationStyle.PRISM_RING -> 1300
            ConnectAnimationStyle.FINE_MIST -> 1450
            ConnectAnimationStyle.EDGE_FRAME -> 1350
            ConnectAnimationStyle.WINTER_FLURRY -> 1500
            ConnectAnimationStyle.NEW_YEAR_SALUTE -> 1650
            ConnectAnimationStyle.NONE -> 0
        }
        if (durationMs <= 0) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
    }

    val particles = remember { buildExplosionParticles() }
    val auroraMotes = remember { buildAuroraMotes() }
    val mistMotes = remember { buildFineMistMotes() }
    val winterFlakes = remember { buildWinterFlurryFlakes() }
    val saluteBursts = remember { buildSaluteBursts() }
    val edgeFramePath = remember { Path() }
    val edgeSegPath = remember { Path() }
    val edgeMeasure = remember { PathMeasure() }
    val colors = MaterialTheme.colorScheme
    val palette = remember(colors.primary, colors.secondary, colors.tertiary) {
        listOf(colors.primary, colors.tertiary, colors.secondary, Color.White)
    }

    CompositionLocalProvider(LocalConnectEffectTrigger provides triggerEffect) {
        Box(
            modifier = modifier
                .onGloballyPositioned { coords ->
                    containerPosInRoot = coords.positionInRoot()
                    containerSize = coords.size
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = progress.value
                        val shader = liquidShader
                        val useShader =
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                activeStyle == ConnectAnimationStyle.LIQUID_WAVE &&
                                p in 0.001f..0.999f &&
                                shader != null &&
                                size.width > 1f &&
                                size.height > 1f
                        renderEffect = if (useShader) {
                            createLiquidRenderEffect(
                                shader = shader,
                                width = size.width,
                                height = size.height,
                                origin = originPx,
                                progress = p,
                            )
                        } else {
                            null
                        }
                    },
            ) {
                content()
            }

            if (running) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = progress.value
                    val resolvedOrigin = if (originPx == Offset.Zero) {
                        Offset(size.width * 0.5f, size.height * 0.8f)
                    } else {
                        originPx
                    }
                    when (activeStyle) {
                        ConnectAnimationStyle.LIQUID_WAVE -> drawLiquidCrestOverlay(
                            origin = resolvedOrigin,
                            progress = p,
                            hasShader = liquidShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                            palette = palette,
                        )
                        ConnectAnimationStyle.EXPLOSION -> drawExplosionOverlay(
                            origin = resolvedOrigin,
                            progress = p,
                            particles = particles,
                            palette = palette,
                        )
                        ConnectAnimationStyle.RIPPLE_RINGS -> drawRippleRingsOverlay(
                            origin = resolvedOrigin,
                            progress = p,
                            palette = palette,
                        )
                        ConnectAnimationStyle.AURORA_SWEEP -> drawAuroraSweepOverlay(
                            progress = p,
                            motes = auroraMotes,
                            palette = palette,
                        )
                        ConnectAnimationStyle.STARBURST -> drawStarburstOverlay(
                            origin = resolvedOrigin,
                            progress = p,
                            palette = palette,
                        )
                        ConnectAnimationStyle.SILK_VEIL -> drawSilkVeilOverlay(
                            progress = p,
                            palette = palette,
                        )
                        ConnectAnimationStyle.HORIZON_GLOW -> drawHorizonGlowOverlay(
                            origin = resolvedOrigin,
                            progress = p,
                            palette = palette,
                        )
                        ConnectAnimationStyle.PRISM_RING -> drawPrismRingOverlay(
                            origin = resolvedOrigin,
                            progress = p,
                            palette = palette,
                        )
                        ConnectAnimationStyle.FINE_MIST -> drawFineMistOverlay(
                            origin = resolvedOrigin,
                            progress = p,
                            motes = mistMotes,
                            palette = palette,
                        )
                        ConnectAnimationStyle.EDGE_FRAME -> drawEdgeFrameOverlay(
                            progress = p,
                            palette = palette,
                            framePath = edgeFramePath,
                            segPath = edgeSegPath,
                            measure = edgeMeasure,
                        )
                        ConnectAnimationStyle.WINTER_FLURRY -> drawWinterFlurryOverlay(
                            origin = resolvedOrigin,
                            progress = p,
                            flakes = winterFlakes,
                            palette = palette,
                        )
                        ConnectAnimationStyle.NEW_YEAR_SALUTE -> drawNewYearSaluteOverlay(
                            progress = p,
                            bursts = saluteBursts,
                            palette = palette,
                        )
                        ConnectAnimationStyle.NONE -> Unit
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidRenderEffect(
    shader: RuntimeShader,
    width: Float,
    height: Float,
    origin: Offset,
    progress: Float,
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    val maxR = hypot(width, height) * 1.15f
    shader.setFloatUniform("resolution", width, height)
    shader.setFloatUniform("origin", origin.x, origin.y)
    shader.setFloatUniform("progress", progress)
    shader.setFloatUniform("maxRadius", maxR)
    RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
}.getOrNull()

private fun DrawScope.drawLiquidCrestOverlay(
    origin: Offset,
    progress: Float,
    hasShader: Boolean,
    palette: List<Color>,
) {
    val maxR = hypot(size.width, size.height) * 1.15f
    val eased = 1f - (1f - progress).pow(1.65f)
    val radius = eased * maxR
    val fadeIn = (progress / 0.14f).coerceIn(0f, 1f)
    val alphaEnv = fadeIn * (1f - progress).coerceIn(0f, 1f)
    if (radius <= 2f || alphaEnv <= 0.01f) return

    val primary = palette[0]
    val tertiary = palette[1]
    val leadAlpha = if (hasShader) 0.15f * alphaEnv else 0.38f * alphaEnv
    val trailAlpha = if (hasShader) 0.07f * alphaEnv else 0.18f * alphaEnv

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                primary.copy(alpha = trailAlpha),
                Color.White.copy(alpha = leadAlpha),
                tertiary.copy(alpha = trailAlpha),
                Color.Transparent,
            ),
            center = origin,
            radius = (radius + 36.dp.toPx()).coerceAtLeast(1f),
        ),
        radius = radius + 16.dp.toPx(),
        center = origin,
        style = Stroke(width = (if (hasShader) 22.dp else 34.dp).toPx() * (0.4f + 0.6f * alphaEnv)),
    )
    if (!hasShader && radius > 28.dp.toPx()) {
        drawCircle(
            color = primary.copy(alpha = 0.30f * alphaEnv),
            radius = radius * 0.78f,
            center = origin,
            style = Stroke(width = 6.dp.toPx() * alphaEnv),
        )
    }
}

private fun DrawScope.drawExplosionOverlay(
    origin: Offset,
    progress: Float,
    particles: List<ExplosionParticle>,
    palette: List<Color>,
) {
    val maxDim = max(size.width, size.height)
    if (progress < 0.36f) {
        val burstT = (progress / 0.36f).coerceIn(0f, 1f)
        val ringR = burstT * maxDim * 0.48f
        val fade = 1f - burstT
        drawCircle(
            color = palette[0].copy(alpha = 0.55f * fade),
            radius = max(1f, ringR),
            center = origin,
            style = Stroke(width = (16.dp * fade).toPx().coerceAtLeast(1f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.6f * fade), Color.Transparent),
                center = origin,
                radius = max(1f, maxDim * 0.22f * (0.3f + burstT)),
            ),
            radius = maxDim * 0.22f * (0.3f + burstT),
            center = origin,
        )
    }

    val eased = 1f - (1f - progress).pow(2.4f)
    val particleAlpha = (1f - ((progress - 0.55f) / 0.45f).coerceIn(0f, 1f))
    if (particleAlpha <= 0.01f) return

    for (pt in particles) {
        val dist = pt.speed * maxDim * 0.78f * eased
        val pos = Offset(
            x = origin.x + cos(pt.angle) * dist,
            y = origin.y + sin(pt.angle) * dist + progress * progress * pt.driftDp.dp.toPx(),
        )
        val col = palette[pt.colorIdx].copy(alpha = particleAlpha * 0.92f)
        val rad = pt.radiusDp.dp.toPx() * (1f - progress * 0.45f)
        when (pt.kind) {
            0 -> {
                val tailDist = (dist - 20.dp.toPx() * (1f - progress)).coerceAtLeast(0f)
                val tail = Offset(
                    x = origin.x + cos(pt.angle) * tailDist,
                    y = origin.y + sin(pt.angle) * tailDist + progress * progress * pt.driftDp.dp.toPx(),
                )
                drawLine(
                    color = col,
                    start = tail,
                    end = pos,
                    strokeWidth = rad * 1.15f,
                    cap = StrokeCap.Round,
                )
            }
            1 -> drawCircle(color = col, radius = rad, center = pos)
            else -> drawSparkDiamond(center = pos, radius = rad * 1.6f, color = col)
        }
    }
}

private fun DrawScope.drawSparkDiamond(center: Offset, radius: Float, color: Color) {
    if (radius <= 0.5f) return
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.42f, center.y - radius * 0.42f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.42f, center.y + radius * 0.42f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.42f, center.y + radius * 0.42f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.42f, center.y - radius * 0.42f)
        close()
    }
    drawPath(p, color = color)
}

private fun DrawScope.drawRippleRingsOverlay(
    origin: Offset,
    progress: Float,
    palette: List<Color>,
) {
    val maxR = hypot(size.width, size.height) * 1.12f
    val starts = floatArrayOf(0f, 0.14f, 0.28f)
    for (idx in starts.indices) {
        val local = ((progress - starts[idx]) / (1f - starts[idx])).coerceIn(0f, 1f)
        if (local <= 0.001f || local >= 0.999f) continue
        val eased = 1f - (1f - local).pow(2.2f)
        val radius = max(1f, eased * maxR)
        val alpha = (1f - local).coerceIn(0f, 1f)
        val col = palette[idx % 3]
        drawCircle(
            color = col.copy(alpha = 0.52f * alpha),
            radius = radius,
            center = origin,
            style = Stroke(width = (14.dp * alpha).toPx().coerceAtLeast(1.dp.toPx())),
        )
        if (idx == 0) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(col.copy(alpha = 0.16f * alpha), Color.Transparent),
                    center = origin,
                    radius = radius,
                ),
                radius = radius,
                center = origin,
            )
        }
    }
}

private fun DrawScope.drawAuroraSweepOverlay(
    progress: Float,
    motes: List<AuroraMote>,
    palette: List<Color>,
) {
    val eased = FastOutSlowInEasing.transform(progress)
    val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
    if (fade <= 0.01f) return

    val bandHeight = size.height * 0.46f
    val yCenter = size.height * (1.15f - eased * 1.38f)
    val topY = yCenter - bandHeight * 0.5f
    val bottomY = yCenter + bandHeight * 0.5f

    val path = Path().apply {
        moveTo(0f, bottomY)
        val steps = 20
        for (i in 0..steps) {
            val fx = i / steps.toFloat()
            val x = fx * size.width
            val waveY = topY + sin(fx * 3.5f * PI.toFloat() + progress * 7f) * 26.dp.toPx()
            lineTo(x, waveY)
        }
        lineTo(size.width, bottomY)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                palette[0].copy(alpha = 0.42f * fade),
                palette[1].copy(alpha = 0.34f * fade),
                palette[2].copy(alpha = 0.22f * fade),
                Color.Transparent,
            ),
            startY = topY - 24.dp.toPx(),
            endY = bottomY,
        ),
    )

    for (mote in motes) {
        val mx = mote.xFraction * size.width + sin(progress * 6f + mote.xFraction * 10f) * 14.dp.toPx()
        val my = size.height * (1.05f - (eased * mote.speed + mote.yOffset).coerceAtMost(1.25f))
        drawCircle(
            color = palette[mote.colorIdx].copy(alpha = 0.72f * fade),
            radius = mote.radiusDp.dp.toPx(),
            center = Offset(mx, my),
        )
    }
}

private fun DrawScope.drawStarburstOverlay(
    origin: Offset,
    progress: Float,
    palette: List<Color>,
) {
    val maxR = hypot(size.width, size.height) * 0.95f
    val eased = 1f - (1f - progress).pow(2.1f)
    val fade = (1f - progress).coerceIn(0f, 1f)
    if (fade <= 0.01f) return

    val rays = 12
    val rot = progress * 0.65f
    for (i in 0 until rays) {
        val angle = rot + (i / rays.toFloat()) * (2f * PI.toFloat())
        val len = maxR * (0.35f + 0.65f * eased) * (if (i % 2 == 0) 1f else 0.72f)
        val end = Offset(origin.x + cos(angle) * len, origin.y + sin(angle) * len)
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(palette[i % 3].copy(alpha = 0.55f * fade), Color.Transparent),
                start = origin,
                end = end,
            ),
            start = origin,
            end = end,
            strokeWidth = (if (i % 2 == 0) 8.dp else 4.dp).toPx() * fade,
            cap = StrokeCap.Round,
        )
    }
    drawSparkDiamond(
        center = origin,
        radius = (54.dp * eased * fade + 12.dp * fade).toPx(),
        color = Color.White.copy(alpha = 0.65f * fade),
    )
}

private fun DrawScope.drawSilkVeilOverlay(
    progress: Float,
    palette: List<Color>,
) {
    val eased = FastOutSlowInEasing.transform(progress)
    val env = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
    if (env <= 0.01f) return

    val diag = hypot(size.width, size.height)
    val bandW = diag * 0.28f
    val travel = diag * 1.35f
    val xPos = -travel * 0.675f + eased * travel

    withTransform({
        translate(left = size.width * 0.5f, top = size.height * 0.5f)
        rotate(degrees = 28f, pivot = Offset.Zero)
    }) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    palette[0].copy(alpha = 0.16f * env),
                    Color.White.copy(alpha = 0.14f * env),
                    palette[1].copy(alpha = 0.18f * env),
                    Color.Transparent,
                ),
                startX = xPos - bandW * 0.5f,
                endX = xPos + bandW * 0.5f,
            ),
            topLeft = Offset(xPos - bandW * 0.5f, -diag),
            size = Size(bandW, diag * 2f),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.26f * env),
            start = Offset(xPos + bandW * 0.06f, -diag),
            end = Offset(xPos + bandW * 0.06f, diag),
            strokeWidth = 1.6.dp.toPx(),
        )
    }
}

private fun DrawScope.drawHorizonGlowOverlay(
    origin: Offset,
    progress: Float,
    palette: List<Color>,
) {
    val eased = FastOutSlowInEasing.transform(progress)
    val env = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
    if (env <= 0.01f) return

    val anchor = Offset(origin.x, size.height + size.height * 0.06f)
    val bloomR = hypot(size.width, size.height) * (0.34f + 0.58f * eased)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f * env),
                palette[0].copy(alpha = 0.26f * env),
                palette[1].copy(alpha = 0.10f * env),
                Color.Transparent,
            ),
            center = anchor,
            radius = max(1f, bloomR),
        ),
        radius = bloomR,
        center = anchor,
    )

    val arcR = hypot(size.width, size.height) * (0.18f + 0.72f * eased)
    drawCircle(
        color = palette[0].copy(alpha = 0.34f * env),
        radius = max(1f, arcR),
        center = anchor,
        style = Stroke(width = 1.8.dp.toPx()),
    )
}

private fun DrawScope.drawPrismRingOverlay(
    origin: Offset,
    progress: Float,
    palette: List<Color>,
) {
    val maxR = hypot(size.width, size.height) * 1.08f
    val eased = 1f - (1f - progress).pow(2.5f)
    val radius = max(1f, eased * maxR)
    val env = (1f - progress).coerceIn(0f, 1f)
    val fadeIn = (progress / 0.10f).coerceIn(0f, 1f)
    val alpha = fadeIn * env
    if (alpha <= 0.01f) return

    if (progress < 0.28f) {
        val coreFade = (1f - progress / 0.28f).coerceIn(0f, 1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.26f * coreFade), Color.Transparent),
                center = origin,
                radius = max(1f, 64.dp.toPx() * (0.5f + progress * 2f)),
            ),
            radius = 64.dp.toPx() * (0.5f + progress * 2f),
            center = origin,
        )
    }

    val shift = 3.dp.toPx() * (0.35f + 0.65f * alpha)
    drawCircle(
        color = palette[0].copy(alpha = 0.26f * alpha),
        radius = max(1f, radius - shift),
        center = origin,
        style = Stroke(width = 1.6.dp.toPx()),
    )
    drawCircle(
        color = palette[1].copy(alpha = 0.24f * alpha),
        radius = radius + shift,
        center = origin,
        style = Stroke(width = 1.6.dp.toPx()),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.62f * alpha),
        radius = radius,
        center = origin,
        style = Stroke(width = 1.8.dp.toPx()),
    )
}

private fun DrawScope.drawFineMistOverlay(
    origin: Offset,
    progress: Float,
    motes: List<FineMistMote>,
    palette: List<Color>,
) {
    val riseSpan = size.height * 0.85f
    for (mote in motes) {
        val local = ((progress - mote.delay) / (1f - mote.delay)).coerceIn(0f, 1f)
        if (local <= 0.001f || local >= 0.999f) continue
        val eased = FastOutSlowInEasing.transform(local)
        val alpha = sin(local * PI.toFloat()).coerceIn(0f, 1f)
        val baseX = origin.x + mote.xSpread * size.width
        val sway = sin(local * mote.swayFreq * PI.toFloat()) * mote.swayAmpDp.dp.toPx()
        val x = baseX + sway
        val y = origin.y + mote.startYOffset * size.height - eased * riseSpan * mote.riseSpeed
        val r = mote.radiusDp.dp.toPx()
        val col = palette[mote.colorIdx]
        drawCircle(
            color = col.copy(alpha = 0.22f * alpha),
            radius = r * 2.8f,
            center = Offset(x, y),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.72f * alpha),
            radius = r,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawEdgeFrameOverlay(
    progress: Float,
    palette: List<Color>,
    framePath: Path,
    segPath: Path,
    measure: PathMeasure,
) {
    val inset = 2.dp.toPx()
    val w = size.width - inset * 2f
    val h = size.height - inset * 2f
    if (w <= 4f || h <= 4f) return

    val corner = min(28.dp.toPx(), min(w, h) * 0.22f)
    val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
    if (fade <= 0.01f) return
    val eased = FastOutSlowInEasing.transform(progress)

    val rect = Rect(inset, inset, size.width - inset, size.height - inset)
    val cr = CornerRadius(corner, corner)
    framePath.rewind()
    framePath.addRoundRect(RoundRect(rect, cr))
    measure.setPath(framePath, false)
    val total = measure.length
    if (total <= 1f) return

    // RoundRect path starts on the top edge near top-left; find bottom-center and top-center fractions
    val bottomCenter = w * 0.5f + h + w * 0.5f - corner * 1.1f
    val half = total * 0.5f
    val tailSpan = total * 0.20f
    val travel = eased * (half + tailSpan * 0.5f)
    val headOffset = (travel - tailSpan * 0.2f).coerceIn(0f, half)
    val segLen = (travel - (travel - tailSpan).coerceAtLeast(0f)).coerceAtLeast(1f)

    fun drawWrappedSegment(startDist: Float, endDist: Float, color: Color, width: Float) {
        val len = endDist - startDist
        if (len <= 0.5f) return
        val s = ((startDist % total) + total) % total
        val e = s + len
        segPath.rewind()
        if (e <= total) {
            measure.getSegment(s, e, segPath, true)
        } else {
            measure.getSegment(s, total, segPath, true)
            measure.getSegment(0f, e - total, segPath, true)
        }
        drawPath(segPath, color = color, style = Stroke(width = width, cap = StrokeCap.Round))
    }

    // Subtle full perimeter tint
    drawRoundRect(
        color = palette[0].copy(alpha = 0.14f * fade),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = cr,
        style = Stroke(width = 1.dp.toPx()),
    )

    // Symmetric pulse traveling up left and right sides simultaneously
    val startBase = bottomCenter
    val leftStart = startBase + headOffset - segLen
    val leftEnd = startBase + headOffset
    val rightStart = startBase - headOffset
    val rightEnd = startBase - headOffset + segLen

    drawWrappedSegment(leftStart, leftEnd, palette[0].copy(alpha = 0.26f * fade), 8.dp.toPx())
    drawWrappedSegment(leftStart, leftEnd, Color.White.copy(alpha = 0.72f * fade), 2.8.dp.toPx())
    drawWrappedSegment(rightStart, rightEnd, palette[1].copy(alpha = 0.26f * fade), 8.dp.toPx())
    drawWrappedSegment(rightStart, rightEnd, Color.White.copy(alpha = 0.72f * fade), 2.8.dp.toPx())
}

private fun DrawScope.drawWinterFlurryOverlay(
    origin: Offset,
    progress: Float,
    flakes: List<WinterFlurryFlake>,
    palette: List<Color>,
) {
    val maxDim = max(size.width, size.height)
    val bloomFade = sin((progress * 1.4f).coerceAtMost(1f) * PI.toFloat()).coerceIn(0f, 1f)
    if (bloomFade > 0.01f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFDCEEFF).copy(alpha = 0.34f * bloomFade),
                    palette[0].copy(alpha = 0.14f * bloomFade),
                    Color.Transparent,
                ),
                center = origin,
                radius = max(1f, maxDim * 0.34f * (0.4f + progress)),
            ),
            radius = maxDim * 0.34f * (0.4f + progress),
            center = origin,
        )
    }

    val stroke = 1.15.dp.toPx()
    for (f in flakes) {
        val local = ((progress - f.delay) / (1f - f.delay)).coerceIn(0f, 1f)
        if (local <= 0.001f || local >= 0.999f) continue
        val eased = 1f - (1f - local).pow(2.1f)
        val alpha = sin(local * PI.toFloat()).coerceIn(0f, 1f) * 0.90f
        val dist = f.speed * maxDim * 0.62f * eased
        val ang = f.angle + f.curl * local
        val cx = origin.x + cos(ang) * dist
        val cy = origin.y + sin(ang) * dist - local * 28.dp.toPx()
        drawSnowflakeCrystal(
            center = Offset(cx, cy),
            radius = f.radiusDp.dp.toPx() * (0.65f + 0.35f * (1f - local)),
            rotationRad = f.spin * local * 2.2f,
            color = Color(0xFFF2F8FF).copy(alpha = alpha),
            strokeWidth = stroke,
        )
    }
}

private fun DrawScope.drawNewYearSaluteOverlay(
    progress: Float,
    bursts: List<SaluteBurst>,
    palette: List<Color>,
) {
    val saluteColors = listOf(
        Color(0xFFFFE29A), // champagne gold
        Color(0xFFBFE4FF), // frost ice
        palette[0], // theme primary
    )
    val minDim = min(size.width, size.height)
    for (b in bursts) {
        val local = ((progress - b.start) / (1f - b.start)).coerceIn(0f, 1f)
        if (local <= 0.001f || local >= 0.999f) continue
        val center = Offset(size.width * b.xFrac, size.height * b.yFrac)
        val col = saluteColors[b.colorIdx]
        val maxR = minDim * b.radiusFrac * 1.45f

        if (local < 0.22f) {
            // Slender ascending launch trail
            val t = local / 0.22f
            val startY = size.height * 0.88f
            val curY = startY + (center.y - startY) * FastOutSlowInEasing.transform(t)
            val tailY = curY + (1f - t) * 44.dp.toPx()
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(col.copy(alpha = 0.82f * (1f - t * 0.3f)), Color.Transparent),
                    startY = curY,
                    endY = tailY,
                ),
                start = Offset(center.x, curY),
                end = Offset(center.x, tailY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        } else {
            val bt = ((local - 0.22f) / 0.78f).coerceIn(0f, 1f)
            val eased = 1f - (1f - bt).pow(2.4f)
            val fade = (1f - bt).pow(1.25f)
            if (bt < 0.25f) {
                val flash = 1f - bt / 0.25f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.55f * flash), col.copy(alpha = 0.25f * flash), Color.Transparent),
                        center = center,
                        radius = max(1f, maxR * 0.45f),
                    ),
                    radius = maxR * 0.45f,
                    center = center,
                )
            }
            for (sp in b.sparks) {
                val dist = maxR * sp.speed * eased
                val tailDist = (dist - 22.dp.toPx() * (1f - bt * 0.7f)).coerceAtLeast(0f)
                val droop = bt * bt * sp.droopDp.dp.toPx()
                val tailDroop = (bt * 0.82f) * (bt * 0.82f) * sp.droopDp.dp.toPx()
                val head = Offset(center.x + cos(sp.angle) * dist, center.y + sin(sp.angle) * dist + droop)
                val tail = Offset(center.x + cos(sp.angle) * tailDist, center.y + sin(sp.angle) * tailDist + tailDroop)
                drawLine(
                    color = col.copy(alpha = 0.90f * fade),
                    start = tail,
                    end = head,
                    strokeWidth = (2.1.dp * (0.5f + 0.5f * fade)).toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.88f * fade),
                    radius = (1.6.dp * fade).toPx().coerceAtLeast(0.5f),
                    center = head,
                )
            }
        }
    }
}

@Composable
fun HomeConnectButton(
    style: ConnectButtonStyle,
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val triggerEffect = LocalConnectEffectTrigger.current
    val poke = rememberHapticPoke()
    var centerInRoot by remember { mutableStateOf(Offset.Unspecified) }

    fun handleTap() {
        poke()
        if (status == Status.Off || status == Status.Error) {
            triggerEffect?.invoke(centerInRoot)
        }
        onToggle()
    }

    val trackCenter = Modifier.onGloballyPositioned { coords ->
        centerInRoot = coords.positionInRoot() + Offset(coords.size.width / 2f, coords.size.height / 2f)
    }

    when (style) {
        ConnectButtonStyle.PILL_WAVE -> ConnectWavePillButton(
            status = status,
            blocked = blocked,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.TEXT_PILL -> ConnectTextPillButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.COOKIE_FLOWER -> ConnectCookieFlowerButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.QUANTUM_CORE -> ConnectQuantumCoreButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.POWER_RING -> ConnectPowerRingButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.SQUIRCLE_HALO -> ConnectSquircleHaloButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.ECLIPSE_DISC -> ConnectEclipseDiscButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.ZEN_RIPPLE -> ConnectZenRippleButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.MINIMAL_SWITCH -> ConnectMinimalSwitchButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.EQUALIZER_BAR -> ConnectEqualizerBarButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
        ConnectButtonStyle.SNOW_GLOBE -> ConnectSnowGlobeButton(
            status = status,
            blocked = blocked,
            statusLabel = statusLabel,
            onClick = ::handleTap,
            modifier = modifier.then(trackCenter).testTag("home_connect_button"),
        )
    }
}

@Composable
private fun ConnectWavePillButton(
    status: Status,
    blocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val active = up || status == Status.Connecting
    val container by animateColorAsState(
        targetValue = (if (up) colors.primary else colors.secondaryContainer).withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "button container",
    )
    val content by animateColorAsState(
        targetValue = if (up) colors.onPrimary else colors.onSecondaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "button content",
    )
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
        modifier = modifier
            .height(64.dp)
            .fillMaxWidth(),
    ) {
        WavyConnectBar(
            active = active,
            connecting = status == Status.Connecting,
            color = content,
            trackColor = content.copy(alpha = 0.30f),
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
        )
    }
}

@Composable
private fun ConnectTextPillButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val corner by animateDpAsState(
        targetValue = if (up) 20.dp else 32.dp,
        animationSpec = motion.defaultSpatialSpec(),
        label = "text pill corner",
    )
    val container by animateColorAsState(
        targetValue = (if (up) colors.primary else colors.secondaryContainer).withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "text pill bg",
    )
    val content by animateColorAsState(
        targetValue = if (up) colors.onPrimary else colors.onSecondaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "text pill fg",
    )
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
        modifier = modifier
            .height(64.dp)
            .fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_power),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val HeroCookieMorph = Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided)

@Composable
private fun ConnectCookieFlowerButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val active = up || connecting

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var taps by remember { mutableIntStateOf(0) }
    val heroSize = if (isSmallScreen()) 192.dp else 224.dp

    val morphProgress by animateFloatAsState(
        targetValue = if (active) 1f else 0.16f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "hero cookie morph",
    )
    val blobAmp by animateFloatAsState(
        targetValue = if (up) 1f else if (connecting) 0.72f else 0.35f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "hero blob amp",
    )
    val outerColor by animateColorAsState(
        targetValue = when {
            up -> colors.primary.copy(alpha = 0.28f)
            connecting -> colors.tertiary.copy(alpha = 0.26f)
            else -> colors.surfaceContainerHighest.withSurfaceOpacity()
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "cookie outer color",
    )
    val innerColor by animateColorAsState(
        targetValue = when {
            up -> colors.primary
            connecting -> colors.primaryContainer
            else -> colors.secondaryContainer
        }.withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "cookie inner color",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            up -> colors.onPrimary
            connecting -> colors.onPrimaryContainer
            else -> colors.onSecondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "cookie icon tint",
    )

    val onStage = LocalPageOnStage.current
    val phaseState = rememberContinuousPhase(
        running = active,
        targetSpeed = if (connecting) 2.8f else 1.0f,
        onStage = onStage,
        damping = 4.5f,
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (up) 0.16f else if (connecting) 0.12f else 0.08f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "cookie halo alpha",
    )
    val connectingArcAlpha by animateFloatAsState(
        targetValue = if (connecting) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "cookie connecting arc alpha",
    )

    val path = remember { Path() }
    val blobPath = remember { Path() }
    val cubic = remember { MutableCubic() }

    Surface(
        onClick = {
            taps++
            onClick()
        },
        shape = CircleShape,
        color = Color.Transparent,
        interactionSource = interactionSource,
        modifier = modifier
            .sizeIn(maxWidth = heroSize, maxHeight = heroSize)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .semantics { contentDescription = statusLabel },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pressBounce(pressed, taps),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val minDim = min(size.width, size.height)
                val phase = phaseState.value
                val rot = ((18.0 + phase * 22.5) % 360.0).toFloat()
                val arcRot = ((phase * 140.0) % 360.0).toFloat()
                val w1 = ((phase * 1.22) % TAU_DOUBLE).toFloat()
                val w2 = ((phase * 1.59) % TAU_DOUBLE).toFloat()

                // Subtle outer halo ring
                drawCircle(
                    color = colors.primary.copy(alpha = haloAlpha),
                    radius = minDim * 0.485f,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                if (connectingArcAlpha > 0.01f) {
                    drawArc(
                        color = colors.primary.copy(alpha = connectingArcAlpha),
                        startAngle = arcRot,
                        sweepAngle = 95f,
                        useCenter = false,
                        topLeft = Offset(minDim * 0.02f, minDim * 0.02f),
                        size = Size(minDim * 0.96f, minDim * 0.96f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Outer scalloped Cookie9Sided M3 shape
                path.rewind()
                var first = true
                HeroCookieMorph.forEachCubic(morphProgress.coerceIn(0f, 1f), cubic) { c ->
                    if (first) {
                        path.moveTo(c.anchor0X, c.anchor0Y)
                        first = false
                    }
                    path.cubicTo(c.control0X, c.control0Y, c.control1X, c.control1Y, c.anchor1X, c.anchor1Y)
                }
                path.close()
                withTransform({
                    rotate(degrees = rot, pivot = center)
                    translate(left = minDim * 0.06f, top = minDim * 0.06f)
                    scale(scaleX = minDim * 0.88f, scaleY = minDim * 0.88f, pivot = Offset.Zero)
                }) {
                    drawPath(path, outerColor)
                    drawPath(
                        path,
                        color = colors.outlineVariant.copy(alpha = 0.25f),
                        style = Stroke(width = 1.dp.toPx() / (minDim * 0.88f)),
                    )
                }

                // Inner organic layered wavy blob (matches photo 2 organic inner contour)
                val innerR = minDim * 0.305f
                blobPath.rewind()
                val samples = 64
                for (s in 0 until samples) {
                    val theta = (s / samples.toFloat()) * (2f * PI.toFloat())
                    val wobble = 0.13f * sin(5f * theta + w1) + 0.075f * cos(3f * theta - w2)
                    val r = innerR * (1f + blobAmp * wobble)
                    val x = center.x + cos(theta) * r
                    val y = center.y + sin(theta) * r
                    if (s == 0) blobPath.moveTo(x, y) else blobPath.lineTo(x, y)
                }
                blobPath.close()
                drawPath(blobPath, color = innerColor)
            }

            Icon(
                painter = painterResource(R.drawable.chumpy_ic_power),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(46.dp),
            )
        }
    }
}

@Composable
private fun ConnectQuantumCoreButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val active = up || connecting
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var taps by remember { mutableIntStateOf(0) }
    val orbSize = if (isSmallScreen()) 192.dp else 224.dp
    val coreSize = if (isSmallScreen()) 78.dp else 88.dp

    val baseBg by animateColorAsState(
        targetValue = (if (up) colors.surfaceContainerHighest else colors.surfaceContainerHigh).withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "quantum orb bg",
    )
    val coreDiscColor by animateColorAsState(
        targetValue = when {
            up -> colors.primary
            connecting -> colors.primaryContainer
            else -> colors.secondaryContainer
        }.withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "quantum core disc",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            up -> colors.onPrimary
            connecting -> colors.onPrimaryContainer
            else -> colors.onSecondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "quantum icon tint",
    )
    val energyStrength by animateFloatAsState(
        targetValue = when {
            up -> 1f
            connecting -> 0.72f
            else -> 0.25f
        },
        animationSpec = motion.defaultSpatialSpec(),
        label = "quantum energy strength",
    )

    val onStage = LocalPageOnStage.current
    val phaseState = rememberContinuousPhase(
        running = active,
        targetSpeed = if (connecting) 2.25f else 1.0f,
        onStage = onStage,
        damping = 4.5f,
    )
    val cometAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "quantum comet alpha",
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (active) 0.54f else 0.28f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "quantum ring alpha",
    )
    val ringWidthDp by animateDpAsState(
        targetValue = if (active) 2.2.dp else 1.5.dp,
        animationSpec = motion.defaultEffectsSpec(),
        label = "quantum ring width",
    )

    val orbitPalette = remember(colors.primary, colors.tertiary, colors.secondary) {
        listOf(colors.primary, colors.tertiary, colors.secondary)
    }

    Surface(
        onClick = {
            taps++
            onClick()
        },
        shape = CircleShape,
        color = baseBg,
        interactionSource = interactionSource,
        modifier = modifier
            .sizeIn(maxWidth = orbSize, maxHeight = orbSize)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .border(
                width = if (up) 2.dp else 1.dp,
                color = if (up) colors.primary.copy(alpha = 0.55f) else colors.outlineVariant.copy(alpha = 0.45f),
                shape = CircleShape,
            )
            .semantics { contentDescription = statusLabel },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pressBounce(pressed, taps),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val minDim = size.minDimension
                val rx = minDim * 0.405f
                val ry = minDim * 0.175f
                val phase = phaseState.value

                // Outer radial core aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = 0.34f * energyStrength),
                            colors.tertiary.copy(alpha = 0.16f * energyStrength),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = minDim * 0.49f,
                    ),
                    radius = minDim * 0.49f,
                )

                val tilts = doubleArrayOf(0.0, 60.0, 120.0)
                val orbitDegPerSec = doubleArrayOf(11.0, -8.0, 11.0)
                val cometRadPerSec = doubleArrayOf(1.85, -2.22, 2.50)
                val trailDirs = floatArrayOf(1f, -1.2f, 1.35f)
                val ringWidth = ringWidthDp.toPx()

                for (i in tilts.indices) {
                    val col = orbitPalette[i]
                    val tiltDeg = ((tilts[i] + phase * orbitDegPerSec[i]) % 360.0).toFloat()
                    val topLeft = Offset(center.x - rx, center.y - ry)
                    val ovalSize = Size(rx * 2f, ry * 2f)

                    withTransform({ rotate(degrees = tiltDeg, pivot = center) }) {
                        drawOval(
                            color = col.copy(alpha = ringAlpha),
                            topLeft = topLeft,
                            size = ovalSize,
                            style = Stroke(width = ringWidth),
                        )

                        if (cometAlpha > 0.01f) {
                            val headAngle = ((0.5 + i * 2.094 + phase * cometRadPerSec[i]) % TAU_DOUBLE).toFloat()
                            for (t in 5 downTo 0) {
                                val angle = headAngle - t * 0.15f * trailDirs[i]
                                val px = center.x + rx * cos(angle)
                                val py = center.y + ry * sin(angle)
                                val decay = (6 - t) / 6f
                                drawCircle(
                                    color = (if (t == 0) Color.White else col).copy(
                                        alpha = decay * decay * 0.92f * cometAlpha,
                                    ),
                                    radius = (if (t == 0) 4.2.dp else (3.0f * decay).dp).toPx(),
                                    center = Offset(px, py),
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = coreDiscColor,
                contentColor = iconTint,
                modifier = Modifier
                    .size(coreSize)
                    .border(
                        width = 1.5.dp,
                        color = if (up) Color.White.copy(alpha = 0.28f) else colors.outlineVariant.copy(alpha = 0.4f),
                        shape = CircleShape,
                    ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.chumpy_ic_power),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectPowerRingButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var taps by remember { mutableIntStateOf(0) }
    val orbSize = if (isSmallScreen()) 188.dp else 220.dp

    val discColor by animateColorAsState(
        targetValue = (if (up) colors.primary else colors.secondaryContainer).withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "ring disc",
    )
    val iconColor by animateColorAsState(
        targetValue = if (up) colors.onPrimary else colors.onSecondaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "ring icon",
    )

    val onStage = LocalPageOnStage.current
    val active = up || connecting
    val arcPhaseState = rememberContinuousPhase(
        running = active,
        targetSpeed = if (connecting) 3.8f else 1.0f,
        onStage = onStage,
        damping = 4.5f,
    )
    val breathClockState = rememberContinuousPhase(
        running = active,
        targetSpeed = if (connecting) 1.5f else 1.0f,
        onStage = onStage,
        damping = 4.5f,
    )
    val breathAmp by animateFloatAsState(
        targetValue = if (up) 1f else if (connecting) 0.65f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "ring breath amp",
    )
    val outerBaseAlpha by animateFloatAsState(
        targetValue = if (up) 0.18f else 0.08f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "ring outer alpha",
    )
    val innerRingAlpha by animateFloatAsState(
        targetValue = if (up) 0.34f else 0.14f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "ring inner alpha",
    )
    val arcAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "ring arc alpha",
    )
    val arcSweep by animateFloatAsState(
        targetValue = if (connecting) 110f else 72f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "ring arc sweep",
    )
    val arcColor by animateColorAsState(
        targetValue = if (connecting) colors.tertiary else colors.primary,
        animationSpec = motion.defaultEffectsSpec(),
        label = "ring arc color",
    )

    Surface(
        onClick = {
            taps++
            onClick()
        },
        shape = CircleShape,
        color = Color.Transparent,
        interactionSource = interactionSource,
        modifier = modifier
            .sizeIn(maxWidth = orbSize, maxHeight = orbSize)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .semantics { contentDescription = statusLabel },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pressBounce(pressed, taps),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val breathClock = breathClockState.value
                val breathe = ((0.5 - 0.5 * cos((breathClock * (PI / 2.0)) % TAU_DOUBLE)).toFloat()) * breathAmp
                drawCircle(
                    color = colors.primary.copy(alpha = outerBaseAlpha + 0.14f * breathe),
                    radius = r * (0.90f + 0.06f * breathe),
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = colors.primary.copy(alpha = innerRingAlpha),
                    radius = r * 0.76f,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
                if (arcAlpha > 0.01f) {
                    val deg = ((arcPhaseState.value * 60.0) % 360.0).toFloat()
                    drawArc(
                        color = arcColor.copy(alpha = arcAlpha),
                        startAngle = deg,
                        sweepAngle = arcSweep,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.12f, size.height * 0.12f),
                        size = Size(size.width * 0.76f, size.height * 0.76f),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = discColor,
                contentColor = iconColor,
                modifier = Modifier.size(if (isSmallScreen()) 114.dp else 136.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.chumpy_ic_power),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectSquircleHaloButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val active = up || connecting
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var taps by remember { mutableIntStateOf(0) }
    val heroSize = if (isSmallScreen()) 188.dp else 214.dp

    val cornerDp by animateDpAsState(
        targetValue = if (up) 54.dp else 46.dp,
        animationSpec = motion.defaultSpatialSpec(),
        label = "squircle corner",
    )
    val fill by animateColorAsState(
        targetValue = when {
            up -> colors.primary
            connecting -> colors.primaryContainer
            else -> colors.secondaryContainer
        }.withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "squircle fill",
    )
    val fg by animateColorAsState(
        targetValue = when {
            up -> colors.onPrimary
            connecting -> colors.onPrimaryContainer
            else -> colors.onSecondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "squircle fg",
    )
    val rimAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "squircle rim alpha",
    )
    val dotAlpha by animateFloatAsState(
        targetValue = if (up) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "squircle dot alpha",
    )
    val onStage = LocalPageOnStage.current
    val phaseState = rememberContinuousPhase(
        running = active,
        targetSpeed = if (connecting) 2.2f else 0.65f,
        onStage = onStage,
        damping = 4.5f,
    )
    val rimPath = remember { Path() }
    val segPath = remember { Path() }
    val measure = remember { PathMeasure() }

    Surface(
        onClick = {
            taps++
            onClick()
        },
        shape = RoundedCornerShape(cornerDp),
        color = Color.Transparent,
        interactionSource = interactionSource,
        modifier = modifier
            .sizeIn(maxWidth = heroSize, maxHeight = heroSize)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .semantics { contentDescription = statusLabel },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pressBounce(pressed, taps),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val inset = 14.dp.toPx()
                val innerSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val innerCorner = (cornerDp.toPx() - 6.dp.toPx()).coerceAtLeast(18.dp.toPx())
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(inset, inset),
                    size = innerSize,
                    cornerRadius = CornerRadius(innerCorner, innerCorner),
                )
                drawRoundRect(
                    color = if (up) colors.primary.copy(alpha = 0.25f) else colors.outlineVariant.copy(alpha = 0.42f),
                    topLeft = Offset(inset, inset),
                    size = innerSize,
                    cornerRadius = CornerRadius(innerCorner, innerCorner),
                    style = Stroke(width = 1.25.dp.toPx()),
                )

                val outerInset = 4.dp.toPx()
                val outerCorner = cornerDp.toPx() + 4.dp.toPx()
                val rect = Rect(outerInset, outerInset, size.width - outerInset, size.height - outerInset)
                rimPath.rewind()
                rimPath.addRoundRect(RoundRect(rect, CornerRadius(outerCorner, outerCorner)))
                drawPath(
                    path = rimPath,
                    color = colors.outlineVariant.copy(alpha = if (active) 0.24f else 0.14f),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                if (rimAlpha > 0.01f) {
                    measure.setPath(rimPath, false)
                    val total = measure.length
                    if (total > 1f) {
                        val segLen = total * (if (connecting) 0.24f else 0.18f)
                        val start = ((phaseState.value * 0.14 * total) % total).toFloat()
                        val end = start + segLen
                        segPath.rewind()
                        if (end <= total) {
                            measure.getSegment(start, end, segPath, true)
                        } else {
                            measure.getSegment(start, total, segPath, true)
                            measure.getSegment(0f, end - total, segPath, true)
                        }
                        drawPath(
                            path = segPath,
                            color = (if (connecting) colors.tertiary else colors.primary).copy(alpha = 0.85f * rimAlpha),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.chumpy_ic_power),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(44.dp),
                )
                if (dotAlpha > 0.01f) {
                    Canvas(
                        modifier = Modifier
                            .offset(y = 36.dp)
                            .size(6.dp),
                    ) {
                        drawCircle(color = fg.copy(alpha = 0.85f * dotAlpha))
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectEclipseDiscButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val active = up || connecting
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var taps by remember { mutableIntStateOf(0) }
    val orbSize = if (isSmallScreen()) 188.dp else 216.dp
    val discSize = if (isSmallScreen()) 136.dp else 156.dp

    val discColor by animateColorAsState(
        targetValue = when {
            up -> colors.surfaceContainerHighest
            connecting -> colors.surfaceContainerHigh
            else -> colors.surfaceContainerHigh
        }.withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "eclipse disc",
    )
    val iconColor by animateColorAsState(
        targetValue = when {
            up -> colors.primary
            connecting -> colors.tertiary
            else -> colors.onSurfaceVariant
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "eclipse icon",
    )
    val coronaAlpha by animateFloatAsState(
        targetValue = when {
            up -> 0.56f
            connecting -> 0.44f
            else -> 0.14f
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "eclipse corona",
    )
    val onStage = LocalPageOnStage.current
    val phaseState = rememberContinuousPhase(
        running = active,
        targetSpeed = if (connecting) 2.4f else 0.55f,
        onStage = onStage,
        damping = 4.5f,
    )

    Surface(
        onClick = {
            taps++
            onClick()
        },
        shape = CircleShape,
        color = Color.Transparent,
        interactionSource = interactionSource,
        modifier = modifier
            .sizeIn(maxWidth = orbSize, maxHeight = orbSize)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .semantics { contentDescription = statusLabel },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pressBounce(pressed, taps),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val minDim = size.minDimension
                val angle = ((phaseState.value * 54.0) % 360.0).toFloat()
                val rad = Math.toRadians(angle.toDouble()).toFloat()
                val glowOffset = Offset(
                    x = center.x + cos(rad) * minDim * 0.085f,
                    y = center.y + sin(rad) * minDim * 0.085f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (connecting) colors.tertiary else colors.primary).copy(alpha = coronaAlpha),
                            colors.primary.copy(alpha = coronaAlpha * 0.28f),
                            Color.Transparent,
                        ),
                        center = glowOffset,
                        radius = minDim * 0.48f,
                    ),
                    radius = minDim * 0.48f,
                    center = glowOffset,
                )
                drawCircle(
                    color = colors.primary.copy(alpha = if (active) 0.16f else 0.08f),
                    radius = minDim * 0.42f,
                    style = Stroke(width = 1.dp.toPx()),
                )
                if (coronaAlpha > 0.16f) {
                    drawArc(
                        color = (if (connecting) colors.tertiary else colors.primary).copy(alpha = 0.78f),
                        startAngle = angle - 52f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(minDim * 0.08f, minDim * 0.08f),
                        size = Size(minDim * 0.84f, minDim * 0.84f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = discColor,
                contentColor = iconColor,
                modifier = Modifier
                    .size(discSize)
                    .border(
                        width = 1.dp,
                        color = if (up) colors.primary.copy(alpha = 0.45f) else colors.outlineVariant.copy(alpha = 0.38f),
                        shape = CircleShape,
                    ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.chumpy_ic_power),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectZenRippleButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val active = up || connecting
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var taps by remember { mutableIntStateOf(0) }
    val orbSize = if (isSmallScreen()) 192.dp else 224.dp
    val coreSize = if (isSmallScreen()) 112.dp else 130.dp

    val coreColor by animateColorAsState(
        targetValue = when {
            up -> colors.primary
            connecting -> colors.primaryContainer
            else -> colors.secondaryContainer
        }.withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "zen core color",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            up -> colors.onPrimary
            connecting -> colors.onPrimaryContainer
            else -> colors.onSecondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "zen icon tint",
    )
    val ringAmp by animateFloatAsState(
        targetValue = if (up) 0.52f else if (connecting) 0.62f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "zen ring amp",
    )
    val onStage = LocalPageOnStage.current
    val phaseState = rememberContinuousPhase(
        running = active,
        targetSpeed = if (connecting) 1.6f else 0.55f,
        onStage = onStage,
        damping = 4.5f,
    )

    Surface(
        onClick = {
            taps++
            onClick()
        },
        shape = CircleShape,
        color = Color.Transparent,
        interactionSource = interactionSource,
        modifier = modifier
            .sizeIn(maxWidth = orbSize, maxHeight = orbSize)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .semantics { contentDescription = statusLabel },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pressBounce(pressed, taps),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val outerR = size.minDimension * 0.49f
                val innerR = (coreSize.toPx() * 0.5f).coerceAtMost(outerR * 0.85f)
                // Quiet resting halo when disconnected
                drawCircle(
                    color = colors.outlineVariant.copy(alpha = 0.28f),
                    radius = innerR + 12.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx()),
                )
                if (ringAmp > 0.01f) {
                    val phase = phaseState.value
                    for (i in 0 until 3) {
                        val t = ((phase * 0.34 + i / 3.0) % 1.0).toFloat()
                        val r = innerR + t * (outerR - innerR)
                        val a = sin(t * PI.toFloat()).coerceIn(0f, 1f) * (1f - t * 0.55f) * ringAmp
                        drawCircle(
                            color = (if (connecting) colors.tertiary else colors.primary).copy(alpha = a),
                            radius = r,
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = coreColor,
                contentColor = iconTint,
                modifier = Modifier.size(coreSize),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.chumpy_ic_power),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectMinimalSwitchButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val position by animateFloatAsState(
        targetValue = when {
            up -> 1f
            connecting -> 0.5f
            else -> 0f
        },
        animationSpec = motion.defaultSpatialSpec(),
        label = "minimal switch position",
    )
    val trackBg by animateColorAsState(
        targetValue = (if (up) colors.primary else colors.surfaceContainerHigh).withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "minimal switch track",
    )
    val thumbBg by animateColorAsState(
        targetValue = when {
            up -> colors.onPrimary
            connecting -> colors.primaryContainer
            else -> colors.secondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "minimal switch thumb",
    )
    val thumbIcon by animateColorAsState(
        targetValue = when {
            up -> colors.primary
            connecting -> colors.onPrimaryContainer
            else -> colors.onSecondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "minimal switch icon",
    )
    val labelAlpha by animateFloatAsState(
        targetValue = if (connecting) 0f else 1f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "minimal switch label alpha",
    )
    val onStage = LocalPageOnStage.current
    val spinState = rememberContinuousPhase(
        running = connecting,
        targetSpeed = 3.2f,
        onStage = onStage,
        damping = 4.5f,
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = trackBg,
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .border(
                width = 1.dp,
                color = if (up) colors.primary.copy(alpha = 0.2f) else colors.outlineVariant.copy(alpha = 0.48f),
                shape = CircleShape,
            )
            .semantics { contentDescription = statusLabel },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val thumbSize = 50.dp
            val maxTravelPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                (maxWidth - thumbSize).coerceAtLeast(0.dp).toPx()
            }
            if (labelAlpha > 0.01f) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = (if (up) colors.onPrimary else colors.onSurfaceVariant).copy(alpha = labelAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(if (up) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(
                            start = if (up) 20.dp else 64.dp,
                            end = if (up) 64.dp else 20.dp,
                        ),
                )
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset((maxTravelPx * position).roundToInt(), 0) }
                    .size(thumbSize),
                contentAlignment = Alignment.Center,
            ) {
                if (connecting) {
                    Canvas(Modifier.fillMaxSize()) {
                        val deg = ((spinState.value * 90.0) % 360.0).toFloat()
                        drawArc(
                            color = colors.primary,
                            startAngle = deg,
                            sweepAngle = 100f,
                            useCenter = false,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = thumbBg,
                    contentColor = thumbIcon,
                    modifier = Modifier.size(if (connecting) 42.dp else thumbSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.chumpy_ic_power),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectEqualizerBarButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val active = up || connecting
    val corner by animateDpAsState(
        targetValue = if (up) 22.dp else 32.dp,
        animationSpec = motion.defaultSpatialSpec(),
        label = "equalizer corner",
    )
    val container by animateColorAsState(
        targetValue = (if (up) colors.primary else colors.secondaryContainer).withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "equalizer container",
    )
    val content by animateColorAsState(
        targetValue = if (up) colors.onPrimary else colors.onSecondaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "equalizer content",
    )
    val barAmp by animateFloatAsState(
        targetValue = when {
            up -> 1f
            connecting -> 0.85f
            else -> 0f
        },
        animationSpec = motion.defaultSpatialSpec(),
        label = "equalizer amp",
    )
    val onStage = LocalPageOnStage.current
    val phaseState = rememberContinuousPhase(
        running = active,
        targetSpeed = if (connecting) 2.2f else 0.95f,
        onStage = onStage,
        damping = 4.5f,
    )

    Button(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
        modifier = modifier
            .height(64.dp)
            .fillMaxWidth()
            .semantics { contentDescription = statusLabel },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        ) {
            val count = 9
            val spacing = 12.dp.toPx()
            val totalW = spacing * (count - 1)
            val startX = (size.width - totalW) * 0.5f
            val cy = size.height * 0.5f
            val minH = 4.dp.toPx()
            val maxH = size.height - 4.dp.toPx()
            val phase = phaseState.value.toFloat()

            for (i in 0 until count) {
                val x = startX + i * spacing
                val wave = 0.5f + 0.5f * sin(phase * 2.1f + i * 0.72f)
                val envelope = if (connecting) 1f else (0.55f + 0.45f * sin((i / (count - 1f)) * PI.toFloat()))
                val h = minH + (maxH - minH) * wave * envelope * barAmp
                drawLine(
                    color = content.copy(alpha = if (active) 0.92f else 0.65f),
                    start = Offset(x, cy - h * 0.5f),
                    end = Offset(x, cy + h * 0.5f),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun ConnectSnowGlobeButton(
    status: Status,
    blocked: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val connecting = status == Status.Connecting
    val active = up || connecting
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var taps by remember { mutableIntStateOf(0) }
    val orbSize = if (isSmallScreen()) 196.dp else 224.dp

    val topTint by animateColorAsState(
        targetValue = when {
            up -> colors.primary.copy(alpha = 0.92f)
            connecting -> colors.primaryContainer.copy(alpha = 0.95f)
            else -> colors.surfaceContainerHighest.withSurfaceOpacity()
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "snow globe top",
    )
    val bottomTint by animateColorAsState(
        targetValue = when {
            up -> Color(0xFF0E2338).copy(alpha = 0.94f)
            connecting -> colors.surfaceContainerHigh.copy(alpha = 0.95f)
            else -> colors.surfaceContainer.withSurfaceOpacity()
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "snow globe bottom",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            up -> Color.White
            connecting -> colors.onPrimaryContainer
            else -> colors.onSurfaceVariant
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "snow globe icon",
    )
    val rimAlpha by animateFloatAsState(
        targetValue = if (up) 0.72f else if (connecting) 0.55f else 0.34f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "snow globe rim",
    )
    val onStage = LocalPageOnStage.current
    val phaseState = rememberContinuousPhase(
        running = true,
        targetSpeed = when {
            connecting -> 2.6f
            up -> 1.0f
            else -> 0.35f
        },
        onStage = onStage,
        damping = 4.0f,
    )
    val flakes = remember { buildGlobeFlakes() }
    val snowDrift = remember { Path() }

    Surface(
        onClick = {
            taps++
            onClick()
        },
        shape = CircleShape,
        color = Color.Transparent,
        interactionSource = interactionSource,
        modifier = modifier
            .sizeIn(maxWidth = orbSize, maxHeight = orbSize)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .semantics { contentDescription = statusLabel },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pressBounce(pressed, taps),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(CircleShape),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val phase = phaseState.value.toFloat()

                    // Frosted winter interior gradient
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topTint, bottomTint),
                        ),
                    )
                    // Subtle warm-champagne aura near upper center when active
                    if (active) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFE29A).copy(alpha = if (up) 0.24f else 0.14f),
                                    Color.Transparent,
                                ),
                                center = Offset(w * 0.5f, h * 0.40f),
                                radius = w * 0.44f,
                            ),
                            radius = w * 0.44f,
                            center = Offset(w * 0.5f, h * 0.40f),
                        )
                    }

                    // Swirling snowflakes inside the glass globe
                    for (f in flakes) {
                        val yf = (f.ySeed + phase * f.speed) % 1.0f
                        val sx = f.xFrac * w + sin(phase * 1.4f + f.ySeed * 12f) * (w * f.sway)
                        val sy = yf * h * 0.88f
                        drawCircle(
                            color = Color.White.copy(alpha = f.alpha * (if (active) 0.95f else 0.55f)),
                            radius = f.radiusDp.dp.toPx(),
                            center = Offset(sx, sy),
                        )
                    }

                    // Soft snowbank silhouette at bottom of globe
                    snowDrift.rewind()
                    snowDrift.moveTo(0f, h * 0.80f)
                    snowDrift.quadraticTo(w * 0.28f, h * 0.72f, w * 0.54f, h * 0.80f)
                    snowDrift.quadraticTo(w * 0.78f, h * 0.86f, w, h * 0.76f)
                    snowDrift.lineTo(w, h)
                    snowDrift.lineTo(0f, h)
                    snowDrift.close()
                    drawPath(
                        path = snowDrift,
                        color = Color(0xFFF3F8FF).copy(alpha = if (up) 0.88f else 0.42f),
                    )

                    // Crisp glass highlight crescent top-left
                    drawArc(
                        color = Color.White.copy(alpha = 0.36f),
                        startAngle = 198f,
                        sweepAngle = 62f,
                        useCenter = false,
                        topLeft = Offset(w * 0.11f, h * 0.11f),
                        size = Size(w * 0.78f, h * 0.78f),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Outer glass rim ring
            Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                drawCircle(
                    color = (if (up) Color(0xFFFFE29A) else colors.outlineVariant).copy(alpha = rimAlpha),
                    style = Stroke(width = if (up) 2.2.dp.toPx() else 1.2.dp.toPx()),
                )
            }

            Icon(
                painter = painterResource(R.drawable.chumpy_ic_power),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(44.dp),
            )
        }
    }
}

@Composable
fun ConnectButtonStylePreview(
    style: ConnectButtonStyle,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val fg = if (selected) colors.primary else colors.onSurfaceVariant
    val bg = if (selected) colors.primaryContainer.copy(alpha = 0.45f) else colors.surfaceContainerHigh

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier.size(width = 62.dp, height = 44.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(6.dp)) {
            when (style) {
                ConnectButtonStyle.PILL_WAVE -> Canvas(Modifier.fillMaxSize()) {
                    val path = Path()
                    val cy = size.height / 2f
                    val amp = 4.dp.toPx()
                    path.moveTo(4.dp.toPx(), cy)
                    for (i in 0..16) {
                        val f = i / 16f
                        val x = 4.dp.toPx() + f * (size.width - 8.dp.toPx())
                        val y = cy + amp * sin(f * 3f * PI.toFloat())
                        path.lineTo(x, y)
                    }
                    drawPath(path, color = fg, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
                }
                ConnectButtonStyle.COOKIE_FLOWER -> Canvas(Modifier.size(30.dp)) {
                    val p = Path()
                    val r = size.minDimension * 0.44f
                    for (i in 0 until 40) {
                        val t = (i / 40f) * 2f * PI.toFloat()
                        val rr = r * (0.86f + 0.14f * cos(8f * t))
                        val x = center.x + cos(t) * rr
                        val y = center.y + sin(t) * rr
                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    p.close()
                    drawPath(p, color = fg.copy(alpha = 0.28f))
                    drawCircle(color = fg, radius = r * 0.56f)
                }
                ConnectButtonStyle.QUANTUM_CORE -> Canvas(Modifier.size(32.dp)) {
                    val rx = size.minDimension * 0.44f
                    val ry = size.minDimension * 0.19f
                    val tl = Offset(center.x - rx, center.y - ry)
                    val os = Size(rx * 2f, ry * 2f)
                    for (tilt in floatArrayOf(0f, 60f, 120f)) {
                        withTransform({ rotate(degrees = tilt, pivot = center) }) {
                            drawOval(color = fg.copy(alpha = 0.72f), topLeft = tl, size = os, style = Stroke(width = 1.4.dp.toPx()))
                        }
                    }
                    drawCircle(color = fg, radius = size.minDimension * 0.19f)
                }
                ConnectButtonStyle.POWER_RING -> Canvas(Modifier.size(30.dp)) {
                    val r = size.minDimension * 0.44f
                    drawCircle(color = fg.copy(alpha = 0.35f), radius = r, style = Stroke(width = 1.6.dp.toPx()))
                    drawCircle(color = fg, radius = r * 0.62f)
                }
                ConnectButtonStyle.TEXT_PILL -> Surface(
                    shape = CircleShape,
                    color = fg,
                    modifier = Modifier.fillMaxWidth().height(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.chumpy_ic_power),
                            contentDescription = null,
                            tint = if (selected) colors.onPrimary else colors.surface,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                ConnectButtonStyle.SQUIRCLE_HALO -> Canvas(Modifier.size(30.dp)) {
                    val pad = 4.dp.toPx()
                    val s = size.minDimension - pad * 2f
                    drawRoundRect(
                        color = fg.copy(alpha = 0.28f),
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = Size(size.minDimension - 2.dp.toPx(), size.minDimension - 2.dp.toPx()),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx()),
                    )
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(pad, pad),
                        size = Size(s, s),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    )
                }
                ConnectButtonStyle.ECLIPSE_DISC -> Canvas(Modifier.size(30.dp)) {
                    val r = size.minDimension * 0.36f
                    drawArc(
                        color = fg.copy(alpha = 0.65f),
                        startAngle = -140f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = Offset(center.x - r * 1.24f, center.y - r * 1.24f),
                        size = Size(r * 2.48f, r * 2.48f),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawCircle(color = fg.copy(alpha = 0.22f), radius = r)
                    drawCircle(color = fg, radius = r, style = Stroke(width = 1.2.dp.toPx()))
                }
                ConnectButtonStyle.ZEN_RIPPLE -> Canvas(Modifier.size(30.dp)) {
                    val r = size.minDimension * 0.46f
                    drawCircle(color = fg.copy(alpha = 0.24f), radius = r, style = Stroke(width = 1.2.dp.toPx()))
                    drawCircle(color = fg.copy(alpha = 0.46f), radius = r * 0.72f, style = Stroke(width = 1.2.dp.toPx()))
                    drawCircle(color = fg, radius = r * 0.42f)
                }
                ConnectButtonStyle.MINIMAL_SWITCH -> Canvas(Modifier.fillMaxWidth().height(20.dp)) {
                    val h = size.height
                    drawRoundRect(
                        color = fg.copy(alpha = 0.26f),
                        topLeft = Offset(2.dp.toPx(), 1.dp.toPx()),
                        size = Size(size.width - 4.dp.toPx(), h - 2.dp.toPx()),
                        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
                    )
                    val thumbR = (h - 6.dp.toPx()) * 0.5f
                    drawCircle(color = fg, radius = thumbR, center = Offset(size.width - thumbR - 5.dp.toPx(), h * 0.5f))
                }
                ConnectButtonStyle.EQUALIZER_BAR -> Canvas(Modifier.fillMaxWidth().height(20.dp)) {
                    val heights = floatArrayOf(0.32f, 0.55f, 0.85f, 0.62f, 0.94f, 0.48f, 0.76f)
                    val spacing = 5.5.dp.toPx()
                    val startX = (size.width - spacing * (heights.size - 1)) * 0.5f
                    val cy = size.height * 0.5f
                    heights.forEachIndexed { idx, frac ->
                        val halfH = size.height * 0.42f * frac
                        val x = startX + idx * spacing
                        drawLine(
                            color = fg,
                            start = Offset(x, cy - halfH),
                            end = Offset(x, cy + halfH),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                ConnectButtonStyle.SNOW_GLOBE -> Canvas(Modifier.size(30.dp)) {
                    val r = size.minDimension * 0.44f
                    drawCircle(color = fg.copy(alpha = 0.22f), radius = r)
                    drawCircle(color = fg, radius = r, style = Stroke(width = 1.4.dp.toPx()))
                    drawArc(
                        color = fg.copy(alpha = 0.72f),
                        startAngle = 200f,
                        sweepAngle = 55f,
                        useCenter = false,
                        topLeft = Offset(center.x - r * 0.74f, center.y - r * 0.74f),
                        size = Size(r * 1.48f, r * 1.48f),
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawCircle(color = fg, radius = 1.4.dp.toPx(), center = Offset(center.x - 4.dp.toPx(), center.y - 2.dp.toPx()))
                    drawCircle(color = fg, radius = 1.2.dp.toPx(), center = Offset(center.x + 4.dp.toPx(), center.y - 4.dp.toPx()))
                    drawCircle(color = fg, radius = 1.3.dp.toPx(), center = Offset(center.x + 1.dp.toPx(), center.y + 2.dp.toPx()))
                }
            }
        }
    }
}

@Composable
fun WavyConnectBar(
    active: Boolean,
    connecting: Boolean,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val wavelength = 28.dp
    val amplitude = 5.dp
    val stroke = 6.dp
    val gap = 4.dp
    val motion = MaterialTheme.motionScheme
    val fill by animateFloatAsState(
        targetValue = when {
            active && !connecting -> 1f
            connecting -> 0.55f
            else -> 0f
        },
        animationSpec = motion.defaultSpatialSpec(),
        label = "fill",
    )
    val onStage = LocalPageOnStage.current
    val wavePhaseState = rememberContinuousPhase(
        running = active || connecting,
        targetSpeed = if (connecting) 1.45f else 1.0f,
        onStage = onStage,
        damping = 4.5f,
    )
    val wavePathBuf = remember { Path() }

    Canvas(modifier) {
        val widthPx = size.width
        val centerY = size.height / 2f
        val strokePx = stroke.toPx()
        val amplitudePx = amplitude.toPx()
        val wavelengthPx = wavelength.toPx()
        val phasePx = (((wavePhaseState.value / 1.6) % 1.0).toFloat()) * wavelengthPx

        fun wavePath(x0: Float, x1: Float, amp: Float): Path {
            wavePathBuf.rewind()
            var x = x0
            var y = centerY + amp * sin(2.0 * PI * (x + phasePx) / wavelengthPx).toFloat()
            wavePathBuf.moveTo(x, y)
            val step = wavelengthPx / 16f
            while (x < x1) {
                x = min(x + step, x1)
                y = centerY + amp * sin(2.0 * PI * (x + phasePx) / wavelengthPx).toFloat()
                wavePathBuf.lineTo(x, y)
            }
            return wavePathBuf
        }

        val wavyStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
        val gapPx = gap.toPx()
        val inset = strokePx / 2f

        fun flatTrack(x0: Float, x1: Float) {
            if (x1 - x0 <= inset) return
            drawLine(
                color = trackColor,
                start = Offset(max(x0, inset), centerY),
                end = Offset(min(x1, widthPx - inset), centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }

        when {
            fill >= 0.999f ->
                drawPath(wavePath(0f, widthPx, amplitudePx), color, style = wavyStroke)
            fill <= 0.001f ->
                flatTrack(0f, widthPx)
            else -> {
                val right = widthPx * fill
                flatTrack(right + gapPx, widthPx)
                drawPath(wavePath(0f, right, amplitudePx), color, style = wavyStroke)
            }
        }
    }
}
