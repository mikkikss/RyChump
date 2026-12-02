package dev.yzewe.rynet.ui.chumpy.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import dev.yzewe.rynet.ui.HomeActivity
import dev.yzewe.rynet.vpn.RynetService
import dev.yzewe.rynet.widget.ToggleWidget
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.math.min
import kotlin.math.sqrt

/** Persists a user-picked square app icon, tray/tile alpha mask, and cross-process flags. */
object CustomIconStore {
    private const val FILE_NAME = "custom_icon.png"
    private const val MASK_FILE_NAME = "custom_icon_mask.png"
    private const val NOTIF_FLAG = "custom_icon_notif.flag"
    private const val ACTIVE_FLAG = "custom_icon_active.flag"
    private const val TARGET_PX = 256
    private const val MASK_PX = 96
    private const val MASK_CONTENT_PX = 80
    private const val MASK_PAD_PX = 8
    private const val DECODE_LIMIT_PX = 512

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun maskFile(context: Context): File = File(context.filesDir, MASK_FILE_NAME)

    private fun flagFile(context: Context): File = File(context.filesDir, NOTIF_FLAG)

    private fun activeFlagFile(context: Context): File = File(context.filesDir, ACTIVE_FLAG)

    fun exists(context: Context): Boolean = file(context).let { it.isFile && it.length() > 0L }

    fun loadBitmap(context: Context): Bitmap? {
        val f = file(context)
        if (!f.isFile || f.length() == 0L) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    fun loadTrayMaskBitmap(context: Context): Bitmap? {
        val mf = maskFile(context)
        if (mf.isFile && mf.length() > 0L) {
            runCatching { BitmapFactory.decodeFile(mf.absolutePath) }.getOrNull()?.let { return it }
        }
        val src = loadBitmap(context) ?: return null
        val mask = buildTrayMask(src)
        src.recycle()
        writeBitmapAtomic(context, mask, mf)
        return mask
    }

    fun isActive(context: Context): Boolean {
        val f = activeFlagFile(context)
        if (!f.isFile) return false
        return runCatching { f.readText().trim() == "1" }.getOrDefault(false)
    }

    fun setActive(context: Context, active: Boolean) {
        writeFlag(context, activeFlagFile(context), active)
    }

    fun isNotificationEnabled(context: Context): Boolean {
        val f = flagFile(context)
        if (!f.isFile) return true
        return runCatching { f.readText().trim() != "0" }.getOrDefault(true)
    }

    fun setNotificationEnabled(context: Context, enabled: Boolean) {
        writeFlag(context, flagFile(context), enabled)
    }

    fun syncFlags(context: Context, active: Boolean, notifEnabled: Boolean) {
        val af = activeFlagFile(context)
        val desiredActive = if (active) "1" else "0"
        if (!af.isFile || runCatching { af.readText().trim() }.getOrNull() != desiredActive) {
            writeFlag(context, af, active)
        }
        val nf = flagFile(context)
        val desiredNotif = if (notifEnabled) "1" else "0"
        if (!nf.isFile || runCatching { nf.readText().trim() }.getOrNull() != desiredNotif) {
            writeFlag(context, nf, notifEnabled)
        }
    }

    fun isTrayIconActive(context: Context): Boolean =
        isActive(context) && isNotificationEnabled(context) && exists(context)

    fun saveFromUri(context: Context, uri: Uri): Boolean {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= DECODE_LIMIT_PX && bounds.outHeight / (sample * 2) >= DECODE_LIMIT_PX) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = runCatching {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull() ?: return false

        val square = toSquareScaled(decoded, TARGET_PX)
        if (square !== decoded) decoded.recycle()

        val ok = writeBitmapAtomic(context, square, file(context))
        if (!ok) {
            square.recycle()
            return false
        }

        val mask = buildTrayMask(square)
        square.recycle()
        writeBitmapAtomic(context, mask, maskFile(context))
        mask.recycle()

        setActive(context, true)
        setNotificationEnabled(context, ChumpyUiStore.current(context).customIconInNotification)
        ChumpyUiStore.update(context) {
            it.copy(
                useCustomIcon = true,
                showHomeCustomIcon = true,
                customIconEpoch = it.customIconEpoch + 1,
            )
        }
        runCatching { RynetService.iconChanged(context) }
        runCatching { ToggleWidget.refresh(context) }
        return true
    }

    fun selectCustom(context: Context): Boolean {
        if (!exists(context)) return false
        loadTrayMaskBitmap(context)?.recycle()
        setActive(context, true)
        ChumpyUiStore.update(context) {
            it.copy(
                useCustomIcon = true,
                customIconEpoch = it.customIconEpoch + 1,
            )
        }
        runCatching { RynetService.iconChanged(context) }
        runCatching { ToggleWidget.refresh(context) }
        return true
    }

    fun selectBuiltIn(context: Context) {
        setActive(context, false)
        ChumpyUiStore.update(context) {
            it.copy(
                useCustomIcon = false,
                customIconEpoch = it.customIconEpoch + 1,
            )
        }
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
        runCatching { maskFile(context).delete() }
        setActive(context, false)
        ChumpyUiStore.update(context) {
            it.copy(
                useCustomIcon = false,
                showHomeCustomIcon = false,
                customIconEpoch = it.customIconEpoch + 1,
            )
        }
        runCatching { RynetService.iconChanged(context) }
        runCatching { ToggleWidget.refresh(context) }
    }

    fun pinToHomeScreen(context: Context, label: String): Boolean {
        val bmp = loadBitmap(context) ?: return false
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val safeLabel = label.trim().ifEmpty { "RyChump" }
        val shortcut = ShortcutInfoCompat.Builder(context, "custom_launcher_${System.currentTimeMillis()}")
            .setShortLabel(safeLabel)
            .setLongLabel(safeLabel)
            .setIcon(IconCompat.createWithBitmap(bmp))
            .setIntent(
                Intent(context, HomeActivity::class.java)
                    .setAction(Intent.ACTION_MAIN)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    /**
     * Converts any square or arbitrary bitmap into a 96x96 white alpha-mask icon so Android's
     * status bar and Quick Settings tile render a crisp silhouette rather than a solid square.
     */
    internal fun buildTrayMask(src: Bitmap): Bitmap {
        val work = Bitmap.createScaledBitmap(src, MASK_CONTENT_PX, MASK_CONTENT_PX, true)
        val total = MASK_CONTENT_PX * MASK_CONTENT_PX
        val px = IntArray(total)
        work.getPixels(px, 0, MASK_CONTENT_PX, 0, 0, MASK_CONTENT_PX, MASK_CONTENT_PX)
        if (work !== src) work.recycle()

        val out = Bitmap.createBitmap(MASK_PX, MASK_PX, Bitmap.Config.ARGB_8888)
        val outPx = IntArray(MASK_PX * MASK_PX)

        // Case 1: Image already carries meaningful transparency.
        var transparentCount = 0
        for (c in px) {
            if ((c ushr 24) < 128) transparentCount++
        }
        if (transparentCount >= total * 0.05f) {
            for (y in 0 until MASK_CONTENT_PX) {
                val srcOff = y * MASK_CONTENT_PX
                val dstOff = (y + MASK_PAD_PX) * MASK_PX + MASK_PAD_PX
                for (x in 0 until MASK_CONTENT_PX) {
                    val a = (px[srcOff + x] ushr 24) and 0xFF
                    outPx[dstOff + x] = (a shl 24) or 0x00FFFFFF
                }
            }
            out.setPixels(outPx, 0, MASK_PX, 0, 0, MASK_PX, MASK_PX)
            return out
        }

        // Case 2: Opaque image with an approximately uniform backdrop color along the border.
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var borderCount = 0
        for (y in 0 until MASK_CONTENT_PX) {
            for (x in 0 until MASK_CONTENT_PX) {
                if (x < 3 || y < 3 || x >= MASK_CONTENT_PX - 3 || y >= MASK_CONTENT_PX - 3) {
                    val c = px[y * MASK_CONTENT_PX + x]
                    sumR += (c shr 16) and 0xFF
                    sumG += (c shr 8) and 0xFF
                    sumB += c and 0xFF
                    borderCount++
                }
            }
        }
        val br = sumR.toFloat() / borderCount
        val bg = sumG.toFloat() / borderCount
        val bb = sumB.toFloat() / borderCount
        var devSum = 0f
        for (y in 0 until MASK_CONTENT_PX) {
            for (x in 0 until MASK_CONTENT_PX) {
                if (x < 3 || y < 3 || x >= MASK_CONTENT_PX - 3 || y >= MASK_CONTENT_PX - 3) {
                    val c = px[y * MASK_CONTENT_PX + x]
                    val dr = ((c shr 16) and 0xFF) - br
                    val dg = ((c shr 8) and 0xFF) - bg
                    val db = (c and 0xFF) - bb
                    devSum += sqrt(dr * dr + dg * dg + db * db)
                }
            }
        }
        if (devSum / borderCount < 48f) {
            var fgCount = 0
            val tmpAlphas = IntArray(total)
            for (i in 0 until total) {
                val c = px[i]
                val dr = ((c shr 16) and 0xFF) - br
                val dg = ((c shr 8) and 0xFF) - bg
                val db = (c and 0xFF) - bb
                val dist = sqrt(dr * dr + dg * dg + db * db)
                val a = (((dist - 24f) / 42f).coerceIn(0f, 1f) * 255f).toInt()
                tmpAlphas[i] = a
                if (a >= 128) fgCount++
            }
            val fgRatio = fgCount.toFloat() / total
            if (fgRatio in 0.06f..0.88f) {
                for (y in 0 until MASK_CONTENT_PX) {
                    val srcOff = y * MASK_CONTENT_PX
                    val dstOff = (y + MASK_PAD_PX) * MASK_PX + MASK_PAD_PX
                    for (x in 0 until MASK_CONTENT_PX) {
                        val a = tmpAlphas[srcOff + x]
                        outPx[dstOff + x] = (a shl 24) or 0x00FFFFFF
                    }
                }
                out.setPixels(outPx, 0, MASK_PX, 0, 0, MASK_PX, MASK_PX)
                return out
            }
        }

        // Case 3: Opaque busy photo -> contrast-stretched circular badge silhouette with clean ring.
        val lum = FloatArray(total)
        val hist = IntArray(256)
        for (i in 0 until total) {
            val c = px[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val l = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0f, 255f)
            lum[i] = l
            hist[l.toInt()]++
        }
        val p10 = percentile(hist, (total * 0.10f).toInt()).toFloat()
        val p90 = percentile(hist, (total * 0.90f).toInt()).toFloat()
        val span = (p90 - p10).coerceAtLeast(32f)

        val cx = MASK_PX / 2f
        val cy = MASK_PX / 2f
        val radius = 42f
        for (y in 0 until MASK_CONTENT_PX) {
            val py = y + MASK_PAD_PX
            val dy = py - cy + 0.5f
            val srcOff = y * MASK_CONTENT_PX
            val dstOff = py * MASK_PX + MASK_PAD_PX
            for (x in 0 until MASK_CONTENT_PX) {
                val pxCoord = x + MASK_PAD_PX
                val dx = pxCoord - cx + 0.5f
                val d = sqrt(dx * dx + dy * dy)
                val edge = (radius + 0.75f - d).coerceIn(0f, 1.5f) / 1.5f
                if (edge > 0f) {
                    val norm = ((lum[srcOff + x] - p10) / span).coerceIn(0f, 1f)
                    val a = ((45f + norm * 210f) * edge).toInt().coerceIn(0, 255)
                    outPx[dstOff + x] = (a shl 24) or 0x00FFFFFF
                }
            }
        }
        out.setPixels(outPx, 0, MASK_PX, 0, 0, MASK_PX, MASK_PX)
        val canvas = Canvas(out)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = 0xE6FFFFFF.toInt()
        }
        canvas.drawCircle(cx, cy, radius - 1.25f, ring)
        return out
    }

    private fun percentile(hist: IntArray, targetCount: Int): Int {
        var acc = 0
        for (i in hist.indices) {
            acc += hist[i]
            if (acc >= targetCount) return i
        }
        return hist.lastIndex
    }

    private fun writeFlag(context: Context, target: File, value: Boolean) {
        runCatching {
            val tmp = File(context.filesDir, "${target.name}.tmp")
            tmp.writeText(if (value) "1" else "0")
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun writeBitmapAtomic(context: Context, bmp: Bitmap, target: File): Boolean {
        val tmp = File(context.filesDir, "${target.name}.tmp")
        return runCatching {
            tmp.outputStream().use { out ->
                check(bmp.compress(Bitmap.CompressFormat.PNG, 100, out))
            }
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            true
        }.getOrElse {
            runCatching { tmp.delete() }
            false
        }
    }

    private fun toSquareScaled(src: Bitmap, size: Int): Bitmap {
        val side = min(src.width, src.height)
        val x = (src.width - side) / 2
        val y = (src.height - side) / 2
        val cropped = if (src.width != side || src.height != side) {
            Bitmap.createBitmap(src, x, y, side, side)
        } else {
            src
        }
        val scaled = if (cropped.width != size) {
            Bitmap.createScaledBitmap(cropped, size, size, true)
        } else {
            cropped
        }
        if (cropped !== src && cropped !== scaled) cropped.recycle()
        return scaled
    }
}
