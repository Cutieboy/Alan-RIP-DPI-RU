package com.alan.ripdpi.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class MtuScanResult(
    val target: String,
    val pathMtu: Int,
    val recommendedTunMtu: Int,
    val methodUsed: String,
    val probeSteps: List<String>,
    val isSuccess: Boolean
)

/**
 * Path MTU Discovery Scanner (Binary Search over 1200..1500 using ICMP Don't-Fragment probes
 * with automatic fallback if the device ROM or carrier blocks ICMP -M do).
 */
object AlanMtuScanner {

    private const val IPV4_ICMP_OVERHEAD = 28 // 20B IPv4 + 8B ICMP header

    private fun runPingProbe(targetIp: String, payloadSize: Int, dontFragment: Boolean, timeoutSec: Int = 2): Pair<Boolean, String> {
        val cmd = if (dontFragment) {
            listOf("/system/bin/ping", "-M", "do", "-c", "1", "-W", timeoutSec.toString(), "-s", payloadSize.toString(), targetIp)
        } else {
            listOf("/system/bin/ping", "-c", "1", "-W", timeoutSec.toString(), "-s", payloadSize.toString(), targetIp)
        }
        var proc: Process? = null
        return try {
            proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val output = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            val finished = proc.waitFor((timeoutSec + 2).toLong(), TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return false to "Timeout"
            }
            val code = proc.exitValue()
            val low = output.lowercase()
            val fragFail = low.contains("message too long") || low.contains("frag needed") || low.contains("mtu=")
            val ok = (code == 0) && !fragFail && (low.contains("1 received") || low.contains("ttl="))
            val timeMs = Regex("""time=([0-9.]+)""").find(output)?.groupValues?.getOrNull(1)
            val detail = when {
                ok && timeMs != null -> "OK (${timeMs}ms)"
                ok -> "OK"
                fragFail -> "Fragmentation Needed"
                low.contains("invalid option") || low.contains("usage:") -> "UNSUPPORTED_FLAG"
                else -> "Dropped / Timeout"
            }
            ok to detail
        } catch (t: Throwable) {
            false to t.javaClass.simpleName
        } finally {
            try { proc?.destroy() } catch (_: Throwable) {}
        }
    }

    suspend fun discoverOptimalMtu(
        rawTarget: String = "1.1.1.1",
        minMtu: Int = 1280,
        maxMtu: Int = 1500,
        stopSignal: AtomicBoolean = AtomicBoolean(false),
        onStep: (stepLog: String, currentBestMtu: Int, progressPct: Int) -> Unit = { _, _, _ -> }
    ): MtuScanResult = withContext(Dispatchers.IO) {
        val cleanTarget = rawTarget.trim().ifBlank { "1.1.1.1" }
        val loBound = minMtu.coerceIn(1200, 1492)
        val hiBound = maxMtu.coerceIn(loBound, 1500)
        val steps = ArrayList<String>()

        fun emit(msg: String, best: Int, pct: Int) {
            steps.add(msg)
            onStep(msg, best, pct)
        }

        emit("[MTU] Поиск оптимального MTU для $cleanTarget (диапазон $loBound..$hiBound)...", 0, 5)

        val targetIp = try {
            if (cleanTarget.count { it == '.' } == 3 && cleanTarget.all { it.isDigit() || it == '.' }) {
                cleanTarget
            } else {
                val dohIp = AlanDohEngine.resolveDomainViaVerifiedDohBlocking(cleanTarget, 1600)
                dohIp.ifBlank { InetAddress.getByName(cleanTarget).hostAddress ?: cleanTarget }
            }
        } catch (_: Throwable) {
            cleanTarget
        }
        if (targetIp != cleanTarget) {
            emit("[MTU] Целевой IP-адрес: $targetIp", 0, 10)
        }

        // Probe baseline with DF flag
        val basePayload = (loBound - IPV4_ICMP_OVERHEAD).coerceAtLeast(1172)
        val (dfBaseOk, dfBaseDetail) = runPingProbe(targetIp, basePayload, dontFragment = true, timeoutSec = 2)
        if (stopSignal.get()) {
            return@withContext MtuScanResult(targetIp, 0, 0, "STOPPED", steps, false)
        }

        var useDf = true
        var methodLabel = "ICMP DF Binary Search"

        if (!dfBaseOk) {
            emit("[MTU] Базовая проверка DF ($loBound) не прошла: $dfBaseDetail. Проверяем альтернативный режим...", 0, 18)
            val (plainOk, plainDetail) = runPingProbe(targetIp, basePayload, dontFragment = false, timeoutSec = 2)
            if (plainOk) {
                useDf = false
                methodLabel = "ICMP Payload Sweep"
                emit("[MTU] Обычный ping ответил ($plainDetail). Продолжаем поиск без флага DF.", loBound, 24)
            } else {
                // Carrier blocks ICMP completely -> measure TCP reachability & advise safe mobile TUN MTU
                val tcpOk = try {
                    val s = CleanIpScannerEngine.createProtectedRawSocket()
                    s.connect(InetSocketAddress(targetIp, 443), 1800)
                    s.close()
                    true
                } catch (_: Throwable) {
                    false
                }
                val safeFallback = if (tcpOk) 1420 else 1380
                emit("[MTU] Оператор блокирует ICMP (TCP:443=${if (tcpOk) "OK" else "FAIL"}). Безопасное рекомендуемое значение: $safeFallback", safeFallback, 100)
                return@withContext MtuScanResult(
                    target = targetIp,
                    pathMtu = safeFallback,
                    recommendedTunMtu = safeFallback,
                    methodUsed = "TCP-Safe Fallback (ICMP Blocked)",
                    probeSteps = steps,
                    isSuccess = tcpOk
                )
            }
        } else {
            emit("[MTU] Базовое значение $loBound подтверждено ($dfBaseDetail).", loBound, 20)
        }

        var lo = loBound
        var hi = hiBound
        var best = loBound
        var iter = 0
        val maxIter = 10

        while (lo <= hi && iter < maxIter && !stopSignal.get()) {
            iter++
            val mid = (lo + hi) / 2
            val payload = (mid - IPV4_ICMP_OVERHEAD).coerceAtLeast(1000)
            val (ok, detail) = runPingProbe(targetIp, payload, dontFragment = useDf, timeoutSec = 2)
            val pct = (20 + (iter * 75) / maxIter).coerceIn(25, 95)
            if (ok) {
                best = mid
                emit("[MTU] $mid (payload=$payload) -> ✓ $detail", best, pct)
                lo = mid + 1
            } else {
                emit("[MTU] $mid (payload=$payload) -> ✕ $detail", best, pct)
                hi = mid - 1
            }
        }

        // Recommended TUN MTU leaves ~20-40B headroom for tunnel/IPv4/NAT overhead (clamped 1280..1500)
        val recTun = if (best >= 1460) (best - 20).coerceIn(1280, 1500) else best.coerceIn(1280, 1500)
        emit("[MTU] Поиск завершён: Path MTU=$best • рекомендуемый MTU TUN=$recTun", best, 100)

        MtuScanResult(
            target = targetIp,
            pathMtu = best,
            recommendedTunMtu = recTun,
            methodUsed = methodLabel,
            probeSteps = steps,
            isSuccess = best >= 1200
        )
    }
}
