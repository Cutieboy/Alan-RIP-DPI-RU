package com.alan.ripdpi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import com.alan.ripdpi.core.FinalMaskFragmentEngine
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.util.Locale

@Composable
fun GeneralSettingsScreen(
    settings: EngineSettings,
    vectors: List<VectorSpec>,
    isFindingBestMethod: Boolean,
    autoMethodStatus: String,
    onAutoDetectBestMethod: () -> Unit,
    onReplaceSettings: (EngineSettings) -> Unit,
    onPatchSettings: (Map<String, Any>) -> Unit,
    onOpenSplitTunnelDialog: () -> Unit = {},
    onExportFullBackup: () -> String = { "" },
    onImportFullBackup: (String) -> Pair<Boolean, String> = { false to "" },
    onOpenThemeStudio: () -> Unit = {}
) {
    val p = LocalAlanPalette.current

    var tunMtuText by remember(settings.tunMtu) { mutableStateOf(settings.tunMtu.toString()) }
    var tunDnsText by remember(settings.tunDns) { mutableStateOf(settings.tunDns) }
    var socksPortText by remember(settings.socksPort) { mutableStateOf(settings.socksPort.toString()) }
    var httpPortText by remember(settings.httpPort) { mutableStateOf(settings.httpPort.toString()) }
    var subnetsUrlText by remember(settings.subnetsRepoUrl) { mutableStateOf(settings.subnetsRepoUrl) }
    var autoRenameEnabled by remember(settings.autoRenameOnScan) { mutableStateOf(settings.autoRenameOnScan) }
    var savedMsg by remember { mutableStateOf("") }

    val methodOptions = remember(vectors) {
        listOf(SelectOptionItem("AUTO", "Автоматически (адаптация и обучение параметрам оператора)")) +
            vectors.map { SelectOptionItem(it.id, it.name) }
    }

    val modeOptions = remember {
        listOf(
            SelectOptionItem("auto_hybrid", "Интеллектуальный комбинированный режим (рекомендуется)", "Последовательная проверка всех методов"),
            SelectOptionItem("proprietary_only", "Только методы внедрения данных", "Для сетей с жёсткой фильтрацией по SNI"),
            SelectOptionItem("fragment_only", "Только методы фрагментации", "Для серверов Cloudflare и CDN")
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .alanSmoothVerticalFade(topFadeDp = 10.dp, bottomFadeDp = 20.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Общие настройки", color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(36.dp)
                    .alanGlassCard(cornerRadius = 11.dp)
                    .clickable {
                        onReplaceSettings(EngineSettings(darkTheme = settings.darkTheme))
                        savedMsg = "Настройки сброшены к значениям по умолчанию."
                    }
                    .padding(horizontal = 13.dp)
            ) {
                Text("Сбросить настройки", color = p.accentGold, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }

        if (savedMsg.isNotBlank()) {
            Text(savedMsg, color = p.emerald, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        }

        SimpleSectionCard("Раздельная маршрутизация приложений (Per-App Proxy / Split Tunnel)") {
            val selectedCount = settings.splitTunnelPackagesCsv.split(",").count { it.isNotBlank() }
            val modeSummary = when (settings.splitTunnelMode.uppercase(Locale.US)) {
                "INCLUDE" -> "Через туннель идут только выбранные приложения ($selectedCount)"
                "EXCLUDE" -> "Выбранные приложения работают напрямую, без VPN ($selectedCount)"
                else -> "Все приложения устройства направляются через туннель"
            }
            Text(modeSummary, color = p.textSecondary, fontSize = 11.5.sp)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .alanGlassCard(highlighted = true, cornerRadius = 12.dp)
                    .clickable { onOpenSplitTunnelDialog() }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Outlined.Apps, null, tint = p.accentGold, modifier = Modifier.size(17.dp))
                    Text(
                        text = "Выбор приложений (Per-App Proxy)",
                        color = p.accentGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        SimpleSectionCard("Метод обхода фильтрации и закрепление метода") {
            val isLockedNow = (settings.methodLocked || settings.engineMode.equals("manual_lock", true) || settings.engineMode.equals("manual", true)) &&
                settings.manualVectorId.isNotBlank() &&
                !settings.manualVectorId.equals("AUTO", ignoreCase = true)

            AlanCustomSelectBox(
                label = "Выбрать и закрепить метод вручную",
                selectedValue = if (isLockedNow) settings.manualVectorId else "AUTO",
                options = methodOptions,
                onSelect = { onPatchSettings(mapOf("manualVectorId" to it)) }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .alanNeuInset(cornerRadius = 12.dp, accented = isLockedNow)
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (isLockedNow) {
                        "🔒 Метод ${settings.manualVectorId} закреплён (автоматическая смена отключена)"
                    } else {
                        "🔓 Автоматический режим (предварительные соединения, гонка маршрутов и адаптация к оператору)"
                    },
                    color = if (isLockedNow) p.accentGold else p.emerald,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    modifier = Modifier.weight(1f)
                )
                if (isLockedNow) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .alanInteractiveLiquidGlass(highlighted = true, cornerRadius = 9.dp) {
                                onPatchSettings(mapOf("manualVectorId" to "AUTO", "methodLocked" to false, "engineMode" to "auto_hybrid"))
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text("Снять закрепление", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isFindingBestMethod) p.danger else p.accentGold)
                    .clickable { onAutoDetectBestMethod() }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.AutoFixHigh,
                        contentDescription = null,
                        tint = if (isFindingBestMethod) Color.White else p.onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (isFindingBestMethod) "Остановить поиск метода" else "Автоматически найти лучший метод",
                        color = if (isFindingBestMethod) Color.White else p.onAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                }
            }

            if (autoMethodStatus.isNotBlank()) {
                Text(
                    text = autoMethodStatus,
                    color = if (autoMethodStatus.contains("VEC-", true)) p.emerald else p.textSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AlanCustomSelectBox(
                label = "Режим работы движка",
                selectedValue = settings.engineMode,
                options = modeOptions,
                onSelect = { onPatchSettings(mapOf("engineMode" to it)) }
            )
        }

        // Prominent Highlighted Proxy-Only Card (Easy to Spot & Toggle Globally)
        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .alanLiquidGlass(
                    highlighted = true,
                    cornerRadius = 20.dp,
                    accentBorderColor = if (settings.proxyOnlyMode) p.emerald else p.accentGold
                )
                .clickable { onPatchSettings(mapOf("proxyOnlyMode" to !settings.proxyOnlyMode)) }
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .alanNeuInset(cornerRadius = 11.dp, accented = settings.proxyOnlyMode)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = null,
                            tint = if (settings.proxyOnlyMode) p.emerald else p.accentGold,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Режим локального прокси (Proxy-Only)",
                            color = p.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (settings.proxyOnlyMode) "Включён • SOCKS5/HTTP без создания VPN-туннеля (для прокси и прямого DNS)"
                            else "Выключен • туннель охватывает всё устройство (включите, чтобы использовать прокси без системного VPN)",
                            color = if (settings.proxyOnlyMode) p.emerald else p.textSecondary,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
                AlanPillSwitch(
                    checked = settings.proxyOnlyMode,
                    onCheckedChange = { onPatchSettings(mapOf("proxyOnlyMode" to it)) }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .alanNeuInset(cornerRadius = 9.dp, accented = settings.proxyOnlyMode)
                        .padding(vertical = 5.dp)
                ) {
                    LtrContent {
                        Text(
                            text = "SOCKS5 • 127.0.0.1:${settings.socksPort}",
                            color = if (settings.proxyOnlyMode) p.emerald else p.textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .alanNeuInset(cornerRadius = 9.dp, accented = settings.proxyOnlyMode)
                        .padding(vertical = 5.dp)
                ) {
                    LtrContent {
                        Text(
                            text = "HTTP • 127.0.0.1:${settings.httpPort}",
                            color = if (settings.proxyOnlyMode) p.accentGold else p.textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        SimpleSectionCard("Внешний вид и цветовая тема") {
            CleanSwitchItem(
                title = "Тёмная тема (ночной режим)",
                subtitle = "При отключении будет включена светлая тема",
                checked = settings.darkTheme,
                onChecked = { onPatchSettings(mapOf("darkTheme" to it)) }
            )
            val activePresetTitle = AlanThemeRegistry.PRESETS.firstOrNull {
                it.id.equals(settings.themePreset, ignoreCase = true)
            }?.titleFa ?: "Чёрно-золотая"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .alanLiquidGlass(highlighted = true, cornerRadius = 14.dp, accentBorderColor = p.accentGold)
                    .clickable { onOpenThemeStudio() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .alanNeuInset(cornerRadius = 10.dp, accented = true)
                    ) {
                        Icon(Icons.Outlined.Palette, null, tint = p.accentGold, modifier = Modifier.size(17.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Настройка темы в реальном времени (6 цветовых схем)",
                            color = p.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Активная тема: $activePresetTitle • открыть плавающие настройки",
                            color = p.accentGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "Выбрать",
                    color = p.accentGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }
        }

        SimpleSectionCard("Интеллектуальное подключение и набор серверов") {
            CleanSwitchItem(
                title = "Автоматически подставлять рабочий IP Cloudflare",
                subtitle = "Автоматическая замена IP в профилях Cloudflare и CDN",
                checked = settings.autoCleanIpForCf,
                onChecked = { onPatchSettings(mapOf("autoCleanIpForCf" to it)) }
            )
            CleanSwitchItem(
                title = "Применять обход DPI при автоподключении к личному профилю",
                subtitle = "Выключено = обычное подключение v2rayNG к лучшему профилю",
                checked = settings.applyDpiOnUserAuto,
                onChecked = { onPatchSettings(mapOf("applyDpiOnUserAuto" to it)) }
            )
            CleanSwitchItem(
                title = "Автоматически выбирать облачный набор при подключении",
                subtitle = "Использовать облачный набор GitHub для основной кнопки подключения",
                checked = settings.autoPilot,
                onChecked = { onPatchSettings(mapOf("autoPilot" to it)) }
            )

            CleanSwitchItem(
                title = "Новый режим цепочки Xray (DNS-туннель + обход DPI)",
                subtitle = "Направлять Xray через проверенный DNS-форвардер и новый модуль обхода DPI. Выключено = прежний стандартный режим",
                checked = settings.xrayDnsChainMode,
                onChecked = { onPatchSettings(mapOf("xrayDnsChainMode" to it)) }
            )
            CleanSwitchItem(
                title = "Автоматическое восстановление соединения (Watchdog)",
                subtitle = "Автоматически менять метод при ухудшении соединения",
                checked = settings.selfHealingWatchdog,
                onChecked = { onPatchSettings(mapOf("selfHealingWatchdog" to it)) }
            )
        }

        SimpleSectionCard("Сеть и порты") {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                AlanSheetTextField(
                    label = "MTU туннеля",
                    value = tunMtuText,
                    onValueChange = { tunMtuText = it.filter(Char::isDigit) },
                    ltr = true,
                    numeric = true,
                    modifier = Modifier.weight(1f)
                )
                AlanSheetTextField(
                    label = "Адрес DNS",
                    value = tunDnsText,
                    onValueChange = { tunDnsText = it },
                    ltr = true,
                    modifier = Modifier.weight(1.2f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                AlanSheetTextField(
                    label = "Порт SOCKS5",
                    value = socksPortText,
                    onValueChange = { socksPortText = it.filter(Char::isDigit) },
                    ltr = true,
                    numeric = true,
                    modifier = Modifier.weight(1f)
                )
                AlanSheetTextField(
                    label = "Порт HTTP",
                    value = httpPortText,
                    onValueChange = { httpPortText = it.filter(Char::isDigit) },
                    ltr = true,
                    numeric = true,
                    modifier = Modifier.weight(1f)
                )
            }
            AlanSheetTextField(
                label = "Ссылка на файл подсетей GitHub",
                value = subnetsUrlText,
                onValueChange = { subnetsUrlText = it },
                ltr = true
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.accentGold)
                    .clickable {
                        onPatchSettings(
                            mapOf(
                                "tunMtu" to (tunMtuText.toIntOrNull()?.coerceIn(1280, 9000) ?: settings.tunMtu),
                                "tunDns" to tunDnsText.trim().ifBlank { "1.1.1.1" },
                                "socksPort" to (socksPortText.toIntOrNull()?.coerceIn(1025, 65534) ?: settings.socksPort),
                                "httpPort" to (httpPortText.toIntOrNull()?.coerceIn(1025, 65534) ?: settings.httpPort),
                                "subnetsRepoUrl" to subnetsUrlText.trim()
                            )
                        )
                        savedMsg = "Сетевые настройки сохранены."
                    }
            ) {
                Text("Сохранить сетевые настройки", color = p.onAccent, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }

        SimpleSectionCard("Полное резервное копирование и восстановление") {
            val backupCtx = LocalContext.current
            var backupStatus by remember { mutableStateOf("") }

            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri: Uri? ->
                if (uri != null) {
                    try {
                        val json = onExportFullBackup()
                        if (json.isBlank()) {
                            backupStatus = "Не удалось сформировать резервную копию."
                        } else {
                            backupCtx.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            }
                            backupStatus = "Резервная копия профилей, настроек и данных обучения сохранена."
                        }
                    } catch (t: Throwable) {
                        backupStatus = "Ошибка сохранения файла: ${t.javaClass.simpleName}"
                    }
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    try {
                        val raw = backupCtx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                        val (ok, msg) = onImportFullBackup(raw)
                        backupStatus = if (ok) "$msg" else "⚠️ $msg"
                    } catch (t: Throwable) {
                        backupStatus = "Ошибка чтения резервной копии: ${t.javaClass.simpleName}"
                    }
                }
            }

            Text(
                text = "Единый файл JSON для резервного копирования и восстановления профилей, подписок, настроек DNS/Xray, закреплённого метода и данных адаптации к оператору.",
                color = p.textSecondary,
                fontSize = 10.5.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .alanInteractiveLiquidGlass(highlighted = true, cornerRadius = 11.dp, accentBorderColor = p.emerald) {
                            exportLauncher.launch("Alan-RIP-Dpi-Backup-v2.3.0.json")
                        }
                ) {
                    Text("Сохранить резервную копию", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .alanGlassCard(cornerRadius = 11.dp)
                        .alanSpringClickable {
                            importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                        }
                ) {
                    Text("Восстановить из файла", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(35.dp)
                        .alanNeuInset(cornerRadius = 10.dp)
                        .alanSpringClickable {
                            val json = onExportFullBackup()
                            if (json.isNotBlank()) {
                                copyPlainTextToClipboard(backupCtx, "AlanBackup", json)
                                backupStatus = "📋 Резервная копия скопирована в буфер обмена."
                            }
                        }
                ) {
                    Text("Скопировать резервную копию", color = p.textSecondary, fontWeight = FontWeight.Bold, fontSize = 10.2.sp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(35.dp)
                        .alanNeuInset(cornerRadius = 10.dp)
                        .alanSpringClickable {
                            val cm = backupCtx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            val clipTxt = cm?.primaryClip?.getItemAt(0)?.coerceToText(backupCtx)?.toString().orEmpty()
                            if (clipTxt.isBlank()) {
                                backupStatus = "Буфер обмена пуст."
                            } else {
                                val (ok, msg) = onImportFullBackup(clipTxt)
                                backupStatus = if (ok) "$msg" else "⚠️ $msg"
                            }
                        }
                ) {
                    Text("Восстановить из буфера обмена", color = p.textSecondary, fontWeight = FontWeight.Bold, fontSize = 10.2.sp)
                }
            }

            if (backupStatus.isNotBlank()) {
                Text(
                    text = backupStatus,
                    color = if (backupStatus.contains("сохранена", ignoreCase = true) || backupStatus.contains("скопирована", ignoreCase = true) || backupStatus.startsWith("📋")) p.emerald else p.accentGold,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.8.sp
                )
            }
        }
    }
}

@Composable
fun XraySettingsScreen(
    settings: EngineSettings,
    onPatchSettings: (Map<String, Any>) -> Unit,
    onImportBypassFile: (targetType: String, rawText: String, replaceExisting: Boolean) -> Int = { _, _, _ -> 0 },
    onClearDnsCache: () -> Int = { 0 }
) {
    val p = LocalAlanPalette.current
    var strideText by remember(settings.forwardStrideBytes) { mutableStateOf(settings.forwardStrideBytes.toString()) }
    var jitterText by remember(settings.strideJitterBytes) { mutableStateOf(settings.strideJitterBytes.toString()) }
    var fragLenText by remember(settings.fragmentLength) { mutableStateOf(settings.fragmentLength) }
    var fragIntText by remember(settings.fragmentInterval) { mutableStateOf(settings.fragmentInterval) }
    var earlyDataText by remember(settings.wsEarlyData) { mutableStateOf(settings.wsEarlyData.toString()) }
    var muxText by remember(settings.muxConcurrency) { mutableStateOf(settings.muxConcurrency.toString()) }
    var savedMsg by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .alanSmoothVerticalFade(topFadeDp = 10.dp, bottomFadeDp = 20.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Text("Настройки ядра Xray", color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)

        if (savedMsg.isNotBlank()) {
            Text(savedMsg, color = p.emerald, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        }

        SimpleSectionCard("Настройки TLS и браузера") {
            AlanCustomSelectBox(
                label = "Отпечаток браузера (Fingerprint)",
                selectedValue = settings.fingerprint,
                options = listOf("custom_poly", "chrome", "firefox", "safari", "ios", "edge", "randomized")
                    .map { SelectOptionItem(it, it) },
                onSelect = { onPatchSettings(mapOf("fingerprint" to it)) }
            )
            AlanCustomSelectBox(
                label = "Настройка ALPN",
                selectedValue = settings.alpnOverride,
                options = listOf("auto", "h2,http/1.1", "http/1.1", "h2")
                    .map { SelectOptionItem(it, it) },
                onSelect = { onPatchSettings(mapOf("alpnOverride" to it)) }
            )
            AlanSheetTextField(
                label = "Размер ранних данных WebSocket (Early Data)",
                value = earlyDataText,
                onValueChange = { earlyDataText = it.filter(Char::isDigit) },
                ltr = true,
                numeric = true
            )
        }

        SimpleSectionCard("Фрагментация и разделение пакетов") {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                AlanSheetTextField(
                    label = "Размер шага разделения (байты)",
                    value = strideText,
                    onValueChange = { strideText = it.filter(Char::isDigit) },
                    ltr = true,
                    numeric = true,
                    modifier = Modifier.weight(1f)
                )
                AlanSheetTextField(
                    label = "Случайное отклонение (Jitter)",
                    value = jitterText,
                    onValueChange = { jitterText = it.filter(Char::isDigit) },
                    ltr = true,
                    numeric = true,
                    modifier = Modifier.weight(1f)
                )
            }

            CleanSwitchItem(
                title = "Встроенная фрагментация Xray (в обычном режиме)",
                subtitle = "Разделение пакетов TLS-handshake средствами Xray",
                checked = settings.fragmentEnabled,
                onChecked = { onPatchSettings(mapOf("fragmentEnabled" to it)) }
            )

            if (settings.fragmentEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    AlanSheetTextField("Размер фрагмента (Length)", fragLenText, { fragLenText = it }, ltr = true, modifier = Modifier.weight(1f))
                    AlanSheetTextField("Задержка (мс)", fragIntText, { fragIntText = it }, ltr = true, modifier = Modifier.weight(1f))
                }
            }

            CleanSwitchItem(
                title = "Мультиплексирование соединений (Mux)",
                subtitle = "Одновременная передача нескольких запросов через один туннель",
                checked = settings.muxEnabled,
                onChecked = { onPatchSettings(mapOf("muxEnabled" to it)) }
            )

            if (settings.muxEnabled) {
                AlanSheetTextField("Количество параллельных соединений Mux", muxText, { muxText = it.filter(Char::isDigit) }, ltr = true, numeric = true)
            }

            // Global FinalMask Fragment Engine for Main Tunnel
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alanNeuInset(cornerRadius = 15.dp, accented = settings.finalmaskEnabled)
                    .padding(12.dp)
            ) {
                var finalmaskJsonDraft by remember(settings.finalmaskJson) {
                    mutableStateOf(settings.finalmaskJson.ifBlank { FinalMaskFragmentEngine.PRESET_TLS_HELLO_BALANCED })
                }
                val fmCheck = remember(settings.finalmaskEnabled, finalmaskJsonDraft) {
                    if (!settings.finalmaskEnabled) true to "Выключено: трафик проходит через стандартный механизм VEC"
                    else FinalMaskFragmentEngine.validateFinalmask(finalmaskJsonDraft)
                }

                AlanNeuCheckboxRow(
                    title = "Фрагментация по шаблону FinalMask (основное соединение)",
                    subtitle = "Применять правила фрагментации из JSON FinalMask ко всем исходящим соединениям",
                    checked = settings.finalmaskEnabled,
                    accentColor = Color(0xFFF43F5E),
                    onCheckedChange = { en ->
                        onPatchSettings(mapOf("finalmaskEnabled" to en, "finalmaskJson" to finalmaskJsonDraft.trim()))
                    }
                )

                if (settings.finalmaskEnabled) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            "Сбалансированная фрагментация TLS Hello" to FinalMaskFragmentEngine.PRESET_TLS_HELLO_BALANCED,
                            "Многоэтапная фрагментация TLS Hello" to FinalMaskFragmentEngine.PRESET_TLS_HELLO_STRICT,
                            "TCP: объединение пакетов 1–3" to FinalMaskFragmentEngine.PRESET_TCP_1_3_MERGED
                        ).forEach { (lbl, preset) ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(28.dp)
                                    .alanGlassCard(cornerRadius = 8.dp)
                                    .clickable {
                                        finalmaskJsonDraft = preset
                                        onPatchSettings(mapOf("finalmaskJson" to preset))
                                    }
                                    .padding(horizontal = 10.dp)
                            ) {
                                Text(lbl, color = p.accentGold, fontWeight = FontWeight.Bold, fontSize = 9.8.sp)
                            }
                        }
                    }

                    AlanSheetTextField(
                        label = "Шаблон JSON FinalMask (массив tcp с type: fragment)",
                        value = finalmaskJsonDraft,
                        onValueChange = { finalmaskJsonDraft = it },
                        ltr = true,
                        singleLine = false
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (fmCheck.first) "${fmCheck.second}" else "⚠️ ${fmCheck.second}",
                            color = if (fmCheck.first) p.emerald else p.danger,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(32.dp)
                                .alanInteractiveLiquidGlass(highlighted = fmCheck.first, cornerRadius = 9.dp, accentBorderColor = p.emerald) {
                                    if (fmCheck.first) {
                                        onPatchSettings(mapOf("finalmaskJson" to finalmaskJsonDraft.trim()))
                                        savedMsg = "Шаблон FinalMask сохранён и включён."
                                    }
                                }
                                .padding(horizontal = 12.dp)
                        ) {
                            Text("Сохранить FinalMask", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alanNeuInset(cornerRadius = 14.dp)
                    .padding(11.dp)
            ) {
                val curWarm = settings.warmPoolMode.uppercase(Locale.US).ifBlank { "AUTO" }
                Text(
                    text = "Предварительная подготовка соединения (Connection Pre-Warm)",
                    color = p.accentGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "AUTO" to "Автоматически",
                        "FAST" to "Быстро",
                        "OFF" to "Выключено"
                    ).forEach { (wKey, wLabel) ->
                        val isSel = curWarm == wKey
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(35.dp)
                                .then(
                                    if (isSel) Modifier.alanInteractiveLiquidGlass(
                                        highlighted = true,
                                        cornerRadius = 10.dp,
                                        accentBorderColor = if (wKey == "FAST") p.accentGold else p.emerald
                                    ) {
                                        onPatchSettings(mapOf("warmPoolMode" to wKey))
                                    } else Modifier
                                        .alanGlassCard(cornerRadius = 10.dp)
                                        .alanSpringClickable {
                                            onPatchSettings(mapOf("warmPoolMode" to wKey))
                                        }
                                )
                        ) {
                            Text(
                                text = wLabel,
                                color = if (isSel) (if (wKey == "FAST") p.accentGold else p.emerald) else p.textSecondary,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                fontSize = 11.2.sp
                            )
                        }
                    }
                }
                val warmHint = when (curWarm) {
                    "FAST" -> "Всегда активно при включённом экране: подключение быстрее, расход батареи выше"
                    "OFF" -> "Полностью отключено: максимальная экономия батареи"
                    else -> "Рекомендуется: автоматическая настройка по уровню заряда, Wi-Fi и режиму энергосбережения; отключение при блокировке экрана"
                }
                Text(
                    text = warmHint,
                    color = p.textMuted,
                    fontSize = 10.sp
                )
            }

            RoutingAndDnsSettingsSection(
            settings = settings,
            onPatchSettings = onPatchSettings,
            onImportBypassFile = onImportBypassFile,
            onClearDnsCache = onClearDnsCache
        )

        Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.accentGold)
                    .clickable {
                        onPatchSettings(
                            mapOf(
                                "forwardStrideBytes" to (strideText.toIntOrNull()?.coerceIn(0, 4096) ?: settings.forwardStrideBytes),
                                "strideJitterBytes" to (jitterText.toIntOrNull()?.coerceIn(0, 512) ?: settings.strideJitterBytes),
                                "wsEarlyData" to (earlyDataText.toIntOrNull()?.coerceIn(0, 8192) ?: settings.wsEarlyData),
                                "fragmentLength" to fragLenText.trim().ifBlank { "5-16" },
                                "fragmentInterval" to fragIntText.trim().ifBlank { "2-3" },
                                "muxConcurrency" to (muxText.toIntOrNull()?.coerceIn(1, 64) ?: settings.muxConcurrency)
                            )
                        )
                        savedMsg = "Настройки Xray сохранены."
                    }
            ) {
                Text("Сохранить настройки Xray", color = p.onAccent, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun SimpleSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val p = LocalAlanPalette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alanGlassCard(cornerRadius = 18.dp)
            .padding(14.dp)
    ) {
        Text(title, color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
        content()
    }
}

@Composable
private fun CleanSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit
) {
    val p = LocalAlanPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .alanNeuInset(cornerRadius = 13.dp)
            .clickable { onChecked(!checked) }
            .padding(horizontal = 13.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            Text(subtitle, color = p.textMuted, fontSize = 10.5.sp)
        }
        Spacer(Modifier.width(10.dp))
        AlanPillSwitch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
fun RoutingAndDnsSettingsSection(
    settings: EngineSettings,
    onPatchSettings: (Map<String, Any>) -> Unit,
    onImportBypassFile: (targetType: String, rawText: String, replaceExisting: Boolean) -> Int,
    onClearDnsCache: () -> Int = { 0 }
) {
    val p = LocalAlanPalette.current
    val context = LocalContext.current

    var remoteDns by remember(settings.remoteDns) { mutableStateOf(settings.remoteDns) }
    var domesticDns by remember(settings.domesticDns) { mutableStateOf(settings.domesticDns) }
    var fallbackDns by remember(settings.fallbackDns) { mutableStateOf(settings.fallbackDns) }
    var directDomains by remember(settings.customDirectDomains) { mutableStateOf(settings.customDirectDomains) }
    var proxyDomains by remember(settings.customProxyDomains) { mutableStateOf(settings.customProxyDomains) }
    var blockedDomains by remember(settings.customBlockedDomains) { mutableStateOf(settings.customBlockedDomains) }
    var activeImportTarget by remember { mutableStateOf("direct") }
    var routingFeedback by remember { mutableStateOf("") }

    val bypassFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val rawText = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val added = onImportBypassFile(activeImportTarget, rawText, false)
                routingFeedback = if (added > 0) "Добавлено доменов/IP-адресов из файла: $added." else "В файле не найдено допустимых доменов или IP-адресов."
            } catch (t: Throwable) {
                routingFeedback = "Ошибка чтения файла: ${t.javaClass.simpleName}"
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alanGlassCard(cornerRadius = 20.dp)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Outlined.Public, null, tint = p.emerald, modifier = Modifier.size(18.dp))
            Text("Расширенные настройки DNS и контроль памяти", color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AlanSheetTextField("Remote DNS", remoteDns, { remoteDns = it }, ltr = true, modifier = Modifier.weight(1f))
            AlanSheetTextField("Внутренний DNS", domesticDns, { domesticDns = it }, ltr = true, modifier = Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AlanSheetTextField("Fallback DNS", fallbackDns, { fallbackDns = it }, ltr = true, modifier = Modifier.weight(1f))
            AlanCustomSelectBox(
                label = "Стратегия IP",
                selectedValue = settings.dnsQueryStrategy,
                options = listOf(
                    SelectOptionItem("UseIPv4", "UseIPv4 (стабильный режим)"),
                    SelectOptionItem("UseIP", "UseIP (двойной режим)"),
                    SelectOptionItem("UseIPv6", "UseIPv6")
                ),
                onSelect = { onPatchSettings(mapOf("dnsQueryStrategy" to it)) },
                modifier = Modifier.weight(1f)
            )
        }

        AlanCustomSelectBox(
            label = "Интервал лёгкой очистки кэша и неактивных сокетов",
            selectedValue = settings.memoryAuditIntervalMin.toString(),
            options = listOf(
                SelectOptionItem("10", "Каждые 10 минут"),
                SelectOptionItem("15", "Каждые 15 минут"),
                SelectOptionItem("20", "Каждые 20 минут (рекомендуется)"),
                SelectOptionItem("30", "Каждые 30 минут"),
                SelectOptionItem("60", "Каждые 60 минут")
            ),
            onSelect = { onPatchSettings(mapOf("memoryAuditIntervalMin" to (it.toIntOrNull() ?: 20))) }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .alanNeuInset(cornerRadius = 12.dp)
                .clickable { onPatchSettings(mapOf("disableDnsCache" to !settings.disableDnsCache)) }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text("Отключить внутренний кэш DNS", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            AlanPillSwitch(checked = settings.disableDnsCache, onCheckedChange = { onPatchSettings(mapOf("disableDnsCache" to it)) })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1.2f)
                    .height(38.dp)
                    .alanInteractiveLiquidGlass(highlighted = true, cornerRadius = 11.dp, accentBorderColor = p.emerald) {
                        onPatchSettings(
                            mapOf(
                                "remoteDns" to remoteDns.trim().ifBlank { "1.1.1.1" },
                                "domesticDns" to domesticDns.trim().ifBlank { "178.22.122.100" },
                                "fallbackDns" to fallbackDns.trim().ifBlank { "8.8.8.8" }
                            )
                        )
                        routingFeedback = "Настройки DNS сохранены."
                    }
            ) {
                Text("Сохранить DNS-серверы", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .alanGlassCard(cornerRadius = 11.dp)
                    .alanSpringClickable {
                        val cleared = onClearDnsCache()
                        routingFeedback = "🧹 Кэш DNS очищен. Удалено записей: $cleared."
                    }
            ) {
                Text("Очистить кэш DNS", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alanGlassCard(cornerRadius = 20.dp)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Outlined.Route, null, tint = p.accentGold, modifier = Modifier.size(18.dp))
            Text("Маршрутизация и правила Direct / Proxy / Block", color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
        }

        AlanCustomSelectBox(
            label = "Режим маршрутизации трафика",
            selectedValue = settings.routingMode,
            options = listOf(
                SelectOptionItem("bypass_ir", "Направлять российские сайты и локальную сеть напрямую (рекомендуется)"),
                SelectOptionItem("bypass_lan", "Направлять напрямую только локальную сеть (LAN)"),
                SelectOptionItem("global", "Глобальный режим (весь трафик через прокси)")
            ),
            onSelect = { onPatchSettings(mapOf("routingMode" to it)) }
        )

        AlanCustomSelectBox(
            label = "Стратегия сопоставления доменов (DomainStrategy)",
            selectedValue = settings.domainStrategy,
            options = listOf(
                SelectOptionItem("IPIfNonMatch", "IPIfNonMatch (точный и сбалансированный)"),
                SelectOptionItem("AsIs", "AsIs (самый быстрый и экономичный)"),
                SelectOptionItem("IPOnDemand", "IPOnDemand (разрешать IP по необходимости)")
            ),
            onSelect = { onPatchSettings(mapOf("domainStrategy" to it)) }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .alanNeuInset(cornerRadius = 12.dp)
                .clickable { onPatchSettings(mapOf("blockAds" to !settings.blockAds)) }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text("Блокировать рекламу и трекеры (AdBlock)", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            AlanPillSwitch(checked = settings.blockAds, onCheckedChange = { onPatchSettings(mapOf("blockAds" to it)) })
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .alanNeuInset(cornerRadius = 12.dp)
                .clickable { onPatchSettings(mapOf("blockQuic" to !settings.blockQuic)) }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text("Блокировать QUIC (UDP 443) для повышения стабильности обхода DPI", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            AlanPillSwitch(checked = settings.blockQuic, onCheckedChange = { onPatchSettings(mapOf("blockQuic" to it)) })
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .alanNeuInset(cornerRadius = 12.dp)
                .clickable { onPatchSettings(mapOf("enableSniffing" to !settings.enableSniffing)) }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text("Автоматически определять домен по трафику (Sniffing)", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            AlanPillSwitch(checked = settings.enableSniffing, onCheckedChange = { onPatchSettings(mapOf("enableSniffing" to it)) })
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .alanNeuInset(cornerRadius = 12.dp)
                .clickable { onPatchSettings(mapOf("deepLogEnabled" to !settings.deepLogEnabled)) }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text("Подробный журнал Xray (выключено = минимальная нагрузка на процессор)", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            AlanPillSwitch(checked = settings.deepLogEnabled, onCheckedChange = { onPatchSettings(mapOf("deepLogEnabled" to it)) })
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Сайты и IP-адреса для прямого подключения (Direct)", color = p.emerald, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .alanGlassCard(cornerRadius = 9.dp)
                    .clickable {
                        activeImportTarget = "direct"
                        bypassFileLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Outlined.UploadFile, null, tint = p.accentGold, modifier = Modifier.size(14.dp))
                Text("Импорт из файла", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
            }
        }
        AlanSheetTextField("Один домен или IP в каждой строке (например, example.com или 185.143.232.0/22)", directDomains, { directDomains = it }, ltr = true, singleLine = false)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Домены, которые всегда направляются через прокси (Proxy)", color = p.accentGold, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .alanGlassCard(cornerRadius = 9.dp)
                    .clickable {
                        activeImportTarget = "proxy"
                        bypassFileLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Outlined.UploadFile, null, tint = p.accentGold, modifier = Modifier.size(14.dp))
                Text("Импорт из файла", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
            }
        }
        AlanSheetTextField("Домены или IP-адреса для обязательного прохождения через туннель", proxyDomains, { proxyDomains = it }, ltr = true, singleLine = false)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Заблокированные домены и IP-адреса (Block)", color = p.danger, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .alanGlassCard(cornerRadius = 9.dp)
                    .clickable {
                        activeImportTarget = "block"
                        bypassFileLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Outlined.UploadFile, null, tint = p.accentGold, modifier = Modifier.size(14.dp))
                Text("Импорт из файла", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
            }
        }
        AlanSheetTextField("Домены или IP-адреса для блокировки", blockedDomains, { blockedDomains = it }, ltr = true, singleLine = false)

        if (routingFeedback.isNotBlank()) {
            Text(routingFeedback, color = p.emerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .alanGlassCard(highlighted = true, cornerRadius = 11.dp)
                .clickable {
                    onPatchSettings(
                        mapOf(
                            "customDirectDomains" to directDomains.trim(),
                            "customProxyDomains" to proxyDomains.trim(),
                            "customBlockedDomains" to blockedDomains.trim()
                        )
                    )
                    routingFeedback = "Правила маршрутизации и списки исключений сохранены."
                }
        ) {
            Text("Сохранить правила маршрутизации", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }
}

@Composable
fun LogsTabScreen(
    logs: List<String>,
    onClearLogs: () -> Unit,
    onExportFullLogs: () -> String = { logs.joinToString("\n") }
) {
    val p = LocalAlanPalette.current
    val context = LocalContext.current
    var activeFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }

    val saveLogFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        if (uri != null) {
            try {
                val fullText = onExportFullLogs()
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(fullText.toByteArray(Charsets.UTF_8))
                    os.flush()
                }
                feedback = "Журнал сохранён (${fullText.lines().size} строк)."
            } catch (t: Throwable) {
                feedback = "Ошибка сохранения файла: ${t.javaClass.simpleName}"
            }
        }
    }

    val filtered = remember(logs, activeFilter, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        logs.asReversed().filter { line ->
            val low = line.lowercase(Locale.US)
            val catOk = when (activeFilter) {
                "NET" -> low.contains("[s#") || low.contains("[bridge]") || low.contains("tcp=") || low.contains("tun") || low.contains("[proxymode]")
                "XRAY" -> low.contains("xray") || low.contains("[core]")
                "DNS" -> low.contains("dns") || low.contains("doh") || low.contains("routing") || low.contains("memguard")
                "LAB" -> low.contains("lab") || low.contains("verifier") || low.contains("vec-") || low.contains("ping")
                "ERR" -> low.contains("err") || low.contains("fail") || low.contains("timeout") || low.contains("خطا") || low.contains("رد شد")
                else -> true
            }
            catOk && (q.isEmpty() || low.contains(q))
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .alanLiquidGlass(cornerRadius = 17.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Подробный технический журнал", color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                Text(
                    text = feedback.ifBlank { "Показано событий: ${filtered.size} из ${logs.size}" },
                    color = if (feedback.isNotBlank()) p.emerald else p.textMuted,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AlanNeuIconButton(Icons.Outlined.Download, p.emerald, 36.dp) {
                    saveLogFileLauncher.launch("Alan-RIP-Dpi-Logs-${System.currentTimeMillis() / 1000}.log")
                }
                AlanNeuIconButton(Icons.Outlined.Share, p.accentGold, 36.dp) {
                    sharePlainText(context, "Alan-RIP-Dpi Full Logs", onExportFullLogs())
                }
                AlanNeuIconButton(Icons.Outlined.ContentCopy, p.textPrimary, 36.dp) {
                    copyPlainTextToClipboard(context, "AlanLogs", onExportFullLogs())
                    feedback = "Весь журнал скопирован."
                }
                AlanNeuIconButton(Icons.Outlined.DeleteOutline, p.danger, 36.dp) {
                    onClearLogs()
                    feedback = "Журнал очищен."
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            listOf("ALL" to "Все", "NET" to "Сеть / сокеты", "XRAY" to "Xray", "DNS" to "DNS / память", "LAB" to "Методы / проверки", "ERR" to "Ошибки").forEach { (key, title) ->
                val sel = activeFilter == key
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(31.dp)
                        .then(if (sel) Modifier.alanGlassCard(highlighted = true, cornerRadius = 10.dp) else Modifier.alanNeuInset(cornerRadius = 10.dp))
                        .clickable { activeFilter = key }
                        .padding(horizontal = 11.dp)
                ) {
                    Text(title, color = if (sel) p.accentGold else p.textSecondary, fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 10.5.sp)
                }
            }
        }

        AlanSheetTextField("Поиск в журнале (IP, порт, VEC, Xray, MemGuard...)", searchQuery, { searchQuery = it }, ltr = false)

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            contentPadding = PaddingValues(bottom = 76.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .alanNeuInset(cornerRadius = 16.dp)
                .padding(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text("В этой категории пока нет записей.", color = p.textMuted, fontSize = 11.5.sp, modifier = Modifier.padding(12.dp))
                }
            } else {
                itemsIndexed(filtered, key = { idx, _ -> idx }) { _, line ->
                    val low = line.lowercase(Locale.US)
                    val lineCol = when {
                        low.contains("err") || low.contains("fail") || low.contains("timeout") || low.contains("خطا") || low.contains("رد شد") -> p.danger
                        low.contains("تایید") || low.contains("memguard") || low.contains("proxymode") || low.contains("verified") -> p.emerald
                        low.contains("vec-") || low.contains("dpi-lab") -> p.accentGold
                        else -> p.textSecondary
                    }
                    LtrContent {
                        Text(text = line, color = lineCol, fontSize = 10.sp, lineHeight = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PerAppProxySplitTunnelDialog(
    currentMode: String,
    selectedPackagesCsv: String,
    installedApps: List<InstalledAppUiItem>,
    onRequestLoadApps: (includeSystem: Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSave: (mode: String, packages: Set<String>) -> Unit
) {
    val p = LocalAlanPalette.current
    var mode by remember(currentMode) {
        mutableStateOf(
            currentMode.uppercase(Locale.US).let {
                if (it in setOf("ALL", "INCLUDE", "EXCLUDE")) it else "ALL"
            }
        )
    }
    var showSystemApps by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSet by remember(selectedPackagesCsv) {
        mutableStateOf(
            selectedPackagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }

    LaunchedEffect(showSystemApps) {
        onRequestLoadApps(showSystemApps)
    }

    val filteredApps = remember(installedApps, searchQuery, selectedSet) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        installedApps.filter { app ->
            q.isEmpty() ||
                app.appName.lowercase(Locale.ROOT).contains(q) ||
                app.packageName.lowercase(Locale.ROOT).contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = p.surfaceBg,
                shadowElevation = 14.dp,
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
                        Column {
                            Text(
                                text = "Раздельная маршрутизация приложений (Per-App Proxy)",
                                color = p.accentGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Выбрано приложений: ${selectedSet.size}",
                                color = p.textMuted,
                                fontSize = 10.5.sp
                            )
                        }
                        AlanNeuIconButton(Icons.Outlined.Close, p.textSecondary, 32.dp, onClick = onDismiss)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .alanNeuInset(cornerRadius = 13.dp)
                            .padding(4.dp)
                    ) {
                        listOf(
                            "ALL" to "Все приложения",
                            "INCLUDE" to "Только выбранные",
                            "EXCLUDE" to "Напрямую"
                        ).forEach { (mKey, mTitle) ->
                            val sel = mode == mKey
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .then(
                                        if (sel) {
                                            Modifier.alanGlassCard(highlighted = true, cornerRadius = 10.dp)
                                        } else {
                                            Modifier.clip(RoundedCornerShape(10.dp))
                                        }
                                    )
                                    .clickable { mode = mKey }
                            ) {
                                Text(
                                    text = mTitle,
                                    color = if (sel) p.emerald else p.textSecondary,
                                    fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alanNeuInset(cornerRadius = 11.dp)
                            .clickable { showSystemApps = !showSystemApps }
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Показывать системные приложения Android",
                            color = p.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                        AlanPillSwitch(checked = showSystemApps, onCheckedChange = { showSystemApps = it })
                    }

                    val clipCtx = LocalContext.current
                    var v2rayPasteFeedback by remember { mutableStateOf("") }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(35.dp)
                                .alanInteractiveLiquidGlass(highlighted = true, cornerRadius = 10.dp, accentBorderColor = p.emerald) {
                                    val cm = clipCtx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    val rawClip = cm?.primaryClip?.getItemAt(0)?.coerceToText(clipCtx)?.toString().orEmpty()
                                    val lines = rawClip.lineSequence()
                                        .map { it.trim() }
                                        .filter { it.isNotEmpty() }
                                        .toList()
                                    if (lines.isEmpty()) {
                                        v2rayPasteFeedback = "Буфер обмена пуст."
                                    } else {
                                        var startIdx = 0
                                        val firstLow = lines[0].lowercase(Locale.US)
                                        if (firstLow == "true" || firstLow == "false") {
                                            mode = if (firstLow == "true") "EXCLUDE" else "INCLUDE"
                                            startIdx = 1
                                        } else if (mode == "ALL") {
                                            mode = "EXCLUDE"
                                        }
                                        val parsedPkgs = lines.drop(startIdx)
                                            .flatMap { it.split(",", " ", "\t") }
                                            .map { it.trim() }
                                            .filter { it.contains(".") && !it.contains("://") }
                                            .toSet()
                                        if (parsedPkgs.isEmpty()) {
                                            v2rayPasteFeedback = "В буфере обмена не найден корректный идентификатор пакета."
                                        } else {
                                            selectedSet = parsedPkgs
                                            val installedNames = installedApps.map { it.packageName }.toSet()
                                            val matchedCount = parsedPkgs.count { it in installedNames }
                                            val modeFa = if (mode == "EXCLUDE") "Напрямую" else "Только выбранные"
                                            v2rayPasteFeedback = "Импортировано пакетов: ${parsedPkgs.size} (${matchedCount} установлено на устройстве) • режим: $modeFa"
                                        }
                                    }
                                }
                        ) {
                            Text("Импортировать список v2rayNG", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(35.dp)
                                .alanGlassCard(cornerRadius = 10.dp)
                                .alanSpringClickable {
                                    val isBypass = mode == "EXCLUDE"
                                    val payload = buildString {
                                        append(if (isBypass) "true" else "false")
                                        selectedSet.sorted().forEach { pkg ->
                                            append('\n').append(pkg)
                                        }
                                    }
                                    copyPlainTextToClipboard(clipCtx, "PerAppProxy", payload)
                                    v2rayPasteFeedback = "📋 Список из ${selectedSet.size} приложений скопирован в формате v2rayNG."
                                }
                        ) {
                            Text("Копировать список", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(0.75f)
                                .height(35.dp)
                                .alanNeuInset(cornerRadius = 10.dp)
                                .alanSpringClickable {
                                    selectedSet = emptySet()
                                    v2rayPasteFeedback = "Выбор очищен."
                                }
                        ) {
                            Text("Очистить", color = p.danger, fontWeight = FontWeight.Bold, fontSize = 10.2.sp)
                        }
                    }

                    if (v2rayPasteFeedback.isNotBlank()) {
                        Text(
                            text = v2rayPasteFeedback,
                            color = p.emerald,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.2.sp
                        )
                    }

                    AlanSheetTextField(
                        label = "Поиск по названию приложения или пакета...",
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        ltr = false
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    ) {
                        itemsIndexed(filteredApps, key = { _, item -> item.packageName }) { _, app ->
                            val isChecked = app.packageName in selectedSet
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isChecked) {
                                            Modifier.alanNeuInset(cornerRadius = 12.dp, accented = true)
                                        } else {
                                            Modifier.alanGlassCard(cornerRadius = 12.dp)
                                        }
                                    )
                                    .clickable {
                                        selectedSet = if (isChecked) selectedSet - app.packageName else selectedSet + app.packageName
                                    }
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .then(
                                                if (isChecked) {
                                                    Modifier.clip(RoundedCornerShape(6.dp)).background(p.emerald)
                                                } else {
                                                    Modifier.alanNeuInset(cornerRadius = 6.dp)
                                                }
                                            )
                                    ) {
                                        if (isChecked) {
                                            Icon(Icons.Outlined.Check, null, tint = Color(0xFF07130E), modifier = Modifier.size(14.dp))
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            color = p.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                        LtrContent {
                                            Text(
                                                text = app.packageName,
                                                color = p.textMuted,
                                                fontSize = 9.5.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .alanNeuInset(cornerRadius = 11.dp)
                                .clickable { onDismiss() }
                        ) {
                            Text("Отмена", color = p.textSecondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(p.emerald)
                                .clickable { onSave(mode, selectedSet) }
                        ) {
                            Text(
                                text = "Сохранить и применить (${selectedSet.size})",
                                color = Color(0xFF07130E),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
