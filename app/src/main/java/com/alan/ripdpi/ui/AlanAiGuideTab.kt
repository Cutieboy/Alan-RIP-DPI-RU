package com.alan.ripdpi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alan.ripdpi.core.AlanDohEngine
import com.alan.ripdpi.model.APP_VERSION
import java.util.Locale

private data class GuideMessage(
    val isUser: Boolean,
    val title: String,
    val body: String
)

private data class KnowledgeEntry(
    val id: String,
    val title: String,
    val keywords: List<String>,
    val answer: String
)

private object AlanOfflineGuideEngine {
    val quickTopics = listOf(
        "DIAGNOSE" to "تحلیل وضعیت فعلی من",
        "MODES" to "VPN در برابر تونل DNS",
        "REALITY" to "اتصال REALITY و ضد-DPI",
        "IP_SCAN" to "اسکنر IP و IPv6",
        "DNS_SCAN" to "اسکنر DNS و گواهی",
        "MTU" to "اسکنر MTU",
        "FINALMASK" to "فرگمنت FinalMask",
        "SUBS_ENT" to "اشتراک‌ها و L2TP/IKEv2"
    )

    private val entries = listOf(
        KnowledgeEntry(
            id = "MODES",
            title = "حالت‌های صفحه اصلی (VPN / تونل DNS دایرکت / Proxy)",
            keywords = listOf("vpn", "dns", "proxy", "پروکسی", "تونل", "دایرکت", "صفحه اصلی", "خانه", "حالت", "مود"),
            answer = """در صفحه اصلی ۲ حالت عملیاتی وجود دارد:
1. وی‌پی‌ان (VPN): اتصال از طریق سرورهای Xray یا پروتکل‌های L2TP/IKEv2/AnyConnect. در نوار پایین خانه می‌توانید بین «DNS استاندارد» و «زنجیره DNS+DPI» جابه‌جا شوید.
2. تونل DNS دایرکت: بدون نیاز به سرور VPN و بدون ADB، ترافیک DNS روی DoH/DoT/TCP/UDP منتقل می‌شود. با لمس کارت «متد دایرکت» می‌توانید زنجیره ضد-DPI بدون سرور (VEC/FinalMask) را روی ترافیک TCP فعال کنید.
3. حالت پروکسی محلی (Proxy-Only): به بخش «تنظیمات» منتقل شده و سراسری است؛ با فعال کردن آن هر دو حالت VPN و تونل DNS بدون ساخت TUN فقط پورت محلی SOCKS5/HTTP باز می‌کنند."""
        ),
        KnowledgeEntry(
            id = "REALITY",
            title = "عبور REALITY روی دامنه فیلتر و آزمایشگاه متد",
            keywords = listOf("reality", "ریالیتی", "متد", "dpi", "vec", "آزمایشگاه", "وصل نمیشه", "کانکت", "فیلتر", "handshake"),
            answer = """نکات کلیدی برای اتصال پایدار REALITY و کانفیگ‌های فیلترشده:
1. در نسخه v2.8.0 تقطیع هدفمند PQ-SNI برای ClientHelloهای بزرگ ۱۸۰۰ بایتی (Xray-core جدید) فعال شده است تا فقط تا انتهای فیلد SNI تقطیع شود و Handshake تایم‌اوت نخورد.
2. در تب «متدها» می‌توانید اسکوپ اسکن را روی «تکی»، «اشتراک» (پویش کامل یک ساب)، «چندتایی» یا «کل مخزن» بگذارید.
3. سوییچ «زنجیره DNS+DPI» در آزمایشگاه متد اجازه می‌دهد Xray خالص را از داخل فورواردر DNS تاییدشده + متد ضد-DPI تست کنید.
4. اگر سروری فقط با فرگمنت دقیق باز می‌شود، از موتور FinalMask در تب Xray استفاده کنید."""
        ),
        KnowledgeEntry(
            id = "IP_SCAN",
            title = "اسکنر ۳-مرحله‌ای IP، IPv6 و شافل CIDR",
            keywords = listOf("ip", "ipv6", "cidr", "اسکنر", "آیپی", "ایپی", "کلادفلر", "آروان", "اکامای", "akamai", "shuffle", "شافل", "سرعت"),
            answer = """اسکنر IP در تب «IP / DNS» دارای ۳ مرحله پشت‌سرهم است:
1. کشف TCP + TLS با پشتیبانی کامل IPv4، IPv6 و بازه پورت آزاد (بدون محدودیت ۱۲ پورت).
2. اعتبارسنجی لبه (تطبیق گواهی/SNI، Colo و WebSocket) با موتور سازگاری خودکار برای کلادفلر، اکامای، فستلی، آروان و دیتاسنترهای ایرانی.
3. تست دیتافلو (دانلود/آپلود واقعی) با سقف حجم دلخواه (KB) مستقیم یا از طریق کانفیگ شما.
نکته: تمام IPهای استخراج‌شده از CIDRها قبل از هر بار اسکن به‌صورت کامل Shuffle می‌شوند تا در هر اسکن IPهای تازه بررسی شوند. از نوار اکسپورت می‌توانید خروجی کپی خط‌به‌خط، کاما، TXT یا CSV بگیرید."""
        ),
        KnowledgeEntry(
            id = "DNS_SCAN",
            title = "اسکنر چندپروتکلی DNS (تطبیق گواهی، HTTP 200، پورت و اکسپورت)",
            keywords = listOf("doh", "dot", "tcp", "udp", "گواهی", "cert", "sni", "200", "پورت", "853", "443", "53", "اکسپورت", "خروجی", "نشت"),
            answer = """در زیرتب «اسکنر DNS» هر ۴ پروتکل DoH، DoT، TCP و UDP روی IPv4/IPv6 پشتیبانی می‌شوند:
1. گزینه «تطبیق گواهی TLS با SNI و تایید HTTP 200» به‌صورت پیش‌فرض روشن است تا سرورهای فیک یا ریدایرکتی حذف شوند.
2. انتخابگر پورت (خودکار / 443 / 853 / 53) هم لیست تست و هم فرمت تبدیل IPهای خام ورودی (دستی یا فایل TXT) را تنظیم می‌کند.
3. هر سرور در ۳ لایه تست می‌شود: ریزالو واقعی، عدم مسمومیت (NoLeak) و مینی‌تست دیتافلو (Flow).
4. از دکمه‌های «کپی سالم‌ها»، «کپی همه» و «خروجی TXT» می‌توانید کل نتایج اسکن DNS را ذخیره کنید."""
        ),
        KnowledgeEntry(
            id = "MTU",
            title = "اسکنر هوشمند MTU شبکه",
            keywords = listOf("mtu", "ام تی یو", "بسته", "پکت", "فراگمنت", "tun", "تایم اوت", "پینگ بالا"),
            answer = """زیرتب «MTU» در بخش «IP / DNS» بیشترین اندازه بسته بدون تکه‌تکه شدن مسیر اپراتور شما را با جستجوی دودویی (بین 1280 تا 1500) کشف می‌کند:
1. برای دقت بیشتر، اسکن MTU را در حالت قطع بودن VPN (اینترنت مستقیم) اجرا کنید.
2. پس از اتمام، با دکمه «اعمال روی تونل» مقدار پیشنهادی مستقیماً روی TUN MTU ذخیره می‌شود.
3. تنظیم صحیح MTU از قطعی‌های ناگهانی، لود نشدن تصاویر و افزایش پینگ در شبکه‌های موبایل جلوگیری می‌کند."""
        ),
        KnowledgeEntry(
            id = "FINALMASK",
            title = "موتور فرگمنت FinalMask (JSON)",
            keywords = listOf("finalmask", "فینال", "فراگمنت", "fragment", "json", "xray", "ایکس ری", "تقطیع"),
            answer = """موتور FinalMask در تب «Xray» قرار دارد و قالب استاندارد JSON را روی اتصال اصلی (بدون ری‌استارت) اجرا می‌کند:
- پارامترهای پشتیبانی‌شده: packets (مانند tlshello یا بازه)، length/lengths، delay/delays و maxSplit.
- سه پریست آماده در تب Xray قرار داده شده تا بدون نیاز به نوشتن دستی JSON بتوانید آن را تست کنید.
- در اسکنر IP نیز گزینه FinalMask به‌صورت پیش‌فرض خاموش است تا IPهای خالص شناسایی شوند، اما در تنظیمات پیشرفته اسکن قابل فعال‌سازی است."""
        ),
        KnowledgeEntry(
            id = "SUBS_ENT",
            title = "مدیریت اشتراک‌ها، تفکیک ساب و پروتکل‌های L2TP / IKEv2 / AnyConnect",
            keywords = listOf("ساب", "اشتراک", "sub", "subscription", "l2tp", "ikev2", "anyconnect", "سیسکو", "دستی", "ویرایش", "vless", "کانفیگ"),
            answer = """1. تفکیک اشتراک‌ها: در صفحه «کانفیگ»، «خانه» (انتخابگر سرور) و «آزمایشگاه متد» می‌توانید یک اشتراک خاص را فیلتر کرده و روی همان ساب به‌تنهایی پینگ بگیرید، متد اسکن کنید یا به بهترین کانفیگ آن متصل شوید.
2. پروتکل‌های سازمانی (L2TP / IKEv2 / AnyConnect): توسط هسته کاستوم بومی مدیریت می‌شوند و در فرم ساخت/ویرایش دستی با فرمت دقیق خود ذخیره می‌شوند (دیگر به VLESS تغییر نمی‌کنند).
3. تفکیک برنامه‌ها (Per-App Proxy): از کپی/پیست مستقیم لیست فرمت v2rayNG (شامل خط اول true/false) پشتیبانی می‌کند."""
        ),
        KnowledgeEntry(
            id = "BATTERY_TILE",
            title = "مصرف باتری (WarmPool)، تایل سریع نوار وضعیت و منو",
            keywords = listOf("باتری", "battery", "warm", "تایل", "tile", "نوار وضعیت", "همبرگری", "منو", "شناور", "درگ"),
            answer = """1. آمادگی اتصال (WarmPool): در تب Xray سه حالت «خودکار»، «سریع» و «خاموش» دارد؛ در حالت خودکار با خاموش شدن صفحه گوشی سوکت‌های بیکار فوراً آزاد می‌شوند تا مصرف باتری حداقل باشد.
2. تایل سریع نوار وضعیت: از بخش ویرایش کاشی‌های بالای نوار اعلان اندروید، تایل «Alan-RIP-Dpi» را اضافه کنید تا بدون باز کردن برنامه وصل یا قطع شوید.
3. منوی همبرگری / شناور: در جایگاه بالا-راست به‌صورت پنل کشویی همبرگری باز می‌شود و با کشیدن (Drag) دکمه منو به داخل صفحه به نوار شیشه‌ای شناور تبدیل می‌شود."""
        )
    )

    fun buildLiveDiagnosis(
        telemetry: TelemetrySnapshot,
        settings: EngineSettings,
        profiles: List<ProfileItem>,
        dohScanState: DohScanUiState,
        scannerPrefs: ScannerPrefs
    ): String {
        val isDnsMode = settings.tunnelMode.equals("DOH_VEIL", ignoreCase = true)
        val activeDnsProto = AlanDohEngine.detectProtocolTag(settings.activeDohUrl.ifBlank { dohScanState.activeDohUrl })
        val sb = StringBuilder()
        sb.appendLine("گزارش زنده وضعیت برنامه (v$APP_VERSION):")
        sb.appendLine("• وضعیت اتصال: ${if (telemetry.isConnected) "متصل (${telemetry.pingMs}ms)" else if (telemetry.isConnecting) "در حال اتصال" else "قطع"}")
        sb.appendLine("• حالت فعال: ${if (isDnsMode) "تونل DNS دایرکت ($activeDnsProto)" else "وی‌پی‌ان (VPN)"} | خروجی: ${if (settings.proxyOnlyMode) "Proxy-Only (بدون TUN)" else "TUN کامل"}")
        sb.appendLine("• تعداد کانفیگ‌ها: ${profiles.size} | TUN MTU: ${settings.tunMtu}")
        sb.appendLine("• متد ضد-DPI شخصی: ${if (settings.applyDpiOnUserAuto) "فعال" else "خاموش"} | FinalMask: ${if (settings.finalmaskEnabled) "فعال" else "خاموش"}")
        sb.appendLine("• زنجیره Xray+DNS: ${if (settings.xrayDnsChainMode) "فعال" else "استاندارد"} | ضد-DPI دایرکت: ${if (scannerPrefs.dnsChainAntiDpi) "فعال" else "خاموش"}")
        sb.appendLine()
        sb.appendLine("پیشنهادهای هوشمند برای شما:")
        if (!isDnsMode && profiles.isEmpty()) {
            sb.appendLine("1. هیچ کانفیگی در مخزن ندارید؛ از تب «کانفیگ» لینک یا اشتراک اضافه کنید یا در خانه به «تونل DNS دایرکت» سوییچ کنید.")
        }
        if (settings.proxyOnlyMode) {
            sb.appendLine("• توجه: «حالت Proxy-Only» در تنظیمات روشن است؛ برای تونل کردن کل گوشی، آن را از تب تنظیمات خاموش کنید.")
        }
        if (isDnsMode && !scannerPrefs.dnsChainAntiDpi) {
            sb.appendLine("• در حالت تونل DNS دایرکت، اگر سایت‌های فیلتر باز نشدند، کارت «متد دایرکت» در صفحه خانه را لمس کنید تا زنجیره ضد-DPI بدون سرور فعال شود.")
        }
        if (settings.tunMtu > 1460) {
            sb.appendLine("• مقدار MTU (${settings.tunMtu}) روی اینترنت موبایل کمی بالاست؛ از تب «IP / DNS -> MTU» مقدار بهینه خط خود را پیدا و اعمال کنید.")
        }
        if (!telemetry.isConnected && !isDnsMode && profiles.isNotEmpty()) {
            sb.appendLine("• اگر کانفیگ شما (به‌ویژه REALITY) مستقیم وصل نشد، در تب «کانفیگ» روی دکمه «آزمایشگاه متد» در نوار ساب بزنید تا بهترین متد ضد-DPI روی خط شما پیدا شود.")
        }
        return sb.toString().trim()
    }

    fun answerQuery(
        query: String,
        telemetry: TelemetrySnapshot,
        settings: EngineSettings,
        profiles: List<ProfileItem>,
        dohScanState: DohScanUiState,
        scannerPrefs: ScannerPrefs
    ): Pair<String, String> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty() || q.contains("وضعیت") || q.contains("تحلیل") || q.contains("مشکل") || q.contains("diagnos")) {
            return "تحلیل زنده تنظیمات و اتصال" to buildLiveDiagnosis(telemetry, settings, profiles, dohScanState, scannerPrefs)
        }
        val byId = entries.firstOrNull { it.id.equals(query.trim(), ignoreCase = true) }
        if (byId != null) return byId.title to byId.answer

        val scored = entries.map { entry ->
            var score = 0
            for (kw in entry.keywords) {
                if (q.contains(kw.lowercase(Locale.ROOT))) score += if (kw.length >= 4) 3 else 2
            }
            entry to score
        }.sortedByDescending { it.second }

        val best = scored.firstOrNull()
        return if (best != null && best.second > 0) {
            best.first.title to best.first.answer
        } else {
            "راهنمای سریع Alan-RIP-Dpi" to """سوالتان را کمی دقیق‌تر بپرسید یا یکی از موضوعات آماده بالا را لمس کنید.
موضوعاتی که می‌توانم دقیق توضیح دهم:
• تفاوت VPN، تونل DNS دایرکت و حالت Proxy-Only
• اتصال REALITY روی دامنه‌های فیلتر و آزمایشگاه متد
• اسکنر IP / IPv6 و شافل CIDRها
• اسکنر DNS (DoH/DoT/TCP/UDP)، تطبیق گواهی، پورت و اکسپورت
• اسکنر MTU، فرگمنت FinalMask، اشتراک‌ها و L2TP/IKEv2/AnyConnect
• تحلیل زنده تنظیمات فعلی شما"""
        }
    }
}

@Composable
fun AlanAiGuideTabScreen(
    telemetry: TelemetrySnapshot,
    settings: EngineSettings,
    profiles: List<ProfileItem>,
    dohScanState: DohScanUiState,
    scannerPrefs: ScannerPrefs
) {
    val p = LocalAlanPalette.current
    var inputQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = remember {
        mutableStateListOf(
            GuideMessage(
                isUser = false,
                title = "دستیار هوشمند آفلاین Alan-RIP-Dpi",
                body = "هر سوالی درباره بخش‌های برنامه، اسکنر IP/DNS/MTU، متدهای ضد-DPI، FinalMask، REALITY یا عیب‌یابی اتصال دارید بپرسید یا یکی از دکمه‌های آماده زیر را لمس کنید. این راهنما ۱۰۰٪ آفلاین کار می‌کند."
            )
        )
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun submit(userDisplay: String, lookupKey: String) {
        if (userDisplay.isBlank()) return
        messages.add(GuideMessage(isUser = true, title = "شما", body = userDisplay))
        val (title, ans) = AlanOfflineGuideEngine.answerQuery(
            query = lookupKey,
            telemetry = telemetry,
            settings = settings,
            profiles = profiles,
            dohScanState = dohScanState,
            scannerPrefs = scannerPrefs
        )
        messages.add(GuideMessage(isUser = false, title = title, body = ans))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // Header Card
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .alanLiquidGlass(cornerRadius = 16.dp)
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .alanNeuInset(cornerRadius = 10.dp, accented = true)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = p.accentGold, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        text = "راهنمای هوشمند داخلی (آفلاین)",
                        color = p.textPrimary,
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "معرفی بخش‌ها و تحلیل زنده وضعیت اتصال شما",
                        color = p.textMuted,
                        fontFamily = VazirmatnFontFamily,
                        fontSize = 9.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .alanGlassCard(cornerRadius = 10.dp)
                    .clickable {
                        if (messages.size > 1) {
                            val first = messages.first()
                            messages.clear()
                            messages.add(first)
                        }
                    }
            ) {
                Icon(Icons.Outlined.DeleteOutline, "پاکسازی گفتگو", tint = p.textSecondary, modifier = Modifier.size(17.dp))
            }
        }

        // Quick Topic Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            AlanOfflineGuideEngine.quickTopics.forEach { (id, label) ->
                val isDiag = id == "DIAGNOSE"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(31.dp)
                        .then(
                            if (isDiag) Modifier.alanLiquidGlass(highlighted = true, cornerRadius = 10.dp, accentBorderColor = p.emerald)
                            else Modifier.alanGlassCard(cornerRadius = 10.dp)
                        )
                        .clickable { submit(label, id) }
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isDiag) p.emerald else p.accentGold,
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.2.sp
                    )
                }
            }
        }

        // Conversation Stream
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            itemsIndexed(messages) { _, msg ->
                val bubbleColor = if (msg.isUser) p.accentGold.copy(alpha = 0.14f) else Color.Transparent
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (msg.isUser) {
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bubbleColor)
                                    .border(0.9.dp, p.accentGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            } else {
                                Modifier.alanGlassCard(cornerRadius = 14.dp)
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = msg.title,
                        color = if (msg.isUser) p.accentGold else p.emerald,
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.2.sp
                    )
                    Text(
                        text = msg.body,
                        color = p.textPrimary,
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.5.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }

        // Question Input Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            AlanSheetTextField(
                label = "سوال خود را بپرسید (مثلاً: REALITY، MTU، DNS، L2TP)...",
                value = inputQuery,
                onValueChange = { inputQuery = it },
                ltr = false,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.accentGold)
                    .clickable {
                        val q = inputQuery.trim()
                        if (q.isNotEmpty()) {
                            inputQuery = ""
                            submit(q, q)
                        }
                    }
            ) {
                Icon(Icons.Outlined.ArrowUpward, "ارسال", tint = p.onAccent, modifier = Modifier.size(20.dp))
            }
        }
    }
}
