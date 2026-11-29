package com.nguyenbaolong.myapplication.ui.theme

import androidx.compose.ui.graphics.Color

// ── Warm Editorial Minimalist Palette (Light Mode) ────────────────────────────
val PrimaryLight = Color(0xFF4F46E5) // Refined Indigo
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFEEF2FF) // Soft Indigo Tint
val OnPrimaryContainerLight = Color(0xFF312E81)

val SecondaryLight = Color(0xFF16A34A) // Editorial Emerald
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFDCFCE7) // Soft Emerald Tint
val OnSecondaryContainerLight = Color(0xFF14532D)

val TertiaryLight = Color(0xFFF97316) // Mascot Warm Orange
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFFEDD5) // Soft Warm Peach/Coral Tint
val OnTertiaryContainerLight = Color(0xFF7C2D12)

val BackgroundLight = Color(0xFFEFECE5) // Warm Cozy Linen Canvas (Depth behind Pure White Cards)
val OnBackgroundLight = Color(0xFF18181B) // Deep Charcoal Primary Text
val SurfaceLight = Color(0xFFFFFFFF) // Pure White Flat Cards
val OnSurfaceLight = Color(0xFF18181B)
val SurfaceVariantLight = Color(0xFFE9E4DA) // Soft Stone Pill / Chip Surface
val OnSurfaceVariantLight = Color(0xFF6B6B74) // Muted Slate Secondary Text
val OutlineLight = Color(0xFFE4DED4) // Crisp 1.dp Warm Hairline Border

// ── Warm Editorial Minimalist Palette (Dark Mode) ─────────────────────────────
val PrimaryDark = Color(0xFF818CF8) // Crisp Periwinkle Indigo
val OnPrimaryDark = Color(0xFF1E1B4B)
val PrimaryContainerDark = Color(0xFF2B2A4A)
val OnPrimaryContainerDark = Color(0xFFE0E7FF)

val SecondaryDark = Color(0xFF4ADE80) // Crisp Emerald
val OnSecondaryDark = Color(0xFF052E16)
val SecondaryContainerDark = Color(0xFF133322)
val OnSecondaryContainerDark = Color(0xFFBBF7D0)

val TertiaryDark = Color(0xFFFB923C) // Warm Mascot Amber-Orange
val OnTertiaryDark = Color(0xFF431407)
val TertiaryContainerDark = Color(0xFF3B1F0B)
val OnTertiaryContainerDark = Color(0xFFFFEDD5)

val BackgroundDark = Color(0xFF131318) // Warm Deep Slate Canvas
val OnBackgroundDark = Color(0xFFF4F4F5) // High-Contrast Off-White Text
val SurfaceDark = Color(0xFF1E1E26) // Soft Elevated Card Surface
val OnSurfaceDark = Color(0xFFF4F4F5)
val SurfaceVariantDark = Color(0xFF282832) // Subtle Dark Pill Surface
val OnSurfaceVariantDark = Color(0xFFA1A1AA) // Muted Cool-Warm Gray
val OutlineDark = Color(0xFF2C2C36) // Subtle 1.dp Dark Hairline Border

// ── Brand & Feature Semantic Tokens ───────────────────────────────────────────
val MascotOrange = Color(0xFFF97316)
val MascotOrangeDeep = Color(0xFFEA580C)
val MascotOrangeSoft = Color(0xFFFFEDD5)
val MascotCream = Color(0xFFFFF7ED)
val MascotBeak = Color(0xFFFBBF24)
val MascotBlush = Color(0xFFFDA4AF)
val MascotInk = Color(0xFF18181B)

val QuickMoveCoral = Color(0xFFEA580C)
val QuickMoveCoralSoft = Color(0xFFFFF7ED)
val QuickMoveCoralDarkSoft = Color(0xFF331C0F)

val AiIndigo = Color(0xFF4F46E5)
val AiIndigoSoft = Color(0xFFEEF2FF)
val AiIndigoDarkSoft = Color(0xFF242442)

// ── Cozy Boutique & Reward Tokens (Shop, Bag, Coins) ──────────────────────────
val ShopViolet = Color(0xFF7B5CD6)
val ShopVioletSoft = Color(0xFFF3EEFF)
val ShopVioletDarkSoft = Color(0xFF2B2246)

val BagTangerine = Color(0xFFF59B4C)
val BagTangerineSoft = Color(0xFFFFF3E6)
val BagTangerineDarkSoft = Color(0xFF3A2512)

val CoinGold = Color(0xFFF59E0B)
val CoinGoldDeep = Color(0xFFD97706)
val CoinGoldSoft = Color(0xFFFEF3C7)
val CoinGoldDarkSoft = Color(0xFF3A2B0A)

// ── Strict Semantic Progress Colors ───────────────────────────────────────────
/** Progress < 50% — Crimson Red */
val ProgressLow = Color(0xFFDC2626)
/** Progress 50% to < 70% — Amber Yellow */
val ProgressMid = Color(0xFFD97706)
/** Progress >= 70% — Emerald Green */
val ProgressHigh = Color(0xFF16A34A)

/**
 * Returns the strict semantic color for a daily overall completion percentage:
 * - `< 50%`  -> [ProgressLow] (Crimson Red)
 * - `50..69` -> [ProgressMid] (Amber Yellow)
 * - `>= 70%` -> [ProgressHigh] (Emerald Green)
 */
fun progressColorFor(percentage: Int): Color = when {
    percentage < 50 -> ProgressLow
    percentage < 70 -> ProgressMid
    else -> ProgressHigh
}

// ── Category Colors for Badges and Charts (Preserved for CategoryUtils) ───────
val CategoryStudy = Color(0xFF4F46E5)
val CategoryStudyBg = Color(0xFFEEF2FF)
val CategoryFitness = Color(0xFF16A34A)
val CategoryFitnessBg = Color(0xFFDCFCE7)
val CategoryWork = Color(0xFF2563EB)
val CategoryWorkBg = Color(0xFFEFF6FF)
val CategoryPersonal = Color(0xFF9333EA)
val CategoryPersonalBg = Color(0xFFF5F3FF)
val CategoryHealth = Color(0xFFDB2777)
val CategoryHealthBg = Color(0xFFFDF2F8)
val CategoryOther = Color(0xFFD97706)
val CategoryOtherBg = Color(0xFFFEF3C7)

// Legacy compatibility tokens
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
