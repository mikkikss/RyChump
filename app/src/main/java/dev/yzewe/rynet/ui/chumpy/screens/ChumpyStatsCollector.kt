package dev.yzewe.rynet.ui.chumpy.screens

import android.content.Context
import dev.yzewe.rynet.data.CoreStats
import dev.yzewe.rynet.ui.chumpy.data.DailyTraffic
import dev.yzewe.rynet.ui.chumpy.data.DailyTrafficStore
import dev.yzewe.rynet.vpn.RynetService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

data class TrafficSample(
    val atMillis: Long,
    val downBps: Long,
    val upBps: Long,
)

data class LossBucket(
    val atMillis: Long,
    val sent: Int,
    val lost: Int,
)

data class StatsSnapshot(
    val week: List<DailyTraffic> = emptyList(),
    val samples: List<TrafficSample> = emptyList(),
    val buckets: List<LossBucket> = emptyList(),
    val frozenAtMillis: Long? = null,
    val connectedMillis: Long? = null,
    val recentLossPercent: Float? = null,
    val liveDownBps: Long = 0L,
    val liveUpBps: Long = 0L,
    val coreRunning: Boolean = false,
)

object ChumpyStatsCollector {
    private const val WINDOW_MS = 15 * 60_000L
    private const val BUCKET_MS = 15_000L
    private const val LOSS_ALERT_WINDOW_MS = 2 * 60_000L
    private const val MAX_SAMPLES = 900

    private val state = MutableStateFlow(StatsSnapshot())
    val snapshot: StateFlow<StatsSnapshot> = state.asStateFlow()

    suspend fun runLoop(
        context: Context,
        vpnUp: () -> Boolean,
        intervalSec: () -> Int,
    ) {
        val app = context.applicationContext
        var week = withContext(Dispatchers.IO) { DailyTrafficStore.readWeek(app) }
        state.value = state.value.copy(week = week)

        var reader: CoreStats? = null
        var prevGeneration = -1L
        var prevDown = 0L
        var prevUp = 0L
        var prevTimeMs = 0L
        var sessionStartMs = 0L

        var bucketStartMs = 0L
        var bucketConns = 0L
        var bucketFail = 0L
        var prevConns = 0L
        var prevFail = 0L
        var prevErrors = 0L

        while (coroutineContext.isActive) {
            val isUp = vpnUp()
            val stepMs = intervalSec().coerceIn(1, 5) * 1000L
            if (!isUp) {
                if (prevTimeMs != 0L || state.value.buckets.isNotEmpty() || state.value.recentLossPercent != null) {
                    val now = System.currentTimeMillis()
                    state.value = state.value.copy(
                        buckets = emptyList(),
                        recentLossPercent = null,
                        frozenAtMillis = if (prevTimeMs != 0L) now else state.value.frozenAtMillis,
                        connectedMillis = if (sessionStartMs > 0L) (now - sessionStartMs).coerceAtLeast(0L) else state.value.connectedMillis,
                        liveDownBps = 0L,
                        liveUpBps = 0L,
                        coreRunning = false,
                    )
                }
                prevTimeMs = 0L
                prevGeneration = -1L
                bucketStartMs = 0L
                bucketConns = 0L
                bucketFail = 0L
                delay(stepMs)
                continue
            }

            if (reader == null) {
                reader = withContext(Dispatchers.IO) { CoreStats.open(app) }
            }
            withContext(Dispatchers.IO) { runCatching { RynetService.probe(app) } }
            val snap = withContext(Dispatchers.IO) { reader?.read() }
            val now = System.currentTimeMillis()

            if (snap != null && snap.generation != 0L) {
                if (snap.generation != prevGeneration || prevTimeMs == 0L) {
                    prevGeneration = snap.generation
                    prevDown = snap.down
                    prevUp = snap.up
                    prevConns = snap.proxyConns
                    prevFail = snap.proxyFail
                    prevErrors = snap.errors.sum()
                    prevTimeMs = now
                    sessionStartMs = if (snap.started > 0L) snap.started else now
                    bucketStartMs = now
                    bucketConns = 0L
                    bucketFail = 0L
                    state.value = state.value.copy(
                        buckets = emptyList(),
                        recentLossPercent = null,
                        frozenAtMillis = null,
                        connectedMillis = null,
                        coreRunning = true,
                    )
                } else {
                    val dtMs = (now - prevTimeMs).coerceAtLeast(250L)
                    val dDown = (snap.down - prevDown).coerceAtLeast(0L)
                    val dUp = (snap.up - prevUp).coerceAtLeast(0L)
                    val downBps = dDown * 1000L / dtMs
                    val upBps = dUp * 1000L / dtMs

                    val dConns = (snap.proxyConns - prevConns).coerceAtLeast(0L)
                    val dFail = (snap.proxyFail - prevFail).coerceAtLeast(0L)
                    val lostNow = dFail
                    val sentNow = dConns + dFail

                    prevDown = snap.down
                    prevUp = snap.up
                    prevConns = snap.proxyConns
                    prevFail = snap.proxyFail
                    prevErrors = snap.errors.sum()
                    prevTimeMs = now

                    if (dDown > 0L || dUp > 0L) {
                        week = withContext(Dispatchers.IO) {
                            DailyTrafficStore.addToday(app, rx = dDown, tx = dUp)
                        }
                    }

                    val cutoff = now - WINDOW_MS
                    val nextSamples = (state.value.samples + TrafficSample(now, downBps, upBps))
                        .filter { it.atMillis >= cutoff }
                        .takeLast(MAX_SAMPLES)

                    if (sentNow > 0L) {
                        bucketConns += sentNow
                        bucketFail += lostNow
                    }
                    var nextBuckets = state.value.buckets.filter { it.atMillis >= cutoff }
                    if (now - bucketStartMs >= BUCKET_MS) {
                        if (bucketConns > 0L) {
                            val midpoint = bucketStartMs + (now - bucketStartMs) / 2L
                            val sCount = bucketConns.toInt().coerceAtLeast(1)
                            val lCount = bucketFail.toInt().coerceIn(0, sCount)
                            nextBuckets = (nextBuckets + LossBucket(midpoint, sCount, lCount))
                                .filter { it.atMillis >= cutoff }
                        }
                        bucketStartMs = now
                        bucketConns = 0L
                        bucketFail = 0L
                    }

                    val recentCutoff = now - LOSS_ALERT_WINDOW_MS
                    val recent = nextBuckets.filter { it.atMillis >= recentCutoff }
                    val recentSent = recent.sumOf { it.sent }
                    val recentLost = recent.sumOf { it.lost }
                    val alertPercent = if (recentSent >= 10) {
                        val pct = recentLost * 100f / recentSent
                        pct.takeIf { it >= 15f }
                    } else null

                    state.value = StatsSnapshot(
                        week = week,
                        samples = nextSamples,
                        buckets = nextBuckets,
                        frozenAtMillis = null,
                        connectedMillis = (now - sessionStartMs).coerceAtLeast(0L),
                        recentLossPercent = alertPercent,
                        liveDownBps = downBps,
                        liveUpBps = upBps,
                        coreRunning = true,
                    )
                }
            }
            delay(stepMs)
        }
    }
}
