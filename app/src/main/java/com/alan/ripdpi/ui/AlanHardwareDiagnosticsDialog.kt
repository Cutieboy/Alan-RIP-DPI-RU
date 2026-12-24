package com.alan.ripdpi.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.alan.ripdpi.core.AlanCarrierMemory
import com.alan.ripdpi.core.HardwareHealthSnapshot
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun AlanHardwareDiagnosticsDialog(
    health: HardwareHealthSnapshot,
    isConnected: Boolean,
    tunnelMode: String,
    onRefresh: () -> Unit,
    onRunMemoryAuditNow: () -> Unit,
    onResetPeaks: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalAlanPalette.current

    LaunchedEffect(Unit) {
        while (true) {
            onRefresh()
            delay(3000L)
        }
    }

    val cpuHealthy = if (isConnected) health.cpuUsagePercent <= 10f else health.cpuUsagePercent <= 3f
    val heapRatio = (health.javaHeapUsedMb / health.javaHeapMaxMb.coerceAtLeast(1f))
    val heapHealthy = heapRatio < 0.65f
    val rssHealthy = health.totalRssMb <= 210f
    val fdHealthy = health.openFds in 0..240
    val threadHealthy = health.activeThreads <= 75

    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .alanLiquidGlass(highlighted = true, cornerRadius = 26.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Outlined.Memory, null, tint = p.accentGold, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Диагностика устройства и обучение сети", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            LtrContent {
                                Text(
                                    text = "Режим: $tunnelMode • ${if (isConnected) "АКТИВЕН" else "ОЖИДАНИЕ"} • ART Native",
                                    color = p.textMuted,
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }
                    AlanNeuIconButton(Icons.Outlined.Close, p.textSecondary, 32.dp, onClick = onDismiss)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HwMetricCard(
                        title = "Загрузка процессора",
                        value = String.format(Locale.US, "%.1f%%", health.cpuUsagePercent),
                        sub = if (isConnected) "Норма: <10%" else "В простое: <3%",
                        healthy = cpuHealthy,
                        modifier = Modifier.weight(1f)
                    )
                    HwMetricCard(
                        title = "Куча Java",
                        value = String.format(Locale.US, "%.1f MB", health.javaHeapUsedMb),
                        sub = String.format(Locale.US, "Пик: %.1f / %.0f МБ", health.peakHeapMb, health.javaHeapMaxMb),
                        healthy = heapHealthy,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HwMetricCard(
                        title = "Общий объём памяти процесса (RSS)",
                        value = String.format(Locale.US, "%.1f MB", health.totalRssMb),
                        sub = String.format(Locale.US, "Нативная память: %.1f • пик: %.0f", health.nativeHeapMb, health.peakRssMb),
                        healthy = rssHealthy,
                        modifier = Modifier.weight(1f)
                    )
                    HwMetricCard(
                        title = "Дескрипторы файлов",
                        value = if (health.openFds >= 0) "${health.openFds}" else "N/A",
                        sub = "Пик: ${health.peakFds} • активных сессий: ${health.activeBridgeSessions}",
                        healthy = fdHealthy,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HwMetricCard(
                        title = "Активные потоки",
                        value = "${health.activeThreads}",
                        sub = "Пик: ${health.peakThreads} (норма <75)",
                        healthy = threadHealthy,
                        modifier = Modifier.weight(1f)
                    )
                    HwMetricCard(
                        title = "Батарея и температура",
                        value = if (health.batteryLevelPct >= 0) "${health.batteryLevelPct}% • ${String.format(Locale.US, "%.1f°C", health.batteryTempC)}" else "—",
                        sub = String.format(Locale.US, "Ток: %.0f мА %s", health.batteryCurrentMa, if (health.isCharging) "(зарядка)" else ""),
                        healthy = health.batteryTempC < 41f,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Carrier Auto-Learning Cache Card
                val carrierInfo = health.carrierSummary
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alanNeuInset(cornerRadius = 15.dp, accented = true)
                        .padding(11.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = p.accentGold, modifier = Modifier.size(16.dp))
                            Text("Автоматическое обучение параметрам оператора", color = p.accentGold, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                        }
                        Text(
                            text = AlanCarrierMemory.carrierPersianLabel(carrierInfo.currentCarrier) + if (carrierInfo.carrierDebugTag.isNotBlank()) " [${carrierInfo.carrierDebugTag}]" else "",
                            color = p.emerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        )
                    }
                    if (carrierInfo.topVectors.isNotEmpty()) {
                        LtrContent {
                            Text(
                                text = "Top: " + carrierInfo.topVectors.joinToString("  |  "),
                                color = p.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            )
                        }
                        if (carrierInfo.bestCleanIp.isNotBlank()) {
                            LtrContent {
                                Text(
                                    text = "Best IP: ${carrierInfo.bestCleanIp}",
                                    color = p.emerald,
                                    fontSize = 9.8.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "После первого успешного подключения к этому оператору лучший метод и IP сохраняются в кэше для ускорения следующего соединения.",
                            color = p.textMuted,
                            fontSize = 9.8.sp
                        )
                    }
                }

                // Lightweight Cache Hygiene Card (No manual System.gc!)
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alanGlassCard(cornerRadius = 14.dp)
                        .padding(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Shield, null, tint = p.emerald, modifier = Modifier.size(15.dp))
                        Text("Состояние памяти (ART Native, без принудительной сборки мусора)", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 10.8.sp)
                    }
                    Text(
                        text = health.lastHealSummary,
                        color = p.textSecondary,
                        fontSize = 9.6.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(38.dp)
                            .alanInteractiveLiquidGlass(highlighted = true, cornerRadius = 12.dp, accentBorderColor = p.emerald) { onRunMemoryAuditNow() }
                    ) {
                        Text("Очистить кэш и сокеты", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(38.dp)
                            .alanGlassCard(cornerRadius = 12.dp)
                            .alanSpringClickable { onResetPeaks() }
                    ) {
                        Text("Сбросить пиковые значения", color = p.accentGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.8f)
                            .height(38.dp)
                            .alanNeuInset(cornerRadius = 12.dp)
                            .alanSpringClickable { onRefresh() }
                    ) {
                        Text("Обновить", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HwMetricCard(
    title: String,
    value: String,
    sub: String,
    healthy: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalAlanPalette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .alanNeuInset(cornerRadius = 13.dp, accented = !healthy)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(title, color = p.textMuted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
        LtrContent {
            Text(
                text = value,
                color = if (healthy) p.emerald else p.danger,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp,
                maxLines = 1
            )
        }
        LtrContent {
            Text(sub, color = p.textSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
