package dev.yzewe.rynet

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

object Lang {
    private val RUSSIAN = setOf("ru", "be", "kk")
    private const val PREFS = "rynet_lang"
    private const val KEY = "lang"

    var overrideCode by mutableStateOf<String?>(null)
        private set

    fun init(ctx: Context) {
        overrideCode = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
    }

    fun set(ctx: Context, code: String?) {
        overrideCode = code
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (code == null) remove(KEY) else putString(KEY, code)
        }.apply()
        runCatching { dev.yzewe.rynet.core.Native.syncLanguage() }
    }

    val ru: Boolean
        get() {
            val code = overrideCode ?: Locale.getDefault().language
            return code in RUSSIAN
        }

    val locale: Locale get() = if (ru) Locale.forLanguageTag("ru") else Locale.ENGLISH
}

fun tr(ru: String, en: String): String = if (Lang.ru) ru else en

fun plural(n: Int, one: String, few: String, many: String, en: String, enMany: String = en + "s"): String {
    if (!Lang.ru) return "$n ${if (n == 1) en else enMany}"
    val m10 = n % 10
    val m100 = n % 100
    val w = when {
        m10 == 1 && m100 != 11 -> one
        m10 in 2..4 && m100 !in 12..14 -> few
        else -> many
    }
    return "$n $w"
}
