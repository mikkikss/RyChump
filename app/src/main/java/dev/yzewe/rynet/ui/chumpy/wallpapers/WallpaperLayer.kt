package dev.yzewe.rynet.ui.chumpy.wallpapers

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yzewe.rynet.ui.chumpy.data.DimTone
import dev.yzewe.rynet.ui.chumpy.data.WallpaperRegistry
import dev.yzewe.rynet.ui.chumpy.theme.LocalDarkTheme
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import dev.yzewe.rynet.ui.chumpy.theme.backdropScheme
import java.io.File
import java.io.IOException
import java.lang.ref.WeakReference
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LocalSurfaceOpacity = staticCompositionLocalOf { 1f }
val LocalHasWallpaper = staticCompositionLocalOf { false }
val LocalBackdropDark = staticCompositionLocalOf { false }
val LocalBarCoverage = staticCompositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }
val LocalBarUnderlay = staticCompositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }
val LocalBarCanFade = staticCompositionLocalOf { false }
val LocalPageOnStage = compositionLocalOf { true }

@Composable
fun ReportBarCoverage(covered: Boolean, underlaid: Boolean = covered) {
    if (!LocalPageOnStage.current) return
    val coverage = LocalBarCoverage.current
    val underlay = LocalBarUnderlay.current
    SideEffect {
        coverage.value = covered
        underlay.value = underlaid
    }
}

@Composable
fun Color.withSurfaceOpacity(): Color = copy(alpha = LocalSurfaceOpacity.current)

fun wallpaperZoomTarget(blurSetting: Float): Float = 1f + (WALLPAPER_ZOOM - 1f) * (1f + blurSetting)

fun backdropTooDark(wallpaperLuminance: Float, dim: Float, scrim: Color): Boolean = (1f - dim) * wallpaperLuminance + dim * scrim.luminance() < 0.5f

@Composable
internal fun rememberDecodedWallpaper(): DecodedWallpaper? {
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    if (!lifecycleState.isAtLeast(Lifecycle.State.STARTED)) return null
    val revision by WallpaperRegistry.version.collectAsStateWithLifecycle()
    return produceState<DecodedWallpaper?>(null, revision) {
        val file = WallpaperRegistry.current(context)
        value = withContext(Dispatchers.IO) {
            file?.let(::decodeWallpaper) ?: run {
                releaseWallpaperCache()
                null
            }
        }
    }.value
}

@Composable
internal fun WallpaperBackdrop(
    wallpaper: DecodedWallpaper,
    scale: () -> Float,
    blur: () -> Dp,
    scrim: Color,
    scrimAlpha: () -> Float,
    modifier: Modifier = Modifier,
    desaturate: () -> Float = { 0f },
    offsetX: () -> Float = { 0f },
    offsetY: () -> Float = { 0f },
) {
    val image = wallpaper.image
    val gif = rememberGifWallpaper(wallpaper)
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val radius = blur().toPx()
                    renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Clamp) else null
                    clip = true
                }
                .drawBehind {
                    val scaleVal = scale()
                    val ox = offsetX()
                    val oy = offsetY()
                    val desat = desaturate()
                    val crop = maxOf(size.width / image.width, size.height / image.height)
                    val w = image.width * crop * scaleVal
                    val h = image.height * crop * scaleVal
                    val slackX = (w - size.width) / 2f
                    val slackY = (h - size.height) / 2f
                    val tx = if (slackX > 0f) (ox * slackX).coerceIn(-slackX, slackX) else 0f
                    val ty = if (slackY > 0f) (oy * slackY).coerceIn(-slackY, slackY) else 0f
                    val origin = IntOffset(
                        ((size.width - w) / 2f + tx).roundToInt(),
                        ((size.height - h) / 2f + ty).roundToInt(),
                    )
                    val dimensions = IntSize(w.roundToInt(), h.roundToInt())
                    if (gif != null) {
                        with(gif) { drawFrame(origin, dimensions, desat) }
                    } else {
                        val grayscale = if (desat > 0.001f) {
                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1f - desat) })
                        } else {
                            null
                        }
                        drawImage(
                            image = image,
                            dstOffset = origin,
                            dstSize = dimensions,
                            colorFilter = grayscale,
                            filterQuality = FilterQuality.High,
                        )
                    }
                },
        )
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    val alpha = scrimAlpha()
                    if (alpha > 0.001f) drawRect(scrim.copy(alpha = alpha))
                },
        )
    }
}

@Composable
internal fun offlineDesaturation(vpnUp: Boolean): State<Float> {
    val settings = LocalUiSettings.current
    return animateFloatAsState(
        targetValue = if (settings.grayscaleOffline && !vpnUp) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "offline wallpaper grayscale",
    )
}

@Composable
internal fun scrimColor(tone: DimTone): Color {
    val darkSurface = backdropScheme(darkTheme = true).surface
    val lightSurface = backdropScheme(darkTheme = false).surface
    return when (tone) {
        DimTone.AUTO -> if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) darkSurface else lightSurface
        DimTone.LIGHT -> lightSurface
        DimTone.DARK -> darkSurface
    }
}

@Composable
internal fun wallpaperBareTextDark(): Boolean {
    val settings = LocalUiSettings.current
    val base = when {
        !LocalHasWallpaper.current -> LocalDarkTheme.current
        settings.wallpaperDimTone == DimTone.AUTO -> LocalDarkTheme.current
        settings.wallpaperDimTone == DimTone.LIGHT -> false
        else -> true
    }
    return settings.wallpaperTextDark != base
}

internal fun decodeWallpaper(file: File): DecodedWallpaper? = synchronized(decodeLock) {
    val key = Triple(file.absolutePath, file.lastModified(), file.length())
    decodeCache?.takeIf { it.first == key }?.let { cached ->
        if (cached.second == null) return@synchronized null
        cached.second?.get()?.let { return@synchronized it }
    }
    decodeWallpaperUncached(file).also { decoded -> decodeCache = key to decoded?.let { WeakReference(it) } }
}

private var decodeCache: Pair<Triple<String, Long, Long>, WeakReference<DecodedWallpaper>?>? = null
private val decodeLock = Any()

internal fun releaseWallpaperCache() = synchronized(decodeLock) { decodeCache = null }

private fun decodeWallpaperUncached(file: File): DecodedWallpaper? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply {
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_DECODE_DIM ||
            bounds.outWidth.toLong() * bounds.outHeight / sample / sample > MAX_DECODE_PIXELS
        ) {
            sample *= 2
        }
        inSampleSize = sample
    }
    var bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
    fun replace(next: Bitmap) {
        val previous = bitmap
        bitmap = next
        if (previous !== next) previous.recycle()
    }
    val isGif = bounds.outMimeType == "image/gif"
    val gifFile = file.takeIf {
        isGif && bounds.outWidth.toLong() * bounds.outHeight <= MAX_GIF_SOURCE_PIXELS
    }
    if (!isGif) {
        replace(rotateByExif(file, bitmap))
        replace(trimTransparent(bitmap))
    }
    var sum = 0.0
    var samples = 0
    val step = maxOf(1, minOf(bitmap.width, bitmap.height) / LUMINANCE_GRID)
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val pixel = Color(bitmap[x, y])
            if (pixel.alpha > 0f) {
                sum += pixel.luminance()
                samples++
            }
            x += step
        }
        y += step
    }
    val luminance = if (samples > 0) (sum / samples).toFloat() else 0.5f
    val pixels = bitmap.width.toLong() * bitmap.height
    if (pixels > MAX_DECODE_PIXELS) {
        val shrink = kotlin.math.sqrt(MAX_DECODE_PIXELS.toDouble() / pixels)
        replace(
            bitmap.scale(
                (bitmap.width * shrink).roundToInt().coerceAtLeast(1),
                (bitmap.height * shrink).roundToInt().coerceAtLeast(1),
                true,
            ),
        )
    }
    replace(bitmap.copy(Bitmap.Config.HARDWARE, false) ?: bitmap)
    return DecodedWallpaper(bitmap.asImageBitmap(), luminance, gifFile)
}

private fun trimTransparent(bitmap: Bitmap): Bitmap {
    if (!bitmap.hasAlpha()) return bitmap
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w)
    var left = w
    var top = h
    var right = -1
    var bottom = -1
    for (y in 0 until h) {
        bitmap.getPixels(pixels, 0, w, 0, y, w, 1)
        for (x in 0 until w) {
            if (pixels[x] ushr 24 >= TRIM_ALPHA) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
    }
    if (left > right || top > bottom) return bitmap
    if (left == 0 && top == 0 && right == w - 1 && bottom == h - 1) return bitmap
    return Bitmap.createBitmap(bitmap, left, top, right - left + 1, bottom - top + 1)
}

private fun rotateByExif(file: File, bitmap: Bitmap): Bitmap {
    val orientation = try {
        ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    } catch (_: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    }
    val rotation = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (rotation == 0f) return bitmap
    val matrix = Matrix().apply { postRotate(rotation) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

internal class DecodedWallpaper(val image: ImageBitmap, val luminance: Float, val gifFile: File?)

private const val WALLPAPER_ZOOM = 1.08f
internal val MAX_WALLPAPER_BLUR = 32.dp
internal const val MAX_WALLPAPER_ZOOM = 4f
private const val MAX_DECODE_DIM = 2048
private const val MAX_DECODE_PIXELS = 8_000_000L
private const val MAX_GIF_SOURCE_PIXELS = 16_000_000L
private const val LUMINANCE_GRID = 64
private const val TRIM_ALPHA = 16
