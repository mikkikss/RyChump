package dev.yzewe.rynet.ui.chumpy.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import dev.yzewe.rynet.ui.chumpy.wallpapers.withSurfaceOpacity

@Composable
fun FoldingGroup(
    expanded: Boolean,
    headerRows: List<@Composable () -> Unit>,
    rows: List<@Composable () -> Unit>,
) {
    val outer = MaterialTheme.shapes.extraLarge
    val inner = MaterialTheme.shapes.extraSmall
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    fun CornerSize.dp(): Dp = with(density) { toPx(Size(1f, 1f), this).toDp() }
    val outerTop = outer.topStart.dp()
    val outerBottom = outer.bottomStart.dp()
    val innerTop = inner.topStart.dp()
    val innerBottom = inner.bottomStart.dp()
    val headerBottom by animateDpAsState(
        targetValue = if (expanded) innerBottom else outerBottom,
        animationSpec = motion.defaultSpatialSpec(),
        label = "folding header bottom corner",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outer),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        headerRows.forEachIndexed { index, row ->
            val last = index == headerRows.lastIndex
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer.withSurfaceOpacity(),
                shape = RoundedCornerShape(
                    topStart = if (index == 0) outerTop else innerTop,
                    topEnd = if (index == 0) outerTop else innerTop,
                    bottomStart = if (last) headerBottom else innerBottom,
                    bottomEnd = if (last) headerBottom else innerBottom,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                row()
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(motion.defaultSpatialSpec()) +
                fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.defaultSpatialSpec()) +
                fadeOut(motion.defaultEffectsSpec()),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEachIndexed { index, row ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer.withSurfaceOpacity(),
                        shape = RoundedCornerShape(
                            topStart = inner.topStart,
                            topEnd = inner.topEnd,
                            bottomStart = if (index == rows.lastIndex) outer.bottomStart else inner.bottomStart,
                            bottomEnd = if (index == rows.lastIndex) outer.bottomEnd else inner.bottomEnd,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        row()
                    }
                }
            }
        }
    }
}

internal val TriangleTilePolygon =
    RoundedPolygon(numVertices = 3, rounding = CornerRounding(0.25f)).normalized()

@Composable
fun FlipTriangleTile(
    pressed: Boolean,
    expanded: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val resting = colors.secondaryContainer
    val container by animateColorAsState(
        targetValue = if (pressed) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "flip triangle container",
    )
    val rotation by animateFloatAsState(
        targetValue = if (expanded) -90f else 90f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "flip triangle rotation",
    )
    Surface(
        shape = TriangleTilePolygon.toShape(),
        color = container,
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer { rotationZ = rotation },
    ) {}
}
