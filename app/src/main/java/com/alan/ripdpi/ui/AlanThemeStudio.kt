package com.alan.ripdpi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AlanFloatingThemeOverlay(
    visible: Boolean,
    settings: EngineSettings,
    onDismiss: () -> Unit,
    onPatchSettings: (Map<String, Any>) -> Unit
) {
    val p = LocalAlanPalette.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(170)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (settings.darkTheme) 0.42f else 0.24f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetY = { it / 4 }
                ) + scaleIn(tween(190), initialScale = 0.93f) + fadeIn(tween(160)),
                exit = slideOutVertically(tween(150), targetOffsetY = { it / 5 }) +
                    scaleOut(tween(140), targetScale = 0.95f) + fadeOut(tween(130)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consume touches on floating pods */ }
                ) {
                    // FLOATING POD 1: Header + Light/Dark Switch + Glass Style Level
                    FloatingThemePodCard(p = p) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.accentSoftBg)
                                        .border(1.dp, p.accentGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                ) {
                                    Icon(Icons.Outlined.Palette, null, tint = p.accentGold, modifier = Modifier.size(17.dp))
                                }
                                Column {
                                    Text(
                                        text = "استودیوی زنده تم",
                                        color = p.textPrimary,
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "تغییرات همان لحظه روی برنامه اعمال می‌شود",
                                        color = p.textMuted,
                                        fontFamily = VazirmatnFontFamily,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .alanNeuInset(cornerRadius = 10.dp)
                                        .clickable {
                                            onPatchSettings(
                                                mapOf(
                                                    "darkTheme" to true,
                                                    "themePreset" to "GOLD_OBSIDIAN",
                                                    "customAccentHex" to "",
                                                    "glassStyleLevel" to 1
                                                )
                                            )
                                        }
                                ) {
                                    Icon(Icons.Outlined.RestartAlt, null, tint = p.textSecondary, modifier = Modifier.size(16.dp))
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .alanNeuInset(cornerRadius = 10.dp, accented = true)
                                        .clickable { onDismiss() }
                                ) {
                                    Icon(Icons.Outlined.Close, null, tint = p.accentGold, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Spacer(Modifier.height(9.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            // Dark/Light Mode Pill
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .alanNeuInset(cornerRadius = 12.dp)
                                    .padding(3.dp)
                            ) {
                                ModeMiniChip(
                                    label = "تاریک",
                                    icon = Icons.Outlined.DarkMode,
                                    selected = settings.darkTheme,
                                    p = p,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onPatchSettings(mapOf("darkTheme" to true)) }
                                )
                                ModeMiniChip(
                                    label = "روشن",
                                    icon = Icons.Outlined.LightMode,
                                    selected = !settings.darkTheme,
                                    p = p,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onPatchSettings(mapOf("darkTheme" to false)) }
                                )
                            }

                            // Surface / Glass Style Pills
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .alanNeuInset(cornerRadius = 12.dp)
                                    .padding(3.dp)
                            ) {
                                listOf(0 to "مات", 1 to "متعادل", 2 to "شیشه‌ای").forEach { (lvl, lbl) ->
                                    val sel = settings.glassStyleLevel == lvl
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (sel) p.accentGold else Color.Transparent)
                                            .clickable { onPatchSettings(mapOf("glassStyleLevel" to lvl)) }
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = if (sel) p.onAccent else p.textSecondary,
                                            fontFamily = VazirmatnFontFamily,
                                            fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontSize = 9.8.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // FLOATING POD 2: 6 Curated Color Theme Presets (2x3 Grid)
                    FloatingThemePodCard(p = p) {
                        Text(
                            text = "پالت رنگی تم (۶ تم اختصاصی)",
                            color = p.textSecondary,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        val rows = remember { AlanThemeRegistry.PRESETS.chunked(3) }
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            rows.forEach { rowPresets ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowPresets.forEach { preset ->
                                        val isActive = settings.themePreset.equals(preset.id, ignoreCase = true)
                                        val previewSurface = if (settings.darkTheme) preset.previewBgDark else preset.previewBgLight
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (isActive) p.accentSoftBg else p.subtleBg.copy(alpha = 0.72f)
                                                )
                                                .border(
                                                    width = if (isActive) 1.5.dp else 1.dp,
                                                    color = if (isActive) p.accentGold else p.cardBorder.copy(alpha = 0.7f),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable {
                                                    onPatchSettings(
                                                        mapOf(
                                                            "themePreset" to preset.id,
                                                            "customAccentHex" to ""
                                                        )
                                                    )
                                                }
                                                .padding(vertical = 8.dp, horizontal = 6.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(previewSurface, preset.previewAccent)
                                                        )
                                                    )
                                                    .border(1.4.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                            ) {
                                                if (isActive) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = preset.titleFa,
                                                color = if (isActive) p.accentGold else p.textPrimary,
                                                fontFamily = VazirmatnFontFamily,
                                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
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

                    // FLOATING POD 3: Custom Accent Color Orbs (Mix & Match on Any Theme)
                    FloatingThemePodCard(p = p) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "رنگ تاکیدی دلخواه (Accent)",
                                color = p.textSecondary,
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = if (settings.customAccentHex.isBlank()) "خودکار تم" else settings.customAccentHex,
                                color = p.accentGold,
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AlanThemeRegistry.ACCENT_SWATCHES.forEach { (hex, swatchColor) ->
                                val isAuto = hex.isEmpty()
                                val selected = if (isAuto) {
                                    settings.customAccentHex.isBlank()
                                } else {
                                    settings.customAccentHex.equals(hex, ignoreCase = true)
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isAuto) {
                                                Brush.sweepGradient(
                                                    listOf(Color(0xFFF5C451), Color(0xFF10B981), Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFFFB7185), Color(0xFFF5C451))
                                                )
                                            } else {
                                                Brush.linearGradient(listOf(swatchColor, swatchColor.copy(alpha = 0.78f)))
                                            }
                                        )
                                        .border(
                                            width = if (selected) 2.4.dp else 1.dp,
                                            color = if (selected) p.textPrimary else Color.White.copy(alpha = 0.28f),
                                            shape = CircleShape
                                        )
                                        .clickable { onPatchSettings(mapOf("customAccentHex" to hex)) }
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = if (isAuto) Icons.Outlined.AutoAwesome else Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (hex == "#E2E8F0" || hex == "#F5C451") Color(0xFF0F172A) else Color.White,
                                            modifier = Modifier.size(15.dp)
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
private fun FloatingThemePodCard(
    p: AlanPalette,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 18.dp, shape = shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        p.surfaceBg.copy(alpha = if (p.isDark) 0.96f else 0.97f),
                        p.cardBg.copy(alpha = if (p.isDark) 0.94f else 0.96f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = p.accentGold.copy(alpha = if (p.isDark) 0.34f else 0.38f),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        content()
    }
}

@Composable
private fun ModeMiniChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    p: AlanPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) p.accentGold else Color.Transparent)
            .clickable { onClick() }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) p.onAccent else p.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = if (selected) p.onAccent else p.textSecondary,
            fontFamily = VazirmatnFontFamily,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 10.sp
        )
    }
}
