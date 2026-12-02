@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.yzewe.rynet.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.data.AutoSelect
import dev.yzewe.rynet.data.AutoState
import dev.yzewe.rynet.data.Candidate
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Sub
import dev.yzewe.rynet.data.Subs
import dev.yzewe.rynet.plural
import dev.yzewe.rynet.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun autoStatus(state: AutoState?, @Suppress("UNUSED_PARAMETER") now: Long, @Suppress("UNUSED_PARAMETER") live: Boolean, wlActive: Boolean = false): String? {
    if (wlActive) return tr("пауза (обход БС)", "paused (WL bypass)")
    val st = state ?: return null
    return when {
        st.running -> tr("подбор сервера…", "picking a server")
        st.at == 0L -> null
        st.total > 0 -> plural(st.total, "кандидат", "кандидата", "кандидатов", "candidate")
        else -> tr("активен", "active")
    }
}

@Composable
fun AutoCard(on: Boolean, servers: Int, status: String?, onPick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (on) c.secondaryContainer else c.card, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "autoCard")
    val content = if (on) c.onSecondaryContainer else c.onSurface
    val muted = if (on) content.copy(alpha = 0.72f) else c.onSurfaceVariant
    val src = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().pressSquish(src, 0.98f).clip(MaterialTheme.shapes.extraLarge).background(bg)
            .clickable(src, PressIndication, onClick = hapticOnClick(onClick = onPick)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShapeIcon(Glyph.Auto, MaterialShapes.Cookie9Sided, if (on) c.primary else c.primaryContainer, if (on) c.onPrimary else c.onPrimaryContainer)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tr("Автовыбор", "Auto select"), color = content, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1)
            Text(
                status?.takeIf { on } ?: (tr("все подписки", "all subscriptions") + if (servers > 0) " · " + plural(servers, "сервер", "сервера", "серверов", "server") else ""),
                color = muted,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        androidx.compose.animation.AnimatedVisibility(
            on,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), 0.6f),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), 0.6f)
        ) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                Icon(Glyph.Check, null, tint = c.onPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun AutoWhySheet(state: AutoState?, current: dev.yzewe.rynet.data.Selection?, onPick: (dev.yzewe.rynet.data.Selection) -> Unit, onCheck: () -> Unit, onSettings: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val wlState = rememberWhitelistState(ctx)
    val c = MaterialTheme.colorScheme
    val st = state ?: AutoState()
    val list = rememberLazyListState()
    AppSheet(
        title = tr("Почему этот сервер", "Why this server"),
        onDismiss = onDismiss,
        topDivider = list.canScrollBackward,
        bottomDivider = list.canScrollForward,
        animateHeight = true,
        footer = {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleIconButton(Glyph.Auto, tr("Настройки автовыбора", "Auto select settings"), onSettings, size = 56.dp, container = c.inner)
                PillButton(
                    if (st.running) tr("Проверка…", "Checking…") else tr("Проверить сейчас", "Check now"),
                    onCheck,
                    Modifier.weight(1f),
                    enabled = !st.running && !wlState.active,
                    accent = false,
                    container = c.inner,
                    contentColor = c.onSurface,
                    leading = {
                        if (st.running) {
                            LoadingIndicator(Modifier.size(20.dp), color = c.primary)
                        } else {
                            Icon(Glyph.Refresh, null, modifier = Modifier.size(20.dp))
                        }
                    }
                )
            }
        }
    ) {
        LazyColumn(state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(Segments.Gap)) {
            item(key = "net") { NetCard(st, wlActive = wlState.active) }
            if (st.candidates.isNotEmpty()) {
                item(key = "title") {
                    Header(tr("Кандидаты", "Candidates") + if (st.total > 0) tr(" · ${st.candidates.count { it.pool }} из ${st.total}", " · ${st.candidates.count { it.pool }} of ${st.total}") else "")
                }
                itemsIndexed(st.candidates, key = { _, it -> it.sub + "\u001f" + it.profile }) { i, x ->
                    CandidateRow(x, best = x.selection == (st.chosen ?: current), shape = Segments.shape(i, st.candidates.size)) { onPick(x.selection) }
                }
            }
        }
    }
}

@Composable
private fun NetCard(st: AutoState, wlActive: Boolean = false) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(c.card).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("Сеть", "Network") + st.network.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                color = c.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            when {
                wlActive -> Chip(tr("пауза (обход БС)", "paused (WL bypass)"), container = c.tertiaryContainer, content = c.onTertiaryContainer)
                st.at > 0 -> Chip(tr("по пингу", "by ping"), container = c.secondaryContainer, content = c.onSecondaryContainer)
            }
        }
        if (wlActive) {
            Spacer(Modifier.height(6.dp))
            Text(
                tr("Автовыбор по пингу временно на паузе, пока активен обход белых списков.", "Ping auto select is paused while whitelist bypass is active."),
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant
            )
        } else if (st.at == 0L) {
            Spacer(Modifier.height(6.dp))
            Text(tr("Проверка ещё не запускалась", "Not checked yet"), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        }
    }
}

@Composable
private fun CandidateRow(x: Candidate, best: Boolean, shape: androidx.compose.ui.graphics.Shape, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val off = !x.ok || !x.pool
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(shape).background(if (best) c.secondaryContainer else c.card).clickable(onClick = onClick)
            .alpha(if (off) 0.6f else 1f).padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlagIcon(x.flag, Modifier.size(width = 36.dp, height = 27.dp), MaterialTheme.shapes.small)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(x.name.ifBlank { x.profile }, style = MaterialTheme.typography.bodyLarge, color = if (best) c.onSecondaryContainer else c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (x.subTitle.isNotBlank()) {
                Text(
                    x.subTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        val badge = when {
            !x.ok -> tr("не отвечает", "not responding") to true
            else -> null
        }
        badge?.let { (t, bad) ->
            Spacer(Modifier.width(8.dp))
            Chip(t, container = if (bad) c.errorContainer else c.inner, content = if (bad) c.onErrorContainer else c.onSurfaceVariant)
        }
        if (x.ok) {
            Spacer(Modifier.width(10.dp))
            PingText(x.ms, MaterialTheme.typography.titleMediumEmphasized, short = true)
        }
    }
}

private val AUTO_INTERVALS = listOf(5, 15, 30, 0)
private val AUTO_MARGINS = listOf(30, 50, 100)

@Composable
internal fun AutoGroup(settings: Settings, onChange: (Settings) -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val wlState = rememberWhitelistState(ctx)
    var skipSheet by remember { mutableStateOf(false) }
    val subs by produceState(emptyList<Sub>()) { value = withContext(Dispatchers.IO) { Subs.list(ctx) } }
    val transports by produceState(emptyList<String>()) {
        value = withContext(Dispatchers.IO) {
            val have = AutoSelect.servers(ctx).flatMap { it.second }.map(AutoSelect::transport).toSet()
            AutoSelect.TRANSPORTS.filter { it in have }
        }
    }
    val existing by produceState<Map<String, Set<String>>?>(null) { value = withContext(Dispatchers.IO) { AutoSelect.servers(ctx).associate { (sub, list) -> sub.id to list.map { it.remarks }.toSet() } } }
    val skipped = settings.autoSkip.entries.sumOf { (sub, list) -> existing?.let { e -> list.count { it in e[sub].orEmpty() } } ?: list.size }
    val on = settings.autoFeature
    if (wlState.active) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(c.tertiaryContainer.copy(alpha = 0.45f))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Glyph.Shield, null, tint = c.onTertiaryContainer, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                tr(
                    "Автовыбор по пингу на паузе — активен обход белых списков",
                    "Ping auto select paused — whitelist bypass is active"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = c.onTertiaryContainer
            )
        }
    }
    Group(
        listOf(
            Item(Glyph.Auto, MaterialShapes.Cookie9Sided, tr("Автовыбор по пингу", "Ping auto select"), tr("Автоматически подбирает самый быстрый рабочий сервер", "Automatically picks the fastest working server"), on) {
                onChange(settings.copy(autoFeature = !on, autoSelect = !on))
            }
        )
    )
    Header(tr("Где искать", "Where to look"))
    if (subs.size > 1) {
        Pills {
            subs.forEach { sub ->
                val use = sub.id !in settings.autoSkipSubs
                ToggleChip(sub.title, use, enabled = on, small = true) {
                    onChange(settings.copy(autoSkipSubs = if (use) settings.autoSkipSubs + sub.id else settings.autoSkipSubs - sub.id))
                }
            }
        }
    }
    Group(
        listOf(
            Item(Glyph.Block, MaterialShapes.Pill, tr("Исключённые серверы", "Excluded servers"), if (skipped == 0) tr("Серверы, которые автовыбор не использует", "Servers auto select skips") else plural(skipped, "сервер", "сервера", "серверов", "server"), enabled = on) { skipSheet = true },
            Item(Glyph.Pin, MaterialShapes.Cookie7Sided, tr("Приоритет закреплённым", "Pinned priority"), tr("Закреплённые серверы проверяются в первую очередь", "Pinned servers are checked first"), settings.autoPins, enabled = on) {
                onChange(settings.copy(autoPins = !settings.autoPins))
            }
        )
    )
    ChoiceBlock(
        tr("Интервал проверки", "Check interval"),
        AUTO_INTERVALS,
        settings.autoInterval.takeIf { it in AUTO_INTERVALS } ?: 15,
        { if (it == 0) tr("Только при сбое", "On failure only") else tr("$it мин", "$it min") },
        enabled = on
    ) { onChange(settings.copy(autoInterval = it)) }
    ChoiceBlock(
        tr("Менять, если быстрее на", "Switch if faster by"),
        AUTO_MARGINS,
        settings.autoMargin.takeIf { it in AUTO_MARGINS } ?: 50,
        { tr("$it мс", "$it ms") },
        enabled = on
    ) { onChange(settings.copy(autoMargin = it)) }
    Group(
        listOf(
            Item(Glyph.Speed, MaterialShapes.Gem, tr("Учитывать скорость", "Count speed"), tr("При близком пинге выбирает более быстрый", "With similar ping, picks the faster one"), settings.autoSpeed, enabled = on) { onChange(settings.copy(autoSpeed = !settings.autoSpeed)) },
            Item(Glyph.Tower, MaterialShapes.Burst, tr("Экономить мобильный трафик", "Save mobile data"), tr("Реже проверять серверы в мобильной сети", "Check servers less often on mobile data"), settings.autoSaveData, enabled = on) { onChange(settings.copy(autoSaveData = !settings.autoSaveData)) },
            Item(Glyph.Bell, MaterialShapes.Cookie7Sided, tr("Сообщать о смене", "Notify on switch"), tr("Уведомление, когда автовыбор переключил сервер", "A notification when auto select switches the server"), settings.autoNotify, enabled = on) { onChange(settings.copy(autoNotify = !settings.autoNotify)) }
        )
    )
    val choice = transports + settings.autoTransports.filter { it !in transports }
    if (choice.size > 1 || settings.autoTransports.isNotEmpty()) {
        Header(tr("Предпочитать транспорт", "Prefer transport"))
        Pills {
            choice.forEach { t ->
                val picked = t in settings.autoTransports
                ToggleChip(t, picked, enabled = on, small = true) {
                    onChange(settings.copy(autoTransports = if (picked) settings.autoTransports - t else settings.autoTransports + t))
                }
            }
        }
    }
    if (skipSheet) AutoSkipSheet(settings, onChange) { skipSheet = false }
}

@Composable
private fun Pills(content: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) { content() }
}

@Composable
internal fun ToggleChip(text: String, on: Boolean, enabled: Boolean = true, small: Boolean = false, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (on) {
            c.secondaryContainer
        } else if (small) {
            c.card
        } else {
            c.inner
        },
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "chip"
    )
    val alpha by animateFloatAsState(if (enabled) 1f else 0.38f, Springs.effects(), label = "chipAlpha")
    val src = remember { MutableInteractionSource() }
    Row(
        Modifier.reflow().height(if (small) 32.dp else 40.dp).alpha(alpha).pressSquish(src, 0.95f).clip(if (small) RoundedCornerShape(12.dp) else MaterialTheme.shapes.medium).background(bg)
            .clickable(src, PressIndication, enabled = enabled, onClick = hapticOnClick(onClick = onClick)).padding(horizontal = if (small) 12.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            on,
            enter = expandHorizontally(Springs.spatial()) + scaleIn(Springs.bouncy(), 0.4f) + fadeIn(Springs.effects()),
            exit = shrinkHorizontally(Springs.spatial()) + scaleOut(targetScale = 0.4f) + fadeOut(Springs.effects())
        ) { Icon(Glyph.Check, null, tint = c.onSecondaryContainer, modifier = Modifier.padding(end = 6.dp).size(18.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (on) c.onSecondaryContainer else c.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun AutoSkipSheet(settings: Settings, onChange: (Settings) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val groups by produceState<List<Pair<Sub, List<Profile>>>?>(null) { value = withContext(Dispatchers.IO) { AutoSelect.servers(ctx) } }
    var current by remember { mutableStateOf(settings) }
    LaunchedEffect(groups) {
        groups?.let { g ->
            val spread = AutoSelect.withMembers(current, g)
            val names = g.associate { (sub, list) -> sub.id to list.flatMap { p -> listOf(p.remarks) + p.members.map { it.remarks } }.toSet() }
            val pruned = spread.copy(autoSkip = spread.autoSkip.mapNotNull { (sub, list) -> names[sub]?.let { n -> list.filter { it in n }.takeIf { it.isNotEmpty() }?.let { sub to it } } }.toMap())
            if (pruned != current) {
                current = pruned
                onChange(pruned)
            }
        }
    }
    val list = rememberLazyListState()
    var close by remember { mutableLongStateOf(0L) }
    AppSheet(
        title = tr("Исключённые серверы", "Excluded servers"),
        onDismiss = onDismiss,
        topDivider = list.canScrollBackward,
        dismissRequestId = close,
        fillMaxHeight = groups != null,
        animateHeight = true
    ) {
        val g = groups
        if (g == null) {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
            return@AppSheet
        }
        LazyColumn(state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(Segments.Gap)) {
            g.forEach { (sub, servers) ->
                val all = servers.isNotEmpty() && servers.all { it.remarks in current.autoSkipped(sub.id) }
                item(key = "h" + sub.id) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp).clip(MaterialTheme.shapes.large)
                            .clickable {
                                current = current.autoSkipAll(sub.id, servers.map { it.remarks }, !all)
                                onChange(current)
                            }
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            sub.title,
                            style = PageType.header,
                            color = c.primary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Checkbox(checked = all, onCheckedChange = null, modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
                itemsIndexed(servers, key = { _, p -> sub.id + "\u001f" + p.remarks }) { i, p ->
                    val skip = p.remarks in current.autoSkipped(sub.id)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(Segments.shape(i, servers.size)).background(c.card)
                            .clickable {
                                current = current.autoSkip(sub.id, p.remarks, !skip)
                                onChange(current)
                            }
                            .padding(start = 12.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlagIcon(p.flag, Modifier.size(width = 36.dp, height = 27.dp), MaterialTheme.shapes.small)
                        Spacer(Modifier.width(12.dp))
                        Text(p.name, style = MaterialTheme.typography.bodyLarge, color = c.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Checkbox(checked = skip, onCheckedChange = null, modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun HostsDialog(title: String, current: String, default: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(AutoSelect.hosts(current).joinToString("\n")) }
    val valid = AutoSelect.hosts(text).let { h -> h.isNotEmpty() && h.all { Regex("""^(https?://)?[\w.-]+\.[a-z]{2,}(/\S*)?$""", RegexOption.IGNORE_CASE).matches(it) } }
    AppSheet(
        title,
        onDismiss,
        imePadding = true,
        footer = {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(tr("По умолчанию", "Default"), { text = AutoSelect.hosts(default).joinToString("\n") }, Modifier.weight(1f), accent = false, padding = 12.dp)
                PillButton(tr("Сохранить", "Save"), { onSave(AutoSelect.hosts(text).joinToString(", ")) }, Modifier.weight(1f), enabled = valid, padding = 12.dp)
            }
        }
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
            TextField(
                value = text,
                onValueChange = { text = it },
                minLines = 3,
                isError = !valid,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                shape = MaterialTheme.shapes.large,
                colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth().remoteField(MaterialTheme.shapes.large)
            )
        }
    }
}
