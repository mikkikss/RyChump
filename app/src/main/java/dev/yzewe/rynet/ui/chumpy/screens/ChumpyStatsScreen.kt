package dev.yzewe.rynet.ui.chumpy.screens

import android.text.format.DateFormat
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yzewe.rynet.R
import dev.yzewe.rynet.data.Diag
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.chumpy.components.FlipTriangleTile
import dev.yzewe.rynet.ui.chumpy.components.FoldingGroup
import dev.yzewe.rynet.ui.chumpy.components.InfoChip
import dev.yzewe.rynet.ui.chumpy.components.LocalBarReservedHeight
import dev.yzewe.rynet.ui.chumpy.components.pressBounce
import dev.yzewe.rynet.ui.chumpy.components.rememberContentUnderBar
import dev.yzewe.rynet.ui.chumpy.components.rememberHapticPoke
import dev.yzewe.rynet.ui.chumpy.components.screenPadding
import dev.yzewe.rynet.ui.chumpy.data.DailyTraffic
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalPageOnStage
import dev.yzewe.rynet.ui.chumpy.wallpapers.ReportBarCoverage
import dev.yzewe.rynet.ui.chumpy.wallpapers.withSurfaceOpacity
import dev.yzewe.rynet.vpn.RynetService
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STATS_WINDOW_MILLIS = 15 * 60_000L
private const val BUCKET_MILLIS = 15_000L
private val LOG_CARD_HEIGHT = (20 * 20).dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChumpyStatsScreen(
    tunnelUp: Boolean,
    intervalSec: Int,
    onCycleInterval: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenDiag: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by ChumpyStatsCollector.snapshot.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    val contentUnderBar by remember {
        derivedStateOf { scroll.canScrollForward || scroll.canScrollBackward }
    }
    val groupsReachBar by rememberContentUnderBar(scroll)
    ReportBarCoverage(contentUnderBar, underlaid = groupsReachBar)

    val sinceTimeText = remember {
        val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .screenPadding()
            .verticalScroll(scroll)
            .padding(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 24.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    LocalBarReservedHeight.current,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val colors = MaterialTheme.colorScheme
            val headerTimestamp = state.samples.firstOrNull()?.atMillis ?: state.frozenAtMillis
            val timeFormatted = remember(headerTimestamp) {
                headerTimestamp?.let {
                    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
                    SimpleDateFormat(pattern, Locale.getDefault()).format(Date(it))
                } ?: sinceTimeText
            }
            InfoChip(
                value = tr("Статистика с $timeFormatted", "Stats since $timeFormatted"),
                icon = R.drawable.chumpy_ic_clock,
            )
            InfoChip(
                value = "${intervalSec}s",
                onClick = onCycleInterval,
            )
            InfoChip(
                value = tr("Скорость", "Speed test"),
                icon = R.drawable.chumpy_ic_speed_normal,
                onClick = onOpenSpeed,
            )
            state.recentLossPercent?.let { loss ->
                InfoChip(
                    value = tr("Потери ${loss.roundToInt()}%", "${loss.roundToInt()}% loss"),
                    icon = R.drawable.chumpy_ic_scan_delete,
                    container = colors.errorContainer.withSurfaceOpacity(),
                    content = colors.onErrorContainer,
                    animateValue = true,
                )
            }
            if (!tunnelUp && state.connectedMillis != null && state.connectedMillis!! > 0L) {
                InfoChip(value = formatDuration(state.connectedMillis!!))
            }
        }

        if (tunnelUp || state.sessionDownBytes > 0L || state.sessionUpBytes > 0L) {
            SessionTelemetryCard(
                snapshot = state,
                tunnelUp = tunnelUp,
            )
        }
        WeekChartCard(week = state.week)
        TrafficChartCard(
            samples = state.samples,
            liveDownBps = state.liveDownBps,
            liveUpBps = state.liveUpBps,
            tunnelUp = tunnelUp,
        )
        LossChartCard(buckets = state.buckets, tunnelUp = tunnelUp)

        var logsOpen by rememberSaveable { mutableStateOf(false) }
        var logsClearEpoch by remember { mutableIntStateOf(0) }
        val scope = rememberCoroutineScope()
        val onStage = LocalPageOnStage.current
        val coreLogs by produceState<String?>(initialValue = null, logsOpen, onStage, tunnelUp, logsClearEpoch) {
            if (!logsOpen || !onStage) {
                value = null
                return@produceState
            }
            while (true) {
                if (tunnelUp) {
                    withContext(Dispatchers.IO) { runCatching { RynetService.flushLog(context) } }
                }
                val lines = withContext(Dispatchers.IO) { Diag.tail(context).takeLast(120) }
                value = lines.takeIf { it.isNotEmpty() }?.joinToString("\n")
                delay(1500L)
            }
        }
        val clipboard = LocalClipboardManager.current
        FoldingGroup(
            expanded = logsOpen,
            headerRows = listOf {
                CoreLogsRow(
                    supporting = when {
                        !logsOpen -> tr("Нажмите, чтобы открыть логи", "Tap to view core logs")
                        coreLogs != null -> coreLogs?.lineSequence()?.lastOrNull().orEmpty()
                        else -> tr("Логи пока пусты", "No logs recorded yet")
                    },
                    expanded = logsOpen,
                    hasLogs = !coreLogs.isNullOrBlank(),
                    onToggle = { logsOpen = !logsOpen },
                    onCopy = {
                        scope.launch {
                            val text = coreLogs ?: withContext(Dispatchers.IO) {
                                if (tunnelUp) runCatching { RynetService.flushLog(context) }
                                Diag.tail(context).takeLast(120).takeIf { it.isNotEmpty() }?.joinToString("\n")
                            }
                            if (!text.isNullOrBlank()) {
                                clipboard.setText(AnnotatedString(text))
                                Toast.makeText(context, tr("Логи скопированы", "Logs copied"), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, tr("Логи пока пусты", "No logs recorded yet"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onClear = {
                        scope.launch {
                            withContext(Dispatchers.IO) { runCatching { Diag.clear(context) } }
                            logsClearEpoch++
                            Toast.makeText(context, tr("Логи очищены", "Logs cleared"), Toast.LENGTH_SHORT).show()
                        }
                    },
                    onOpenDiag = onOpenDiag,
                )
            },
            rows = listOf {
                CoreLogCard(logs = coreLogs)
            },
        )
    }
}

private fun formatDuration(millis: Long): String {
    val totalMinutes = millis / 60_000
    val hours = totalMinutes / 60
    val days = hours / 24
    return when {
        totalMinutes < 1 -> "${millis / 1000}s"
        hours < 1 -> "${totalMinutes}m"
        days < 1 -> "${hours}h"
        else -> "${days}d ${hours % 24}h"
    }
}

@Composable
private fun SessionTelemetryCard(
    snapshot: StatsSnapshot,
    tunnelUp: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainer.withSurfaceOpacity(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChartHeader(
                    icon = R.drawable.chumpy_ic_speed_normal,
                    title = if (tunnelUp) tr("Текущий сеанс", "Active session") else tr("Последний сеанс", "Last session"),
                )
                snapshot.connectedMillis?.takeIf { it > 0L }?.let { dur ->
                    Text(
                        text = formatDuration(dur),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryMetricTile(
                    label = tr("Скачано", "Downloaded"),
                    value = formatBytes(snapshot.sessionDownBytes),
                    sub = if (snapshot.peakDownBps > 0L) tr("Пик ${formatRate(snapshot.peakDownBps)}", "Peak ${formatRate(snapshot.peakDownBps)}") else null,
                    accent = colors.primary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = tr("Отдано", "Uploaded"),
                    value = formatBytes(snapshot.sessionUpBytes),
                    sub = if (snapshot.peakUpBps > 0L) tr("Пик ${formatRate(snapshot.peakUpBps)}", "Peak ${formatRate(snapshot.peakUpBps)}") else null,
                    accent = colors.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryMetricTile(
                    label = tr("Соединения", "Connections"),
                    value = "TCP ${snapshot.tcpActive} · UDP ${snapshot.udpActive}",
                    sub = null,
                    accent = colors.secondary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = tr("DNS-запросы", "DNS queries"),
                    value = snapshot.dnsQueries.toString(),
                    sub = null,
                    accent = colors.secondary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TelemetryMetricTile(
    label: String,
    value: String,
    sub: String?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerHigh.withSurfaceOpacity(),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (sub != null) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TrafficChartCard(
    samples: List<TrafficSample>,
    liveDownBps: Long,
    liveUpBps: Long,
    tunnelUp: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainer.withSurfaceOpacity(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChartHeader(
                icon = R.drawable.chumpy_ic_download,
                title = tr("Трафик", "Traffic"),
            )
            val current = samples.lastOrNull()
            val showDown = if (tunnelUp) liveDownBps else current?.downBps
            val showUp = if (tunnelUp) liveUpBps else current?.upBps
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendSwatch(
                    color = colors.primary,
                    label = tr("Входящий", "Download"),
                    value = showDown?.let(::formatRate),
                )
                LegendSwatch(
                    color = colors.tertiary,
                    label = tr("Исходящий", "Upload"),
                    value = showUp?.let(::formatRate),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (samples.size < 2) {
                    ChartPlaceholder(tunnelUp = tunnelUp)
                } else {
                    TrafficChart(samples = samples)
                }
            }
            val peak = maxOf(
                samples.maxOfOrNull { it.downBps } ?: 0L,
                samples.maxOfOrNull { it.upBps } ?: 0L,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = tr("Последние 15 минут", "Last 15 minutes"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = tr("Пик ${formatRate(peak)}", "Peak ${formatRate(peak)}"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TrafficChart(samples: List<TrafficSample>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val grid = colors.outlineVariant.copy(alpha = 0.45f)
    val minuteGrid = colors.outlineVariant.copy(alpha = 0.22f)
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val chartW = size.width
                val chartH = size.height
                val xMax = samples.last().atMillis + BUCKET_MILLIS / 2
                val xMin = xMax - STATS_WINDOW_MILLIS
                val span = (xMax - xMin).coerceAtLeast(1L)
                val maxRate = maxOf(samples.maxOf { it.downBps }, samples.maxOf { it.upBps })
                val scale = niceCeil(maxRate * 1.15).coerceAtLeast(1.0)
                fun x(at: Long) = chartW * (at + BUCKET_MILLIS / 2 - xMin) / span
                fun y(rate: Long) = (chartH * (1.0 - rate / scale)).toFloat()

                val gridStepMillis = 5 * 60_000L
                val firstGrid = (xMin / gridStepMillis + 1) * gridStepMillis
                val verticalGrid = (firstGrid..xMax step gridStepMillis).map(::x)
                val downPoints = samples.map { Offset(x(it.atMillis), y(it.downBps)) }
                val upPoints = samples.map { Offset(x(it.atMillis), y(it.upBps)) }
                val downLine = Path().apply { smoothThrough(downPoints) }
                val upLine = Path().apply { smoothThrough(upPoints) }
                val fill = Path().apply {
                    addPath(downLine)
                    lineTo(downPoints.last().x, chartH)
                    lineTo(downPoints.first().x, chartH)
                    close()
                }
                val fillBrush = Brush.verticalGradient(
                    0f to colors.primary.copy(alpha = 0.28f),
                    1f to colors.primary.copy(alpha = 0.04f),
                )
                val gridWidth = 1.dp.toPx()
                val lineStroke = Stroke(width = 2.dp.toPx())

                onDrawBehind {
                    for (i in 0..2) {
                        val gy = chartH * i / 2f
                        drawLine(grid, Offset(0f, gy), Offset(chartW, gy), strokeWidth = gridWidth)
                    }
                    for (mx in verticalGrid) {
                        drawLine(minuteGrid, Offset(mx, 0f), Offset(mx, chartH), strokeWidth = gridWidth)
                    }
                    drawPath(fill, fillBrush)
                    drawPath(downLine, colors.primary, style = lineStroke)
                    drawPath(upLine, colors.tertiary, style = lineStroke)
                }
            },
    )
}

@Composable
private fun LossChartCard(buckets: List<LossBucket>, tunnelUp: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainer.withSurfaceOpacity(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val loss = lossPercent(buckets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChartHeader(
                    icon = R.drawable.chumpy_ic_scan_delete,
                    title = tr("Потери пакетов", "Packet loss"),
                )
                Text(
                    text = if (buckets.isEmpty()) "..." else "${loss.roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (loss > 0f) colors.error else colors.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (buckets.isEmpty()) {
                    ChartPlaceholder(tunnelUp = tunnelUp)
                } else {
                    LossChart(buckets = buckets)
                }
            }
            Text(
                text = tr("Замер каждые 15 с", "Sampled every 15s"),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LossChart(buckets: List<LossBucket>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val baseline = colors.outlineVariant.copy(alpha = 0.6f)
    val tick = colors.onSurfaceVariant.copy(alpha = 0.35f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val chartW = size.width
        val chartH = size.height
        val xMax = buckets.last().atMillis + BUCKET_MILLIS / 2
        val xMin = xMax - STATS_WINDOW_MILLIS
        val span = (xMax - xMin).coerceAtLeast(1L)

        drawLine(baseline, Offset(0f, chartH - 1), Offset(chartW, chartH - 1), strokeWidth = 1.dp.toPx())
        val slot = chartW * BUCKET_MILLIS / STATS_WINDOW_MILLIS
        val barWidth = (slot * 0.55f).coerceAtLeast(3.dp.toPx())
        val corner = CornerRadius(barWidth / 2)
        buckets.forEach { bucket ->
            val cx = chartW * (bucket.atMillis + BUCKET_MILLIS / 2 - xMin) / span
            val px = (cx - barWidth / 2).coerceIn(0f, (chartW - barWidth).coerceAtLeast(0f))
            if (bucket.lost > 0) {
                val fraction = bucket.lost.toFloat() / bucket.sent.coerceAtLeast(1)
                val height = maxOf(4.dp.toPx(), (chartH - 2.dp.toPx()) * fraction)
                drawRoundRect(
                    color = colors.error,
                    topLeft = Offset(px, chartH - 1f - height),
                    size = Size(barWidth, height),
                    cornerRadius = corner,
                )
            } else {
                drawRoundRect(
                    color = tick,
                    topLeft = Offset(px, chartH - 5.dp.toPx()),
                    size = Size(barWidth, 4.dp.toPx()),
                    cornerRadius = corner,
                )
            }
        }
    }
}

@Composable
private fun WeekChartCard(week: List<DailyTraffic>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainer.withSurfaceOpacity(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChartHeader(
                    icon = R.drawable.chumpy_ic_stats,
                    title = tr("Эта неделя", "This week"),
                )
                val total = week.sumOf { it.rx + it.tx }
                if (total > 0) {
                    Text(
                        text = tr("Всего ${formatBytes(total)}", "Total ${formatBytes(total)}"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            val today = remember(week) { LocalDate.now() }
            val days = remember(week, today) {
                (6 downTo 0).map { offset ->
                    val day = today.minusDays(offset.toLong())
                    val bucket = week.firstOrNull { it.epochDay == day.toEpochDay() }
                    DayTraffic(day, bucket?.rx ?: 0L, bucket?.tx ?: 0L)
                }
            }
            if (days.all { it.rx + it.tx == 0L }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("Нет данных", "No data"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
                val maxTotal = days.maxOf { it.rx + it.tx }.coerceAtLeast(1L)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    days.forEach { day ->
                        DayColumn(
                            rx = day.rx,
                            tx = day.tx,
                            maxTotal = maxTotal,
                            label = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private data class DayTraffic(val date: LocalDate, val rx: Long, val tx: Long)

@Composable
private fun RowScope.DayColumn(
    rx: Long,
    tx: Long,
    maxTotal: Long,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(0.58f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                if (tx > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp * (tx.toFloat() / maxTotal))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(colors.tertiary),
                    )
                }
                if (rx > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp * (rx.toFloat() / maxTotal))
                            .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(colors.primary),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChartHeader(@DrawableRes icon: Int, title: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun LegendSwatch(color: Color, label: String, value: String?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        value?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ChartPlaceholder(tunnelUp: Boolean) {
    Text(
        text = if (tunnelUp) tr("Сбор данных…", "Collecting data…") else tr("Нет данных", "No data"),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun lossPercent(buckets: List<LossBucket>): Float {
    val sent = buckets.sumOf { it.sent }
    if (sent == 0) return 0f
    return buckets.sumOf { it.lost } * 100f / sent
}

private fun niceCeil(value: Double): Double {
    if (value <= 0.0) return 1.0
    val exponent = kotlin.math.floor(ln(value) / ln(10.0)).toInt()
    val fraction = value / 10.0.pow(exponent)
    val nice = when {
        fraction <= 1.0 -> 1.0
        fraction <= 2.0 -> 2.0
        fraction <= 5.0 -> 5.0
        else -> 10.0
    }
    return nice * 10.0.pow(exponent)
}

private fun formatBytes(bytes: Long): String {
    val value = bytes.toDouble()
    return when {
        bytes >= 999_999_999 -> trimDecimal(value / 1e9) + " GB"
        bytes >= 999_999 -> trimDecimal(value / 1e6) + " MB"
        bytes >= 999 -> trimDecimal(value / 1e3) + " KB"
        else -> "$bytes B"
    }
}

private fun trimDecimal(value: Double): String = if (value < 10.0) {
    String.format(Locale.getDefault(), "%.1f", value)
} else {
    ceil(value).toInt().toString()
}

internal fun formatRate(bytesPerSec: Long): String = formatBytes(bytesPerSec) + "/s"

private fun Path.smoothThrough(points: List<Offset>) {
    if (points.isEmpty()) return
    moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        val previous = points[i - 1]
        val current = points[i]
        val midX = (previous.x + current.x) / 2f
        cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CoreLogsRow(
    supporting: String,
    expanded: Boolean,
    hasLogs: Boolean,
    onToggle: () -> Unit,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onOpenDiag: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    var copyTaps by remember { mutableIntStateOf(0) }
    val copySource = remember { MutableInteractionSource() }
    val copyPressed by copySource.collectIsPressedAsState()
    var clearTaps by remember { mutableIntStateOf(0) }
    val clearSource = remember { MutableInteractionSource() }
    val clearPressed by clearSource.collectIsPressedAsState()
    val diagSource = remember { MutableInteractionSource() }
    val diagPressed by diagSource.collectIsPressedAsState()
    var diagTaps by remember { mutableIntStateOf(0) }
    val resting = colors.secondaryContainer
    val copyContainer by animateColorAsState(
        targetValue = if (copyPressed) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "copy tile container",
    )
    val clearContainer by animateColorAsState(
        targetValue = if (clearPressed) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "clear tile container",
    )
    val diagContainer by animateColorAsState(
        targetValue = if (diagPressed) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "diag tile container",
    )
    val copyLabel = tr("Скопировать логи", "Copy logs")
    val clearLabel = tr("Очистить логи", "Clear logs")
    val diagLabel = tr("Диагностика", "Diagnostics")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                poke()
                taps++
                onToggle()
            }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = tr("Логи ядра", "Core logs"),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val tileShape = RoundedCornerShape(16.dp)
        if (hasLogs) {
            Surface(
                shape = tileShape,
                color = clearContainer,
                contentColor = colors.onSecondaryContainer,
                modifier = Modifier
                    .size(44.dp)
                    .pressBounce(clearPressed, clearTaps)
                    .clip(tileShape)
                    .combinedClickable(
                        interactionSource = clearSource,
                        indication = LocalIndication.current,
                        role = Role.Button,
                    ) {
                        poke()
                        clearTaps++
                        onClear()
                    }
                    .semantics { contentDescription = clearLabel },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.chumpy_ic_delete),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        Surface(
            shape = tileShape,
            color = diagContainer,
            contentColor = colors.onSecondaryContainer,
            modifier = Modifier
                .size(44.dp)
                .pressBounce(diagPressed, diagTaps)
                .clip(tileShape)
                .combinedClickable(
                    interactionSource = diagSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                ) {
                    poke()
                    diagTaps++
                    onOpenDiag()
                }
                .semantics { contentDescription = diagLabel },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.chumpy_ic_tune),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Surface(
            shape = tileShape,
            color = copyContainer,
            contentColor = colors.onSecondaryContainer,
            modifier = Modifier
                .size(44.dp)
                .pressBounce(copyPressed, copyTaps)
                .clip(tileShape)
                .combinedClickable(
                    interactionSource = copySource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                ) {
                    poke()
                    copyTaps++
                    onCopy()
                }
                .semantics { contentDescription = copyLabel },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.chumpy_ic_content_copy),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Box(modifier = Modifier.pressBounce(pressed, taps)) {
            FlipTriangleTile(pressed = pressed, expanded = expanded)
        }
    }
}

@Composable
private fun CoreLogCard(logs: String?) {
    val colors = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()
    val maxHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() * 0.55f }
    val annotated = remember(logs, colors) {
        buildAnnotatedString {
            logs?.lineSequence()?.forEachIndexed { index, line ->
                if (index > 0) append('\n')
                when {
                    line.contains(" E ") || line.startsWith("E/") || line.contains("ERROR", ignoreCase = true) -> withStyle(
                        SpanStyle(color = colors.error),
                    ) { append(line) }
                    line.contains(" W ") || line.startsWith("W/") || line.contains("WARN", ignoreCase = true) -> withStyle(
                        SpanStyle(color = colors.tertiary),
                    ) { append(line) }
                    else -> append(line)
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .heightIn(max = maxHeight)
            .height(LOG_CARD_HEIGHT)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (logs.isNullOrBlank()) {
            Text(
                text = tr("Логи пока пусты", "No logs recorded yet"),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = colors.onSurfaceVariant,
                modifier = Modifier.align(Alignment.TopStart),
            )
        } else {
            Text(
                text = annotated,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.15f,
                ),
                modifier = Modifier
                    .horizontalScroll(horizontalScrollState)
                    .align(Alignment.TopStart),
            )
        }
    }
    LaunchedEffect(scrollState) {
        var previousMax = scrollState.maxValue
        snapshotFlow { scrollState.maxValue }.collect { maximum ->
            val followTail = scrollState.value >= previousMax
            previousMax = maximum
            if (followTail) scrollState.scrollTo(maximum)
        }
    }
}
