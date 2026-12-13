@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.yzewe.rynet.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.Subs
import dev.yzewe.rynet.data.VpnState
import dev.yzewe.rynet.data.WifiAutomation
import dev.yzewe.rynet.data.WifiPauseMode
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.vpn.RynetService

@Composable
internal fun WifiAutomationGroup(
    settings: Settings,
    onChange: (Settings) -> Unit,
) {
    val ctx = LocalContext.current
    var perm by remember { mutableStateOf(WifiAutomation.permissionStatus(ctx)) }
    var snapshot by remember { mutableStateOf(WifiAutomation.currentSnapshot(ctx)) }
    var nearby by remember { mutableStateOf(WifiAutomation.scanNearbySsids(ctx)) }
    var vpnState by remember { mutableStateOf(VpnState.load(ctx)) }
    var vpnConsentNeeded by remember { mutableStateOf(RynetService.consent(ctx) != null) }
    var addDialog by rememberSaveable { mutableStateOf(false) }

    fun refreshLive() {
        perm = WifiAutomation.permissionStatus(ctx)
        snapshot = WifiAutomation.currentSnapshot(ctx)
        nearby = WifiAutomation.scanNearbySsids(ctx)
        vpnState = VpnState.load(ctx)
        vpnConsentNeeded = RynetService.consent(ctx) != null
    }

    LifecycleResumeEffect(Unit) {
        refreshLive()
        onPauseOrDispose {}
    }

    DisposableEffect(ctx) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                vpnState = VpnState.load(context)
            }
        }
        runCatching {
            ContextCompat.registerReceiver(ctx, r, IntentFilter(VpnState.ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        val cm = runCatching { ctx.getSystemService(ConnectivityManager::class.java) }.getOrNull()
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val cb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    val ssid = WifiAutomation.ssidFromCapabilities(caps)
                    snapshot = if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && ssid != null) {
                        WifiAutomation.NetworkSnapshot.Wifi(ssid)
                    } else {
                        WifiAutomation.currentSnapshot(ctx)
                    }
                }

                override fun onLost(network: Network) {
                    snapshot = WifiAutomation.currentSnapshot(ctx)
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    snapshot = WifiAutomation.currentSnapshot(ctx)
                }

                override fun onLost(network: Network) {
                    snapshot = WifiAutomation.currentSnapshot(ctx)
                }
            }
        }
        val mainHandler = Handler(Looper.getMainLooper())
        val registered = cm != null && runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                cm.registerNetworkCallback(req, cb, mainHandler)
            } else {
                cm.registerNetworkCallback(req, cb)
            }
        }.isSuccess
        onDispose {
            runCatching { ctx.unregisterReceiver(r) }
            if (registered) runCatching { cm.unregisterNetworkCallback(cb) }
        }
    }

    val fineLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshLive()
    }

    val bgLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshLive()
    }

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        refreshLive()
        if (RynetService.consent(ctx) == null && settings.hasWifiRule() && Subs.selection(ctx) != null) {
            runCatching { RynetService.startWifiWatch(ctx) }
        }
    }

    val currentWifiSsid = (snapshot as? WifiAutomation.NetworkSnapshot.Wifi)?.ssid
    val currentTrusted = currentWifiSsid != null && WifiAutomation.isTrustedSsid(currentWifiSsid, settings.wifiTrustedSsids)

    fun addSsid(raw: String) {
        val clean = WifiAutomation.normalizeSsid(raw) ?: return
        val updated = WifiAutomation.normalizeList(settings.wifiTrustedSsids + clean)
        onChange(settings.copy(wifiPause = true, wifiMode = WifiPauseMode.Trusted, wifiTrustedSsids = updated))
    }

    fun removeSsid(target: String) {
        val updated = settings.wifiTrustedSsids.filterNot { it.equals(target, ignoreCase = true) }
        onChange(settings.copy(wifiTrustedSsids = updated))
    }

    WifiStatusCard(
        settings = settings,
        snapshot = snapshot,
        vpnState = vpnState,
        currentWifiSsid = currentWifiSsid,
        currentTrusted = currentTrusted,
        onQuickAddCurrent = { currentWifiSsid?.let(::addSsid) },
    )

    Spacer(Modifier.height(12.dp))

    Group(
        listOf(
            Item(
                Glyph.Wifi,
                MaterialShapes.Cookie6Sided,
                tr("Автоматизация по Wi-Fi", "Wi-Fi automation"),
                tr(
                    "Отключать VPN в доверенных Wi-Fi и включать в остальных сетях",
                    "Pause VPN on trusted Wi-Fi and connect on other networks",
                ),
                settings.wifiPause,
            ) {
                onChange(settings.copy(wifiPause = !settings.wifiPause))
            },
        ),
    )

    val needsLocationPerms = settings.wifiMode == WifiPauseMode.Trusted &&
        (!perm.fineLocation || !perm.backgroundLocation || !perm.locationEnabled)
    if (needsLocationPerms || (settings.wifiPause && vpnConsentNeeded)) {
        Spacer(Modifier.height(12.dp))
        WifiPermissionsCard(
            perm = perm,
            needsLocation = settings.wifiMode == WifiPauseMode.Trusted,
            vpnConsentNeeded = settings.wifiPause && vpnConsentNeeded,
            onRequestFine = { fineLocationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
            onRequestBg = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    bgLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            },
            onOpenLocationSettings = {
                runCatching {
                    ctx.startActivity(Intent(AndroidSettings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
            onRequestVpnConsent = {
                RynetService.consent(ctx)?.let { vpnConsentLauncher.launch(it) }
            },
        )
    }

    val on = settings.wifiPause
    ChoiceBlock(
        tr("Режим", "Mode"),
        WifiPauseMode.entries,
        settings.wifiMode,
        { it.title },
        { mode ->
            when (mode) {
                WifiPauseMode.Trusted -> tr(
                    "Отключать VPN только в выбранных Wi-Fi; на мобильной сети и в других Wi-Fi включать автоматически",
                    "Pause VPN only on selected Wi-Fi; reconnect on mobile data or any other Wi-Fi",
                )

                WifiPauseMode.AnyWifi -> tr(
                    "Отключать VPN в любой Wi-Fi сети; при переходе на мобильную сеть включать автоматически",
                    "Pause VPN on any Wi-Fi; reconnect when switching to mobile data",
                )
            }
        },
        enabled = on,
    ) { mode -> onChange(settings.copy(wifiMode = mode)) }

    Header(tr("Поведение", "Behavior"))
    Group(
        listOf(
            Item(
                Glyph.Power,
                MaterialShapes.Gem,
                tr("Автоматически включать VPN", "Auto-connect VPN"),
                tr(
                    "Включать VPN при переходе на мобильную сеть или другой Wi-Fi",
                    "Turn VPN on automatically when switching to mobile data or another Wi-Fi",
                ),
                settings.wifiAutoResume,
                enabled = on,
            ) {
                onChange(settings.copy(wifiAutoResume = !settings.wifiAutoResume))
            },
        ),
    )

    Reveal(settings.wifiMode == WifiPauseMode.Trusted) {
        Column {
            Header(tr("Доверенные Wi-Fi сети", "Trusted Wi-Fi networks"))
            TrustedWifiListCard(
                trusted = settings.wifiTrustedSsids,
                currentWifiSsid = currentWifiSsid,
                enabled = on,
                onAddClick = {
                    refreshLive()
                    addDialog = true
                },
                onRemove = ::removeSsid,
            )
        }
    }

    if (addDialog) {
        AddTrustedWifiDialog(
            currentWifiSsid = currentWifiSsid,
            nearby = nearby,
            existing = settings.wifiTrustedSsids,
            onAdd = { ssid ->
                addSsid(ssid)
                addDialog = false
            },
            onDismiss = { addDialog = false },
        )
    }
}

@Composable
private fun WifiStatusCard(
    settings: Settings,
    snapshot: WifiAutomation.NetworkSnapshot,
    vpnState: VpnState,
    currentWifiSsid: String?,
    currentTrusted: Boolean,
    onQuickAddCurrent: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val paused = vpnState.wifiPausedSsid != null
    val pausedLabel = vpnState.wifiPausedSsid?.takeIf { it != "*" }
    val networkText = when (snapshot) {
        is WifiAutomation.NetworkSnapshot.Wifi -> when {
            snapshot.ssid != null -> tr("Текущая сеть: Wi-Fi «${snapshot.ssid}»", "Current network: Wi-Fi \"${snapshot.ssid}\"")
            else -> tr("Текущая сеть: Wi-Fi (имя скрыто системой)", "Current network: Wi-Fi (name hidden by Android)")
        }

        is WifiAutomation.NetworkSnapshot.Other -> when (snapshot.transport) {
            "cellular" -> tr("Текущая сеть: Мобильный интернет", "Current network: Mobile data")
            "ethernet" -> tr("Текущая сеть: Ethernet", "Current network: Ethernet")
            else -> tr("Текущая сеть: Другая сеть", "Current network: Other network")
        }

        WifiAutomation.NetworkSnapshot.Offline -> tr("Текущая сеть: Нет подключения", "Current network: Offline")
    }

    val (badge, bg, fg) = when {
        paused && pausedLabel != null -> Triple(tr("Пауза · $pausedLabel", "Paused · $pausedLabel"), c.tertiaryContainer, c.onTertiaryContainer)
        paused -> Triple(tr("Пауза · Wi-Fi", "Paused · Wi-Fi"), c.tertiaryContainer, c.onTertiaryContainer)
        !settings.wifiPause -> Triple(tr("Выкл", "Off"), c.inner, c.onSurfaceVariant)
        vpnState.status == Status.On -> Triple(tr("VPN включён", "VPN active"), c.secondaryContainer, c.onSecondaryContainer)
        settings.wifiMode == WifiPauseMode.Trusted && settings.wifiTrustedSsids.isEmpty() ->
            Triple(tr("Нет сетей", "No networks"), c.errorContainer, c.onErrorContainer)
        else -> Triple(tr("Готов", "Ready"), c.secondaryContainer, c.onSecondaryContainer)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(if (paused) c.tertiaryContainer.copy(alpha = 0.35f) else c.card)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapeIcon(
                Glyph.Wifi,
                MaterialShapes.Cookie6Sided,
                if (paused) c.tertiary else c.primaryContainer,
                if (paused) c.onTertiary else c.onPrimaryContainer,
                size = 44.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tr("Статус сети", "Network status"),
                    style = PageType.rowTitle,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    networkText,
                    style = PageType.rowSummary,
                    color = c.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Chip(badge, container = bg, content = fg)
        }

        if (settings.wifiMode == WifiPauseMode.Trusted && currentWifiSsid != null && !currentTrusted) {
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(
                onClick = onQuickAddCurrent,
                modifier = Modifier.fillMaxWidth().testTag("wifi_quick_add_current"),
            ) {
                Icon(Glyph.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    tr("Добавить текущий Wi-Fi «$currentWifiSsid»", "Add current Wi-Fi \"$currentWifiSsid\""),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WifiPermissionsCard(
    perm: WifiAutomation.PermissionStatus,
    needsLocation: Boolean,
    vpnConsentNeeded: Boolean,
    onRequestFine: () -> Unit,
    onRequestBg: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onRequestVpnConsent: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(c.errorContainer.copy(alpha = 0.32f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            tr("Нужны разрешения Android", "Android permissions needed"),
            style = PageType.rowTitle,
            color = c.onSurface,
        )
        if (needsLocation && !perm.fineLocation) {
            Text(
                tr(
                    "Чтобы определять имя (SSID) Wi-Fi сети, Android требует доступ к геолокации. Координаты никуда не отправляются.",
                    "Android requires location permission to read the Wi-Fi name (SSID). Location is never sent anywhere.",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onRequestFine, modifier = Modifier.fillMaxWidth()) {
                Text(tr("Выдать доступ к имени Wi-Fi", "Grant Wi-Fi name access"))
            }
        } else if (needsLocation && !perm.backgroundLocation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Text(
                tr(
                    "Чтобы VPN автоматически отключался и включался при выключенном экране и в фоне, выберите «Разрешать в любом режиме».",
                    "To switch VPN automatically in the background and with screen off, select \"Allow all the time\".",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onRequestBg, modifier = Modifier.fillMaxWidth()) {
                Text(tr("Разрешить работу в фоне", "Allow in background"))
            }
        }
        if (needsLocation && !perm.locationEnabled) {
            Text(
                tr(
                    "Системная «Геолокация» выключена — без неё Android скрывает имя Wi-Fi.",
                    "System Location is turned off — Android hides Wi-Fi SSID while it's off.",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onOpenLocationSettings, modifier = Modifier.fillMaxWidth()) {
                Text(tr("Включить системную геолокацию", "Enable system Location"))
            }
        }
        if (vpnConsentNeeded) {
            Text(
                tr(
                    "Выдайте разрешение VPN, чтобы приложение могло само включать туннель вне доверенных Wi-Fi.",
                    "Grant VPN permission so the app can connect automatically outside trusted Wi-Fi.",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onRequestVpnConsent, modifier = Modifier.fillMaxWidth()) {
                Text(tr("Разрешить VPN", "Grant VPN permission"))
            }
        }
    }
}

@Composable
private fun TrustedWifiListCard(
    trusted: List<String>,
    currentWifiSsid: String?,
    enabled: Boolean,
    onAddClick: () -> Unit,
    onRemove: (String) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(c.card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (trusted.isEmpty()) {
            Text(
                tr(
                    "Список пуст. Добавьте домашний или рабочий Wi-Fi — при подключении к нему VPN сам выключится, а на мобильной сети или в другом Wi-Fi включится снова.",
                    "List is empty. Add your home or work Wi-Fi — VPN will pause automatically there and reconnect on mobile data or other Wi-Fi networks.",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
            )
        } else {
            trusted.forEach { ssid ->
                val activeNow = currentWifiSsid != null && currentWifiSsid.equals(ssid, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (activeNow) c.primaryContainer.copy(alpha = 0.4f) else c.inner)
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Glyph.Wifi,
                        contentDescription = null,
                        tint = if (activeNow) c.primary else c.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = ssid,
                            style = MaterialTheme.typography.bodyLarge,
                            color = c.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (activeNow) {
                            Text(
                                text = tr("Подключено сейчас", "Connected now"),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.primary,
                            )
                        }
                    }
                    IconButton(onClick = { onRemove(ssid) }) {
                        Icon(
                            Glyph.Delete,
                            contentDescription = tr("Удалить", "Remove"),
                            tint = c.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(2.dp))
        FilledTonalButton(
            onClick = onAddClick,
            enabled = enabled || trusted.isEmpty(),
            modifier = Modifier.fillMaxWidth().testTag("wifi_add_manual_button"),
        ) {
            Icon(Glyph.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Добавить Wi-Fi сеть", "Add Wi-Fi network"))
        }
    }
}

@Composable
private fun AddTrustedWifiDialog(
    currentWifiSsid: String?,
    nearby: List<String>,
    existing: List<String>,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    var text by rememberSaveable { mutableStateOf("") }
    val suggestions = remember(currentWifiSsid, nearby, existing) {
        val all = buildList {
            currentWifiSsid?.let { add(it) }
            addAll(nearby)
        }
        WifiAutomation.normalizeList(all).filterNot { s ->
            existing.any { it.equals(s, ignoreCase = true) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Добавить Wi-Fi сеть", "Add Wi-Fi network")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    tr(
                        "Введите точное имя Wi-Fi сети (SSID) или выберите из найденных рядом.",
                        "Enter the exact Wi-Fi name (SSID) or tap one found nearby.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(tr("Имя Wi-Fi (SSID)", "Wi-Fi name (SSID)")) },
                    placeholder = { Text("Home_5G") },
                    modifier = Modifier.fillMaxWidth().testTag("wifi_ssid_input"),
                )
                if (suggestions.isNotEmpty()) {
                    Text(
                        tr("Сети рядом", "Nearby networks"),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                    ) {
                        suggestions.take(12).forEach { ssid ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.secondaryContainer)
                                    .clickable { onAdd(ssid) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Glyph.Wifi, null, tint = c.onSecondaryContainer, modifier = Modifier.size(15.dp))
                                Text(
                                    text = ssid,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { WifiAutomation.normalizeSsid(text)?.let(onAdd) },
                enabled = WifiAutomation.normalizeSsid(text) != null,
                modifier = Modifier.testTag("wifi_ssid_confirm"),
            ) {
                Text(tr("Добавить", "Add"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Отмена", "Cancel"))
            }
        },
    )
}
