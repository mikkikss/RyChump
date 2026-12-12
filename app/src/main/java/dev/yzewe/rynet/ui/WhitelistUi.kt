@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.yzewe.rynet.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.yzewe.rynet.data.AutoSelect
import dev.yzewe.rynet.data.NetMode
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.RuleKind
import dev.yzewe.rynet.data.Selection
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Sub
import dev.yzewe.rynet.data.Subs
import dev.yzewe.rynet.data.WhitelistBypass
import dev.yzewe.rynet.data.WhitelistBypassMode
import dev.yzewe.rynet.data.WhitelistState
import dev.yzewe.rynet.data.byRemarks
import dev.yzewe.rynet.plural
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.vpn.RynetService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val WL_INTERVALS = listOf(2, 5, 10, 15, 30)

@Composable
internal fun rememberWhitelistState(ctx: Context): WhitelistState {
    var st by remember { mutableStateOf(WhitelistBypass.load(ctx)) }
    DisposableEffect(ctx) {
        st = WhitelistBypass.load(ctx)
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                st = WhitelistBypass.load(context)
            }
        }
        runCatching {
            ContextCompat.registerReceiver(ctx, r, IntentFilter(WhitelistBypass.ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        onDispose { runCatching { ctx.unregisterReceiver(r) } }
    }
    return st
}

@Composable
internal fun WhitelistGroup(
    settings: Settings,
    onChange: (Settings) -> Unit,
    onOpenRules: () -> Unit
) {
    val ctx = LocalContext.current
    val wlState = rememberWhitelistState(ctx)
    val groups by produceState<List<Pair<Sub, List<Profile>>>?>(null) {
        value = withContext(Dispatchers.IO) { AutoSelect.servers(ctx) }
    }

    var pickWlServer by rememberSaveable { mutableStateOf(false) }
    var pickChainServer by rememberSaveable { mutableStateOf(false) }
    var pickRules by rememberSaveable { mutableStateOf(false) }
    var hostsDialog by rememberSaveable { mutableStateOf<Boolean?>(null) }

    fun findLabel(sel: Selection?): Pair<Profile, Sub>? {
        sel ?: return null
        val g = groups ?: return null
        val (sub, list) = g.firstOrNull { it.first.id == sel.sub } ?: return null
        val p = list.byRemarks(sel.profile) ?: return null
        return p to sub
    }

    val wlSels = settings.wlServerList()
    val activeWlSel = wlState.activeServer ?: wlSels.firstOrNull()
    val wlFound = findLabel(activeWlSel)
    val chainSel = settings.wlChainServer()
    val chainFound = findLabel(chainSel)

    val wlServersSummary = when {
        wlSels.isEmpty() -> tr(
            "Не выбраны — выберите один или несколько серверов",
            "Not selected — pick one or more servers"
        )

        wlSels.size == 1 -> {
            val s = wlSels[0]
            findLabel(s)?.let { (p, sub) -> "${p.flag} ${p.name}".trim() + " · ${sub.title}" } ?: s.profile
        }

        else -> {
            val names = wlSels.map { s -> findLabel(s)?.first?.let { p -> "${p.flag} ${p.name}".trim() } ?: s.profile }
            val preview = names.take(3).joinToString(", ") + if (names.size > 3) " +${names.size - 3}" else ""
            tr("Выбрано: ${wlSels.size} · автовыбор лучшего", "Selected: ${wlSels.size} · auto best") + "\n" + preview
        }
    }

    WhitelistStatusCard(
        settings = settings,
        state = wlState,
        wlLabel = wlFound?.let { (p, sub) -> "${p.flag} ${p.name}".trim() + " · ${sub.title}" } ?: activeWlSel?.profile,
        chainLabel = chainFound?.let { (p, sub) -> "${p.flag} ${p.name}".trim() + " · ${sub.title}" } ?: chainSel?.profile,
        savedLabel = wlState.savedServer?.let { s -> findLabel(s)?.let { (p, _) -> "${p.flag} ${p.name}".trim() } ?: s.profile },
        showCheck = settings.wlMode == WhitelistBypassMode.Auto || wlSels.size > 1,
        onCheckNow = { RynetService.wlCheck(ctx) }
    )

    Spacer(Modifier.height(12.dp))

    Group(
        listOf(
            Item(
                Glyph.Shield,
                MaterialShapes.Cookie7Sided,
                tr("Обход белых списков", "Whitelist bypass"),
                tr(
                    "Работает независимо от автовыбора по пингу",
                    "Works independently of ping auto select"
                ),
                settings.wlEnabled
            ) {
                onChange(settings.copy(wlEnabled = !settings.wlEnabled))
            }
        )
    )

    val on = settings.wlEnabled
    ChoiceBlock(
        tr("Режим", "Mode"),
        WhitelistBypassMode.entries,
        settings.wlMode,
        { it.title },
        {
            when (it) {
                WhitelistBypassMode.Auto -> tr(
                    "Определять по тому, какие сайты открываются напрямую",
                    "Detect automatically from which sites open directly"
                )
                WhitelistBypassMode.Always -> tr(
                    "Сразу использовать сервер обхода БС и цепочку при подключении",
                    "Always connect through the whitelist bypass server and chain"
                )
            }
        },
        enabled = on
    ) { onChange(settings.copy(wlMode = it)) }

    Header(tr("Серверы", "Servers"))
    Group(
        listOf(
            Item(
                Glyph.Flag,
                MaterialShapes.Cookie9Sided,
                tr("Серверы для обхода белых списков", "Whitelist bypass servers"),
                wlServersSummary,
                enabled = on
            ) { pickWlServer = true },
            Item(
                Glyph.Route,
                MaterialShapes.Clover4Leaf,
                tr("Сервер для цепочки (РФ)", "Chain server (RU)"),
                when {
                    chainFound != null -> {
                        val (p, sub) = chainFound
                        val base = "${p.flag} ${p.name}".trim() + " · ${sub.title}"
                        if (AutoSelect.isUdp(p)) {
                            base + "\n" + tr("Hysteria/UDP не подходит для выхода цепочки", "Hysteria/UDP cannot exit a chain")
                        } else {
                            base
                        }
                    }
                    chainSel != null -> chainSel.profile
                    else -> tr("Не выбран (опционально, второй узел цепочки)", "Not selected (optional second hop)")
                },
                enabled = on
            ) { pickChainServer = true }
        )
    )

    Header(tr("Маршрутизация в цепочке", "Chain routing"))
    Group(
        listOf(
            Item(
                Glyph.Apps,
                MaterialShapes.Sunny,
                tr("Правила для цепочки", "Rules for chain"),
                chainRulesSummary(settings),
                enabled = on
            ) { pickRules = true }
        )
    )

    Reveal(settings.wlMode == WhitelistBypassMode.Auto) {
        Header(tr("Определение белых списков", "Whitelist detection"))
        Group(
            listOf(
                Item(
                    Glyph.Home,
                    MaterialShapes.Clover4Leaf,
                    tr("Доступные РФ-сайты", "Reachable RU sites"),
                    AutoSelect.hosts(settings.wlHome).joinToString(", "),
                    enabled = on
                ) { hostsDialog = true },
                Item(
                    Glyph.Globe,
                    MaterialShapes.Cookie6Sided,
                    tr("Блокируемые зарубежные", "Blocked foreign sites"),
                    AutoSelect.hosts(settings.wlFree).joinToString(", "),
                    enabled = on
                ) { hostsDialog = false }
            )
        )
    }

    Reveal(settings.wlMode == WhitelistBypassMode.Auto || wlSels.size > 1) {
        ChoiceBlock(
            tr("Интервал проверки", "Check interval"),
            WL_INTERVALS,
            settings.wlInterval.takeIf { it in WL_INTERVALS } ?: 5,
            { tr("$it мин", "$it min") },
            enabled = on
        ) { onChange(settings.copy(wlInterval = it)) }
    }

    Header(tr("Уведомления", "Notifications"))
    Group(
        listOf(
            Item(
                Glyph.Bell,
                MaterialShapes.Cookie7Sided,
                tr("Сообщать о переключении", "Notify on switch"),
                tr(
                    "Уведомление при включении обхода БС и возврате в обычный режим",
                    "Notify when whitelist bypass activates or restores"
                ),
                settings.wlNotify,
                enabled = on
            ) { onChange(settings.copy(wlNotify = !settings.wlNotify)) }
        )
    )

    if (pickWlServer) {
        WlServersMultiPickerSheet(
            settings = settings,
            groups = groups,
            onChange = onChange,
            onDismiss = { pickWlServer = false }
        )
    }

    if (pickChainServer) {
        WlServerPickerSheet(
            title = tr("Сервер для цепочки (РФ)", "Chain server (RU)"),
            groups = groups,
            selected = chainSel,
            exclude = wlSels.toSet(),
            allowClear = true,
            warnUdp = true,
            onDismiss = { pickChainServer = false }
        ) { picked ->
            pickChainServer = false
            onChange(
                settings.copy(
                    wlChainSub = picked?.sub.orEmpty(),
                    wlChainProfile = picked?.profile.orEmpty()
                )
            )
        }
    }

    if (pickRules) {
        WlChainRulesSheet(
            settings = settings,
            onChange = onChange,
            onOpenRules = {
                pickRules = false
                onOpenRules()
            },
            onDismiss = { pickRules = false }
        )
    }

    hostsDialog?.let { home ->
        HostsDialog(
            title = if (home) tr("Доступные РФ-сайты", "Reachable RU sites") else tr("Блокируемые зарубежные", "Blocked foreign sites"),
            current = if (home) settings.wlHome else settings.wlFree,
            default = if (home) Settings.AUTO_HOME else Settings.AUTO_FREE,
            onDismiss = { hostsDialog = null }
        ) { text ->
            onChange(if (home) settings.copy(wlHome = text) else settings.copy(wlFree = text))
            hostsDialog = null
        }
    }
}

private fun chainRulesSummary(s: Settings): String {
    val setsCount = s.sets.count { it.id in s.wlChainSetIds }
    val rulesCount = s.rules.count { it.wlKey() in s.wlChainRuleKeys }
    val parts = buildList {
        if (s.wlChainSmartRu) add(tr("Российские сайты (Умный)", "Russian sites (Smart)"))
        if (setsCount > 0) add(plural(setsCount, "набор", "набора", "наборов", "set"))
        if (rulesCount > 0) add(plural(rulesCount, "правило", "правила", "правил", "rule"))
    }
    return if (parts.isEmpty()) {
        if (s.wlChainServer() != null) {
            tr(
                "Не выбраны — цепочка РФ не активна, пока не выбраны правила",
                "None selected — RU chain stays inactive until rules are picked"
            )
        } else {
            tr(
                "Не выбраны — выберите наборы или правила из «Правил маршрутизации»",
                "None selected — pick RuleSets or rules from Routing Rules"
            )
        }
    } else {
        parts.joinToString(" · ") + "\n" + tr(
            "Только эти правила пойдут через «БС → РФ», остальное — через БС",
            "Only these rules go via \"WL → RU\"; everything else uses WL"
        )
    }
}

@Composable
private fun WhitelistStatusCard(
    settings: Settings,
    state: WhitelistState,
    wlLabel: String?,
    chainLabel: String?,
    savedLabel: String?,
    showCheck: Boolean,
    onCheckNow: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(if (state.active) c.tertiaryContainer.copy(alpha = 0.35f) else c.card)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapeIcon(
                Glyph.Shield,
                MaterialShapes.Cookie7Sided,
                if (state.active) c.tertiary else c.primaryContainer,
                if (state.active) c.onTertiary else c.onPrimaryContainer,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tr("Статус обхода", "Bypass status"),
                    style = PageType.rowTitle,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                state.network.takeIf { it.isNotBlank() }?.let { net ->
                    Text(net, style = PageType.rowSummary, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val (badge, bg, fg) = when {
                state.active && state.chainActive -> Triple(
                    tr("Активен · БС → РФ", "Active · WL → RU"),
                    c.tertiaryContainer,
                    c.onTertiaryContainer
                )
                state.active -> Triple(tr("Активен", "Active"), c.tertiaryContainer, c.onTertiaryContainer)
                !settings.wlEnabled -> Triple(tr("Выключен", "Off"), c.inner, c.onSurfaceVariant)
                state.at > 0 && state.mode == NetMode.Whitelist -> Triple(tr("Белые списки", "Whitelists"), c.tertiaryContainer, c.onTertiaryContainer)
                state.at > 0 && state.mode == NetMode.Offline -> Triple(tr("Нет доступа", "Offline"), c.errorContainer, c.onErrorContainer)
                state.at > 0 -> Triple(tr("Обычный интернет", "Open internet"), c.secondaryContainer, c.onSecondaryContainer)
                else -> Triple(tr("Готов", "Ready"), c.secondaryContainer, c.onSecondaryContainer)
            }
            Chip(badge, container = bg, content = fg)
        }

        if (state.active) {
            Spacer(Modifier.height(10.dp))
            wlLabel?.let {
                Text(tr("Сервер БС: $it", "Bypass server: $it"), style = MaterialTheme.typography.bodyMedium, color = c.onSurface)
            }
            if (state.chainActive && chainLabel != null) {
                Text(tr("Цепочка: БС → $chainLabel", "Chain: WL → $chainLabel"), style = MaterialTheme.typography.bodyMedium, color = c.onSurface)
            }
            savedLabel?.let {
                Text(tr("Вернётся на: $it", "Will restore: $it"), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.savedAutoSelect || settings.autoSelect) {
                    Chip(tr("Автовыбор на паузе", "Auto select paused"), container = c.inner, content = c.onSurfaceVariant)
                }
                Chip(tr("Обычные правила отключены", "Normal rules paused"), container = c.inner, content = c.onSurfaceVariant)
            }
        }

        state.chainError?.let { err ->
            Spacer(Modifier.height(8.dp))
            Text(err, style = MaterialTheme.typography.bodySmall, color = c.error)
        }

        if (state.probes.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(tr("Проверка сайтов напрямую", "Direct site probes"), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            state.probes.forEach { p ->
                Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (p.ok) Glyph.Check else Glyph.Close, null, tint = if (p.ok) c.primary else c.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(p.host, style = MaterialTheme.typography.bodyMedium, color = c.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (p.ok) tr("${p.ms} мс", "${p.ms} ms") else tr("недоступен", "unreachable"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (p.ok) c.onSurfaceVariant else c.error
                    )
                }
            }
        }

        if (state.candidates.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(tr("Проверка серверов БС", "Bypass server checks"), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            state.candidates.forEach { cand ->
                val isSelected = state.active && cand.selection == state.activeServer
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 34.dp)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .background(c.secondaryContainer.copy(alpha = 0.55f))
                                    .padding(horizontal = 6.dp)
                            } else {
                                Modifier
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlagIcon(cand.flag, Modifier.size(width = 24.dp, height = 18.dp), RoundedCornerShape(4.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        cand.name.ifBlank { cand.profile },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) c.onSecondaryContainer else c.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (cand.slow) {
                        Spacer(Modifier.width(6.dp))
                        Chip(tr("медленный", "slow"), container = c.errorContainer, content = c.onErrorContainer)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (cand.ok) tr("${cand.ms} мс", "${cand.ms} ms") else tr("не отвечает", "unreachable"),
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            !cand.ok -> c.error
                            isSelected -> c.onSecondaryContainer
                            else -> c.onSurfaceVariant
                        }
                    )
                }
            }
        }

        if (showCheck) {
            Spacer(Modifier.height(12.dp))
            PillButton(
                if (state.running) tr("Проверка…", "Checking…") else tr("Проверить сейчас", "Check now"),
                onCheckNow,
                Modifier.fillMaxWidth(),
                enabled = !state.running,
                accent = false,
                container = c.inner,
                contentColor = c.onSurface,
                leading = {
                    if (state.running) {
                        LoadingIndicator(Modifier.size(20.dp), color = c.primary)
                    } else {
                        Icon(Glyph.Refresh, null, modifier = Modifier.size(20.dp))
                    }
                }
            )
        }
    }
}

@Composable
private fun WlServersMultiPickerSheet(
    settings: Settings,
    groups: List<Pair<Sub, List<Profile>>>?,
    onChange: (Settings) -> Unit,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    val selectedList = settings.wlServerList()
    val selectedSet = selectedList.toSet()
    val chainSel = settings.wlChainServer()
    AppSheet(
        title = tr("Серверы для обхода белых списков", "Whitelist bypass servers"),
        onDismiss = onDismiss,
        topDivider = list.canScrollBackward,
        fillMaxHeight = true,
        footer = {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedList.isNotEmpty()) {
                    PillButton(
                        tr("Сбросить", "Clear"),
                        { onChange(settings.withWlServers(emptyList())) },
                        Modifier.weight(1f),
                        accent = false,
                        padding = 12.dp
                    )
                }
                PillButton(
                    if (selectedList.isEmpty()) tr("Готово", "Done") else tr("Готово (${selectedList.size})", "Done (${selectedList.size})"),
                    onDismiss,
                    Modifier.weight(1f),
                    padding = 12.dp
                )
            }
        }
    ) {
        if (groups == null) {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
            return@AppSheet
        }
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(Segments.Gap)
        ) {
            item(key = "hint") {
                Text(
                    tr(
                        "Выберите один или несколько серверов. При включении обхода БС приложение автоматически проверит их и переключится на самый быстрый и стабильный.",
                        "Pick one or more servers. When whitelist bypass runs, the app automatically benchmarks them and switches to the fastest stable one."
                    ),
                    style = PageType.rowSummary,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            groups.forEach { (sub, servers) ->
                val subSels = servers.map { Selection(sub.id, it.remarks) }
                val allInSub = servers.isNotEmpty() && subSels.all { it in selectedSet }
                item(key = "h:${sub.id}") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(MaterialTheme.shapes.large)
                            .clickable {
                                val next = if (allInSub) {
                                    selectedList.filterNot { it in subSels }
                                } else {
                                    (selectedList + subSels).distinct()
                                }
                                val updated = settings.withWlServers(next)
                                val finalSettings = if (!allInSub && chainSel != null && chainSel in subSels) {
                                    updated.copy(wlChainSub = "", wlChainProfile = "")
                                } else {
                                    updated
                                }
                                onChange(finalSettings)
                            }
                            .padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            sub.title,
                            style = PageType.header,
                            color = c.primary,
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Checkbox(checked = allInSub, onCheckedChange = null, modifier = Modifier.padding(horizontal = 8.dp))
                    }
                }
                itemsIndexed(servers, key = { _, p -> "${sub.id}\u001f${p.remarks}" }) { i, p ->
                    val sel = Selection(sub.id, p.remarks)
                    val chosen = sel in selectedSet
                    val inChain = sel == chainSel
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(Segments.shape(i, servers.size))
                            .background(if (chosen) c.secondaryContainer else c.card)
                            .clickable { onChange(settings.toggleWlServer(sel)) }
                            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlagIcon(p.flag, Modifier.size(width = 36.dp, height = 27.dp), MaterialTheme.shapes.small)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (chosen) c.onSecondaryContainer else c.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val hint = if (inChain) {
                                tr("${p.kind} · сейчас в цепочке РФ", "${p.kind} · currently RU chain")
                            } else {
                                p.kind
                            }
                            Text(hint, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Checkbox(checked = chosen, onCheckedChange = null, modifier = Modifier.padding(horizontal = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WlServerPickerSheet(
    title: String,
    groups: List<Pair<Sub, List<Profile>>>?,
    selected: Selection?,
    exclude: Set<Selection>,
    allowClear: Boolean,
    warnUdp: Boolean,
    onDismiss: () -> Unit,
    onPick: (Selection?) -> Unit
) {
    val c = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    AppSheet(
        title = title,
        onDismiss = onDismiss,
        topDivider = list.canScrollBackward,
        fillMaxHeight = true
    ) {
        if (groups == null) {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
            return@AppSheet
        }
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Segments.Gap)
        ) {
            if (allowClear && selected != null) {
                item(key = "clear") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(c.errorContainer.copy(alpha = 0.55f))
                            .clickable { onPick(null) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Glyph.Close, null, tint = c.onErrorContainer, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(tr("Сбросить выбор", "Clear selection"), style = MaterialTheme.typography.bodyLarge, color = c.onErrorContainer)
                    }
                }
            }
            groups.forEach { (sub, servers) ->
                item(key = "h:${sub.id}") {
                    Text(
                        sub.title,
                        style = PageType.header,
                        color = c.primary,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                itemsIndexed(servers, key = { _, p -> "${sub.id}\u001f${p.remarks}" }) { i, p ->
                    val sel = Selection(sub.id, p.remarks)
                    val chosen = sel == selected
                    val isExcluded = sel in exclude
                    val udpBlocked = warnUdp && AutoSelect.isUdp(p)
                    val clickable = !isExcluded
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(Segments.shape(i, servers.size))
                            .background(if (chosen) c.secondaryContainer else c.card)
                            .alpha(if (isExcluded || udpBlocked) 0.55f else 1f)
                            .clickable(enabled = clickable) { onPick(sel) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlagIcon(p.flag, Modifier.size(width = 36.dp, height = 27.dp), MaterialTheme.shapes.small)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (chosen) c.onSecondaryContainer else c.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val hint = when {
                                isExcluded -> tr("Выбран как сервер обхода БС", "Selected as bypass server")
                                udpBlocked -> tr("${p.kind} · UDP нельзя на выходе цепочки", "${p.kind} · UDP cannot exit a chain")
                                else -> p.kind
                            }
                            Text(hint, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (chosen) {
                            Icon(Glyph.Check, null, tint = c.onSecondaryContainer, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WlChainRulesSheet(
    settings: Settings,
    onChange: (Settings) -> Unit,
    onOpenRules: () -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val apps = rememberApps()
    val labels = remember(apps) { apps.associate { it.pkg to it.label } }
    val list = rememberLazyListState()

    AppSheet(
        title = tr("Правила для цепочки", "Rules for chain"),
        onDismiss = onDismiss,
        topDivider = list.canScrollBackward,
        fillMaxHeight = true,
        footer = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(
                    tr("Правила маршрутизации", "Routing rules"),
                    onOpenRules,
                    Modifier.weight(1f),
                    accent = false,
                    padding = 12.dp
                )
                PillButton(
                    tr("Готово", "Done"),
                    onDismiss,
                    Modifier.weight(1f),
                    padding = 12.dp
                )
            }
        }
    ) {
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(Segments.Gap)
        ) {
            item(key = "hint") {
                Text(
                    tr(
                        "Весь трафик из выбранных наборов и правил будет принудительно идти через цепочку «БС → РФ» (вместо Direct). Остальной трафик пойдёт через основной сервер обхода БС.",
                        "Traffic matching the selected RuleSets and rules is forced through the \"WL → RU\" chain (overriding Direct). All other traffic uses the primary whitelist bypass server."
                    ),
                    style = PageType.rowSummary,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            item(key = "smart-ru") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(Segments.Outer))
                        .background(if (settings.wlChainSmartRu) c.secondaryContainer else c.card)
                        .clickable { onChange(settings.copy(wlChainSmartRu = !settings.wlChainSmartRu)) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Glyph.Home, null, tint = if (settings.wlChainSmartRu) c.onSecondaryContainer else c.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("Российские сайты (Режим Умный)", "Russian sites (Smart preset)"),
                            style = PageType.rowTitle,
                            color = if (settings.wlChainSmartRu) c.onSecondaryContainer else c.onSurface
                        )
                        Text(
                            tr("geosite:category-ru, .ru, .su, .рф, geoip:ru", "geosite:category-ru, .ru, .su, .xn--p1ai, geoip:ru"),
                            style = PageType.rowSummary,
                            color = c.onSurfaceVariant
                        )
                    }
                    Switch(checked = settings.wlChainSmartRu, onCheckedChange = null)
                }
            }

            if (settings.sets.isNotEmpty()) {
                item(key = "h-sets") { Header(tr("Наборы правил", "RuleSets")) }
                itemsIndexed(settings.sets, key = { _, s -> "set:${s.id}" }) { i, set ->
                    val on = set.id in settings.wlChainSetIds
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(Segments.shape(i, settings.sets.size))
                            .background(if (on) c.secondaryContainer else c.card)
                            .clickable {
                                val next = if (on) settings.wlChainSetIds - set.id else (settings.wlChainSetIds + set.id).distinct()
                                onChange(settings.copy(wlChainSetIds = next))
                            }
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(setIcon(set.icon), null, tint = if (on) c.onSecondaryContainer else c.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(setName(set), style = PageType.rowTitle, color = if (on) c.onSecondaryContainer else c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                plural(set.size, "запись", "записи", "записей", "entry", "entries"),
                                style = PageType.rowSummary,
                                color = c.onSurfaceVariant
                            )
                        }
                        if (on) {
                            Chip(tr("→ Цепочка", "→ Chain"), container = c.tertiaryContainer, content = c.onTertiaryContainer)
                        } else {
                            ActionTag(set.action, set.server?.profile)
                        }
                        Checkbox(checked = on, onCheckedChange = null, modifier = Modifier.padding(horizontal = 8.dp))
                    }
                }
            }

            if (settings.rules.isNotEmpty()) {
                item(key = "h-rules") { Header(tr("Отдельные правила", "Individual rules")) }
                itemsIndexed(settings.rules, key = { i, r -> "rule:$i:${r.wlKey()}" }) { i, rule ->
                    val key = rule.wlKey()
                    val on = key in settings.wlChainRuleKeys
                    val title = if (rule.kind == RuleKind.App) labels[rule.value] ?: rule.value else rule.value
                    val sub = if (rule.kind == RuleKind.App && labels[rule.value] != null) rule.value else rule.kind.title
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(Segments.shape(i, settings.rules.size))
                            .background(if (on) c.secondaryContainer else c.card)
                            .clickable {
                                val next = if (on) settings.wlChainRuleKeys - key else (settings.wlChainRuleKeys + key).distinct()
                                onChange(settings.copy(wlChainRuleKeys = next))
                            }
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(title, style = PageType.rowTitle, color = if (on) c.onSecondaryContainer else c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(sub, style = PageType.rowSummary, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                        }
                        if (on) {
                            Chip(tr("→ Цепочка", "→ Chain"), container = c.tertiaryContainer, content = c.onTertiaryContainer)
                        } else {
                            ActionTag(rule.action, rule.server?.profile)
                        }
                        Checkbox(checked = on, onCheckedChange = null, modifier = Modifier.padding(horizontal = 8.dp))
                    }
                }
            }
        }
    }
}
