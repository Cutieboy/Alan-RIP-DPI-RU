package com.alan.ripdpi.ui

import com.alan.ripdpi.core.AlanDohEngine

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.NetworkPing
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.util.Locale


private fun sanitizePersianStatusLine(raw: String, progress: Int): String {
    val clean = raw.trim()
    if (clean.isEmpty() || clean.contains("[") || clean.contains("]") || clean.contains("VEC-", true) || clean.contains("://") || clean.contains(".pages.") || clean.contains(".workers.")) {
        return when {
            progress < 25 -> "Подготовка ядра и проверка сети..."
            progress < 55 -> "Параллельная проверка шести маршрутов и поиск лучшего метода..."
            progress < 85 -> "Согласование TLS и проверка работоспособности туннеля..."
            else -> "Установка и закрепление защищённого туннеля..."
        }
    }
    return clean
}

private fun sanitizeCleanServerTitle(rawName: String, fallbackProto: String): String {
    val clean = rawName.trim()
    return if (clean.isNotBlank()) clean else fallbackProto
}

@Composable
fun HomeTabScreen(
    telemetry: TelemetrySnapshot,
    connectionStages: List<ConnectionStageStep>,
    liveVectorProbes: List<LiveVectorProbeItem>,
    profiles: List<ProfileItem>,
    settings: EngineSettings,
    availableRepoLocations: List<RepoLocationOption> = emptyList(),
    repoScanReport: RepoScanReportSummary = RepoScanReportSummary(),
    subscriptions: List<SubscriptionItem> = emptyList(),
    dohServers: List<DohServerUiItem> = emptyList(),
    dohScanState: DohScanUiState = DohScanUiState(),
    onToggleConnection: () -> Unit,
    onActivateAutoMode: (connectNow: Boolean) -> Unit,
    onConnectBestUserConfig: (applyDpiMethods: Boolean) -> Unit = {},
    onToggleApplyDpiOnUserAuto: (Boolean) -> Unit = {},
    onSelectAutoRepoCountry: (countryCode: String, reconnectIfActive: Boolean) -> Unit = { _, _ -> },
    onRefreshAutoRepoCatalog: () -> Unit = {},
    onImportFromClipboard: () -> Unit,
    onSelectProfile: (Int) -> Unit,
    onSetTunnelMode: (String) -> Unit = {},
    onOpenSplitTunnelDialog: () -> Unit = {},
    onOpenDohScanner: () -> Unit = {},
    onReconnect: () -> Unit = onToggleConnection,
    onPingActiveTarget: () -> Unit = {},
    cloudRepoSpeedRows: List<CloudRepoSpeedRow> = emptyList(),
    cloudRepoSpeedState: CloudRepoSpeedUiState = CloudRepoSpeedUiState(),
    onSelectAutoTransport: (String) -> Unit = {},
    onStartCloudRepoSpeedTest: (countryFilter: String, transportFilter: String) -> Unit = { _, _ -> },
    onStopCloudRepoSpeedTest: () -> Unit = {},
    onConnectCloudRepoSpeedRow: (CloudRepoSpeedRow) -> Unit = {},
    scannerPrefs: ScannerPrefs = ScannerPrefs(),
    onToggleDnsChainAntiDpi: (Boolean) -> Unit = {},
    onToggleXrayDnsChainMode: (Boolean) -> Unit = {},
    onConnectBestUserConfigInGroup: (applyDpi: Boolean, groupName: String) -> Unit = { d, _ -> onConnectBestUserConfig(d) },
    onSelectDirectDnsVector: (String) -> Unit = {},
    onSetPreferredAutoUserGroup: (String) -> Unit = {}
) {
    val p = LocalAlanPalette.current
    var showAutoLocationSheet by remember { mutableStateOf(false) }
    var showManualServerPicker by remember { mutableStateOf(false) }
    var showLiveRouteModal by remember { mutableStateOf(false) }
    var showDirectDnsMethodSheet by remember { mutableStateOf(false) }
    var showHomeSubAutoPicker by remember { mutableStateOf(false) }

    val isPureAutoMode = settings.autoPilot || telemetry.activeProfileUid == "__SMART_AUTO__"
    val preferredAutoCode = settings.preferredAutoCountry.uppercase(Locale.US)

    val selectedAutoLocation = remember(availableRepoLocations, preferredAutoCode) {
        availableRepoLocations.firstOrNull {
            it.countryCode.equals(preferredAutoCode, ignoreCase = true)
        } ?: availableRepoLocations.firstOrNull() ?: RepoLocationOption(
            countryCode = "AUTO",
            countryNameFa = "Автоматически (быстрейший)",
            flagEmoji = "",
            serverCount = profiles.size.coerceAtLeast(12),
            avgPingMs = 140
        )
    }

    val activeIdx = remember(profiles, telemetry.selectedIndex, isPureAutoMode) {
        if (isPureAutoMode) {
            -1
        } else {
            val byFlag = profiles.indexOfFirst { it.isSelected }
            when {
                byFlag >= 0 -> byFlag
                telemetry.selectedIndex in profiles.indices -> telemetry.selectedIndex
                else -> -1
            }
        }
    }
    val activeProfile = if (isPureAutoMode) null else profiles.getOrNull(activeIdx)
    val isErrorPhase = telemetry.uiPhase.equals("ERROR", ignoreCase = true)
    val isDisconnectingPhase = telemetry.uiPhase.equals("DISCONNECTING", ignoreCase = true)

    val cleanStatusHeadline = when {
        isDisconnectingPhase -> "Отключение..."
        telemetry.isConnected && isPureAutoMode -> "Подключено через интеллектуальный облачный узел"
        telemetry.isConnected && (settings.proxyOnlyMode || settings.tunnelMode.equals("PROXY", true)) -> "Локальный прокси активен: SOCKS5 :${settings.socksPort} • HTTP :${settings.httpPort}"
        telemetry.isConnected -> "Защищённый туннель работает через личный профиль"
        telemetry.isConnecting -> sanitizePersianStatusLine(telemetry.statusDetail, telemetry.progressPercent)
        isErrorPhase -> "Не удалось подключиться. Попробуйте другой метод или сервер"
        isPureAutoMode -> "Готово к интеллектуальному подключению"
        else -> "Готово к подключению"
    }

    val locationTitleText = when {
        !isPureAutoMode && activeProfile != null -> activeProfile.countryName.ifBlank { "Выбранный сервер" }
        selectedAutoLocation.countryCode == "AUTO" -> "Автоматически (быстрейший)"
        else -> selectedAutoLocation.countryNameFa
    }
    val locationSubText = when {
        telemetry.isConnected && telemetry.egressIp.isNotBlank() && telemetry.egressIp != "—" -> telemetry.egressIp
        !isPureAutoMode && activeProfile != null -> "${activeProfile.host}:${activeProfile.port}"
        else -> "Серверов в наборе: ${selectedAutoLocation.serverCount}"
    }

    val isEnterpriseActive = activeProfile != null && activeProfile.protocol.lowercase(Locale.US) in setOf("anyconnect", "openconnect", "ikev2", "l2tp")
    val activeVecLabel = if (isEnterpriseActive || !settings.applyDpiOnUserAuto) {
        "RAW"
    } else if (telemetry.isConnected) {
        telemetry.activeVectorId
    } else if (!settings.applyDpiOnUserAuto && !isPureAutoMode) {
        "VEC-00"
    } else {
        settings.manualVectorId
    }

    val connectionTitleText = when {
        isPureAutoMode -> "Умный облачный репозиторий"
        activeProfile != null -> sanitizeCleanServerTitle(activeProfile.name, activeProfile.protocol)
        else -> "Личный репозиторий (${profiles.size})"
    }

    val activeDohLabel = remember(dohScanState.activeDohName, settings.activeDohUrl) {
        dohScanState.activeDohName.ifBlank { "Cloudflare DoH" }
    }

    val splitTunnelBadge = remember(settings.splitTunnelMode, settings.splitTunnelPackagesCsv) {
        val cnt = settings.splitTunnelPackagesCsv.split(",").count { it.isNotBlank() }
        when (settings.splitTunnelMode.uppercase(Locale.US)) {
            "INCLUDE" -> if (cnt > 0) "Только приложений: $cnt" else "Раздельная маршрутизация приложений"
            "EXCLUDE" -> if (cnt > 0) "Исключения: $cnt" else "Раздельная маршрутизация приложений"
            else -> "Все приложения"
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        val compact = maxHeight < 650.dp
        val orbAreaHeight = if (compact) 196.dp else 232.dp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Top Hero: Wide Bubble Field + Seamless One-Piece Morphing Orb
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                CenterPowerOrbButton(
                    isConnected = telemetry.isConnected,
                    isConnecting = telemetry.isConnecting,
                    uiPhase = telemetry.uiPhase,
                    progressPercent = telemetry.progressPercent,
                    accentColorLong = telemetry.accentPrimaryColor,
                    onClick = onToggleConnection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(orbAreaHeight)
                )

                Text(
                    text = cleanStatusHeadline,
                    color = when {
                        telemetry.isConnected -> p.emerald
                        telemetry.isConnecting -> p.accentGold
                        isErrorPhase -> p.danger
                        else -> p.textSecondary
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable {
                        if (telemetry.isConnecting || telemetry.isConnected) {
                            showLiveRouteModal = true
                        }
                    }
                )
            }

            // 2. Telemetry & Quick User Auto-Connect Pod (Liquid Glass shell + Neumorphic inset meters)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alanLiquidGlass(cornerRadius = 22.dp)
                    .padding(horizontal = 13.dp, vertical = if (compact) 9.dp else 11.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .alanGlassCard(cornerRadius = 11.dp)
                                .clickable {
                                    if (isPureAutoMode) onActivateAutoMode(true) else onReconnect()
                                }
                                .padding(horizontal = 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Переподключиться",
                                    tint = if (telemetry.isConnected) p.emerald else p.accentGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("Переподключиться", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .alanGlassCard(cornerRadius = 11.dp)
                                .clickable {
                                    onConnectBestUserConfig(settings.applyDpiOnUserAuto)
                                }
                                .padding(horizontal = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Bolt, null, tint = p.accentGold, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Лучший мой профиль",
                                    color = p.accentGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .alanInteractiveLiquidGlass(
                                highlighted = telemetry.pingMs > 0,
                                cornerRadius = 11.dp,
                                accentBorderColor = if (telemetry.pingMs in 1..300) p.emerald else p.accentGold,
                                onClick = { onPingActiveTarget() }
                            )
                            .padding(horizontal = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NetworkPing,
                            contentDescription = "Проверить задержку",
                            tint = if (telemetry.pingMs in 1..300) p.emerald else p.accentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        LtrContent {
                            Text(
                                text = if (telemetry.pingMs > 0) "${telemetry.pingMs}ms" else "Задержка",
                                color = if (telemetry.pingMs in 1..300) p.emerald else p.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(1f)
                            .alanNeuInset(cornerRadius = 12.dp)
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.ArrowDownward, null, tint = p.emerald, modifier = Modifier.size(13.dp))
                            Text("Приём", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        LtrContent {
                            Text(
                                text = if (telemetry.isConnected) telemetry.rxRateLabel else "0 B/s",
                                color = p.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(1f)
                            .alanNeuInset(cornerRadius = 12.dp)
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.ArrowUpward, null, tint = p.accentGold, modifier = Modifier.size(13.dp))
                            Text("Передача", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        LtrContent {
                            Text(
                                text = if (telemetry.isConnected) telemetry.txRateLabel else "0 B/s",
                                color = p.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }

            // 3. Borderless Mode Switcher
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alanNeuInset(cornerRadius = 16.dp)
                    .padding(5.dp)
            ) {
                val curMode = if (settings.tunnelMode.equals("DOH_VEIL", ignoreCase = true)) "DOH_VEIL" else "VPN"
                listOf(
                    "VPN" to if (settings.proxyOnlyMode) "VPN • прокси" else "VPN-туннель",
                    "DOH_VEIL" to if (settings.proxyOnlyMode) "DNS-туннель • прокси" else "Прямой DNS-туннель"
                ).forEach { (modeKey, modeTitle) ->
                    val selected = curMode == modeKey
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .then(
                                if (selected) {
                                    Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 12.dp)
                                } else {
                                    Modifier.clip(RoundedCornerShape(12.dp))
                                }
                            )
                            .clickable { onSetTunnelMode(modeKey) }
                    ) {
                        Text(
                            text = modeTitle,
                            color = when {
                                selected && modeKey == "VPN" -> p.emerald
                                selected -> p.accentGold
                                else -> p.textSecondary
                            },
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            // 4. Adaptive Bento Deck (VPN Mode vs Direct DNS Tunnel Mode)
            val isDirectDnsMode = settings.tunnelMode.equals("DOH_VEIL", ignoreCase = true)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isDirectDnsMode) {
                    // DIRECT DNS TUNNEL MODE: Server Location card removed; replaced by Active DNS Server + Direct Anti-DPI Method
                    val activeDnsUrl = settings.activeDohUrl.ifBlank { dohScanState.activeDohUrl }
                    val activeDnsProto = AlanDohEngine.detectProtocolTag(activeDnsUrl)
                    val activeDirectVec = scannerPrefs.dnsDirectVectorId.trim().ifBlank { "VEC-26" }
                    val directMethodLabel = when {
                        !scannerPrefs.dnsChainAntiDpi -> "Только DNS-туннель"
                        settings.finalmaskEnabled -> "FinalMask JSON"
                        else -> "$activeDirectVec (обход DPI)"
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .alanGlassCard(cornerRadius = 20.dp)
                                .clickable { onOpenDohScanner() }
                                .padding(horizontal = 13.dp, vertical = if (compact) 9.dp else 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Прямой DNS-сервер", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(24.dp)
                                        .alanNeuInset(cornerRadius = 7.dp, accented = true)
                                        .padding(horizontal = 6.dp)
                                ) {
                                    LtrContent {
                                        Text(activeDnsProto, color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp)
                                    }
                                }
                            }
                            Text(
                                text = dohScanState.activeDohName.ifBlank { activeDohLabel },
                                color = p.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.2.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LtrContent {
                                Text(
                                    text = activeDnsUrl,
                                    color = p.textSecondary,
                                    fontSize = 9.2.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .alanGlassCard(cornerRadius = 20.dp)
                                .clickable { showDirectDnsMethodSheet = true }
                                .padding(horizontal = 13.dp, vertical = if (compact) 9.dp else 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Метод прямого соединения", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(24.dp)
                                        .alanNeuInset(cornerRadius = 7.dp, accented = scannerPrefs.dnsChainAntiDpi)
                                        .clickable { onToggleDnsChainAntiDpi(!scannerPrefs.dnsChainAntiDpi) }
                                        .padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = if (scannerPrefs.dnsChainAntiDpi) "Обход DPI включён" else "Только DNS",
                                        color = if (scannerPrefs.dnsChainAntiDpi) p.accentGold else p.textSecondary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 8.5.sp
                                    )
                                }
                            }
                            Text(
                                text = directMethodLabel,
                                color = p.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (scannerPrefs.dnsChainAntiDpi) "Сменить прямой метод • блокировать QUIC" else "Нажмите, чтобы выбрать прямой метод",
                                color = if (scannerPrefs.dnsChainAntiDpi) p.emerald else p.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.2.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    // VPN MODE: Server Location + Profile & Method (synced with new dual DNS/DPI architecture)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .alanGlassCard(cornerRadius = 20.dp)
                                .clickable { showAutoLocationSheet = true }
                                .padding(horizontal = 13.dp, vertical = if (compact) 9.dp else 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Расположение сервера", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .alanNeuInset(cornerRadius = 8.dp)
                                ) {
                                    Icon(Icons.Outlined.Public, null, tint = p.emerald, modifier = Modifier.size(15.dp))
                                }
                            }
                            Text(
                                text = locationTitleText,
                                color = p.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LtrContent {
                                Text(
                                    text = locationSubText,
                                    color = p.textSecondary,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .alanGlassCard(cornerRadius = 20.dp)
                                .clickable { showManualServerPicker = true }
                                .padding(horizontal = 13.dp, vertical = if (compact) 9.dp else 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Профиль и метод", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(24.dp)
                                        .alanNeuInset(cornerRadius = 7.dp, accented = settings.applyDpiOnUserAuto)
                                        .clickable { onToggleApplyDpiOnUserAuto(!settings.applyDpiOnUserAuto) }
                                        .padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = if (settings.applyDpiOnUserAuto) "Обход DPI включён" else "Обычный режим v2ray",
                                        color = if (settings.applyDpiOnUserAuto) p.accentGold else p.textSecondary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 8.5.sp
                                    )
                                }
                            }
                            LtrContent {
                                Text(
                                    text = connectionTitleText,
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LtrContent {
                                    Text(
                                        text = "${activeProfile?.protocol?.uppercase(Locale.US) ?: "VLESS"} • $activeVecLabel",
                                        color = p.emerald,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.2.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                val subBadgeLabel = if (settings.preferredAutoUserGroup.equals("ALL", true) || settings.preferredAutoUserGroup.isBlank()) {
                                    "Подписка: все"
                                } else {
                                    "Подписка: ${settings.preferredAutoUserGroup}"
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .alanNeuInset(
                                            cornerRadius = 6.dp,
                                            accented = !settings.preferredAutoUserGroup.equals("ALL", true) && settings.preferredAutoUserGroup.isNotBlank()
                                        )
                                        .clickable { showHomeSubAutoPicker = true }
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = subBadgeLabel,
                                        color = if (!settings.preferredAutoUserGroup.equals("ALL", true) && settings.preferredAutoUserGroup.isNotBlank()) p.accentGold else p.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.2.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Utility Bar: Dual-mode DNS Control + Split-Tunnel
                Row(
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(1.25f)
                            .alanGlassCard(cornerRadius = 16.dp)
                            .alanSpringClickable { onOpenDohScanner() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(p.emerald))
                            LtrContent {
                                Text(
                                    text = activeDohLabel,
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (!isDirectDnsMode) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(22.dp)
                                    .alanNeuInset(cornerRadius = 6.dp, accented = settings.xrayDnsChainMode)
                                    .clickable { onToggleXrayDnsChainMode(!settings.xrayDnsChainMode) }
                                    .padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = if (settings.xrayDnsChainMode) "Цепочка DNS + обход DPI" else "Стандартный DNS",
                                    color = if (settings.xrayDnsChainMode) p.emerald else p.accentGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 8.5.sp
                                )
                            }
                        } else {
                            Text("Изменить DNS", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 9.2.sp)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(0.85f)
                            .alanGlassCard(cornerRadius = 16.dp)
                            .alanSpringClickable { onOpenSplitTunnelDialog() }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Apps, null, tint = p.accentGold, modifier = Modifier.size(14.dp))
                            Text(
                                text = splitTunnelBadge,
                                color = p.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAutoLocationSheet) {
        SmartRepoLocationPickerSheet(
            locations = availableRepoLocations,
            selectedCode = preferredAutoCode,
            selectedTransport = settings.preferredAutoTransport,
            report = repoScanReport,
            isConnected = telemetry.isConnected,
            speedRows = cloudRepoSpeedRows,
            speedState = cloudRepoSpeedState,
            onDismiss = { showAutoLocationSheet = false },
            onRefreshCatalog = onRefreshAutoRepoCatalog,
            onSelectLocation = { code ->
                showAutoLocationSheet = false
                onSelectAutoRepoCountry(code, telemetry.isConnected)
            },
            onSelectTransport = { tr ->
                onSelectAutoTransport(tr)
            },
            onStartSpeedTest = { cCode, tr ->
                onStartCloudRepoSpeedTest(cCode, tr)
            },
            onStopSpeedTest = onStopCloudRepoSpeedTest,
            onConnectSpeedRow = { row ->
                showAutoLocationSheet = false
                onConnectCloudRepoSpeedRow(row)
            },
            onSwitchToManualList = {
                showAutoLocationSheet = false
                showManualServerPicker = true
            }
        )
    }

    if (showManualServerPicker) {
        ManualServerPickerDialog(
            profiles = profiles,
            subscriptions = subscriptions,
            activeIdx = activeIdx,
            isPureAutoMode = isPureAutoMode,
            applyDpiOnUserAuto = settings.applyDpiOnUserAuto,
            onDismiss = { showManualServerPicker = false },
            onImportFromClipboard = {
                showManualServerPicker = false
                onImportFromClipboard()
            },
            onSwitchToAutoRepo = {
                showManualServerPicker = false
                onActivateAutoMode(false)
                showAutoLocationSheet = true
            },
            onToggleApplyDpi = { en -> onToggleApplyDpiOnUserAuto(en) },
            onConnectBestUserConfig = { applyDpi ->
                showManualServerPicker = false
                onConnectBestUserConfig(applyDpi)
            },
            onConnectBestInGroup = { applyDpi, grp ->
                showManualServerPicker = false
                onConnectBestUserConfigInGroup(applyDpi, grp)
            },
            onSelectProfile = { idx ->
                showManualServerPicker = false
                onSelectProfile(idx)
            }
        )
    }

    if (showLiveRouteModal) {
        LiveRouteTimelineDialog(
            stages = connectionStages,
            probes = liveVectorProbes,
            onDismiss = { showLiveRouteModal = false }
        )
    }

    if (showDirectDnsMethodSheet) {
        DirectDnsMethodPickerDialog(
            chainEnabled = scannerPrefs.dnsChainAntiDpi,
            selectedVectorId = scannerPrefs.dnsDirectVectorId.ifBlank { "VEC-26" },
            onDismiss = { showDirectDnsMethodSheet = false },
            onToggleChain = { en -> onToggleDnsChainAntiDpi(en) },
            onSelectVector = { vid ->
                onSelectDirectDnsVector(vid)
                showDirectDnsMethodSheet = false
            }
        )
    }

    if (showHomeSubAutoPicker) {
        HomeSubAutoPickerDialog(
            profiles = profiles,
            subscriptions = subscriptions,
            selectedGroup = settings.preferredAutoUserGroup.ifBlank { "ALL" },
            applyDpi = settings.applyDpiOnUserAuto,
            onDismiss = { showHomeSubAutoPicker = false },
            onSelectGroupOnly = { grp ->
                onSetPreferredAutoUserGroup(grp)
                showHomeSubAutoPicker = false
            },
            onConnectAutoInGroup = { grp ->
                onSetPreferredAutoUserGroup(grp)
                showHomeSubAutoPicker = false
                onConnectBestUserConfigInGroup(settings.applyDpiOnUserAuto, grp)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmartRepoLocationPickerSheet(
    locations: List<RepoLocationOption>,
    selectedCode: String,
    selectedTransport: String = "ALL",
    report: RepoScanReportSummary,
    isConnected: Boolean,
    speedRows: List<CloudRepoSpeedRow> = emptyList(),
    speedState: CloudRepoSpeedUiState = CloudRepoSpeedUiState(),
    onDismiss: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onSelectLocation: (String) -> Unit,
    onSelectTransport: (String) -> Unit = {},
    onStartSpeedTest: (countryFilter: String, transportFilter: String) -> Unit = { _, _ -> },
    onStopSpeedTest: () -> Unit = {},
    onConnectSpeedRow: (CloudRepoSpeedRow) -> Unit = {},
    onSwitchToManualList: () -> Unit
) {
    val p = LocalAlanPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sheetTab by rememberSaveable { mutableStateOf("LOCATIONS") }
    var activeTransport by remember(selectedTransport) { mutableStateOf(selectedTransport.ifBlank { "ALL" }) }

    val transportItems = remember {
        listOf(
            Triple("ALL", "Все транспорты и протоколы", "Рекомендуется • все рабочие серверы набора"),
            Triple("XHTTP", "XHTTP (Xray v26)", "Оптимально для работы за CDN и Cloudflare"),
            Triple("WS", "WebSocket (WS)", "Хорошая совместимость с рабочими IP и Cloudflare"),
            Triple("GRPC", "gRPC (HTTP/2)", "Стабильное мультиплексирование с низкой задержкой"),
            Triple("REALITY", "XTLS Reality", "Прямое подключение без CDN"),
            Triple("TLS", "Стандартный TLS", "Полное шифрование транспортного уровня"),
            Triple("TCP", "TCP / Raw", "Прямое соединение с низкими накладными расходами"),
            Triple("VLESS", "Протокол VLESS", "Самый лёгкий протокол нового поколения Xray"),
            Triple("VMESS", "Протокол VMess", "Классический протокол с шифрованием"),
            Triple("TROJAN", "Протокол Trojan", "Имитация обычного HTTPS-трафика")
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surfaceBg,
        contentColor = p.textPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                verticalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Расположение, транспорты и проверка скорости серверов",
                        color = p.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                    AlanNeuIconButton(
                        icon = Icons.Outlined.Close,
                        tint = p.textSecondary,
                        size = 32.dp,
                        onClick = onDismiss
                    )
                }

                // 3-Tab Switcher: Locations | Protocols & Transports | GitHub Speed Test
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alanNeuInset(cornerRadius = 14.dp)
                        .padding(4.dp)
                ) {
                    listOf(
                        "LOCATIONS" to "Расположение",
                        "TRANSPORTS" to "Протокол / транспорт",
                        "SPEEDTEST" to "Проверка скорости набора"
                    ).forEach { (k, label) ->
                        val isSel = sheetTab == k
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .then(
                                    if (isSel) Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 10.dp)
                                    else Modifier.clip(RoundedCornerShape(10.dp))
                                )
                                .clickable { sheetTab = k }
                        ) {
                            Text(
                                text = label,
                                color = if (isSel) (if (k == "SPEEDTEST") p.emerald else p.accentGold) else p.textSecondary,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                when (sheetTab) {
                    "LOCATIONS" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alanNeuInset(cornerRadius = 15.dp, accented = true)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Рабочих серверов: ${report.totalVerified} из ${report.totalScanned}",
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = "Обновлено: ${report.updatedAtLabel} • активных стран: ${report.activeLocationsCount}",
                                    color = p.textMuted,
                                    fontSize = 9.8.sp
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(32.dp)
                                    .alanGlassCard(cornerRadius = 10.dp)
                                    .alanSpringClickable { onRefreshCatalog() }
                                    .padding(horizontal = 10.dp)
                            ) {
                                Text("Обновить", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 10.8.sp)
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            locations.forEach { loc ->
                                val isSelected = loc.countryCode.equals(selectedCode, ignoreCase = true) ||
                                    (selectedCode.isBlank() && loc.countryCode == "AUTO")
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isSelected) Modifier.alanNeuInset(cornerRadius = 14.dp, accented = true)
                                            else Modifier.alanGlassCard(cornerRadius = 14.dp)
                                        )
                                        .clickable { onSelectLocation(loc.countryCode) }
                                        .padding(horizontal = 13.dp, vertical = 10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = loc.countryNameFa,
                                            color = if (isSelected) p.accentGold else p.textPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.2.sp
                                        )
                                        Text(
                                            text = "Готовых серверов: ${loc.serverCount}",
                                            color = p.textMuted,
                                            fontSize = 9.8.sp
                                        )
                                    }
                                    if (loc.avgPingMs > 0) {
                                        LtrContent {
                                            Text(
                                                text = "~${loc.avgPingMs} ms",
                                                color = p.emerald,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "TRANSPORTS" -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 310.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            transportItems.forEach { (key, title, desc) ->
                                val sel = activeTransport.equals(key, ignoreCase = true)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (sel) Modifier.alanNeuInset(cornerRadius = 13.dp, accented = true)
                                            else Modifier.alanGlassCard(cornerRadius = 13.dp)
                                        )
                                        .clickable {
                                            activeTransport = key
                                            onSelectTransport(key)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            color = if (sel) p.accentGold else p.textPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = desc,
                                            color = p.textMuted,
                                            fontSize = 9.6.sp
                                        )
                                    }
                                    if (sel) {
                                        Icon(Icons.Outlined.Check, null, tint = p.emerald, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .alanInteractiveLiquidGlass(highlighted = true, cornerRadius = 12.dp, accentBorderColor = p.emerald) {
                                    sheetTab = "SPEEDTEST"
                                    onStartSpeedTest(selectedCode.ifBlank { "AUTO" }, activeTransport)
                                }
                        ) {
                            Text(
                                text = "Проверка скорости серверов с фильтром ($activeTransport)",
                                color = p.emerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    else -> {
                        // Tab 3: Real GitHub Cloud Repo Speed Test (Ping + Download + Upload)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .alanNeuInset(cornerRadius = 14.dp, accented = speedState.isRunning)
                                .padding(11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Активный фильтр: ${selectedCode.ifBlank { "AUTO" }} • $activeTransport",
                                        color = p.accentGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.2.sp
                                    )
                                    Text(
                                        text = speedState.summary,
                                        color = p.textSecondary,
                                        fontSize = 9.8.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(36.dp)
                                        .then(
                                            if (speedState.isRunning) Modifier
                                                .alanNeuInset(cornerRadius = 10.dp, accented = true)
                                                .alanSpringClickable { onStopSpeedTest() }
                                            else Modifier.alanInteractiveLiquidGlass(highlighted = true, cornerRadius = 10.dp, accentBorderColor = p.emerald) {
                                                onStartSpeedTest(selectedCode.ifBlank { "AUTO" }, activeTransport)
                                            }
                                        )
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = if (speedState.isRunning) "Остановить" else "Начать проверку скорости",
                                        color = if (speedState.isRunning) p.danger else p.emerald,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            if (speedState.isRunning) {
                                Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(p.subtleBg)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((speedState.percent.coerceIn(5, 100)) / 100f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(p.emerald)
                                    )
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 270.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            if (speedRows.isEmpty() && !speedState.isRunning) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 22.dp)
                                ) {
                                    Text(
                                        text = "Нажмите «Начать проверку скорости», чтобы измерить задержку, загрузку и отдачу серверов.",
                                        color = p.textMuted,
                                        fontSize = 10.8.sp
                                    )
                                }
                            }
                            speedRows.forEachIndexed { idx, row ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (idx == 0) Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 14.dp, accentBorderColor = p.emerald)
                                            else Modifier.alanGlassCard(cornerRadius = 14.dp)
                                        )
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        LtrContent {
                                            Text(
                                                text = "#${idx + 1}  ${row.name}",
                                                color = if (idx == 0) p.emerald else p.textPrimary,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        LtrContent {
                                            Text(
                                                text = "${row.pingMs}ms",
                                                color = if (row.pingMs <= 450) p.emerald else p.accentGold,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        LtrContent {
                                            Text(
                                                text = "${row.protocol} • ${row.transport} • ${row.security} • ↓${"%.0f".format(Locale.US, row.downloadKbps)} ↑${"%.0f".format(Locale.US, row.uploadKbps)} KB/s",
                                                color = p.textSecondary,
                                                fontSize = 9.6.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .height(28.dp)
                                                .alanInteractiveLiquidGlass(highlighted = idx == 0, cornerRadius = 9.dp, accentBorderColor = p.emerald) {
                                                    onConnectSpeedRow(row)
                                                }
                                                .padding(horizontal = 10.dp)
                                        ) {
                                            Text("Подключить", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .alanGlassCard(cornerRadius = 12.dp)
                        .alanSpringClickable { onSwitchToManualList() }
                ) {
                    Text(
                        text = "Выбрать из моих личных профилей",
                        color = p.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.8.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualServerPickerDialog(
    profiles: List<ProfileItem>,
    subscriptions: List<SubscriptionItem> = emptyList(),
    activeIdx: Int,
    isPureAutoMode: Boolean,
    applyDpiOnUserAuto: Boolean = true,
    onDismiss: () -> Unit,
    onImportFromClipboard: () -> Unit,
    onSwitchToAutoRepo: () -> Unit,
    onToggleApplyDpi: (Boolean) -> Unit = {},
    onConnectBestUserConfig: (Boolean) -> Unit = {},
    onConnectBestInGroup: (Boolean, String) -> Unit = { d, _ -> onConnectBestUserConfig(d) },
    onSelectProfile: (Int) -> Unit
) {
    val p = LocalAlanPalette.current
    var applyDpiLocal by remember(applyDpiOnUserAuto) { mutableStateOf(applyDpiOnUserAuto) }
    var selectedSubGroup by remember { mutableStateOf("ALL") }
    val subGroupNames = remember(profiles, subscriptions) {
        val set = LinkedHashSet<String>()
        subscriptions.forEach { s -> s.title.trim().takeIf { it.isNotEmpty() }?.let { set.add(it) } }
        profiles.forEach { pr ->
            val g = pr.groupName.trim()
            set.add(if (g.isEmpty() || g.equals("Manual", true) || g.equals("Default", true)) "Вручную" else g)
        }
        set.toList()
    }
    val filteredIndexedProfiles = remember(profiles, selectedSubGroup) {
        profiles.mapIndexedNotNull { i, pr ->
            val g = pr.groupName.trim().let { if (it.isEmpty() || it.equals("Manual", true) || it.equals("Default", true)) "Вручную" else it }
            if (selectedSubGroup == "ALL" || g.equals(selectedSubGroup, true)) i to pr else null
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.surfaceBg,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Мои профили и интеллектуальное подключение",
                            color = p.accentGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        AlanNeuIconButton(
                            icon = Icons.Outlined.Close,
                            tint = p.textSecondary,
                            size = 32.dp,
                            onClick = onDismiss
                        )
                    }

                    if (subGroupNames.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            (listOf("ALL") + subGroupNames).forEach { grp ->
                                val isSel = selectedSubGroup.equals(grp, true)
                                val lbl = if (grp == "ALL") "Все (${profiles.size})" else grp
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(30.dp)
                                        .then(if (isSel) Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 9.dp) else Modifier.alanNeuInset(cornerRadius = 9.dp))
                                        .clickable { selectedSubGroup = grp }
                                        .padding(horizontal = 10.dp)
                                ) {
                                    Text(lbl, color = if (isSel) p.accentGold else p.textSecondary, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .alanNeuInset(cornerRadius = 15.dp, accented = true)
                            .padding(11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { val next = !applyDpiLocal; applyDpiLocal = next; onToggleApplyDpi(next) }
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Применить методы обхода DPI и рабочие IP",
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = if (applyDpiLocal) "Включено: автоматическая проверка методов обхода блокировок" else "Выключено: обычное подключение v2rayNG",
                                    color = p.textMuted,
                                    fontSize = 9.5.sp
                                )
                            }
                            AlanPillSwitch(checked = applyDpiLocal, onCheckedChange = { applyDpiLocal = it; onToggleApplyDpi(it) })
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(p.emerald)
                                .clickable { onConnectBestInGroup(applyDpiLocal, selectedSubGroup) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Bolt, null, tint = Color(0xFF07130E), modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (applyDpiLocal) {
                                        "Автоподключение к лучшему моему профилю с обходом DPI"
                                    } else {
                                        "Автоподключение к лучшему моему профилю в обычном режиме v2ray"
                                    },
                                    color = Color(0xFF07130E),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .alanGlassCard(cornerRadius = 11.dp)
                                .clickable { onImportFromClipboard() }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.ContentPaste, null, tint = p.accentGold, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Добавить из буфера обмена", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.1f)
                                .height(38.dp)
                                .alanGlassCard(cornerRadius = 11.dp)
                                .clickable { onSwitchToAutoRepo() }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Public, null, tint = p.emerald, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Облачный набор GitHub", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }

                    if (profiles.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alanNeuInset(cornerRadius = 13.dp)
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "Личных профилей пока нет. Добавьте их из буфера обмена или на вкладке профилей.",
                                color = p.textMuted,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            profiles.forEachIndexed { idx, item ->
                                val sel = !isPureAutoMode && idx == activeIdx
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (sel) {
                                                Modifier.alanNeuInset(cornerRadius = 12.dp, accented = true)
                                            } else {
                                                Modifier.alanGlassCard(cornerRadius = 12.dp)
                                            }
                                        )
                                        .clickable { onSelectProfile(idx) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    LtrContent {
                                        Text(
                                            text = item.name,
                                            color = if (sel) p.accentGold else p.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    LtrContent {
                                        Text(
                                            text = if (item.pingMs > 0) "${item.pingMs} ms" else item.protocol,
                                            color = if (item.pingMs in 1..280) p.emerald else p.textMuted,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRouteTimelineDialog(
    stages: List<ConnectionStageStep>,
    probes: List<LiveVectorProbeItem>,
    onDismiss: () -> Unit
) {
    val p = LocalAlanPalette.current
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.surfaceBg,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Route, null, tint = p.accentGold, modifier = Modifier.size(18.dp))
                            Text("Текущий этап подключения", color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                        AlanNeuIconButton(Icons.Outlined.Close, p.textSecondary, 32.dp, onClick = onDismiss)
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        stages.forEach { step ->
                            val (statusFa, dotCol) = when (step.state) {
                                "DONE" -> "Завершено" to p.emerald
                                "ACTIVE" -> "Выполняется" to p.accentGold
                                "FAILED" -> "Ошибка" to p.danger
                                else -> "Ожидание" to p.textMuted
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alanGlassCard(cornerRadius = 12.dp)
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(step.title, color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                    if (step.subtitle.isNotBlank()) {
                                        Text(step.subtitle, color = p.textMuted, fontSize = 10.sp, maxLines = 1)
                                    }
                                }
                                Text(statusFa, color = dotCol, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerTabScreen(
    profiles: List<ProfileItem>,
    subscriptions: List<SubscriptionItem> = emptyList(),
    vectors: List<VectorSpec> = emptyList(),
    xrayDnsChainMode: Boolean = false,
    onToggleXrayDnsChainMode: (Boolean) -> Unit = {},
    scanRows: List<ScanResultRow>,
    scanState: ScanUiState,
    isTunnelConnected: Boolean = false,
    isTunnelConnecting: Boolean = false,
    activeVectorId: String = "",
    activeProfileUid: String = "",
    activePingMs: Int = 0,
    forcedTargetIndex: Int?,
    forcedTargetIndices: List<Int> = emptyList(),
    onConsumedForcedTarget: () -> Unit,
    onStartMultiMethodScan: (scopeMode: String, selectedIndices: List<Int>, autoConnect: Boolean, useCleanIp: Boolean, selectedVectorIds: List<String>) -> Unit,
    onStopScan: () -> Unit,
    onImportFromClipboard: () -> Unit,
    onImportConfigsRaw: (String) -> Unit = {},
    onApplyVectorSingle: (vectorId: String, targetIndex: Int, endpoint: String) -> Unit,
    onApplyVectorAndConnect: (vectorId: String, targetIndex: Int, endpoint: String) -> Unit
) {
    val p = LocalAlanPalette.current
    var scopeMode by rememberSaveable { mutableStateOf("single") }
    var autoConnectFirst by rememberSaveable { mutableStateOf(true) }
    var selectedLabSubGroup by rememberSaveable { mutableStateOf("") }
    val labSubGroups = remember(profiles, subscriptions) {
        val map = LinkedHashMap<String, MutableList<Int>>()
        subscriptions.forEach { s -> s.title.trim().takeIf { it.isNotEmpty() }?.let { map.putIfAbsent(it, mutableListOf()) } }
        profiles.forEachIndexed { idx, pr ->
            val g = pr.groupName.trim().let { if (it.isEmpty() || it.equals("Manual", true) || it.equals("Default", true)) "Вручную" else it }
            map.getOrPut(g) { mutableListOf() }.add(idx)
        }
        map
    }
    LaunchedEffect(labSubGroups) {
        if (selectedLabSubGroup.isBlank() || selectedLabSubGroup !in labSubGroups.keys) {
            selectedLabSubGroup = labSubGroups.keys.firstOrNull().orEmpty()
        }
    }
    var showMultiPickerSheet by remember { mutableStateOf(false) }
    var showCustomImportDialog by remember { mutableStateOf(false) }
    var showVectorSheet by remember { mutableStateOf(false) }
    var localConnectLock by remember { mutableStateOf(false) }
    var pendingSelectNewAfterImport by remember { mutableStateOf<Set<String>?>(null) }
    val selectedMultiIndices = remember { mutableStateListOf<Int>() }
    val selectedVectorIds = remember { mutableStateListOf<String>() }

    val defaultSelectedIdx = remember(profiles) {
        profiles.indexOfFirst { it.isSelected }.let { if (it >= 0) it else 0 }
    }
    var singleTargetIdx by remember(defaultSelectedIdx) { mutableIntStateOf(defaultSelectedIdx) }

    // Accept single or multiple targets sent from Profiles tab
    LaunchedEffect(forcedTargetIndex, forcedTargetIndices) {
        if (forcedTargetIndices.isNotEmpty()) {
            scopeMode = "selected"
            selectedMultiIndices.clear()
            selectedMultiIndices.addAll(forcedTargetIndices.filter { it in profiles.indices }.distinct())
            onConsumedForcedTarget()
        } else if (forcedTargetIndex != null && forcedTargetIndex >= 0) {
            scopeMode = "single"
            singleTargetIdx = forcedTargetIndex
            onConsumedForcedTarget()
        }
    }

    // Auto-select newly imported configs right into the scanner's custom multi-config queue!
    LaunchedEffect(profiles, pendingSelectNewAfterImport) {
        val prevUids = pendingSelectNewAfterImport ?: return@LaunchedEffect
        val freshIndices = profiles.mapIndexedNotNull { idx, item ->
            if (item.uid !in prevUids) idx else null
        }
        if (freshIndices.isNotEmpty()) {
            scopeMode = "selected"
            freshIndices.forEach { idx ->
                if (idx !in selectedMultiIndices) selectedMultiIndices.add(idx)
            }
            pendingSelectNewAfterImport = null
        }
    }

    // Keep selected indices valid if repository shrinks
    LaunchedEffect(profiles.size) {
        selectedMultiIndices.removeAll { it !in profiles.indices }
    }

    LaunchedEffect(isTunnelConnected, isTunnelConnecting, scanState.isRunning, scanState.mode) {
        if (isTunnelConnected || (!isTunnelConnecting && scanState.mode != "auto_connecting")) {
            localConnectLock = false
        }
    }

    val isAutoConnectingNow = !isTunnelConnected && (
        (scanState.mode == "auto_connecting" && isTunnelConnecting) ||
            (localConnectLock && isTunnelConnecting)
    )
    val cardsLocked = scanState.isRunning || isAutoConnectingNow

    val dynamicSummaryText = when {
        isTunnelConnected && scanRows.isNotEmpty() ->
            "Подключено через ${activeVectorId.ifBlank { scanRows.first().boundVector }}${if (activePingMs > 0) " (${activePingMs} мс)" else ""}"
        isAutoConnectingNow ->
            "⚡ Автоматическое подключение через лучший метод..."
        !isTunnelConnected && !isTunnelConnecting && (scanState.mode == "auto_connecting" || scanState.mode == "connected") ->
            "Соединение отключено. Можно начать проверку или выбрать метод."
        else -> scanState.summary
    }

    val profileOptions = remember(profiles) {
        profiles.mapIndexed { idx, prof ->
            SelectOptionItem(
                value = idx.toString(),
                label = prof.name,
                subtitle = "${prof.protocol} • ${prof.host}:${prof.port}"
            )
        }
    }

    val animScanPct by animateFloatAsState(
        targetValue = (scanState.percent.coerceIn(5, 100)) / 100f,
        animationSpec = tween(220),
        label = "scanPct"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 0.dp)
    ) {
        // Scope Switcher (Neumorphic inset track + Liquid Glass active pill)
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .alanNeuInset(cornerRadius = 13.dp)
                .padding(4.dp)
        ) {
            listOf("single" to "Один", "group" to "Подписка", "selected" to "Несколько", "all" to "Весь набор").forEach { (key, label) ->
                val sel = scopeMode == key
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(33.dp)
                        .then(
                            if (sel) Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 10.dp)
                            else Modifier.clip(RoundedCornerShape(10.dp))
                        )
                        .clickable { scopeMode = key }
                ) {
                    Text(
                        text = if (key == "selected" && selectedMultiIndices.isNotEmpty()) "$label (${selectedMultiIndices.size})" else label,
                        color = if (sel) p.accentGold else p.textSecondary,
                        fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Main Scanner Control Pod (Tactile Neumorphism shell)
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .alanGlassCard(cornerRadius = 18.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            when (scopeMode) {
                "single" -> {
                    if (profiles.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Нет конфигураций. Добавьте их из буфера обмена:", color = p.textSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(32.dp)
                                    .alanGlassCard(cornerRadius = 9.dp)
                                    .clickable { onImportFromClipboard() }
                                    .padding(horizontal = 10.dp)
                            ) {
                                Text("Добавить из буфера обмена", color = p.accentGold, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            }
                        }
                    } else {
                        AlanCustomSelectBox(
                            label = "Целевой профиль",
                            selectedValue = singleTargetIdx.coerceIn(profiles.indices).toString(),
                            options = profileOptions,
                            onSelect = { singleTargetIdx = it.toIntOrNull() ?: 0 }
                        )
                    }
                }
                "group" -> {
                    val grpOptions = labSubGroups.map { (gName, idxList) ->
                        SelectOptionItem(value = gName, label = gName, subtitle = "Профилей: ${idxList.size}")
                    }
                    if (grpOptions.isEmpty()) {
                        Text("Подписка или группа не найдена.", color = p.textSecondary, fontSize = 11.sp)
                    } else {
                        AlanCustomSelectBox(
                            label = "Выбрать подписку для полной проверки",
                            selectedValue = selectedLabSubGroup,
                            options = grpOptions,
                            onSelect = { selectedLabSubGroup = it }
                        )
                    }
                }
                "selected" -> {
                    // Two Direct Actions: Pick Multiple from Repo OR Import Custom Links straight to Scanner!
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1.15f)
                                .height(38.dp)
                                .alanNeuInset(cornerRadius = 11.dp, accented = selectedMultiIndices.isNotEmpty())
                                .clickable { showMultiPickerSheet = true }
                                .padding(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Outlined.PlaylistAdd, null, tint = p.accentGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (selectedMultiIndices.isEmpty()) "Выбрать из набора (${profiles.size})" else "Изменить выбор (${selectedMultiIndices.size})",
                                color = p.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .alanGlassCard(cornerRadius = 11.dp)
                                .clickable { showCustomImportDialog = true }
                                .padding(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Outlined.Add, null, tint = p.emerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Добавить свою ссылку",
                                color = p.emerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.5.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Live Removable Chips of Selected Target Configs
                    if (selectedMultiIndices.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            selectedMultiIndices.toList().forEach { idx ->
                                val item = profiles.getOrNull(idx) ?: return@forEach
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .height(27.dp)
                                        .alanNeuInset(cornerRadius = 9.dp)
                                        .padding(horizontal = 8.dp)
                                ) {
                                    LtrContent {
                                        Text(
                                            text = item.name.take(18),
                                            color = p.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Удалить",
                                        tint = p.danger,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clickable { selectedMultiIndices.remove(idx) }
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Text(text = "Параллельная проверка методов для всех профилей (${profiles.size})", color = p.textSecondary, fontSize = 11.sp)
                }
            }

            // Method Picker Selector Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .alanNeuInset(cornerRadius = 12.dp, accented = selectedVectorIds.isNotEmpty())
                    .clickable { showVectorSheet = true }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedVectorIds.isEmpty()) "Методы проверки: все (${vectors.size})" else "Выбранные методы: ${selectedVectorIds.size}",
                        color = p.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = if (selectedVectorIds.isEmpty()) "Приоритет пяти новых методов (VEC-27, 28, 24, 25, 26)" else selectedVectorIds.joinToString(", "),
                        color = p.accentGold,
                        fontSize = 9.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .alanGlassCard(cornerRadius = 8.dp)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text("Выбрать метод", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                }
            }

            // Two Compact Side-by-Side Toggles
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .weight(1f)
                        .alanNeuInset(cornerRadius = 10.dp)
                        .clickable { autoConnectFirst = !autoConnectFirst }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text("Автоподключение", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                    AlanPillSwitch(checked = autoConnectFirst, onCheckedChange = { autoConnectFirst = it })
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .weight(1.15f)
                        .alanNeuInset(cornerRadius = 10.dp, accented = xrayDnsChainMode)
                        .clickable { onToggleXrayDnsChainMode(!xrayDnsChainMode) }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (xrayDnsChainMode) "Цепочка DNS + обход DPI" else "Стандартный режим",
                        color = if (xrayDnsChainMode) p.emerald else p.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.2.sp
                    )
                    AlanPillSwitch(checked = xrayDnsChainMode, onCheckedChange = { onToggleXrayDnsChainMode(it) })
                }
            }

            if (scanState.isRunning) {
                Box(modifier = Modifier.fillMaxWidth().height(5.dp).alanNeuInset(cornerRadius = 3.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(animScanPct).height(5.dp).clip(RoundedCornerShape(3.dp)).background(p.accentGold))
                }
            }

            // Neumorphic Scan Button + Dynamic Status Summary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(42.dp)
                        .then(
                            if (scanState.isRunning) Modifier.alanNeuInset(cornerRadius = 13.dp, accented = true)
                            else Modifier.alanGlassCard(highlighted = true, cornerRadius = 13.dp, accentBorderColor = p.accentGold)
                        )
                        .clickable {
                            if (scanState.isRunning) {
                                onStopScan()
                            } else {
                                localConnectLock = false
                                val indices = when (scopeMode) {
                                    "single" -> listOf(singleTargetIdx)
                                    "group" -> labSubGroups[selectedLabSubGroup].orEmpty()
                                    "selected" -> selectedMultiIndices.toList()
                                    else -> profiles.indices.toList()
                                }
                                if (scopeMode == "selected" && indices.isEmpty()) {
                                    showMultiPickerSheet = true
                                } else if (indices.isNotEmpty()) {
                                    val effectiveMode = if (scopeMode == "group") "selected" else scopeMode
                                    onStartMultiMethodScan(effectiveMode, indices, autoConnectFirst, false, selectedVectorIds.toList())
                                }
                            }
                        }
                        .padding(horizontal = 18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(
                            imageVector = if (scanState.isRunning) Icons.Outlined.Close else Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = if (scanState.isRunning) p.danger else p.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (scanState.isRunning) "Остановить проверку" else "Начать проверку",
                            color = if (scanState.isRunning) p.danger else p.accentGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }

                Text(
                    text = dynamicSummaryText,
                    color = when {
                        isTunnelConnected -> p.emerald
                        isAutoConnectingNow -> p.accentGold
                        else -> p.textSecondary
                    },
                    fontWeight = if (isTunnelConnected || isAutoConnectingNow) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 10.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (isAutoConnectingNow) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .alanLiquidGlass(highlighted = true, cornerRadius = 13.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "⚡ Подключение через лучший метод...",
                    color = p.accentGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Results List: Rank-1 / Connected in Liquid Glass, others in clean Neumorphism
        Box(modifier = Modifier.fillMaxWidth().weight(1f).alanSmoothVerticalFade(topFadeDp = 10.dp, bottomFadeDp = 22.dp)) {
            LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            modifier = Modifier
                
                .fillMaxSize()
        ) {
            itemsIndexed(items = scanRows, key = { idx, row -> "$idx-${row.targetIndex}-${row.itemId}" }) { _, row ->
                val targetProf = profiles.getOrNull(row.targetIndex)
                val matchesActiveProfile = when {
                    activeProfileUid.isNotBlank() && targetProf != null -> targetProf.uid == activeProfileUid
                    targetProf != null -> targetProf.isSelected
                    else -> false
                }
                // Fix multi-checkmark bug: mark connected ONLY for the exact (config + vector) pair!
                val isThisConnected = isTunnelConnected &&
                    matchesActiveProfile &&
                    activeVectorId.equals(row.boundVector, ignoreCase = true)

                // Cleanly separate Config Name, Method Name, and DL/UL speeds so nothing is truncated or cryptic!
                val cleanConfigName = remember(targetProf?.name, row.title) {
                    val fromProf = targetProf?.name?.trim().orEmpty()
                    if (fromProf.isNotBlank()) {
                        fromProf
                    } else {
                        row.title.substringBefore(" [VEC-").substringBefore(" • VEC-").trim().ifBlank { row.itemId }
                    }
                }
                val vecSpec = remember(vectors, row.boundVector) {
                    vectors.firstOrNull { it.id.equals(row.boundVector, ignoreCase = true) }
                }
                val cleanMethodName = remember(vecSpec, row.boundVector) {
                    val full = vecSpec?.name?.substringAfter("—")?.trim().orEmpty()
                    if (full.isNotBlank()) "${row.boundVector} • $full" else row.boundVector.ifBlank { row.itemId }
                }
                val (dlKbpsVal, ulKbpsVal) = remember(row.downloadKbps, row.uploadKbps, row.detail) {
                    val dlNum = row.downloadKbps.toDouble()
                    val dlParsed: Double = if (dlNum > 0.0) dlNum else {
                        Regex("""DL=([0-9.]+)""").find(row.detail)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 0.0
                    }
                    val ulNum = row.uploadKbps.toDouble()
                    val ulParsed: Double = if (ulNum > 0.0) ulNum else {
                        Regex("""UL=([0-9.]+)""").find(row.detail)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 0.0
                    }
                    dlParsed to ulParsed
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isThisConnected || row.rank == 1) {
                                Modifier.alanLiquidGlass(
                                    highlighted = true,
                                    cornerRadius = 16.dp,
                                    accentBorderColor = if (isThisConnected) p.emerald else p.accentGold
                                )
                            } else {
                                Modifier.alanGlassCard(cornerRadius = 16.dp)
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Row 1: Rank Badge + Full Readable Config Name + Ping Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .alanNeuInset(cornerRadius = 8.dp, accented = row.rank == 1 || isThisConnected)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                LtrContent {
                                    Text(
                                        text = "#${row.rank}",
                                        color = if (isThisConnected) p.emerald else if (row.rank == 1) p.accentGold else p.textSecondary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                            LtrContent {
                                Text(
                                    text = cleanConfigName,
                                    color = if (isThisConnected) p.emerald else p.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .alanNeuInset(cornerRadius = 8.dp)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            LtrContent {
                                Text(
                                    text = "${row.tunnelMs} ms",
                                    color = if (row.tunnelMs <= 400) p.emerald else p.accentGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }

                    // Row 2: Bypass Method Name (Full & Clear)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Рабочий метод:", color = p.textMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        LtrContent {
                            Text(
                                text = cleanMethodName,
                                color = p.accentGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Row 3: Mandatory Real Download & Upload Speed Chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .weight(1f)
                                .alanNeuInset(cornerRadius = 9.dp)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text("↓ Загрузка", color = p.emerald, fontWeight = FontWeight.Bold, fontSize = 9.8.sp)
                            LtrContent {
                                Text(
                                    text = if (dlKbpsVal > 0.0) String.format(Locale.US, "%.1f KB/s", dlKbpsVal) else "Подтверждено",
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .weight(1f)
                                .alanNeuInset(cornerRadius = 9.dp)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text("↑ Отдача", color = p.accentGold, fontWeight = FontWeight.Bold, fontSize = 9.8.sp)
                            LtrContent {
                                Text(
                                    text = if (ulKbpsVal > 0.0) String.format(Locale.US, "%.1f KB/s", ulKbpsVal) else "—",
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    // Row 4: Action Buttons with Spring Physics
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(35.dp)
                                .alanNeuInset(cornerRadius = 10.dp)
                                .alanSpringClickable(enabled = !cardsLocked) {
                                    onApplyVectorSingle(row.itemId, row.targetIndex, row.endpoint)
                                }
                        ) {
                            Text("Применить метод", color = if (cardsLocked) p.textMuted else p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.25f)
                                .height(35.dp)
                                .then(
                                    if (isThisConnected) {
                                        Modifier
                                            .alanNeuInset(cornerRadius = 10.dp, accented = true)
                                            .alanSpringClickable(enabled = !cardsLocked) {
                                                localConnectLock = true
                                                onApplyVectorAndConnect(row.itemId, row.targetIndex, row.endpoint)
                                            }
                                    } else {
                                        Modifier.alanInteractiveLiquidGlass(
                                            highlighted = !cardsLocked,
                                            cornerRadius = 10.dp,
                                            enabled = !cardsLocked
                                        ) {
                                            localConnectLock = true
                                            onApplyVectorAndConnect(row.itemId, row.targetIndex, row.endpoint)
                                        }
                                    }
                                )
                        ) {
                            Text(
                                text = when {
                                    isThisConnected -> "Подключено ✓"
                                    isAutoConnectingNow -> "Подключение..."
                                    else -> "Применить и подключить"
                                },
                                color = when {
                                    isThisConnected -> p.emerald
                                    cardsLocked -> p.textMuted
                                    else -> p.accentGold
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        }
    }

    // 1. Multi-Config Picker Bottom Sheet (Searchable + Group Filter + Select All / Alive + Quick Custom Import)
    if (showMultiPickerSheet) {
        ScannerMultiConfigPickerSheet(
            profiles = profiles,
            initialSelected = selectedMultiIndices.toList(),
            onDismiss = { showMultiPickerSheet = false },
            onOpenCustomImport = {
                showMultiPickerSheet = false
                showCustomImportDialog = true
            },
            onConfirm = { picked ->
                selectedMultiIndices.clear()
                selectedMultiIndices.addAll(picked)
                showMultiPickerSheet = false
            }
        )
    }

    // 2. Direct Custom Config Import Dialog straight into Scanner Multi-Select Queue
    if (showCustomImportDialog) {
        ScannerCustomConfigsImportDialog(
            onDismiss = { showCustomImportDialog = false },
            onPasteFromClipboard = {
                pendingSelectNewAfterImport = profiles.map { it.uid }.toSet()
                showCustomImportDialog = false
                onImportFromClipboard()
            },
            onImportRaw = { rawText ->
                pendingSelectNewAfterImport = profiles.map { it.uid }.toSet()
                showCustomImportDialog = false
                onImportConfigsRaw(rawText)
            }
        )
    }

    // 3. Method Picker Bottom Sheet
    if (showVectorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showVectorSheet = false },
            sheetState = sheetState,
            containerColor = p.surfaceBg,
            contentColor = p.textPrimary,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .padding(bottom = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("Методы для проверки", color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                            Text(
                                text = if (selectedVectorIds.isEmpty()) "Будут проверены все методы (${vectors.size}), приоритет у пяти новых" else "Выбрано методов: ${selectedVectorIds.size}",
                                color = p.textMuted,
                                fontSize = 10.5.sp
                            )
                        }
                        AlanNeuIconButton(Icons.Outlined.Close, p.textSecondary, 34.dp, onClick = { showVectorSheet = false })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .then(if (selectedVectorIds.isEmpty()) Modifier.alanNeuInset(cornerRadius = 11.dp, accented = true) else Modifier.alanGlassCard(cornerRadius = 11.dp))
                                .clickable { selectedVectorIds.clear() }
                        ) {
                            Text("Все методы", color = if (selectedVectorIds.isEmpty()) p.accentGold else p.textSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(36.dp)
                                .alanGlassCard(cornerRadius = 11.dp)
                                .clickable {
                                    selectedVectorIds.clear()
                                    selectedVectorIds.addAll(listOf("VEC-27", "VEC-28", "VEC-24", "VEC-25", "VEC-26"))
                                }
                        ) {
                            Text("Пять новых методов", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .alanGlassCard(cornerRadius = 11.dp)
                                .clickable {
                                    selectedVectorIds.clear()
                                    selectedVectorIds.addAll(listOf("VEC-27", "VEC-24", "VEC-17", "VEC-20", "VEC-23", "VEC-11"))
                                }
                        ) {
                            Text("Без OOB", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        vectors.forEach { vSpec ->
                            val picked = vSpec.id in selectedVectorIds
                            val isNew = vSpec.id in setOf("VEC-24", "VEC-25", "VEC-26", "VEC-27", "VEC-28")
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (picked) Modifier.alanNeuInset(cornerRadius = 13.dp, accented = true) else Modifier.alanGlassCard(cornerRadius = 13.dp))
                                    .clickable {
                                        if (picked) selectedVectorIds.remove(vSpec.id) else selectedVectorIds.add(vSpec.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                LtrContent {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = vSpec.id,
                                            color = if (picked) p.accentGold else if (isNew) p.emerald else p.textPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = vSpec.name.substringAfter("—").trim(),
                                            color = p.textSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (picked) p.accentGold else Color.Transparent)
                                ) {
                                    if (picked) Icon(Icons.Outlined.Check, null, tint = p.onAccent, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .alanLiquidGlass(highlighted = true, cornerRadius = 13.dp)
                            .clickable { showVectorSheet = false }
                    ) {
                        Text("Подтвердить выбор методов", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScannerMultiConfigPickerSheet(
    profiles: List<ProfileItem>,
    initialSelected: List<Int>,
    onDismiss: () -> Unit,
    onOpenCustomImport: () -> Unit,
    onConfirm: (List<Int>) -> Unit
) {
    val p = LocalAlanPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var groupFilter by remember { mutableStateOf("ALL") }
    val picked = remember { mutableStateListOf<Int>().apply { addAll(initialSelected) } }

    val groups = remember(profiles) {
        profiles.map { it.groupName.trim().ifBlank { "Вручную" } }.distinct()
    }

    val filtered = remember(profiles, search, groupFilter) {
        val q = search.trim().lowercase(Locale.ROOT)
        profiles.mapIndexedNotNull { idx, item ->
            val grp = item.groupName.trim().ifBlank { "Вручную" }
            val grpOk = groupFilter == "ALL" || grp.equals(groupFilter, ignoreCase = true)
            val txtOk = q.isEmpty() || "${item.name} ${item.host} ${item.protocol} $grp".lowercase(Locale.ROOT).contains(q)
            if (grpOk && txtOk) idx to item else null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surfaceBg,
        contentColor = p.textPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Выбор нескольких профилей для проверки методов", color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("Выбрано профилей: ${picked.size} из ${profiles.size}", color = p.emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    AlanNeuIconButton(Icons.Outlined.Close, p.textSecondary, 34.dp, onClick = onDismiss)
                }

                AlanSheetTextField("Поиск по названию, адресу или протоколу...", search, { search = it }, ltr = false)

                // Quick Batch Controls
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(33.dp)
                            .alanGlassCard(cornerRadius = 10.dp)
                            .clickable {
                                filtered.forEach { (idx, _) -> if (idx !in picked) picked.add(idx) }
                            }
                    ) {
                        Text("Выбрать все", color = p.accentGold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(33.dp)
                            .alanGlassCard(cornerRadius = 10.dp)
                            .clickable {
                                picked.clear()
                                filtered.filter { it.second.pingMs > 0 }.forEach { picked.add(it.first) }
                            }
                    ) {
                        Text("Только рабочие", color = p.emerald, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.85f)
                            .height(33.dp)
                            .alanNeuInset(cornerRadius = 10.dp)
                            .clickable { picked.clear() }
                    ) {
                        Text("Очистить", color = p.textSecondary, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.1f)
                            .height(33.dp)
                            .alanLiquidGlass(highlighted = true, cornerRadius = 10.dp)
                            .clickable { onOpenCustomImport() }
                    ) {
                        Text("+ Своя ссылка", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                    }
                }

                if (groups.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        (listOf("ALL") + groups).forEach { grp ->
                            val sel = groupFilter == grp
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(29.dp)
                                    .then(if (sel) Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 9.dp) else Modifier.alanNeuInset(cornerRadius = 9.dp))
                                    .clickable { groupFilter = grp }
                                    .padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = if (grp == "ALL") "Все группы" else grp,
                                    color = if (sel) p.accentGold else p.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = "Профили не найдены. Добавьте ссылку кнопкой «+ Своя ссылка».",
                            color = p.textMuted,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    } else {
                        filtered.forEach { (origIdx, item) ->
                            val isSel = origIdx in picked
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (isSel) Modifier.alanNeuInset(cornerRadius = 12.dp, accented = true) else Modifier.alanGlassCard(cornerRadius = 12.dp))
                                    .clickable {
                                        if (isSel) picked.remove(origIdx) else picked.add(origIdx)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    LtrContent {
                                        Text(
                                            text = item.name,
                                            color = if (isSel) p.emerald else p.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    LtrContent {
                                        Text(
                                            text = "${item.protocol} • ${item.host}:${item.port}" + if (item.pingMs > 0) " • ${item.pingMs}ms" else "",
                                            color = p.textMuted,
                                            fontSize = 9.8.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) p.accentGold else Color.Transparent)
                                ) {
                                    if (isSel) Icon(Icons.Outlined.Check, null, tint = p.onAccent, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .alanLiquidGlass(highlighted = true, cornerRadius = 13.dp)
                        .clickable { onConfirm(picked.toList()) }
                ) {
                    Text(
                        text = "Подтвердить выбор (${picked.size})",
                        color = p.accentGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerCustomConfigsImportDialog(
    onDismiss: () -> Unit,
    onPasteFromClipboard: () -> Unit,
    onImportRaw: (String) -> Unit
) {
    val p = LocalAlanPalette.current
    var rawLinks by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.surfaceBg,
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Добавить свои профили в проверку", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            Text("Добавьте одну или несколько ссылок в очередь проверки", color = p.textMuted, fontSize = 10.sp)
                        }
                        AlanNeuIconButton(Icons.Outlined.Close, p.textSecondary, 32.dp, onClick = onDismiss)
                    }

                    AlanSheetTextField(
                        label = "Ссылки vless / vmess / trojan / ss / socks5 или Base64...",
                        value = rawLinks,
                        onValueChange = { rawLinks = it },
                        ltr = true,
                        singleLine = false
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .alanGlassCard(cornerRadius = 11.dp)
                                .clickable { onPasteFromClipboard() }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.ContentPaste, null, tint = p.accentGold, modifier = Modifier.size(15.dp))
                                Text("Из буфера обмена", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.25f)
                                .height(40.dp)
                                .alanLiquidGlass(highlighted = true, cornerRadius = 11.dp)
                                .clickable {
                                    if (rawLinks.isNotBlank()) onImportRaw(rawLinks.trim())
                                }
                        ) {
                            Text("Добавить в очередь проверки", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun DirectDnsMethodPickerDialog(
    chainEnabled: Boolean,
    selectedVectorId: String,
    onDismiss: () -> Unit,
    onToggleChain: (Boolean) -> Unit,
    onSelectVector: (String) -> Unit
) {
    val p = LocalAlanPalette.current
    val directCandidates = remember {
        listOf(
            "VEC-26" to "Fast-Path Offload (экспериментальный метод ускоренной передачи)",
            "VEC-11" to "Micro-Fragment 5–16B (мелкая фрагментация TLS)",
            "VEC-27" to "RFC 4-Record + PMTU Guard (без OOB)",
            "VEC-24" to "CWND Pacer 4-Record (управление темпом передачи)",
            "VEC-17" to "DotSplit 3-Record (разделение на границе имени узла)",
            "VEC-23" to "Chameleon Interleave (без OOB)",
            "VEC-13" to "Rapid Fragment 12–28B (быстрая мелкая фрагментация)",
            "VEC-20" to "Dot-Fibonacci 7-Record",
            "VEC-19" to "Mid-SNI 2-Record"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surfaceBg,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Отдельный метод прямого DNS-туннеля",
                    color = p.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
                Text(
                    text = "Независим от VPN-метода • автоматическая блокировка QUIC (UDP 443)",
                    color = p.textMuted,
                    fontSize = 10.5.sp,
                    lineHeight = 16.sp
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alanNeuInset(cornerRadius = 12.dp, accented = chainEnabled)
                        .clickable { onToggleChain(!chainEnabled) }
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Цепочка обхода DPI без отдельного сервера (TCP)",
                            color = if (chainEnabled) p.emerald else p.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp
                        )
                        Text(
                            text = if (chainEnabled) "Включено: обработка TCP-трафика без отдельного сервера и блокировка QUIC" else "Выключено: только изменение DNS (для незаблокированных сайтов)",
                            color = p.textMuted,
                            fontSize = 9.5.sp
                        )
                    }
                    AlanPillSwitch(checked = chainEnabled, onCheckedChange = { onToggleChain(it) })
                }

                directCandidates.forEach { (vid, desc) ->
                    val active = selectedVectorId.equals(vid, ignoreCase = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (active) Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 12.dp, accentBorderColor = p.accentGold)
                                else Modifier.alanGlassCard(cornerRadius = 12.dp)
                            )
                            .clickable { onSelectVector(vid) }
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            LtrContent {
                                Text(
                                    text = vid,
                                    color = if (active) p.accentGold else p.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = desc,
                                color = p.textSecondary,
                                fontSize = 9.8.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (active) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .alanNeuInset(cornerRadius = 7.dp, accented = true)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text("Включено", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 9.5.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть", color = p.accentGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun HomeSubAutoPickerDialog(
    profiles: List<ProfileItem>,
    subscriptions: List<SubscriptionItem>,
    selectedGroup: String,
    applyDpi: Boolean,
    onDismiss: () -> Unit,
    onSelectGroupOnly: (String) -> Unit,
    onConnectAutoInGroup: (String) -> Unit
) {
    val p = LocalAlanPalette.current
    val groupCounts = remember(profiles, subscriptions) {
        val map = LinkedHashMap<String, Int>()
        subscriptions.forEach { s ->
            val n = s.title.trim()
            if (n.isNotEmpty()) map[n] = 0
        }
        profiles.forEach { pr ->
            val g = pr.groupName.trim().let { if (it.isEmpty() || it.equals("Manual", true)) "Вручную" else it }
            map[g] = (map[g] ?: 0) + 1
        }
        map.entries.filter { it.value > 0 }.map { it.key to it.value }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surfaceBg,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Автоподключение на основе подписки",
                    color = p.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp
                )
                Text(
                    text = "Выберите подписку по умолчанию для кнопки «Лучший мой профиль» и автоматического подключения.",
                    color = p.textMuted,
                    fontSize = 10.5.sp
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                val allOptions = listOf("ALL" to profiles.size) + groupCounts
                allOptions.forEach { (grpKey, cnt) ->
                    val isSel = selectedGroup.equals(grpKey, ignoreCase = true) ||
                        (grpKey == "ALL" && selectedGroup.isBlank())
                    val label = if (grpKey == "ALL") "Весь личный набор (все подписки)" else grpKey
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isSel) Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 13.dp, accentBorderColor = p.accentGold)
                                else Modifier.alanGlassCard(cornerRadius = 13.dp)
                            )
                            .clickable { onSelectGroupOnly(grpKey) }
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = label,
                                color = if (isSel) p.accentGold else p.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Профилей: $cnt",
                                color = p.textMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .alanNeuInset(cornerRadius = 9.dp, accented = isSel)
                                    .clickable { onSelectGroupOnly(grpKey) }
                            ) {
                                Text(
                                    text = if (isSel) "Выбрано" else "По умолчанию",
                                    color = if (isSel) p.accentGold else p.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.2.sp
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(p.emerald)
                                    .clickable { onConnectAutoInGroup(grpKey) }
                            ) {
                                Text(
                                    text = if (applyDpi) "Автоподключение + обход DPI" else "Обычное автоподключение",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.2.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть", color = p.accentGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

