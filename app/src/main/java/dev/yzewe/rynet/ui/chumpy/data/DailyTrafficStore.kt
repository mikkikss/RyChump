package dev.yzewe.rynet.ui.chumpy.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

data class DailyTraffic(val epochDay: Long, val rx: Long, val tx: Long)

object DailyTrafficStore {
    private const val FILE_NAME = "daily-traffic.json"
    private const val VERSION = 1

    fun readWeek(context: Context): List<DailyTraffic> {
        val text = runCatching { AtomicSnapshot.read(cacheFile(context)) }
            .getOrNull() ?: return emptyList()
        val json = runCatching { JSONObject(text) }.getOrNull() ?: return emptyList()
        if (json.optInt("version") != VERSION) return emptyList()
        val raw = json.optJSONArray("days") ?: return emptyList()
        val firstDay = LocalDate.now().toEpochDay() - 6
        return buildList {
            for (index in 0 until raw.length()) {
                val day = raw.optJSONObject(index) ?: continue
                val bucket = DailyTraffic(day.optLong("day"), day.optLong("rx"), day.optLong("tx"))
                if (bucket.epochDay in firstDay..(firstDay + 6) && bucket.rx >= 0 && bucket.tx >= 0) add(bucket)
            }
        }.sortedBy { it.epochDay }
    }

    fun addToday(context: Context, rx: Long, tx: Long): List<DailyTraffic> =
        addDay(context, LocalDate.now().toEpochDay(), rx, tx)

    @Synchronized
    fun addDay(context: Context, today: Long, rx: Long, tx: Long): List<DailyTraffic> {
        if (rx < 0 || tx < 0 || today !in (LocalDate.now().toEpochDay() - 6)..LocalDate.now().toEpochDay()) return readWeek(context)
        val days = readWeek(context).toMutableList()
        val index = days.indexOfFirst { it.epochDay == today }
        if (index >= 0) {
            val day = days[index]
            days[index] = day.copy(rx = day.rx + rx, tx = day.tx + tx)
        } else {
            days.add(DailyTraffic(today, rx, tx))
        }
        val week = days.sortedBy { it.epochDay }.takeLast(7)
        write(context, week)
        return week
    }

    private fun write(context: Context, week: List<DailyTraffic>) {
        val days = JSONArray()
        week.forEach { day ->
            days.put(
                JSONObject()
                    .put("day", day.epochDay)
                    .put("rx", day.rx)
                    .put("tx", day.tx),
            )
        }
        val json = JSONObject().put("version", VERSION).put("days", days)
        AtomicSnapshot.write(cacheFile(context), json.toString())
    }

    private fun cacheFile(context: Context): File = File(context.filesDir, FILE_NAME)
}
