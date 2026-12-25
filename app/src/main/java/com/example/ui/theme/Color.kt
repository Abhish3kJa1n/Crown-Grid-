package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.domain.model.ResolvedTheme

@Immutable
data class CrownGridPalette(
    val resolvedTheme: ResolvedTheme,
    val isDark: Boolean,
    val bg: Color,
    val bgTopGradient: Color,
    val card: Color,
    val cardHigh: Color,
    val stroke: Color,
    val inkBorder: Color,
    val hardShadow: Color,
    val heroFill: Color,
    val onHeroFill: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val crownGold: Color,
    val onCrownGold: Color,
    val crownGoldBright: Color,
    val crownGoldDeep: Color,
    val crownFillTop: Color,
    val crownFillBottom: Color,
    val crownOutline: Color,
    val conflictCoral: Color,
    val conflictBannerBg: Color,
    val conflictBannerText: Color,
    val successEmerald: Color,
    val hintAzure: Color,
    val userXColor: Color,
    val userXShadow: Color,
    val autoXColor: Color,
    val microGlyphColor: Color,
    val boardBorderColor: Color,
    val regionPalette: List<Color>,
)

// Night: Soft Obsidian Editorial (warm deep slate, layered tonal elevation, restful burnished gold)
val NightPalette = CrownGridPalette(
    resolvedTheme = ResolvedTheme.NIGHT,
    isDark = true,
    bg = Color(0xFF12151C),
    bgTopGradient = Color(0xFF181C26),
    card = Color(0xFF1B202B),
    cardHigh = Color(0xFF242A38),
    stroke = Color(0xFF2F3748),
    inkBorder = Color(0xFF394358),
    hardShadow = Color(0xFF0A0C10),
    heroFill = Color(0xFFF0C34B),
    onHeroFill = Color(0xFF16130B),
    textPrimary = Color(0xFFEAE7E0),
    textSecondary = Color(0xFFAEB6C6),
    textMuted = Color(0xFF8C96AA),
    crownGold = Color(0xFFF0C34B),
    onCrownGold = Color(0xFF121418),
    crownGoldBright = Color(0xFFFCE79D),
    crownGoldDeep = Color(0xFFC79621),
    crownFillTop = Color(0xFFFFEEAC),
    crownFillBottom = Color(0xFFEDBA2B),
    crownOutline = Color(0xFF111319),
    conflictCoral = Color(0xFFFF7A7F),
    conflictBannerBg = Color(0xFF36191E),
    conflictBannerText = Color(0xFFFFDADF),
    successEmerald = Color(0xFF56D89D),
    hintAzure = Color(0xFF72B7FA),
    userXColor = Color(0xFFF5F7FA).copy(alpha = 0.92f),
    userXShadow = Color(0xFF0E1117).copy(alpha = 0.35f),
    autoXColor = Color(0xFFF5F7FA).copy(alpha = 0.28f),
    microGlyphColor = Color.White.copy(alpha = 0.42f),
    boardBorderColor = Color(0xFF0D1016),
    regionPalette = listOf(
        Color(0xFF327444), // 0: Emerald Leaf
        Color(0xFF234689), // 1: Midnight Cobalt
        Color(0xFF64324C), // 2: Deep Wine Plum
        Color(0xFF936C14), // 3: Burnished Amber (WCAG AA >= 4.78:1 vs white)
        Color(0xFF8147B8), // 4: Royal Amethyst
        Color(0xFF217F99), // 5: Vivid Petrol Teal
        Color(0xFFC83F74), // 6: Rose Mulberry
        Color(0xFF5E4E14), // 7: Deep Bronze Olive
    ),
)

// Day: Warm Archival Paper (newsprint ivory, crisp white cards, warm-stone hairlines, matte ceramic regions)
val DayPalette = CrownGridPalette(
    resolvedTheme = ResolvedTheme.DAY,
    isDark = false,
    bg = Color(0xFFFAF6EE),
    bgTopGradient = Color(0xFFF3EDE1),
    card = Color(0xFFFFFFFF),
    cardHigh = Color(0xFFF3EEE3),
    stroke = Color(0xFFE1D9C8),
    inkBorder = Color(0xFFD5CCB8),
    hardShadow = Color(0x221F1A12),
    heroFill = Color(0xFFF2C94C),
    onHeroFill = Color(0xFF1B160D),
    textPrimary = Color(0xFF1B1A17),
    textSecondary = Color(0xFF534E44),
    textMuted = Color(0xFF666055),
    crownGold = Color(0xFF8C5A00),
    onCrownGold = Color(0xFFFFFFFF),
    crownGoldBright = Color(0xFF6E4500),
    crownGoldDeep = Color(0xFFB57C0B),
    crownFillTop = Color(0xFFFFE585),
    crownFillBottom = Color(0xFFE5AB12),
    crownOutline = Color(0xFF231D12),
    conflictCoral = Color(0xFFB82A30),
    conflictBannerBg = Color(0xFFFDECEE),
    conflictBannerText = Color(0xFF75191D),
    successEmerald = Color(0xFF0E6C44),
    hintAzure = Color(0xFF17589E),
    userXColor = Color(0xFF1B1A17).copy(alpha = 0.88f),
    userXShadow = Color.White.copy(alpha = 0.45f),
    autoXColor = Color(0xFF1B1A17).copy(alpha = 0.25f),
    microGlyphColor = Color(0xFF1B1A17).copy(alpha = 0.40f),
    boardBorderColor = Color(0xFF26211A),
    regionPalette = listOf(
        Color(0xFFA3DFB7), // 0: Sage Mint
        Color(0xFF789EE8), // 1: Cornflower Blue
        Color(0xFFF2998E), // 2: Terracotta Coral
        Color(0xFFFBE396), // 3: Buttercream Gold
        Color(0xFFCFA5EB), // 4: Lavender Orchid
        Color(0xFF73D2DE), // 5: Bright Sky Cyan
        Color(0xFFE894C0), // 6: Rose Quartz
        Color(0xFFBCCB66), // 7: Olive Chartreuse
    ),
)

fun resolveCrownGridPalette(theme: ResolvedTheme): CrownGridPalette = when (theme) {
    ResolvedTheme.NIGHT -> NightPalette
    ResolvedTheme.DAY -> DayPalette
}
