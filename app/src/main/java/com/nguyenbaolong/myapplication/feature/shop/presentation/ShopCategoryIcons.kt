package com.nguyenbaolong.myapplication.feature.shop.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nguyenbaolong.myapplication.feature.shop.domain.CosmeticItem
import com.nguyenbaolong.myapplication.feature.shop.domain.CosmeticSlot
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.feature.shop.domain.ShopCategory

/**
 * Playful multi-tone Canvas icons for the 2x2 Shop & Bag category cards
 * (inspired by cozy flat-vector boutique icons — 100% original Canvas art).
 */
@Composable
fun ShopCategoryIcon(
    category: ShopCategory,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        when (category) {
            ShopCategory.OUTFITS -> {
                // Two colorful hanging shirts on a rack (inspired by cozy wardrobe icon)
                drawLine(
                    color = Color(0xFF94A3B8),
                    start = Offset(w * 0.14f, h * 0.24f),
                    end = Offset(w * 0.86f, h * 0.24f),
                    strokeWidth = w * 0.06f,
                    cap = StrokeCap.Round
                )
                // Left warm amber shirt
                val leftShirt = Path().apply {
                    moveTo(w * 0.24f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.34f)
                    lineTo(w * 0.56f, h * 0.50f)
                    lineTo(w * 0.48f, h * 0.54f)
                    lineTo(w * 0.48f, h * 0.82f)
                    lineTo(w * 0.26f, h * 0.82f)
                    lineTo(w * 0.26f, h * 0.54f)
                    lineTo(w * 0.18f, h * 0.50f)
                    close()
                }
                drawPath(leftShirt, color = Color(0xFFFBBF24))
                // Right coral-pink shirt
                val rightShirt = Path().apply {
                    moveTo(w * 0.52f, h * 0.36f)
                    lineTo(w * 0.78f, h * 0.36f)
                    lineTo(w * 0.86f, h * 0.52f)
                    lineTo(w * 0.76f, h * 0.56f)
                    lineTo(w * 0.76f, h * 0.84f)
                    lineTo(w * 0.54f, h * 0.84f)
                    lineTo(w * 0.54f, h * 0.56f)
                    lineTo(w * 0.46f, h * 0.52f)
                    close()
                }
                drawPath(rightShirt, color = Color(0xFFF43F5E))
            }

            ShopCategory.PROPS -> {
                // Cool shades + tiny sparkle wand
                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(w * 0.10f, h * 0.38f),
                    size = Size(w * 0.34f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                )
                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(w * 0.56f, h * 0.38f),
                    size = Size(w * 0.34f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                )
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(w * 0.44f, h * 0.46f),
                    end = Offset(w * 0.56f, h * 0.46f),
                    strokeWidth = w * 0.07f
                )
                // Bright purple sparkle star above
                val star = Path().apply {
                    moveTo(w * 0.74f, h * 0.10f)
                    lineTo(w * 0.78f, h * 0.22f)
                    lineTo(w * 0.90f, h * 0.26f)
                    lineTo(w * 0.78f, h * 0.30f)
                    lineTo(w * 0.74f, h * 0.42f)
                    lineTo(w * 0.70f, h * 0.30f)
                    lineTo(w * 0.58f, h * 0.26f)
                    lineTo(w * 0.70f, h * 0.22f)
                    close()
                }
                drawPath(star, color = Color(0xFFA855F7))
            }

            ShopCategory.COLORS -> {
                // Painter's palette / bright color brush droplets
                drawCircle(color = Color(0xFFF97316), radius = w * 0.17f, center = Offset(w * 0.34f, h * 0.36f))
                drawCircle(color = Color(0xFF38BDF8), radius = w * 0.17f, center = Offset(w * 0.66f, h * 0.36f))
                drawCircle(color = Color(0xFF4ADE80), radius = w * 0.17f, center = Offset(w * 0.34f, h * 0.66f))
                drawCircle(color = Color(0xFFA78BFA), radius = w * 0.17f, center = Offset(w * 0.66f, h * 0.66f))
                drawCircle(color = Color.White, radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.51f))
            }

            ShopCategory.HABITATS -> {
                // Scenic window with sky, sun, and green hills
                drawRoundRect(
                    color = Color(0xFFBAE6FD),
                    topLeft = Offset(w * 0.12f, h * 0.14f),
                    size = Size(w * 0.76f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                )
                drawCircle(color = Color(0xFFFBBF24), radius = w * 0.11f, center = Offset(w * 0.68f, h * 0.34f))
                val hill = Path().apply {
                    moveTo(w * 0.12f, h * 0.74f)
                    quadraticTo(w * 0.38f, h * 0.44f, w * 0.62f, h * 0.66f)
                    quadraticTo(w * 0.78f, h * 0.54f, w * 0.88f, h * 0.68f)
                    lineTo(w * 0.88f, h * 0.84f)
                    lineTo(w * 0.12f, h * 0.84f)
                    close()
                }
                drawPath(hill, color = Color(0xFF4ADE80))
                drawRoundRect(
                    color = Color(0xFF64748B).copy(alpha = 0.35f),
                    topLeft = Offset(w * 0.12f, h * 0.14f),
                    size = Size(w * 0.76f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = Stroke(width = w * 0.055f)
                )
            }
        }
    }
}

/**
 * Miniature expressive Canvas preview swatch rendered inside each Shop / Bag item card.
 */
@Composable
fun CosmeticItemSwatch(
    item: CosmeticItem,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val accent = Color(item.previewAccentHex)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        when {
            MascotCatalog.isNoneItem(item.id) -> {
                drawCircle(
                    color = Color(0xFFCBD5E1),
                    radius = w * 0.34f,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.08f)
                )
                drawLine(
                    color = Color(0xFF94A3B8),
                    start = Offset(cx - w * 0.22f, cy + h * 0.22f),
                    end = Offset(cx + w * 0.22f, cy - h * 0.22f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round
                )
            }

            item.slot == CosmeticSlot.FEATHER_COLOR -> {
                val p = MascotCatalog.featherPaletteFor(item.id)
                drawCircle(color = p.body, radius = w * 0.40f, center = Offset(cx, cy))
                drawOval(
                    color = p.belly,
                    topLeft = Offset(cx - w * 0.22f, cy - h * 0.06f),
                    size = Size(w * 0.44f, h * 0.36f)
                )
                drawCircle(color = p.wing, radius = w * 0.12f, center = Offset(cx + w * 0.26f, cy - h * 0.20f))
            }

            item.slot == CosmeticSlot.HABITAT -> {
                drawRoundRect(
                    color = accent.copy(alpha = 0.28f),
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = Size(w * 0.84f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                )
                val hill = Path().apply {
                    moveTo(w * 0.08f, h * 0.72f)
                    quadraticTo(w * 0.42f, h * 0.42f, w * 0.92f, h * 0.68f)
                    lineTo(w * 0.92f, h * 0.86f)
                    lineTo(w * 0.08f, h * 0.86f)
                    close()
                }
                drawPath(hill, color = accent)
                drawCircle(color = Color(0xFFFDE68A), radius = w * 0.10f, center = Offset(w * 0.72f, h * 0.34f))
            }

            item.slot == CosmeticSlot.HEADWEAR -> {
                val dome = Path().apply {
                    moveTo(w * 0.20f, h * 0.66f)
                    quadraticTo(cx, h * 0.12f, w * 0.80f, h * 0.66f)
                    close()
                }
                drawPath(dome, color = accent)
                drawRoundRect(
                    color = accent.copy(alpha = 0.75f),
                    topLeft = Offset(w * 0.14f, h * 0.60f),
                    size = Size(w * 0.72f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                drawCircle(color = Color(0xFFFEF3C7), radius = w * 0.10f, center = Offset(cx, h * 0.26f))
            }

            item.slot == CosmeticSlot.EYEWEAR -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.10f, h * 0.36f),
                    size = Size(w * 0.34f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.56f, h * 0.36f),
                    size = Size(w * 0.34f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.44f, h * 0.46f),
                    end = Offset(w * 0.56f, h * 0.46f),
                    strokeWidth = w * 0.08f
                )
            }

            item.slot == CosmeticSlot.NECK_OUTFIT -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.16f, h * 0.30f),
                    size = Size(w * 0.68f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.56f, h * 0.46f),
                    size = Size(w * 0.20f, h * 0.34f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
            }

            else -> {
                // Handheld Prop emblem
                drawCircle(color = accent.copy(alpha = 0.18f), radius = w * 0.42f, center = Offset(cx, cy))
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.28f, h * 0.24f),
                    size = Size(w * 0.44f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                )
                drawCircle(color = Color(0xFFFEF3C7), radius = w * 0.09f, center = Offset(cx, h * 0.38f))
            }
        }
    }
}
