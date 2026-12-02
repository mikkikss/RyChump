package dev.yzewe.rynet.ui.chumpy.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yzewe.rynet.R
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.chumpy.data.Accent
import dev.yzewe.rynet.ui.chumpy.data.WallpaperPalette
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay

@Composable
fun AccentRow(
    selected: Accent,
    onSelect: (Accent) -> Unit,
    customColor: Color,
    onPickCustom: (Color) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    monetPlaceholders: Boolean = false,
) {
    val context = LocalContext.current
    val monetHues by WallpaperPalette.hues(context).collectAsStateWithLifecycle()
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val monetVisible = monetPlaceholders || !monetHues.isNullOrEmpty()
    var customDialog by remember { mutableStateOf(false) }
    if (customDialog) {
        CustomColorDialog(
            initial = customColor,
            onDismiss = { customDialog = false },
            onPick = { color ->
                customDialog = false
                onPickCustom(color)
            },
        )
    }
    Column(modifier) {
        title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val adaptive = remember { dynamicLightColorScheme(context).primary }
                Swatch(
                    color = adaptive,
                    label = Accent.ADAPTIVE.title(),
                    selected = selected == Accent.ADAPTIVE,
                    onClick = { onSelect(Accent.ADAPTIVE) },
                )
                SwatchDivider()
            }
            if (monetVisible) {
                Accent.entries.filter { it.fromWallpaper }.forEachIndexed { index, accent ->
                    val hue = monetHues?.getOrNull(index)
                    if (hue != null) {
                        Swatch(
                            color = seedSwatchColor(hue),
                            label = accent.title(),
                            selected = selected == accent,
                            onClick = { onSelect(accent) },
                        )
                    } else {
                        EmptySwatch()
                    }
                }
                SwatchDivider()
            }
            // Monochrome first (matches Chumpy screenshot 2) followed by fixed hues
            val fixedOrder = listOf(
                Accent.MONO,
                Accent.RED,
                Accent.ORANGE,
                Accent.YELLOW,
                Accent.GREEN,
                Accent.SKY,
                Accent.BLUE,
                Accent.INDIGO,
                Accent.VIOLET,
            )
            fixedOrder.forEach { accent ->
                val color = when (accent) {
                    Accent.MONO -> if (darkTheme) Color.White else Color.Black
                    Accent.SKY -> Color(0xFF6FACED)
                    else -> accent.swatchColor()
                }
                Swatch(
                    color = color,
                    label = accent.title(),
                    selected = selected == accent,
                    onClick = { onSelect(accent) },
                    onLongClick = if (accent == Accent.MONO) {
                        { onSelect(Accent.RAINBOW) }
                    } else {
                        null
                    },
                )
                if (accent == Accent.MONO) SwatchDivider()
            }
            SwatchDivider()
            var wander by remember { mutableStateOf(randomVividColor()) }
            LaunchedEffect(selected == Accent.CUSTOM) {
                if (selected != Accent.CUSTOM) {
                    while (true) {
                        delay(3000)
                        wander = randomVividColor()
                    }
                }
            }
            val wanderColor by animateColorAsState(
                targetValue = if (selected == Accent.CUSTOM) customColor else wander,
                animationSpec = tween(durationMillis = 2000),
                label = "custom swatch wander",
            )
            Swatch(
                color = wanderColor,
                label = Accent.CUSTOM.title(),
                selected = selected == Accent.CUSTOM,
                onClick = { customDialog = true },
            ) { color ->
                Icon(
                    painter = painterResource(R.drawable.chumpy_ic_format_paint),
                    contentDescription = null,
                    tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
fun SwatchDivider() {
    Box(
        modifier = Modifier
            .width(3.dp)
            .height(24.dp)
            .background(
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(2.dp),
            ),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Swatch(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: (@Composable (Color) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val ringWidth by animateDpAsState(
        targetValue = if (selected) 3.dp else 0.dp,
        animationSpec = motion.defaultSpatialSpec(),
        label = "swatch ring width",
    )
    val mark by animateFloatAsState(
        targetValue = if (selected) SWATCH_MARK_SCALE else 1f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "swatch mark scale",
    )
    Box(
        modifier = Modifier
            .size(60.dp)
            .pressBounce(pressed, taps)
            .clip(CircleShape)
            .drawBehind {
                val stroke = ringWidth.toPx()
                if (stroke > 0.5f) {
                    drawCircle(
                        color = colors.primary,
                        style = Stroke(stroke),
                        radius = 24.dp.toPx() * mark + SWATCH_RING_GAP.toPx() + stroke / 2,
                    )
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onLongClick = onLongClick?.let { action ->
                    {
                        poke()
                        taps++
                        action()
                    }
                },
            ) {
                poke()
                taps++
                onClick()
            }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = mark
                    scaleY = mark
                }
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            content?.invoke(color)
        }
    }
}

private const val SWATCH_MARK_SCALE = 0.85f
private val SWATCH_RING_GAP = 3.dp

@Composable
private fun EmptySwatch() {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            ),
    )
}

private fun Accent.swatchColor(): Color {
    val hsl = floatArrayOf(hue, 0.62f, 0.6f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun seedSwatchColor(hue: Float): Color {
    val hsl = floatArrayOf(hue, 0.62f, 0.6f)
    return Color(ColorUtils.HSLToColor(hsl))
}

@Composable
private fun CustomColorDialog(
    initial: Color,
    onDismiss: () -> Unit,
    onPick: (Color) -> Unit,
) {
    var color by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_format_paint),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(tr("Свой цвет акцента", "Custom accent color")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                ColorWheel(color = color, onColor = { color = it })
                Spacer(Modifier.height(12.dp))
                HexField(color = color, onColor = { color = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(color) }) {
                Text(tr("Выбрать", "Pick"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Отмена", "Cancel"))
            }
        },
    )
}

private val WHEEL_SIZE = 240.dp
private val WHEEL_THUMB = 20.dp

private fun reportWheel(
    position: Offset,
    size: IntSize,
    onColor: (Color) -> Unit,
    lightness: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = min(size.width, size.height) / 2f
    val dx = position.x - center.x
    val dy = position.y - center.y
    val dist = min(sqrt(dx * dx + dy * dy), radius)
    val hue = ((Math.toDegrees(atan2(dy, dx).toDouble()) + 360.0) % 360.0).toFloat()
    val sat = dist / radius
    val hsl = floatArrayOf(hue, sat, lightness)
    onColor(Color(ColorUtils.HSLToColor(hsl)))
}

@Composable
private fun ColorWheel(
    color: Color,
    onColor: (Color) -> Unit,
) {
    val lightness = remember(color.toArgb()) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color.toArgb(), hsl)
        hsl[2]
    }
    val outline = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = Modifier
            .size(WHEEL_SIZE)
            .pointerInput(lightness) {
                detectTapGestures { position -> reportWheel(position, size, onColor, lightness) }
            }
            .pointerInput(lightness) {
                detectDragGestures { change, _ ->
                    change.consume()
                    reportWheel(change.position, size, onColor, lightness)
                }
            },
    ) {
        val radius = min(size.width, size.height) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val hues = List(13) { index ->
            val hue = index * 30f
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, 1f, lightness)))
        }
        drawCircle(brush = Brush.sweepGradient(hues, center), radius = radius, center = center)
        val gray = Color(ColorUtils.HSLToColor(floatArrayOf(0f, 0f, lightness)))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(gray.copy(alpha = 1f), gray.copy(alpha = 0f)),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color.toArgb(), hsl)
        val angle = Math.toRadians(hsl[0].toDouble())
        val dist = hsl[1] * radius
        val thumb = Offset(
            center.x + (dist * cos(angle)).toFloat(),
            center.y + (dist * sin(angle)).toFloat(),
        )
        drawCircle(color = color, radius = WHEEL_THUMB.toPx() / 2, center = thumb)
        drawCircle(
            color = outline,
            radius = WHEEL_THUMB.toPx() / 2,
            center = thumb,
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

@Composable
private fun HexField(
    color: Color,
    onColor: (Color) -> Unit,
) {
    var text by remember { mutableStateOf(color.toHexText()) }
    var focused by remember { mutableStateOf(false) }
    if (!focused) text = color.toHexText()
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = text,
        onValueChange = { raw ->
            val cleaned = raw.trim().removePrefix("#")
            text = cleaned.take(6)
            if (cleaned.matches(Regex("[0-9a-fA-F]{6}"))) {
                onColor(Color("#$cleaned".toColorInt()))
            }
        },
        textStyle = MaterialTheme.typography.bodyLarge.merge(
            TextStyle(textAlign = TextAlign.Center, color = colors.onSurface),
        ),
        cursorBrush = Brush.verticalGradient(listOf(colors.primary, colors.primary)),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh, RoundedCornerShape(12.dp))
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .onFocusChanged { focused = it.isFocused },
    )
}

private fun Color.toHexText(): String = "#%06X".format(toArgb() and 0xFFFFFF)

private fun randomVividColor(): Color {
    val hsl = floatArrayOf(kotlin.random.Random.nextFloat() * 360f, 0.62f, 0.6f)
    return Color(ColorUtils.HSLToColor(hsl))
}
