package dev.yzewe.rynet.ui.chumpy.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import dev.yzewe.rynet.R
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val TwemojiFamily = FontFamily(Font(R.font.twemoji))

fun countryFlagEmoji(code: String): String {
    val clean = code.trim().uppercase()
    if (clean.length != 2 || clean.any { it !in 'A'..'Z' }) return ""
    return buildString {
        clean.forEach { letter -> appendCodePoint(REGIONAL_INDICATOR_A + (letter - 'A')) }
    }
}

@Composable
fun CountryFlag(
    code: String,
    twemoji: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    FlagEmoji(countryFlagEmoji(code), twemoji, modifier, size)
}

@Composable
fun EmojiFlag(
    emoji: String,
    twemoji: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    FlagEmoji(emoji, twemoji, modifier, size)
}

private const val RAINBOW_FLAG_EMOJI = "🏳️‍🌈"
private const val TRANS_FLAG_EMOJI = "🏳️‍⚧️"

enum class PrideFlag { RAINBOW, TRANS }

fun splitLeadingPrideFlag(name: String): Pair<PrideFlag?, String> {
    val trimmed = name.trimStart()
    return when {
        trimmed.startsWith(RAINBOW_FLAG_EMOJI) ->
            PrideFlag.RAINBOW to trimmed.substring(RAINBOW_FLAG_EMOJI.length).trimStart()
        trimmed.startsWith(TRANS_FLAG_EMOJI) ->
            PrideFlag.TRANS to trimmed.substring(TRANS_FLAG_EMOJI.length).trimStart()
        else -> null to name
    }
}

@Composable
fun PrideFlagIcon(
    pride: PrideFlag,
    twemoji: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    when (pride) {
        PrideFlag.RAINBOW -> RainbowFlag(twemoji, modifier, size)
        PrideFlag.TRANS -> FlagEmoji(TRANS_FLAG_EMOJI, twemoji = false, modifier, size)
    }
}

@Composable
fun RainbowFlag(
    twemoji: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    if (!twemoji) {
        FlagEmoji(RAINBOW_FLAG_EMOJI, twemoji = false, modifier, size)
        return
    }
    val width = size * FLAG_GLYPH_SCALE
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.chumpy_ic_flag_rainbow_twemoji),
            contentDescription = null,
            modifier = Modifier.size(width, width * RAINBOW_FLAG_ASPECT),
        )
    }
}

private const val RAINBOW_FLAG_ASPECT = 370f / 512f

fun splitLeadingFlag(name: String): Pair<String?, String> {
    var end = 0
    val trimmed = name.trimStart()
    while (end + 1 < trimmed.length &&
        trimmed[end] == FLAG_HIGH_SURROGATE &&
        trimmed[end + 1] in FLAG_LOW_SURROGATE_START..FLAG_LOW_SURROGATE_END
    ) {
        end += 2
    }
    if (end == 0) return null to name
    return trimmed.take(end) to trimmed.substring(end).trimStart()
}

private const val FLAG_HIGH_SURROGATE = '\uD83C'
private const val FLAG_LOW_SURROGATE_START = '\uDDE6'
private const val FLAG_LOW_SURROGATE_END = '\uDDFF'

@Composable
private fun FlagEmoji(
    emoji: String,
    twemoji: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val fontSize = with(LocalDensity.current) { (size * FLAG_GLYPH_SCALE).toSp() }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Text(
            text = emoji,
            style = TextStyle(
                fontFamily = if (twemoji) TwemojiFamily else null,
                fontSize = fontSize,
                lineHeight = fontSize,
                textAlign = TextAlign.Center,
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

private const val REGIONAL_INDICATOR_A = 0x1F1E6
private const val FLAG_GLYPH_SCALE = 0.85f

fun splitLeadingEmoji(name: String): Pair<List<String>, String> {
    val trimmed = name.trimStart()
    if (trimmed.startsWith(RAINBOW_FLAG_EMOJI) || trimmed.startsWith(TRANS_FLAG_EMOJI)) {
        return emptyList<String>() to name
    }
    val stickers = mutableListOf<String>()
    var index = 0
    while (stickers.size < STICKER_LIMIT) {
        val clusterEnd = emojiClusterEnd(trimmed, index) ?: break
        stickers.add(trimmed.substring(index, clusterEnd))
        index = clusterEnd
        while (index < trimmed.length && trimmed[index].isWhitespace()) index++
    }
    if (stickers.isEmpty()) return emptyList<String>() to name
    return stickers to trimmed.substring(index).trimStart()
}

private const val STICKER_LIMIT = 8

private fun emojiClusterEnd(text: String, index: Int): Int? {
    if (index >= text.length) return null
    val base = text.codePointAt(index)
    if (!isEmojiBase(base)) return null
    var end = index + Character.charCount(base)
    while (end < text.length) {
        val cp = text.codePointAt(end)
        val width = Character.charCount(cp)
        when {
            cp == ZWJ && end + width < text.length -> {
                end += width + Character.charCount(text.codePointAt(end + width))
            }
            cp.isSkinTone() || cp.isVariationSelector() || cp == KEYCAP || cp.isTag() -> end += width
            else -> break
        }
    }
    return end
}

private fun isEmojiBase(cp: Int): Boolean = when {
    cp in 0x1F1E6..0x1F1FF -> false
    cp in 0x1F000..0x1FAFF -> true
    cp in 0x2194..0x2199 || cp == 0x21A9 || cp == 0x21AA -> true
    cp in 0x2300..0x23FF -> true
    cp in 0x25A0..0x25FF -> true
    cp in 0x2600..0x27BF -> true
    cp in 0x2B00..0x2BFF -> true
    cp == 0x3030 || cp == 0x303D || cp == 0x3297 || cp == 0x3299 -> true
    else -> false
}

private fun Int.isSkinTone(): Boolean = this in 0x1F3FB..0x1F3FF
private fun Int.isVariationSelector(): Boolean = this in 0xFE00..0xFE0F
private fun Int.isTag(): Boolean = this in 0xE0020..0xE007F

private const val ZWJ = 0x200D
private const val KEYCAP = 0x20E3

@Composable
fun EmojiStickers(
    emojis: List<String>,
    twemoji: Boolean,
    modifier: Modifier = Modifier,
    tile: Dp = 40.dp,
    stickerSize: Dp = 18.dp,
) {
    val overhang = 5.dp
    val far = tile - stickerSize + overhang
    val mid = (tile - stickerSize) / 2
    val spots = listOf(
        far to -overhang,
        -overhang to far,
        -overhang to -overhang,
        far to far,
        far to mid,
        -overhang to mid,
        mid to -overhang,
        mid to far,
    )
    Box(modifier = modifier.size(tile)) {
        emojis.forEachIndexed { index, emoji ->
            val (dx, dy, tilt) = remember(emoji, index) {
                val dice = Random(STICKER_SEED * (index + 1) + emoji.hashCode())
                Triple(
                    STICKER_JITTER * (dice.nextFloat() * 2f - 1f),
                    STICKER_JITTER * (dice.nextFloat() * 2f - 1f),
                    (dice.nextFloat() * 2f - 1f) * STICKER_TILT,
                )
            }
            val (x, y) = spots[index % spots.size]
            EmojiSticker(
                emoji = emoji,
                twemoji = twemoji,
                modifier = Modifier
                    .offset(x = x + dx, y = y + dy)
                    .graphicsLayer { rotationZ = tilt },
                size = stickerSize,
            )
        }
    }
}

private const val STICKER_SEED = 0x5EED
private val STICKER_JITTER = 3.dp
private const val STICKER_TILT = 20f

@Composable
fun EmojiSticker(
    emoji: String,
    twemoji: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val boxPx = with(density) { size.toPx() }
    val bitmap = remember(emoji, twemoji, boxPx) { renderSticker(context, emoji, twemoji, boxPx) }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        modifier = modifier.size(size),
    )
}

private fun renderSticker(context: Context, emoji: String, twemoji: Boolean, boxPx: Float): ImageBitmap {
    val outline = boxPx * STICKER_OUTLINE_SCALE
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = boxPx * STICKER_GLYPH_SCALE
        typeface = if (twemoji) twemojiStickerTypeface(context) else null
    }
    val room = boxPx - outline * 2f
    paint.measureText(emoji).takeIf { it > room }?.let { paint.textSize *= room / it }
    val width = paint.measureText(emoji)
    val metrics = paint.fontMetrics
    val side = boxPx.toInt().coerceAtLeast(1)
    val glyph = createBitmap(side, side)
    Canvas(glyph).drawText(
        emoji,
        (boxPx - width) / 2f,
        (boxPx - (metrics.descent - metrics.ascent)) / 2f - metrics.ascent,
        paint,
    )
    val sticker = createBitmap(side, side)
    val canvas = Canvas(sticker)
    val silhouette = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
    }
    for (bearing in 0 until OUTLINE_BEARINGS) {
        val angle = (2.0 * Math.PI * bearing / OUTLINE_BEARINGS).toFloat()
        canvas.drawBitmap(glyph, outline * cos(angle), outline * sin(angle), silhouette)
    }
    canvas.drawBitmap(glyph, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
    return sticker.asImageBitmap()
}

private var cachedTwemojiTypeface: Typeface? = null

private fun twemojiStickerTypeface(context: Context): Typeface? {
    cachedTwemojiTypeface?.let { return it }
    val loaded = runCatching { ResourcesCompat.getFont(context, R.font.twemoji) }.getOrNull()
    cachedTwemojiTypeface = loaded
    return loaded
}

private const val STICKER_GLYPH_SCALE = 0.80f
private const val STICKER_OUTLINE_SCALE = 0.07f
private const val OUTLINE_BEARINGS = 16
