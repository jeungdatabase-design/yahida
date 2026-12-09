package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand Core Palette — Obsidian Sapphire & Warm Metallic Gold
val Navy950 = Color(0xFF070E1A)
val Navy900 = Color(0xFF0C1729)
val Navy850 = Color(0xFF111F36)
val Navy800 = Color(0xFF162844)
val Navy750 = Color(0xFF1B3357)
val Navy700 = Color(0xFF234576)

val Gold300 = Color(0xFFF0DFB6)
val Gold400 = Color(0xFFE2C88E)
val Gold500 = Color(0xFFCDA967)
val Gold600 = Color(0xFFB38E4C)
val Gold800 = Color(0xFF83632C)
val GoldSoftLight = Color(0xFFF6EFE0)
val GoldSoftDark = Color(0xFF2B2416)

val SlateBgLight = Color(0xFFF3F5F9)
val SlateSurface2Light = Color(0xFFF7F9FC)
val SlateInkLight = Color(0xFF121F36)
val SlateTextLight = Color(0xFF26354D)
val SlateMutedLight = Color(0xFF637288)
val SlateLineLight = Color(0xFFDFE5EF)

val SlateInkDark = Color(0xFFF4F7FC)
val SlateTextDark = Color(0xFFD6DFEC)
val SlateMutedDark = Color(0xFFA7B5C9)
val SlateLineDark = Color(0xFF233754)

val EmeraldLight = Color(0xFF127C65)
val EmeraldDark = Color(0xFF3CD1AE)

val CrimsonLight = Color(0xFFC0392B)
val CrimsonDark = Color(0xFFFF7F70)

@Immutable
data class YahidaColors(
    val ink: Color,
    val muted: Color,
    val line: Color,
    val surfaceElevated: Color,
    val gold: Color,
    val goldLight: Color,
    val goldInk: Color,
    val goldSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val crimson: Color,
    val crimsonSoft: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroAccent: Color,
    val isDark: Boolean
)

val LightYahidaColors = YahidaColors(
    ink = SlateInkLight,
    muted = SlateMutedLight,
    line = SlateLineLight,
    surfaceElevated = SlateSurface2Light,
    gold = Gold500,
    goldLight = Gold300,
    goldInk = Gold800,
    goldSoft = GoldSoftLight,
    emerald = EmeraldLight,
    emeraldSoft = Color(0x1F15806A),
    crimson = CrimsonLight,
    crimsonSoft = Color(0x1EC0392B),
    heroStart = Navy900,
    heroEnd = Navy750,
    heroAccent = Navy700,
    isDark = false
)

val DarkYahidaColors = YahidaColors(
    ink = SlateInkDark,
    muted = SlateMutedDark,
    line = SlateLineDark,
    surfaceElevated = Navy800,
    gold = Gold500,
    goldLight = Gold300,
    goldInk = Gold400,
    goldSoft = GoldSoftDark,
    emerald = EmeraldDark,
    emeraldSoft = Color(0x2438C3A3),
    crimson = CrimsonDark,
    crimsonSoft = Color(0x24FF7B6B),
    heroStart = Color(0xFF0A1526),
    heroEnd = Navy750,
    heroAccent = Navy700,
    isDark = true
)

val LocalYahidaColors = staticCompositionLocalOf { LightYahidaColors }
