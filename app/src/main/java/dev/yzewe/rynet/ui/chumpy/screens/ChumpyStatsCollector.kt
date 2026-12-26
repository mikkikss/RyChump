package dev.yzewe.rynet.ui.chumpy.screens

import android.content.Context
import dev.yzewe.rynet.data.CoreStats
import dev.yzewe.rynet.ui.chumpy.data.DailyTraffic
import dev.yzewe.rynet.ui.chumpy.data.DailyTrafficStore
import java.time.LocalDate
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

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
    val sessionDownBytes: Long = 0L,
    val sessionUpBytes: Long = 0L,
    val peakDownBps: Long = 0L,
    val peakUpBps: Long = 0L,
    val tcpActive: Long = 0L,
    val udpActive: Long = 0L,
    val dnsQueries: Long = 0L,
    val coreRunning: Boolean = false,
)

object ChumpyStatsCollector {
    private const val WINDOW_MS = 15 * 60_000L
    private const val BUCKET_MS = 15_000L
    private const val TRAFFIC_FLUSH_MS = 15_000L
    private const val LOSS_ALERT_WINDOW_MS = 2 * 60_000L
    private const val MAX_SAMPLES = 900

    private val state = MutableStateFlow(StatsSnapshot())
    val snapshot: StateFlow<StatsSnapshot> = state.asStateFlow()

    // Persisted across lifecycle pause/resume so background VPN traffic and session peaks are preserved.
    private var prevGeneration = -1L
    private var prevDown = 0L
    private var prevUp = 0L
    private var prevTimeMs = 0L
    private var sessionStartMs = 0L
    private var peakDown = 0L
    private var peakUp = 0L
    private var bucketStartMs = 0L
    private var bucketConns = 0L
    private var bucketFail = 0L
    private var prevConns = 0L
    private var prevFail = 0L

    internal fun mergeDayTraffic(
        week: List<DailyTraffic>,
        epochDay: Long,
        addRx: Long,
        addTx: Long,
    ): List<DailyTraffic> {
        if (addRx <= 0L && addTx <= 0L) return week
        val out = week.toMutableList()
        val idx = out.indexOfFirst { it.epochDay == epochDay }
        if (idx >= 0) {
            val existing = out[idx]
            out[idx] = existing.copy(rx = existing.rx + addRx, tx = existing.tx + addTx)
        } else {
            out.add(DailyTraffic(epochDay, addRx, addTx))
        }
        return out.sortedBy { it.epochDay }.takeLast(7)
    }

    suspend fun runLoop(
        context: Context,
        vpnUp: () -> Boolean,
        intervalSec: () -> Int,
    ) {
        val app = context.applicationContext
        var week = withContext(Dispatchers.IO) { DailyTrafficStore.readWeek(app) }
        state.value = state.value.copy(week = week)

        var reader: CoreStats? = null
        var pendingRx = 0L
        var pendingTx = 0L
        var lastFlushMs = System.currentTimeMillis()

        suspend fun flushPending(nowMs: Long) {
            if (pendingRx <= 0L && pendingTx <= 0L) return
            val rx = pendingRx
            val tx = pendingTx
            pendingRx = 0L
            pendingTx = 0L
            lastFlushMs = nowMs
            week = withContext(Dispatchers.IO) { DailyTrafficStore.addToday(app, rx = rx, tx = tx) }
        }

        try {
            while (coroutineContext.isActive) {
                val isUp = vpnUp()
                val stepMs = intervalSec().coerceIn(1, 5) * 1000L
                if (!isUp) {
                    val now = System.currentTimeMillis()
                    flushPending(now)
                    if (prevTimeMs != 0L || state.value.buckets.isNotEmpty() || state.value.recentLossPercent != null || state.value.coreRunning) {
                        state.value = state.value.copy(
                            week = week,
                            buckets = emptyList(),
                            recentLossPercent = null,
                            frozenAtMillis = if (prevTimeMs != 0L) now else state.value.frozenAtMillis,
                            connectedMillis = if (sessionStartMs > 0L) (now - sessionStartMs).coerceAtLeast(0L) else state.value.connectedMillis,
                            liveDownBps = 0L,
                            liveUpBps = 0L,
                            tcpActive = 0L,
                            udpActive = 0L,
                            coreRunning = false,
                        )
                    }
                    reader = null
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
                var snap = withContext(Dispatchers.IO) { reader?.read() }
                if (snap == null) {
                    reader = withContext(Dispatchers.IO) { CoreStats.open(app) }
                    snap = withContext(Dispatchers.IO) { reader?.read() }
                }
                val now = System.currentTimeMillis()

                if (snap != null && snap.generation != 0L) {
                    if (snap.generation != prevGeneration || prevTimeMs == 0L) {
                        val initialRx = if (snap.generation != prevGeneration) snap.down.coerceAtLeast(0L) else 0L
                        val initialTx = if (snap.generation != prevGeneration) snap.up.coerceAtLeast(0L) else 0L
                        if (initialRx > 0L || initialTx > 0L) {
                            pendingRx += initialRx
                            pendingTx += initialTx
                            week = mergeDayTraffic(week, LocalDate.now().toEpochDay(), initialRx, initialTx)
                        }
                        prevGeneration = snap.generation
                        prevDown = snap.down
                        prevUp = snap.up
                        prevConns = snap.proxyConns
                        prevFail = snap.proxyFail
                        prevTimeMs = now
                        sessionStartMs = if (snap.started > 0L) snap.started else now
                        peakDown = 0L
                        peakUp = 0L
                        bucketStartMs = now
                        bucketConns = 0L
                        bucketFail = 0L
                        state.value = state.value.copy(
                            week = week,
                            buckets = emptyList(),
                            recentLossPercent = null,
                            frozenAtMillis = null,
                            connectedMillis = (now - sessionStartMs).coerceAtLeast(0L),
                            sessionDownBytes = snap.down,
                            sessionUpBytes = snap.up,
                            peakDownBps = 0L,
                            peakUpBps = 0L,
                            tcpActive = snap.tcpActive,
                            udpActive = snap.udpActive,
                            dnsQueries = snap.dns,
                            coreRunning = true,
                        )
                    } else {
                        val dtMs = (now - prevTimeMs).coerceAtLeast(250L)
                        val dDown = (snap.down - prevDown).coerceAtLeast(0L)
                        val dUp = (snap.up - prevUp).coerceAtLeast(0L)
                        val downBps = dDown * 1000L / dtMs
                        val upBps = dUp * 1000L / dtMs
                        // Only treat short live sampling intervals as peak rate (ignore multi-minute background resume spikes)
                        if (dtMs <= 10_000L) {
                            if (downBps > peakDown) peakDown = downBps
                            if (upBps > peakUp) peakUp = upBps
                        }

                        val dConns = (snap.proxyConns - prevConns).coerceAtLeast(0L)
                        val dFail = (snap.proxyFail - prevFail).coerceAtLeast(0L)
                        val lostNow = dFail
                        val sentNow = dConns + dFail

                        prevDown = snap.down
                        prevUp = snap.up
                        prevConns = snap.proxyConns
                        prevFail = snap.proxyFail
                        prevTimeMs = now

                        if (dDown > 0L || dUp > 0L) {
                            pendingRx += dDown
                            pendingTx += dUp
                            week = mergeDayTraffic(week, LocalDate.now().toEpochDay(), dDown, dUp)
                            if (now - lastFlushMs >= TRAFFIC_FLUSH_MS) {
                                flushPending(now)
                            }
                        }

                        val cutoff = now - WINDOW_MS
                        val nextSamples = if (dtMs <= 10_000L) {
                            (state.value.samples + TrafficSample(now, downBps, upBps))
                                .filter { it.atMillis >= cutoff }
                                .takeLast(MAX_SAMPLES)
                        } else {
                            state.value.samples.filter { it.atMillis >= cutoff }
                        }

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
                            liveDownBps = if (dtMs <= 10_000L) downBps else 0L,
                            liveUpBps = if (dtMs <= 10_000L) upBps else 0L,
                            sessionDownBytes = snap.down,
                            sessionUpBytes = snap.up,
                            peakDownBps = peakDown,
                            peakUpBps = peakUp,
                            tcpActive = snap.tcpActive,
                            udpActive = snap.udpActive,
                            dnsQueries = snap.dns,
                            coreRunning = true,
                        )
                    }
                }
                delay(stepMs)
            }
        } finally {
            if (pendingRx > 0L || pendingTx > 0L) {
                withContext(NonCancellable + Dispatchers.IO) {
                    DailyTrafficStore.addToday(app, rx = pendingRx, tx = pendingTx)
                }
            }
        }
    }
}
