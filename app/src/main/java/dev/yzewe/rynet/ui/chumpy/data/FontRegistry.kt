package dev.yzewe.rynet.ui.chumpy.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import dev.yzewe.rynet.R
import dev.yzewe.rynet.tr
import java.io.File

object FontRegistry {
    private val changes = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val version: kotlinx.coroutines.flow.StateFlow<Long> = changes

    const val SYSTEM_ID = "system"
    const val INTER_ID = "inter"

    val inter = FontFamily(
        Font(R.font.inter_variable, weight = FontWeight.Normal),
        Font(
            R.font.inter_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
        Font(
            R.font.inter_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            R.font.inter_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
    )

    fun customFonts(context: Context): List<File> =
        customDir(context).listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in FONT_EXTENSIONS }
            ?.sortedBy { it.nameWithoutExtension.lowercase() }
            ?: emptyList()

    fun customFontFile(context: Context, id: String): File? {
        if (id.isEmpty() || id.contains('/') || id.contains(File.separatorChar)) return null
        val file = File(customDir(context), id)
        return if (file.isFile && file.extension.lowercase() in FONT_EXTENSIONS) file else null
    }

    fun import(context: Context, uri: Uri): String? {
        return try {
            val displayName = queryDisplayName(context, uri)
                ?: return tr("Файл не является шрифтом", "File is not a font")
            val extension = displayName.substringAfterLast('.', "").lowercase()
            if (extension !in FONT_EXTENSIONS) return tr("Файл не является шрифтом", "File is not a font")
            val base = displayName.substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9._ -]"), "_")
                .trim()
                .ifEmpty { "font" }
            val target = File(customDir(context), "$base.$extension")
            val result = context.contentResolver.openInputStream(uri)?.use { input ->
                ImportedFile.replace(target, input, MAX_FONT_BYTES) { file ->
                    runCatching { Typeface.createFromFile(file) }.isSuccess
                }
            } ?: return tr("Файл не является шрифтом", "File is not a font")
            when (result) {
                ImportedFile.Result.SUCCESS -> {
                    changes.value++
                    null
                }
                ImportedFile.Result.TOO_LARGE -> tr("Файл шрифта слишком большой", "Font file is too large")
                ImportedFile.Result.INVALID -> tr("Файл не является шрифтом", "File is not a font")
            }
        } catch (_: Exception) {
            tr("Неизвестная ошибка", "Unknown error")
        }
    }

    fun delete(context: Context, id: String): Boolean =
        (customFontFile(context, id)?.delete() ?: false).also { if (it) changes.value++ }

    private fun customDir(context: Context): File = File(context.filesDir, "fonts")

    private fun queryDisplayName(context: Context, uri: Uri): String? =
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }

    private val FONT_EXTENSIONS = setOf("ttf", "otf")
    private const val MAX_FONT_BYTES = 20L * 1024 * 1024
}
