@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.yzewe.rynet.ui.chumpy.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.R
import dev.yzewe.rynet.data.Local
import dev.yzewe.rynet.data.Pings
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.Section
import dev.yzewe.rynet.data.Selection
import dev.yzewe.rynet.data.ServerInfo
import dev.yzewe.rynet.data.ServerSort
import dev.yzewe.rynet.data.ServerView
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Sub
import dev.yzewe.rynet.data.SubIcon
import dev.yzewe.rynet.data.Subscription
import dev.yzewe.rynet.data.byRemarks
import dev.yzewe.rynet.data.caption
import dev.yzewe.rynet.data.pinnedBy
import dev.yzewe.rynet.plural
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.QrScanDialog
import dev.yzewe.rynet.ui.ServerDetails
import dev.yzewe.rynet.ui.ServerEdit
import dev.yzewe.rynet.ui.ServerPrefs
import dev.yzewe.rynet.ui.bytes
import dev.yzewe.rynet.ui.chumpy.components.ActionTile
import dev.yzewe.rynet.ui.chumpy.components.CardCallout
import dev.yzewe.rynet.ui.chumpy.components.CardMenu
import dev.yzewe.rynet.ui.chumpy.components.CookieBackdrop
import dev.yzewe.rynet.ui.chumpy.components.EmojiFlag
import dev.yzewe.rynet.ui.chumpy.components.EmojiStickers
import dev.yzewe.rynet.ui.chumpy.components.ErrorCard
import dev.yzewe.rynet.ui.chumpy.components.LocalBarReservedHeight
import dev.yzewe.rynet.ui.chumpy.components.PrideFlagIcon
import dev.yzewe.rynet.ui.chumpy.components.SubmitFieldRow
import dev.yzewe.rynet.ui.chumpy.components.WavyPullToRefreshBox
import dev.yzewe.rynet.ui.chumpy.components.pressBounce
import dev.yzewe.rynet.ui.chumpy.components.rememberContentUnderBar
import dev.yzewe.rynet.ui.chumpy.components.rememberHapticPoke
import dev.yzewe.rynet.ui.chumpy.components.screenMargin
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingEmoji
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingFlag
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingPrideFlag
import dev.yzewe.rynet.ui.chumpy.data.FlagStyle
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import dev.yzewe.rynet.ui.chumpy.wallpapers.ReportBarCoverage
import dev.yzewe.rynet.ui.chumpy.wallpapers.withSurfaceOpacity
import dev.yzewe.rynet.ui.matchesOwn
import dev.yzewe.rynet.ui.queryWords
import dev.yzewe.rynet.ui.search
import dev.yzewe.rynet.ui.sorted
import dev.yzewe.rynet.ui.time
import java.text.SimpleDateFormat
import java.util.Date
import java.util.IdentityHashMap
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val HIGH_PING_MS = 150

@Composable
fun ChumpyServersScreen(
    subs: List<Sub>,
    shownSubId: String?,
    selection: Selection?,
    profiles: List<Profile>,
    pings: Map<String, Int>,
    pingErrors: Map<String, String>,
    pinging: Boolean,
    pingProgress: Pair<Int, Int>,
    waiting: (String) -> Boolean,
    refreshingIds: Set<String>,
    tunnelUp: Boolean,
    settings: Settings,
    iconEpoch: Int,
    onShowSub: (String) -> Unit,
    onRefreshSub: (Sub) -> Unit,
    onEditSub: (Sub) -> Unit,
    onCopyAllServers: (Sub) -> Unit,
    onRemoveDead: (Sub) -> Unit,
    onDeleteSub: (Sub) -> Unit,
    onOpenSubRules: (Sub) -> Unit,
    onAddInput: (String, (String?) -> Unit) -> Unit,
    onSelectProfile: (String, Profile) -> Unit,
    onPingSub: (String, List<String>?) -> Unit,
    onPingOne: (String, Profile) -> Unit,
    onStopPing: () -> Unit,
    onSpeedTest: (Selection) -> Unit,
    onTogglePin: (String, Profile, Boolean) -> Unit,
    onSetChainEntry: (Selection) -> Unit,
    onOpenAutoWhy: () -> Unit,
    onToggleAuto: (Boolean) -> Unit,
    onUpdateSettings: (Settings) -> Unit,
    onDisconnect: () -> Unit,
    serverPrefs: ServerPrefs?,
    localEdit: ServerEdit?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shownSub = subs.firstOrNull { it.id == shownSubId } ?: subs.firstOrNull()
    val activeSubId = shownSub?.id

    var chooserOpen by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var hideFailed by rememberSaveable { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    var addFieldUrl by rememberSaveable { mutableStateOf("") }
    var addError by remember { mutableStateOf<String?>(null) }
    var detailsProfileRemarks by rememberSaveable { mutableStateOf<String?>(null) }
    val detailsProfile = remember(profiles, detailsProfileRemarks) {
        detailsProfileRemarks?.let { profiles.byRemarks(it) }
    }
    var openRowMenuKey by remember { mutableStateOf<String?>(null) }
    val expandedBalancers = rememberSaveable(activeSubId) { mutableStateOf(ArrayList<String>()) }
    val expandedSnapshot = expandedBalancers.value
    val toggleBalancer: (String) -> Unit = remember(expandedBalancers) {
        { key ->
            val current = expandedBalancers.value
            expandedBalancers.value = if (key in current) {
                ArrayList(current).apply { remove(key) }
            } else {
                ArrayList(current).apply { add(key) }
            }
        }
    }
    val isBalancerExpanded: (String) -> Boolean = remember(expandedBalancers, expandedSnapshot) {
        { key -> key in expandedBalancers.value }
    }

    if (showQr) {
        QrScanDialog(
            onResult = { scanned ->
                showQr = false
                addInputSubmit(scanned, onAddInput) { err ->
                    if (err == null) chooserOpen = false
                    addError = err
                }
            },
            onDismiss = { showQr = false },
        )
    }

    detailsProfile?.let { p ->
        val activeSel = selection
        val selectedHere = activeSel != null && activeSel.sub == activeSubId && activeSel.profile == p.remarks && !settings.autoSelect
        val connectedHere = tunnelUp && selectedHere
        ServerDetails(
            p = p,
            ping = pings[p.remarks],
            error = pingErrors[p.remarks],
            pinging = pinging,
            selected = selectedHere,
            onCheck = { if (activeSubId != null) onPingOne(activeSubId, p) },
            onDismiss = { detailsProfileRemarks = null },
            waiting = waiting(p.remarks),
            onSpeed = activeSubId?.let { subId -> { onSpeedTest(Selection(subId, p.remarks)) } },
            edit = localEdit.takeIf { activeSubId == Local.ID },
            prefs = serverPrefs,
            connected = connectedHere,
            onDisconnect = onDisconnect,
        ) {
            if (activeSubId != null) {
                onSelectProfile(activeSubId, p)
            }
        }
    }

    val grouped = remember(profiles, settings.view) {
        if (settings.view == ServerView.Single) {
            val raw = profiles.filterNot { it.placeholder }
            if (raw.isEmpty()) emptyList() else listOf(Section("", raw))
        } else {
            Subscription.sections(profiles)
        }
    }
    val qWords = remember(searchQuery) { queryWords(searchQuery.trim()) }
    val filteredBySearch = remember(grouped, searchQuery) {
        if (searchQuery.isBlank()) grouped else search(grouped, searchQuery.trim())
    }
    val failedCount = remember(profiles, pings, pingErrors) {
        profiles.count { p -> p.supported && !p.placeholder && isServerFailed(p, pings, pingErrors) }
    }
    val filtered = remember(filteredBySearch, hideFailed, pings, pingErrors) {
        if (!hideFailed) {
            filteredBySearch
        } else {
            filteredBySearch.mapNotNull { sec ->
                val alive = sec.items.mapNotNull { p ->
                    if (isServerFailed(p, pings, pingErrors)) {
                        null
                    } else if (p.members.isNotEmpty()) {
                        val aliveMembers = p.members.filterNot { isServerFailed(it, pings, pingErrors) }
                        if (aliveMembers.isEmpty()) p else p.copy(members = aliveMembers)
                    } else {
                        p
                    }
                }
                if (alive.isEmpty() && sec.note == null) null else sec.copy(items = alive)
            }
        }
    }
    val orderedSections = remember(filtered, settings.sort, pings) {
        sorted(filtered, settings.sort, pings)
    }
    val autoExpandedBySearch = remember(orderedSections, qWords) {
        if (qWords.isEmpty()) {
            emptySet()
        } else {
            orderedSections.flatMap { sec ->
                sec.items.filter { p ->
                    p.members.isNotEmpty() && !p.matchesOwn(qWords, sec.title)
                }.map { it.remarks }
            }.toSet()
        }
    }
    val effectiveIsExpanded: (String) -> Boolean = remember(isBalancerExpanded, autoExpandedBySearch) {
        { key -> key in autoExpandedBySearch || isBalancerExpanded(key) }
    }

    val pinnedRemarks = remember(activeSubId, settings.pins) {
        activeSubId?.let { settings.pinned(it) }.orEmpty()
    }
    val pinnedProfiles = remember(profiles, pinnedRemarks, searchQuery, hideFailed, pings, pingErrors) {
        if (searchQuery.isNotBlank()) {
            emptyList()
        } else {
            profiles.pinnedBy(pinnedRemarks).let { list ->
                if (!hideFailed) list else list.filterNot { isServerFailed(it, pings, pingErrors) }
            }
        }
    }
    val totalCount = remember(profiles) { profiles.count { it.supported && !it.placeholder } }

    val listState = rememberLazyListState()
    val contentUnderBar by rememberContentUnderBar(listState)
    val canScroll = remember(listState) {
        androidx.compose.runtime.derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }.value
    ReportBarCoverage(canScroll, underlaid = contentUnderBar)

    val config = LocalConfiguration.current
    val columns = remember(settings.grid, config.screenWidthDp) {
        when (settings.grid.fixed(config.screenWidthDp)) {
            2 -> 2
            3 -> if (config.screenWidthDp >= 560) 3 else 2
            else -> 1
        }
    }

    val isRefreshingCurrent = activeSubId != null && activeSubId in refreshingIds
    val keys = remember(profiles) {
        val seen = HashMap<String, Int>()
        IdentityHashMap<Profile, String>().apply {
            for (p in profiles) {
                val n = seen.merge(p.remarks, 1, Int::plus)!!
                put(p, if (n == 1) "s:${p.remarks}" else "s:${p.remarks}#$n")
            }
        }
    }

    val outer = MaterialTheme.shapes.extraLarge
    val inner = MaterialTheme.shapes.extraSmall

    WavyPullToRefreshBox(
        isRefreshing = pinging,
        enabled = activeSubId != null && profiles.any { it.supported },
        onRefresh = { if (activeSubId != null && !pinging) onPingSub(activeSubId, null) },
        modifier = modifier.fillMaxSize(),
    ) { pullShift ->
        val margin = screenMargin()
        val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp
        val bottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + LocalBarReservedHeight.current + 16.dp

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = margin, end = margin, top = topPad, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = pullShift().toPx() },
        ) {
            item(key = "subscription_card") {
                SubscriptionCard(
                    subs = subs,
                    shownSub = shownSub,
                    refreshingIds = refreshingIds,
                    chooserOpen = chooserOpen,
                    autoFeature = settings.autoFeature,
                    autoSelect = settings.autoSelect,
                    iconEpoch = iconEpoch,
                    addFieldUrl = addFieldUrl,
                    addError = addError,
                    onToggleChooser = { chooserOpen = !chooserOpen },
                    onSelectSub = { sub ->
                        onShowSub(sub.id)
                        chooserOpen = false
                    },
                    onToggleAuto = {
                        if (settings.autoSelect) onOpenAutoWhy() else onToggleAuto(true)
                        chooserOpen = false
                    },
                    onRefreshSub = onRefreshSub,
                    onEditSub = onEditSub,
                    onCopyAllServers = onCopyAllServers,
                    onRemoveDead = onRemoveDead,
                    onDeleteSub = onDeleteSub,
                    onOpenSubRules = onOpenSubRules,
                    onAddFieldChange = {
                        addFieldUrl = it
                        addError = null
                    },
                    onSubmitAdd = { text, done ->
                        addInputSubmit(text, onAddInput) { err ->
                            addError = err
                            if (err == null) addFieldUrl = ""
                            done(err)
                        }
                    },
                    onOpenQr = { showQr = true },
                    onImportFile = { content ->
                        addInputSubmit(content, onAddInput) { err ->
                            addError = err
                            if (err == null) chooserOpen = false
                        }
                    },
                )
            }

            item(key = "utility_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtilityChipRow(
                        totalCount = totalCount,
                        failedCount = failedCount,
                        hideFailed = hideFailed,
                        sort = settings.sort,
                        pinging = pinging,
                        pingProgress = pingProgress,
                        searchOpen = searchOpen,
                        onToggleSearch = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        },
                        onToggleHideFailed = { hideFailed = !hideFailed },
                        onTogglePing = {
                            if (pinging) {
                                onStopPing()
                            } else if (activeSubId != null) {
                                val targets = if (searchQuery.isBlank()) {
                                    null
                                } else {
                                    orderedSections.flatMap { it.items }.filter { it.supported && !it.placeholder }.map { it.remarks }
                                }
                                onPingSub(activeSubId, targets)
                            }
                        },
                        onCycleSort = {
                            val entries = ServerSort.entries
                            val next = entries[(entries.indexOf(settings.sort) + 1) % entries.size]
                            onUpdateSettings(settings.copy(sort = next))
                        },
                    )

                    AnimatedVisibility(
                        visible = searchOpen,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer.withSurfaceOpacity(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                placeholder = { Text(tr("Поиск по серверам…", "Search servers…")) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.chumpy_ic_search),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        Icon(
                                            painter = painterResource(R.drawable.chumpy_ic_close),
                                            contentDescription = tr("Очистить", "Clear"),
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable { searchQuery = "" },
                                        )
                                    }
                                } else null,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (activeSubId == null || profiles.isEmpty()) {
                item(key = "empty_servers") {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainer.withSurfaceOpacity(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.chumpy_ic_public),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = tr("Нет серверов", "No servers"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr(
                                    "Нажмите на карточку подписки выше, чтобы добавить ссылку или конфиг",
                                    "Tap the subscription card above to add a link or config",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                if (pinnedProfiles.isNotEmpty()) {
                    item(key = "pinned_group") {
                        ServerSectionCard(
                            title = null,
                            items = pinnedProfiles,
                            subId = activeSubId,
                            selectedProfileRemarks = if (!settings.autoSelect && selection?.sub == activeSubId) selection.profile else null,
                            pinnedRemarks = pinnedRemarks.toSet(),
                            pings = pings,
                            pingErrors = pingErrors,
                            waiting = waiting,
                            info = settings.serverInfo,
                            tunnelUp = tunnelUp,
                            columns = columns,
                            outer = outer,
                            inner = inner,
                            menuHostKey = openRowMenuKey,
                            onMenuHostChange = { openRowMenuKey = it },
                            keys = keys,
                            isExpanded = effectiveIsExpanded,
                            onToggleExpand = toggleBalancer,
                            onSelect = { p -> onSelectProfile(activeSubId, p) },
                            onPing = { p -> onPingOne(activeSubId, p) },
                            onPingGroup = { p -> onPingOne(activeSubId, p.copy(remarks = p.membersKey)) },
                            onPin = { p, pin -> onTogglePin(activeSubId, p, pin) },
                            onSpeed = { p -> onSpeedTest(Selection(activeSubId, p.remarks)) },
                            onChainEntry = { p -> onSetChainEntry(Selection(activeSubId, p.remarks)) },
                            onDetails = { p -> detailsProfileRemarks = p.remarks },
                        )
                    }
                }

                orderedSections.forEachIndexed { sIdx, sec ->
                    val nonPinned = sec.items.filter { it !in pinnedProfiles }
                    if (nonPinned.isEmpty() && sec.note == null) return@forEachIndexed
                    item(key = "sec_${sIdx}_${sec.title}") {
                        ServerSectionCard(
                            title = sec.title.takeIf { it.isNotEmpty() && settings.view == ServerView.Groups },
                            items = nonPinned,
                            subId = activeSubId,
                            selectedProfileRemarks = if (!settings.autoSelect && selection?.sub == activeSubId) selection.profile else null,
                            pinnedRemarks = pinnedRemarks.toSet(),
                            pings = pings,
                            pingErrors = pingErrors,
                            waiting = waiting,
                            info = settings.serverInfo,
                            tunnelUp = tunnelUp,
                            columns = columns,
                            outer = outer,
                            inner = inner,
                            menuHostKey = openRowMenuKey,
                            onMenuHostChange = { openRowMenuKey = it },
                            keys = keys,
                            isExpanded = effectiveIsExpanded,
                            onToggleExpand = toggleBalancer,
                            onSelect = { p -> onSelectProfile(activeSubId, p) },
                            onPing = { p -> onPingOne(activeSubId, p) },
                            onPingGroup = { p -> onPingOne(activeSubId, p.copy(remarks = p.membersKey)) },
                            onPin = { p, pin -> onTogglePin(activeSubId, p, pin) },
                            onSpeed = { p -> onSpeedTest(Selection(activeSubId, p.remarks)) },
                            onChainEntry = { p -> onSetChainEntry(Selection(activeSubId, p.remarks)) },
                            onDetails = { p -> detailsProfileRemarks = p.remarks },
                        )
                    }
                }
            }
        }
    }
}

private fun addInputSubmit(
    raw: String,
    onAddInput: (String, (String?) -> Unit) -> Unit,
    done: (String?) -> Unit,
) {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
        done(tr("Введите ссылку или конфиг", "Enter a link or config"))
        return
    }
    onAddInput(trimmed, done)
}

@Composable
private fun UtilityChipRow(
    totalCount: Int,
    failedCount: Int,
    hideFailed: Boolean,
    sort: ServerSort,
    pinging: Boolean,
    pingProgress: Pair<Int, Int>,
    searchOpen: Boolean,
    onToggleSearch: () -> Unit,
    onToggleHideFailed: () -> Unit,
    onTogglePing: () -> Unit,
    onCycleSort: () -> Unit,
) {
    val poke = rememberHapticPoke()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StripTile(
            icon = R.drawable.chumpy_ic_search,
            active = searchOpen,
            label = tr("Поиск", "Search"),
            onClick = {
                poke()
                onToggleSearch()
            },
        )
        StripTile(
            icon = if (pinging) R.drawable.chumpy_ic_renew else R.drawable.chumpy_ic_speed_normal,
            active = pinging,
            spinning = pinging,
            text = if (pinging && pingProgress.second > 0) "${pingProgress.first}/${pingProgress.second}" else null,
            label = tr("Проверить пинг", "Check ping"),
            onClick = {
                poke()
                onTogglePing()
            },
        )
        if (failedCount > 0 || hideFailed) {
            StripTile(
                icon = R.drawable.chumpy_ic_check,
                active = hideFailed,
                text = if (hideFailed) {
                    tr("Только рабочие", "Working only")
                } else {
                    tr("Скрыть мёртвые ($failedCount)", "Hide dead ($failedCount)")
                },
                label = tr("Скрыть нерабочие серверы", "Hide non-working servers"),
                onClick = {
                    poke()
                    onToggleHideFailed()
                },
            )
        }
        StripChip(
            icon = R.drawable.chumpy_ic_public,
            text = tr("Серверов: $totalCount", "Servers: $totalCount"),
        )
        val sortLabel = when (sort) {
            ServerSort.Default -> tr("По подписке", "Subscription")
            ServerSort.Ping -> tr("По пингу", "Ping")
            ServerSort.Name -> tr("По названию", "Name")
        }
        StripChip(
            icon = R.drawable.chumpy_ic_sort,
            text = sortLabel,
            onClick = {
                poke()
                onCycleSort()
            },
        )
    }
}

private fun isServerFailed(
    profile: Profile,
    pings: Map<String, Int>,
    errors: Map<String, String>,
): Boolean = (pings[profile.remarks] ?: 0) < 0 || !errors[profile.remarks].isNullOrBlank()

@Composable
private fun StripTile(
    icon: Int,
    active: Boolean,
    label: String,
    spinning: Boolean = false,
    text: String? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val spinAngle = if (spinning) {
        rememberInfiniteTransition(label = "ping spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
            label = "ping spin angle",
        )
    } else null
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = (if (active) colors.primaryContainer else colors.surfaceContainer).withSurfaceOpacity(),
        contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
        modifier = Modifier.height(36.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (text != null) 12.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = spinAngle?.value ?: 0f },
            )
            if (text != null) {
                Text(text = text, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun StripChip(
    icon: Int,
    text: String,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceContainer.withSurfaceOpacity(),
            contentColor = colors.onSurfaceVariant,
            modifier = Modifier.height(36.dp),
            content = content,
        )
    } else {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceContainer.withSurfaceOpacity(),
            contentColor = colors.onSurfaceVariant,
            modifier = Modifier.height(36.dp),
            content = content,
        )
    }
}

@Composable
private fun SubscriptionCard(
    subs: List<Sub>,
    shownSub: Sub?,
    refreshingIds: Set<String>,
    chooserOpen: Boolean,
    autoFeature: Boolean,
    autoSelect: Boolean,
    iconEpoch: Int,
    addFieldUrl: String,
    addError: String?,
    onToggleChooser: () -> Unit,
    onSelectSub: (Sub) -> Unit,
    onToggleAuto: () -> Unit,
    onRefreshSub: (Sub) -> Unit,
    onEditSub: (Sub) -> Unit,
    onCopyAllServers: (Sub) -> Unit,
    onRemoveDead: (Sub) -> Unit,
    onDeleteSub: (Sub) -> Unit,
    onOpenSubRules: (Sub) -> Unit,
    onAddFieldChange: (String) -> Unit,
    onSubmitAdd: (String, (String?) -> Unit) -> Unit,
    onOpenQr: () -> Unit,
    onImportFile: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val outer = MaterialTheme.shapes.extraLarge
    val inner = MaterialTheme.shapes.extraSmall

    var addExpanded by rememberSaveable { mutableStateOf(false) }
    var openSubMenuId by remember { mutableStateOf<String?>(null) }
    var askingDeleteSubId by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val maxBytes = 8 * 1024 * 1024
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            if (out.size() + n > maxBytes) return@use null
                            out.write(buf, 0, n)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                }.getOrNull()
            }
            if (content == null) {
                Toast.makeText(context, tr("Файл слишком большой или не читается", "File is too large or unreadable"), Toast.LENGTH_SHORT).show()
            } else if (content.isNotBlank()) {
                onImportFile(content)
            }
        }
    }

    val headerBottomCorner by animateDpAsState(
        targetValue = if (chooserOpen) 4.dp else 28.dp,
        animationSpec = motion.defaultSpatialSpec(),
        label = "sub header corner",
    )
    val chevronAngle by animateFloatAsState(
        targetValue = if (chooserOpen) 270f else 90f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "sub chevron",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Surface(
            onClick = onToggleChooser,
            shape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = headerBottomCorner,
                bottomEnd = headerBottomCorner,
            ),
            color = colors.surfaceContainer.withSurfaceOpacity(),
            contentColor = colors.onSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (shownSub == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SubTile(iconRes = R.drawable.chumpy_ic_database, bitmap = null)
                    Text(
                        text = tr("Добавить подписку", "Add subscription"),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(R.drawable.chumpy_ic_chevron_right),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { rotationZ = chevronAngle },
                    )
                }
            } else {
                val isLocal = Local.isLocal(shownSub)
                val updating = shownSub.id in refreshingIds
                val logo by produceState<ImageBitmap?>(null, shownSub.id, iconEpoch) {
                    value = if (isLocal) null else withContext(Dispatchers.IO) {
                        SubIcon.load(context, shownSub.id)?.asImageBitmap()
                    }
                }
                Box(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SubTile(
                                iconRes = if (isLocal) R.drawable.chumpy_ic_cards_stack else R.drawable.chumpy_ic_database,
                                bitmap = logo,
                            )
                            if (!isLocal) {
                                SubUpdateButton(
                                    isUpdating = updating,
                                    onClick = { onRefreshSub(shownSub) },
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = shownSub.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                val updatedStamp = remember(shownSub.info.updatedAt, isLocal) {
                                    when {
                                        isLocal -> tr("Локальные", "Local")
                                        shownSub.info.updatedAt <= 0L -> ""
                                        else -> {
                                            val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
                                            val t = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(shownSub.info.updatedAt))
                                            tr("Обновлена в $t", "Updated at $t")
                                        }
                                    }
                                }
                                if (updatedStamp.isNotEmpty()) {
                                    Text(
                                        text = updatedStamp,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier = Modifier.padding(start = 8.dp),
                                    )
                                }
                            }

                            val used = (shownSub.info.download + shownSub.info.upload).coerceAtLeast(0L)
                            val total = shownSub.info.total.coerceAtLeast(0L)
                            val fraction = when {
                                total > 0L -> (used.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                used > 0L -> 1f
                                else -> 0f
                            }
                            if (total > 0L || used > 0L) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.secondaryContainer),
                                ) {
                                    if (fraction > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction)
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(colors.onSurface),
                                        )
                                    }
                                }
                            }

                            val daysLabel = remember(shownSub.info.expire) {
                                if (shownSub.info.expire <= 0L) null
                                else {
                                    val nowSec = System.currentTimeMillis() / 1000L
                                    val remSec = shownSub.info.expire - nowSec
                                    val diffDays = (remSec / 86_400L).toInt()
                                    when {
                                        remSec <= 0L -> tr("Подписка истекла", "Expired")
                                        diffDays < 1 -> tr("Осталось < 1 дн.", "< 1 d left")
                                        else -> tr("Осталось $diffDays дн.", "$diffDays d left")
                                    }
                                }
                            }
                            val trafficLabel = remember(used, total) {
                                when {
                                    total > 0L -> "${bytes(used)} / ${bytes(total)}"
                                    used > 0L -> tr("${bytes(used)} / безлимит", "${bytes(used)} / unlimited")
                                    else -> null
                                }
                            }
                            if (daysLabel != null || trafficLabel != null) {
                                Column(
                                    modifier = Modifier.padding(end = 32.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    daysLabel?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    trafficLabel?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Icon(
                        painter = painterResource(R.drawable.chumpy_ic_chevron_right),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp)
                            .size(24.dp)
                            .graphicsLayer { rotationZ = chevronAngle },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = chooserOpen,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.defaultEffectsSpec()),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (autoFeature) {
                    Surface(
                        onClick = onToggleAuto,
                        shape = RoundedCornerShape(4.dp),
                        color = (if (autoSelect) colors.primaryContainer else colors.surfaceContainer).withSurfaceOpacity(),
                        contentColor = if (autoSelect) colors.onPrimaryContainer else colors.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = if (autoSelect) RoundedCornerShape(12.dp) else CircleShape,
                                color = if (autoSelect) colors.primary else colors.secondaryContainer,
                                contentColor = if (autoSelect) colors.onPrimary else colors.onSecondaryContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.chumpy_ic_explore),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = tr("Умный автовыбор", "Smart auto select"),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = tr("Лучший сервер по всем подпискам", "Best server across subscriptions"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (autoSelect) colors.onPrimaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                subs.forEach { sub ->
                    val isSelected = sub.id == shownSub?.id
                    val isLocal = Local.isLocal(sub)
                    val logo by produceState<ImageBitmap?>(null, sub.id, iconEpoch) {
                        value = if (isLocal) null else withContext(Dispatchers.IO) {
                            SubIcon.load(context, sub.id)?.asImageBitmap()
                        }
                    }
                    Box(Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = (if (isSelected) colors.primaryContainer else colors.surfaceContainer).withSurfaceOpacity(),
                            contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    role = Role.Button,
                                    onClick = { onSelectSub(sub) },
                                    onLongClick = {
                                        askingDeleteSubId = null
                                        openSubMenuId = sub.id
                                    },
                                ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = if (isSelected) RoundedCornerShape(12.dp) else CircleShape,
                                    color = if (isSelected) colors.primary else colors.secondaryContainer,
                                    contentColor = if (isSelected) colors.onPrimary else colors.onSecondaryContainer,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (logo != null) {
                                            Image(
                                                bitmap = logo!!,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(if (isLocal) R.drawable.chumpy_ic_cards_stack else R.drawable.chumpy_ic_database),
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = sub.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val subHint = if (isLocal) {
                                        tr("Вручную добавленные серверы", "Manually added servers")
                                    } else {
                                        sub.info.updatedAt.takeIf { it > 0L }?.let { time(it) } ?: sub.info.url
                                    }
                                    Text(
                                        text = subHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) colors.onPrimaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    painter = painterResource(R.drawable.chumpy_ic_tune),
                                    contentDescription = tr("Действия", "Actions"),
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable {
                                            askingDeleteSubId = null
                                            openSubMenuId = sub.id
                                        },
                                )
                            }
                        }

                        val menuOpen = openSubMenuId == sub.id
                        val askingDelete = askingDeleteSubId == sub.id
                        CardMenu(
                            expanded = menuOpen,
                            onDismissRequest = {
                                openSubMenuId = null
                                askingDeleteSubId = null
                            },
                        ) {
                            if (askingDelete) {
                                DropdownMenuItem(
                                    text = { Text(tr("Да, удалить", "Yes, delete")) },
                                    onClick = {
                                        openSubMenuId = null
                                        askingDeleteSubId = null
                                        onDeleteSub(sub)
                                    },
                                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_delete), null, tint = colors.error) },
                                    colors = MenuDefaults.itemColors(textColor = colors.error, leadingIconColor = colors.error),
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Нет", "No")) },
                                    onClick = { askingDeleteSubId = null },
                                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_close), null) },
                                )
                            } else {
                                if (!isLocal) {
                                    DropdownMenuItem(
                                        text = { Text(tr("Обновить", "Refresh")) },
                                        onClick = {
                                            openSubMenuId = null
                                            onRefreshSub(sub)
                                        },
                                        leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_renew), null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(tr("Изменить", "Edit")) },
                                        onClick = {
                                            openSubMenuId = null
                                            onEditSub(sub)
                                        },
                                        leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_edit), null) },
                                    )
                                    if (!sub.info.routing.isNullOrBlank()) {
                                        DropdownMenuItem(
                                            text = { Text(tr("Правила подписки", "Subscription rules")) },
                                            onClick = {
                                                openSubMenuId = null
                                                onOpenSubRules(sub)
                                            },
                                            leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_tune), null) },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(tr("Скопировать ссылку", "Copy URL")) },
                                        onClick = {
                                            openSubMenuId = null
                                            copyPlain(context, sub.info.url)
                                        },
                                        leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_content_copy), null) },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(tr("Скопировать серверы", "Copy all servers")) },
                                    onClick = {
                                        openSubMenuId = null
                                        onCopyAllServers(sub)
                                    },
                                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_content_copy), null) },
                                )
                                if (isLocal) {
                                    DropdownMenuItem(
                                        text = { Text(tr("Удалить нерабочие", "Remove dead")) },
                                        onClick = {
                                            openSubMenuId = null
                                            onRemoveDead(sub)
                                        },
                                        leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_scan_delete), null) },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(tr("Удалить", "Delete")) },
                                    onClick = { askingDeleteSubId = sub.id },
                                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_delete), null, tint = colors.error) },
                                    colors = MenuDefaults.itemColors(textColor = colors.error, leadingIconColor = colors.error),
                                )
                            }
                        }
                        CardCallout(expanded = menuOpen && askingDelete) {
                            Text(
                                text = tr("Удалить «${sub.title}»?", "Delete \"${sub.title}\"?"),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // Inline Add Subscription / Server row
                AddInlineBlock(
                    expanded = addExpanded,
                    value = addFieldUrl,
                    error = addError,
                    onValueChange = onAddFieldChange,
                    onExpandedChange = { addExpanded = it },
                    onSubmit = onSubmitAdd,
                    onOpenQr = onOpenQr,
                    onOpenFile = { filePicker.launch(arrayOf("*/*")) },
                )
            }
        }
    }
}

@Composable
private fun AddInlineBlock(
    expanded: Boolean,
    value: String,
    error: String?,
    onValueChange: (String) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onSubmit: (String, (String?) -> Unit) -> Unit,
    onOpenQr: () -> Unit,
    onOpenFile: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    var adding by remember { mutableStateOf(false) }

    AnimatedContent(
        targetState = expanded,
        transitionSpec = {
            val dir = if (targetState) 1 else -1
            ContentTransform(
                targetContentEnter = slideInHorizontally(motion.defaultSpatialSpec()) { -dir * it / 2 } + fadeIn(motion.defaultEffectsSpec()),
                initialContentExit = slideOutHorizontally(motion.defaultSpatialSpec()) { dir * it / 2 } + fadeOut(motion.defaultEffectsSpec()),
                sizeTransform = SizeTransform(clip = false),
            )
        },
        label = "add subscription inline",
    ) { isOpen ->
        if (isOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = colors.surfaceContainer.withSurfaceOpacity(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 80.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SubmitFieldRow(
                                value = value,
                                onValueChange = onValueChange,
                                placeholderText = tr("Ссылка подписки или vless://", "Subscription URL or vless://"),
                                onSubmit = {
                                    if (adding) return@SubmitFieldRow
                                    adding = true
                                    onSubmit(value.trim()) { err ->
                                        adding = false
                                        if (err == null) onExpandedChange(false)
                                    }
                                },
                                autofocus = true,
                                loading = adding,
                                onClose = { onExpandedChange(false) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (!error.isNullOrBlank()) {
                            ErrorCard(
                                message = error,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 28.dp, bottomEnd = 28.dp),
                    color = colors.surfaceContainer.withSurfaceOpacity(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tr("Импорт файла или QR", "Import file or QR"),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                        )
                        ActionTile(
                            icon = R.drawable.chumpy_ic_upload_file,
                            label = tr("Из файла", "From file"),
                            onClick = onOpenFile,
                        )
                        ActionTile(
                            icon = R.drawable.chumpy_ic_qr_code_scanner,
                            label = tr("QR-код", "QR code"),
                            onClick = onOpenQr,
                        )
                    }
                }
            }
        } else {
            Surface(
                onClick = { onExpandedChange(true) },
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 28.dp, bottomEnd = 28.dp),
                color = colors.surfaceContainer.withSurfaceOpacity(),
                contentColor = colors.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.chumpy_ic_add),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Text(
                        text = tr("Добавить подписку или серверы", "Add subscription or servers"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SubTile(iconRes: Int, bitmap: ImageBitmap?) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
        modifier = Modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp)),
                )
            } else {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun SubUpdateButton(
    isUpdating: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val poke = rememberHapticPoke()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var taps by remember { mutableIntStateOf(0) }
    val resting = colors.secondaryContainer
    val container by animateColorAsState(
        targetValue = if (pressed) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "sub update",
    )
    val spin = if (isUpdating) {
        rememberInfiniteTransition(label = "sub update spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1_400, easing = LinearEasing)),
            label = "sub update spin angle",
        )
    } else null

    Surface(
        onClick = {
            poke()
            taps++
            onClick()
        },
        interactionSource = interactionSource,
        shape = CircleShape,
        color = container,
        contentColor = colors.onSecondaryContainer,
        modifier = Modifier
            .size(width = 48.dp, height = 36.dp)
            .pressBounce(pressed, taps),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_renew),
                contentDescription = tr("Обновить подписку", "Refresh subscription"),
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = spin?.value ?: 0f },
            )
        }
    }
}

@Composable
private fun ServerSectionCard(
    title: String?,
    items: List<Profile>,
    subId: String,
    selectedProfileRemarks: String?,
    pinnedRemarks: Set<String>,
    pings: Map<String, Int>,
    pingErrors: Map<String, String>,
    waiting: (String) -> Boolean,
    info: ServerInfo,
    tunnelUp: Boolean,
    columns: Int,
    outer: androidx.compose.foundation.shape.CornerBasedShape,
    inner: androidx.compose.foundation.shape.CornerBasedShape,
    menuHostKey: String?,
    onMenuHostChange: (String?) -> Unit,
    keys: IdentityHashMap<Profile, String>,
    isExpanded: (String) -> Boolean,
    onToggleExpand: (String) -> Unit,
    onSelect: (Profile) -> Unit,
    onPing: (Profile) -> Unit,
    onPingGroup: (Profile) -> Unit,
    onPin: (Profile, Boolean) -> Unit,
    onSpeed: (Profile) -> Unit,
    onChainEntry: (Profile) -> Unit,
    onDetails: (Profile) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val guideColor = colors.outlineVariant.copy(alpha = 0.55f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (title != null) {
            Text(
                text = "$title · ${items.size}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 2.dp),
            )
        }
        val rows = remember(items, columns) { items.chunked(columns) }
        val density = LocalDensity.current
        fun CornerSize.dp(): Dp = with(density) { toPx(androidx.compose.ui.geometry.Size(1f, 1f), this).toDp() }
        val outerTop = outer.topStart.dp()
        val outerBottom = outer.bottomStart.dp()
        val innerTop = inner.topStart.dp()
        val innerBottom = inner.bottomStart.dp()

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            rows.forEachIndexed { rowIdx, rowItems ->
                val isFirstRow = rowIdx == 0
                val isLastRow = rowIdx == rows.lastIndex
                val expandedParents = rowItems.filter { it.members.isNotEmpty() && isExpanded(it.remarks) }
                val rowBottomCorner by animateDpAsState(
                    targetValue = if (isLastRow && expandedParents.isEmpty()) outerBottom else innerBottom,
                    animationSpec = motion.defaultSpatialSpec(),
                    label = "server row bottom corner",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    rowItems.forEachIndexed { colIdx, profile ->
                        val isLeft = colIdx == 0
                        val isRight = colIdx == rowItems.lastIndex
                        val shape = RoundedCornerShape(
                            topStart = if (isFirstRow && isLeft) outerTop else innerTop,
                            topEnd = if (isFirstRow && isRight) outerTop else innerTop,
                            bottomStart = if (isLastRow && isLeft) rowBottomCorner else innerBottom,
                            bottomEnd = if (isLastRow && isRight) rowBottomCorner else innerBottom,
                        )
                        val rowKey = keys[profile] ?: profile.remarks
                        val fullMenuKey = "$subId:$rowKey"
                        val isRowExpanded = profile.members.isNotEmpty() && isExpanded(profile.remarks)
                        val hasSelectedMember = profile.members.any { it.remarks == selectedProfileRemarks }
                        ServerRowCard(
                            profile = profile,
                            ping = pings[profile.remarks],
                            error = pingErrors[profile.remarks],
                            waiting = waiting(profile.remarks),
                            selected = profile.remarks == selectedProfileRemarks,
                            pinned = profile.remarks in pinnedRemarks,
                            tunnelUp = tunnelUp,
                            info = info,
                            shape = shape,
                            dimmed = menuHostKey != null && menuHostKey != fullMenuKey,
                            menuOpen = menuHostKey == fullMenuKey,
                            onMenuOpen = { onMenuHostChange(fullMenuKey) },
                            onMenuClose = { onMenuHostChange(null) },
                            onSelect = { onSelect(profile) },
                            onPing = { onPing(profile) },
                            onPingGroup = { onPingGroup(profile) },
                            onPin = { on -> onPin(profile, on) },
                            onSpeed = { onSpeed(profile) },
                            onChainEntry = { onChainEntry(profile) },
                            onDetails = { onDetails(profile) },
                            expanded = isRowExpanded,
                            hasSelectedMember = hasSelectedMember,
                            onToggleExpand = { onToggleExpand(profile.remarks) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowItems.size < columns) {
                        repeat(columns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                rowItems.filter { it.members.isNotEmpty() }.forEach { parent ->
                    val isParentExpanded = isExpanded(parent.remarks)
                    val isLastExpandedInSection = isLastRow && expandedParents.lastOrNull()?.remarks == parent.remarks
                    AnimatedVisibility(
                        visible = isParentExpanded,
                        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.defaultEffectsSpec()),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    val lineX = 12.dp.toPx()
                                    val topY = 8.dp.toPx()
                                    val bottomY = (size.height - 8.dp.toPx()).coerceAtLeast(topY)
                                    drawLine(
                                        color = guideColor,
                                        start = Offset(lineX, topY),
                                        end = Offset(lineX, bottomY),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                }
                                .padding(start = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            parent.members.forEachIndexed { mIdx, member ->
                                val isLastMember = mIdx == parent.members.lastIndex
                                val memberBottom = if (isLastExpandedInSection && isLastMember) outerBottom else innerBottom
                                val memberShape = RoundedCornerShape(
                                    topStart = innerTop,
                                    topEnd = innerTop,
                                    bottomStart = memberBottom,
                                    bottomEnd = memberBottom,
                                )
                                val memberMenuKey = "$subId:m:${parent.remarks}:$mIdx:${member.remarks}"
                                ServerRowCard(
                                    profile = member,
                                    ping = pings[member.remarks],
                                    error = pingErrors[member.remarks],
                                    waiting = waiting(member.remarks),
                                    selected = member.remarks == selectedProfileRemarks,
                                    pinned = member.remarks in pinnedRemarks,
                                    tunnelUp = tunnelUp,
                                    info = info,
                                    shape = memberShape,
                                    dimmed = menuHostKey != null && menuHostKey != memberMenuKey,
                                    menuOpen = menuHostKey == memberMenuKey,
                                    onMenuOpen = { onMenuHostChange(memberMenuKey) },
                                    onMenuClose = { onMenuHostChange(null) },
                                    onSelect = { onSelect(member) },
                                    onPing = { onPing(member) },
                                    onPingGroup = {},
                                    onPin = { on -> onPin(member, on) },
                                    onSpeed = { onSpeed(member) },
                                    onChainEntry = { onChainEntry(member) },
                                    onDetails = { onDetails(member) },
                                    compact = true,
                                    modifier = Modifier.testTag("balancer_member_${member.remarks}"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExpandMembersArrow(
    expanded: Boolean,
    tint: Color,
    container: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) -90f else 90f,
        animationSpec = spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "expand members arrow",
    )
    val bg by animateColorAsState(
        targetValue = container,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "expand members arrow bg",
    )
    val iconTint by animateColorAsState(
        targetValue = tint,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "expand members arrow tint",
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.chumpy_ic_chevron_right),
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = rotation },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ServerRowCard(
    profile: Profile,
    ping: Int?,
    error: String?,
    waiting: Boolean,
    selected: Boolean,
    pinned: Boolean,
    tunnelUp: Boolean,
    info: ServerInfo,
    shape: RoundedCornerShape,
    dimmed: Boolean,
    menuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuClose: () -> Unit,
    onSelect: () -> Unit,
    onPing: () -> Unit,
    onPingGroup: () -> Unit,
    onPin: (Boolean) -> Unit,
    onSpeed: () -> Unit,
    onChainEntry: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    expanded: Boolean = false,
    hasSelectedMember: Boolean = false,
    onToggleExpand: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val ui = LocalUiSettings.current
    val flagStyle = ui.flagStyle
    val masked = ui.maskAddresses

    val (pride, prideStripped) = remember(profile.name) { splitLeadingPrideFlag(profile.name) }
    val (flag, flagStripped) = remember(prideStripped) { splitLeadingFlag(prideStripped) }
    val (stickers, stickerStripped) = remember(flagStripped, ui.emojiStickers) {
        if (ui.emojiStickers) splitLeadingEmoji(flagStripped) else emptyList<String>() to flagStripped
    }
    val resolvedFlag = profile.flag.ifBlank { flag }
    val displayTitle = stickerStripped.ifEmpty { if (masked) tr("Сервер", "Server") else profile.name }

    val selectionProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "server selection",
    )
    val dimAlpha by animateFloatAsState(
        targetValue = if (dimmed || !profile.supported) 0.45f else 1f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "server dim",
    )

    val baseContainer = if (compact) colors.surfaceContainerLow else colors.surfaceContainer
    val containerColor = lerp(baseContainer, colors.primaryContainer, selectionProgress)
        .copy(alpha = dev.yzewe.rynet.ui.chumpy.wallpapers.LocalSurfaceOpacity.current)
    val contentColor = lerp(colors.onSurface, colors.onPrimaryContainer, selectionProgress)
    val supportingColor = lerp(colors.onSurfaceVariant, colors.onPrimaryContainer.copy(alpha = 0.78f), selectionProgress)
    val iconContainerColor = lerp(colors.secondaryContainer, colors.primary, selectionProgress)
    val iconContentColor = lerp(colors.onSecondaryContainer, colors.onPrimary, selectionProgress)

    val extraColor = if ((ping ?: 0) >= HIGH_PING_MS) {
        colors.primary
    } else {
        contentColor.copy(alpha = contentColor.alpha * 0.62f)
    }

    val poke = rememberHapticPoke()
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = dimAlpha },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .combinedClickable(
                        role = Role.Button,
                        onClick = {
                            if (!selected) poke()
                            if (profile.supported) onSelect() else onMenuOpen()
                        },
                        onLongClick = {
                            poke()
                            onMenuOpen()
                        },
                    )
                    .heightIn(min = if (compact) 58.dp else 72.dp)
                    .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(if (compact) 34.dp else 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CookieBackdrop(
                        selected = selected,
                        color = iconContainerColor,
                        animated = tunnelUp,
                    )
                    when {
                        pride != null -> PrideFlagIcon(pride = pride, twemoji = flagStyle == FlagStyle.TWEMOJI)
                        !resolvedFlag.isNullOrBlank() && flagStyle != FlagStyle.GLOBE -> EmojiFlag(
                            emoji = resolvedFlag,
                            twemoji = flagStyle == FlagStyle.TWEMOJI,
                        )
                        profile.members.isNotEmpty() -> Icon(
                            painter = painterResource(R.drawable.chumpy_ic_explore),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = iconContentColor,
                        )
                        else -> Icon(
                            painter = painterResource(R.drawable.chumpy_ic_public),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = iconContentColor,
                        )
                    }
                    if (stickers.isNotEmpty()) {
                        EmojiStickers(emojis = stickers, twemoji = flagStyle == FlagStyle.TWEMOJI)
                    }
                }

                Spacer(Modifier.width(if (compact) 12.dp else 16.dp))

                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        val pingFailed = ping != null && ping < 0
                        val pingLabel = when {
                            waiting -> tr(" · …", " · …")
                            ping == Pings.FAILED -> tr(" · нет пинга", " · failed")
                            ping == Pings.TIMEOUT -> tr(" · таймаут", " · timeout")
                            ping != null && ping >= 0 -> tr(" · $ping мс", " · ${ping}ms")
                            else -> null
                        }
                        if (pingLabel != null) {
                            Text(
                                text = pingLabel,
                                color = if (pingFailed) colors.error else extraColor,
                                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                                textDecoration = if (waiting) TextDecoration.LineThrough else null,
                                maxLines = 1,
                            )
                        }
                    }

                    val pingFailed = ping != null && ping < 0
                    val subLine = when {
                        pingFailed && !error.isNullOrBlank() ->
                            error.substringBefore(':').substringBefore(" — ")
                        !profile.supported ->
                            listOfNotNull(profile.kind.ifBlank { null }, tr("не поддерживается", "not supported")).joinToString(" · ")
                        profile.members.isNotEmpty() -> {
                            val n = plural(profile.members.size, "сервер", "сервера", "серверов", "server")
                            listOfNotNull(n, profile.description?.takeIf { info == ServerInfo.Description && it.isNotBlank() }).joinToString(" · ")
                        }
                        else -> profile.caption(info).orEmpty()
                    }
                    if (subLine.isNotEmpty()) {
                        Text(
                            text = subLine,
                            color = if (pingFailed && !error.isNullOrBlank()) colors.error else supportingColor,
                            style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (waiting) {
                    Spacer(Modifier.width(8.dp))
                    LoadingIndicator(
                        modifier = Modifier.size(20.dp),
                        color = if (selected) contentColor else colors.primary,
                    )
                }

                if (profile.members.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    ExpandMembersArrow(
                        expanded = expanded,
                        tint = when {
                            selected -> contentColor
                            expanded || hasSelectedMember -> colors.primary
                            else -> supportingColor
                        },
                        container = when {
                            selected -> contentColor.copy(alpha = 0.14f)
                            expanded || hasSelectedMember -> colors.primary.copy(alpha = 0.14f)
                            else -> colors.surfaceContainerHighest.copy(alpha = 0.72f)
                        },
                        contentDescription = if (expanded) tr("Свернуть серверы", "Collapse servers") else tr("Развернуть серверы", "Expand servers"),
                        onClick = {
                            poke()
                            onToggleExpand()
                        },
                        modifier = Modifier.testTag("expand_balancer_${profile.remarks}"),
                    )
                }
            }
        }

        CardMenu(
            expanded = menuOpen,
            onDismissRequest = onMenuClose,
        ) {
            if (profile.members.isNotEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (expanded) {
                                tr("Свернуть серверы", "Collapse servers")
                            } else {
                                tr("Показать серверы (${profile.members.size})", "Show servers (${profile.members.size})")
                            },
                        )
                    },
                    onClick = {
                        onMenuClose()
                        onToggleExpand()
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.chumpy_ic_chevron_right),
                            contentDescription = null,
                            modifier = Modifier.graphicsLayer { rotationZ = if (expanded) -90f else 90f },
                        )
                    },
                )
            }
            if (profile.supported) {
                DropdownMenuItem(
                    text = { Text(tr("Проверить пинг", "Ping server")) },
                    onClick = {
                        onMenuClose()
                        onPing()
                    },
                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_speed_normal), null) },
                )
            }
            if (profile.members.isNotEmpty()) {
                DropdownMenuItem(
                    text = { Text(tr("Пинг всех в группе", "Ping all in group")) },
                    onClick = {
                        onMenuClose()
                        onPingGroup()
                    },
                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_renew), null) },
                )
            }
            if (!profile.link.isNullOrBlank()) {
                DropdownMenuItem(
                    text = { Text(tr("Скопировать ссылку", "Copy link")) },
                    onClick = {
                        onMenuClose()
                        copyPlain(context, profile.link)
                        Toast.makeText(context, tr("Ссылка скопирована", "Link copied"), Toast.LENGTH_SHORT).show()
                    },
                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_content_copy), null) },
                )
            }
            DropdownMenuItem(
                text = { Text(tr(if (pinned) "Открепить" else "Закрепить", if (pinned) "Unpin" else "Pin")) },
                onClick = {
                    onMenuClose()
                    onPin(!pinned)
                },
                leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_keep), null) },
            )
            if (profile.supported) {
                DropdownMenuItem(
                    text = { Text(tr("Тест скорости", "Speed test")) },
                    onClick = {
                        onMenuClose()
                        onSpeed()
                    },
                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_download), null) },
                )
                DropdownMenuItem(
                    text = { Text(tr("Сделать входом цепочки", "Set as chain entry")) },
                    onClick = {
                        onMenuClose()
                        onChainEntry()
                    },
                    leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_directions), null) },
                )
            }
            DropdownMenuItem(
                text = { Text(tr("Подробнее, DNS и QR…", "Details, DNS & QR…")) },
                onClick = {
                    onMenuClose()
                    onDetails()
                },
                leadingIcon = { Icon(painterResource(R.drawable.chumpy_ic_info), null) },
            )
        }

        if (pinned) {
            val pinAngle = remember(profile.remarks) {
                18f + (abs(profile.remarks.hashCode()) % 22).toFloat()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp, y = (-10).dp)
                    .padding(6.dp)
                    .graphicsLayer { alpha = dimAlpha },
            ) {
                Icon(
                    painter = painterResource(R.drawable.chumpy_ic_keep),
                    contentDescription = tr("Закреплён", "Pinned"),
                    tint = colors.primary,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = pinAngle },
                )
            }
        }
    }
}

private fun copyPlain(context: Context, text: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
        ?.setPrimaryClip(ClipData.newPlainText("ryNet", text))
}
