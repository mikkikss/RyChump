package dev.yzewe.rynet.ui.chumpy.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.get
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object WallpaperPalette {
    fun hues(context: Context): StateFlow<List<Float>?> {
        if (!seeded) {
            seeded = true
            refresh(context)
        }
        return huesState.asStateFlow()
    }

    @Synchronized
    fun refresh(context: Context) {
        val generation = ++refreshGeneration
        refreshJob?.cancel()
        refreshJob = scope.launch {
            val result = try {
                extract(context.applicationContext)
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                android.util.Log.w(TAG, "Wallpaper palette extraction failed", failure)
                null
            }
            synchronized(this@WallpaperPalette) {
                if (generation == refreshGeneration) huesState.value = result
            }
        }
    }

    private var refreshJob: Job? = null
    private var refreshGeneration = 0L
    private val huesState = MutableStateFlow<List<Float>?>(null)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var seeded = false

    private suspend fun extract(context: Context): List<Float>? {
        val file = WallpaperRegistry.current(context) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PALETTE_DIM) sample *= 2
            inSampleSize = sample
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        try {
            val bins = FloatArray(HUE_BINS)
            val hsl = FloatArray(3)
            for (y in 0 until bitmap.height) {
                currentCoroutineContext().ensureActive()
                for (x in 0 until bitmap.width) {
                    ColorUtils.colorToHSL(bitmap[x, y], hsl)
                    if (hsl[1] < 0.15f || hsl[2] < 0.15f || hsl[2] > 0.85f) continue
                    val bin = (hsl[0] / 360f * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
                    bins[bin] += hsl[1]
                }
            }
            val seeds = mutableListOf<Float>()
            val weights = bins.copyOf()
            repeat(SEEDS) {
                val best = weights.indices.maxByOrNull { weights[it] } ?: return@repeat
                if (weights[best] <= 0f) return@repeat
                seeds.add(best * 360f / HUE_BINS)
                for (neighbor in best - 1..best + 1) {
                    if (neighbor in weights.indices) weights[neighbor] = 0f
                }
            }
            return seeds
        } finally {
            bitmap.recycle()
        }
    }

    private const val PALETTE_DIM = 192
    private const val HUE_BINS = 12
    private const val SEEDS = 3
    private const val TAG = "ryNet/Palette"
}
