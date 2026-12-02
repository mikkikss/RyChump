package dev.yzewe.rynet.ui.chumpy.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import dev.yzewe.rynet.tr
import java.io.File

enum class DimTone { AUTO, LIGHT, DARK }

object WallpaperRegistry {
    private val changes = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val version: kotlinx.coroutines.flow.StateFlow<Long> = changes

    fun current(context: Context): File? {
        val file = File(context.filesDir, WALLPAPER_FILE)
        return if (file.isFile) file else null
    }

    fun delete(context: Context) {
        if (File(context.filesDir, WALLPAPER_FILE).delete()) changes.value++
    }

    fun set(context: Context, uri: Uri): String? {
        return try {
            if (!isImage(context, uri)) return tr("Файл не является изображением", "File is not an image")
            val input = context.contentResolver.openInputStream(uri)
                ?: return tr("Неизвестная ошибка", "Unknown error")
            input.use { replace(context, it) }
        } catch (failure: Exception) {
            Log.w(TAG, "Wallpaper import from picker ($uri) failed", failure)
            tr("Неизвестная ошибка", "Unknown error")
        }
    }

    private fun replace(context: Context, input: java.io.InputStream): String? {
        val target = File(context.filesDir, WALLPAPER_FILE)
        val result = ImportedFile.replace(target, input, MAX_IMAGE_BYTES) { file ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            options.outWidth > 0 && options.outHeight > 0
        }
        return when (result) {
            ImportedFile.Result.SUCCESS -> {
                changes.value++
                null
            }
            ImportedFile.Result.TOO_LARGE -> tr("Изображение слишком большое", "Image is too large")
            ImportedFile.Result.INVALID -> tr("Файл не является изображением", "File is not an image")
        }
    }

    private fun isImage(context: Context, uri: Uri): Boolean {
        if (context.contentResolver.getType(uri)?.startsWith("image/") == true) return true
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                index >= 0 && cursor.getString(index).substringAfterLast('.', "").lowercase() in IMAGE_EXTENSIONS
            } else {
                false
            }
        } ?: false
    }

    private const val WALLPAPER_FILE = "wallpaper"
    private const val TAG = "ryNet/Wallpaper"
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "bmp", "heic", "heif", "gif")
    private const val MAX_IMAGE_BYTES = 40L * 1024 * 1024
}
