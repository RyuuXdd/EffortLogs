package com.nguyenbaolong.myapplication.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unlockable cozy flat-vector habitats rendered behind Effy on Today and in Shop/Bag previews.
 * Drawn 100% natively via Jetpack Compose Canvas (zero external assets or dependencies).
 */
enum class HabitatTheme(
    val id: String,
    val displayName: String,
    val previewColorHex: Long
) {
    SUNNY_MEADOW("sunny_meadow", "Sunny Meadow", 0xFF7CB369),
    COZY_STUDY_LOFT("cozy_study_loft", "Study Loft", 0xFFD99B66),
    AUTUMN_RIVERSIDE("autumn_riverside", "Autumn Park", 0xFFE58C45),
    SNOWY_HOLLOW("snowy_hollow", "Snowy Hollow", 0xFF8EB8D9),
    HANOI_LANTERN_NIGHT("hanoi_lantern_night", "Lantern Night", 0xFFD96B43),
    STARLIGHT_AURORA("starlight_aurora", "Aurora Ridge", 0xFF34D399);

    companion object {
        fun fromId(id: String?): HabitatTheme =
            entries.firstOrNull { it.id == id } ?: SUNNY_MEADOW
    }
}

enum class SkyTimeOfDay {
    MORNING,
    AFTERNOON,
    SUNSET,
    NIGHT
}

/**
 * Maps a 24-hour clock hour (0..23) to sky lighting mood.
 */
fun resolveSkyTimeOfDay(hourOfDay: Int): SkyTimeOfDay {
    val h = ((hourOfDay % 24) + 24) % 24
    return when (h) {
        in 5..10 -> SkyTimeOfDay.MORNING
        in 11..16 -> SkyTimeOfDay.AFTERNOON
        in 17..19 -> SkyTimeOfDay.SUNSET
        else -> SkyTimeOfDay.NIGHT
    }
}

/**
 * Full-bleed illustrated flat-vector habitat backdrop with automatic time-of-day sky lighting
 * and subtle low-CPU ambient motion (paused automatically under [LocalReduceMotion]).
 */
@Composable
fun ScenicHabitatCanvas(
    theme: HabitatTheme,
    hourOfDay: Int,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val skyTime = resolveSkyTimeOfDay(hourOfDay)

    val phase = if (reduceMotion) {
        0.35f
    } else {
        val infinite = rememberInfiniteTransition(label = "habitatAmbient")
        val animated by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "habitatPhase"
        )
        animated
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (theme) {
            HabitatTheme.SUNNY_MEADOW -> drawSunnyMeadow(w, h, skyTime, isDarkTheme, phase)
            HabitatTheme.COZY_STUDY_LOFT -> drawCozyStudyLoft(w, h, skyTime, isDarkTheme, phase)
            HabitatTheme.AUTUMN_RIVERSIDE -> drawAutumnRiverside(w, h, skyTime, isDarkTheme, phase)
            HabitatTheme.SNOWY_HOLLOW -> drawSnowyHollow(w, h, skyTime, isDarkTheme, phase)
            HabitatTheme.HANOI_LANTERN_NIGHT -> drawHanoiLanternNight(w, h, isDarkTheme, phase)
            HabitatTheme.STARLIGHT_AURORA -> drawStarlightAurora(w, h, phase)
        }
    }
}

// ── Shared Sky & Ambient Helpers ──────────────────────────────────────────────

private fun skyPalette(skyTime: SkyTimeOfDay, isDarkTheme: Boolean): Pair<Color, Color> {
    if (isDarkTheme && skyTime != SkyTimeOfDay.SUNSET) {
        return when (skyTime) {
            SkyTimeOfDay.MORNING -> Color(0xFF39487A) to Color(0xFF6B6592)
            SkyTimeOfDay.AFTERNOON -> Color(0xFF3B5284) to Color(0xFF5D76A9)
            SkyTimeOfDay.NIGHT -> Color(0xFF182038) to Color(0xFF2D385E)
            SkyTimeOfDay.SUNSET -> Color(0xFF45335E) to Color(0xFFB5666A)
        }
    }
    return when (skyTime) {
        SkyTimeOfDay.MORNING -> Color(0xFF89B9EE) to Color(0xFFFDE6C8)
        SkyTimeOfDay.AFTERNOON -> Color(0xFF5E83C9) to Color(0xFFB8DAF7)
        SkyTimeOfDay.SUNSET -> Color(0xFF6B5A9A) to Color(0xFFF6A57E)
        SkyTimeOfDay.NIGHT -> Color(0xFF1B2440) to Color(0xFF384673)
    }
}

private fun DrawScope.drawSkyGradient(top: Color, bottom: Color) {
    drawRect(
        brush = Brush.verticalGradient(colors = listOf(top, bottom)),
        size = size
    )
}

private fun DrawScope.drawSoftCloud(cx: Float, cy: Float, scale: Float, alpha: Float) {
    val c = Color.White.copy(alpha = alpha)
    drawCircle(color = c, radius = 14f * scale, center = Offset(cx - 14f * scale, cy))
    drawCircle(color = c, radius = 18f * scale, center = Offset(cx, cy - 5f * scale))
    drawCircle(color = c, radius = 13f * scale, center = Offset(cx + 15f * scale, cy + 1f * scale))
    drawRoundRect(
        color = c,
        topLeft = Offset(cx - 24f * scale, cy - 2f * scale),
        size = Size(48f * scale, 16f * scale),
        cornerRadius = CornerRadius(10f * scale, 10f * scale)
    )
}

private fun DrawScope.drawTwinklingStars(w: Float, h: Float, phase: Float, maxHeightRatio: Float = 0.55f) {
    val coords = listOf(
        0.10f to 0.14f, 0.22f to 0.24f, 0.34f to 0.12f, 0.48f to 0.20f,
        0.64f to 0.11f, 0.77f to 0.22f, 0.89f to 0.15f, 0.16f to 0.38f,
        0.56f to 0.32f, 0.84f to 0.36f, 0.40f to 0.40f, 0.71f to 0.42f
    )
    coords.forEachIndexed { idx, (rx, ry) ->
        if (ry <= maxHeightRatio) {
            val twinkle = 0.35f + 0.65f * ((sin((phase * 2f * PI + idx * 1.1).toDouble()).toFloat() + 1f) * 0.5f)
            val radius = if (idx % 3 == 0) 2.8f else 1.9f
            drawCircle(
                color = Color(0xFFFFFBEB).copy(alpha = twinkle * 0.9f),
                radius = radius,
                center = Offset(w * rx, h * ry)
            )
        }
    }
}

private fun DrawScope.drawRoundTree(
    baseX: Float,
    baseY: Float,
    scale: Float,
    foliageMain: Color,
    foliageHighlight: Color,
    trunkColor: Color = Color(0xFF78513A)
) {
    drawRoundRect(
        color = trunkColor,
        topLeft = Offset(baseX - 4f * scale, baseY - 20f * scale),
        size = Size(8f * scale, 22f * scale),
        cornerRadius = CornerRadius(3f * scale, 3f * scale)
    )
    drawCircle(color = foliageMain, radius = 17f * scale, center = Offset(baseX, baseY - 29f * scale))
    drawCircle(color = foliageHighlight, radius = 11f * scale, center = Offset(baseX - 6f * scale, baseY - 33f * scale))
}

private fun DrawScope.drawPineTree(baseX: Float, baseY: Float, scale: Float, color: Color) {
    val path = Path().apply {
        moveTo(baseX, baseY - 46f * scale)
        lineTo(baseX + 18f * scale, baseY - 12f * scale)
        lineTo(baseX - 18f * scale, baseY - 12f * scale)
        close()
    }
    val lower = Path().apply {
        moveTo(baseX, baseY - 32f * scale)
        lineTo(baseX + 22f * scale, baseY)
        lineTo(baseX - 22f * scale, baseY)
        close()
    }
    drawPath(lower, color = color)
    drawPath(path, color = color)
}

// ── 1. Sunny Meadow (Free Starter) ────────────────────────────────────────────

private fun DrawScope.drawSunnyMeadow(
    w: Float,
    h: Float,
    skyTime: SkyTimeOfDay,
    isDarkTheme: Boolean,
    phase: Float
) {
    val (skyTop, skyBottom) = skyPalette(skyTime, isDarkTheme)
    drawSkyGradient(skyTop, skyBottom)

    if (skyTime == SkyTimeOfDay.NIGHT || isDarkTheme) {
        drawTwinklingStars(w, h, phase, 0.45f)
        drawCircle(
            color = Color(0xFFFEF3C7).copy(alpha = 0.9f),
            radius = h * 0.075f,
            center = Offset(w * 0.80f, h * 0.22f)
        )
    } else {
        drawCircle(
            color = Color(0xFFFFF3B0).copy(alpha = 0.45f),
            radius = h * 0.13f,
            center = Offset(w * 0.80f, h * 0.22f)
        )
        drawCircle(
            color = Color(0xFFFDE68A),
            radius = h * 0.085f,
            center = Offset(w * 0.80f, h * 0.22f)
        )
    }

    // Drifting clouds
    val cloudShift1 = ((phase * w * 0.35f) % (w + 140f)) - 70f
    val cloudShift2 = (((phase + 0.52f) * w * 0.25f) % (w + 140f)) - 70f
    drawSoftCloud(cloudShift1, h * 0.24f, scale = w / 380f, alpha = if (isDarkTheme) 0.22f else 0.58f)
    drawSoftCloud(cloudShift2, h * 0.34f, scale = (w / 460f), alpha = if (isDarkTheme) 0.16f else 0.42f)

    // Distant soft mountains
    val backHill = Path().apply {
        moveTo(0f, h * 0.66f)
        quadraticTo(w * 0.25f, h * 0.45f, w * 0.52f, h * 0.62f)
        quadraticTo(w * 0.78f, h * 0.44f, w, h * 0.60f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(backHill, color = if (isDarkTheme) Color(0xFF3A5248) else Color(0xFF9AC98D))

    // Mid rolling meadow
    val midHill = Path().apply {
        moveTo(0f, h * 0.72f)
        quadraticTo(w * 0.32f, h * 0.57f, w * 0.68f, h * 0.70f)
        quadraticTo(w * 0.88f, h * 0.63f, w, h * 0.69f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(midHill, color = if (isDarkTheme) Color(0xFF476A54) else Color(0xFF7CB369))

    // Trees on left & right hills
    val treeScale = (w / 390f).coerceIn(0.8f, 1.35f)
    drawRoundTree(
        baseX = w * 0.14f,
        baseY = h * 0.67f,
        scale = treeScale * 1.05f,
        foliageMain = if (isDarkTheme) Color(0xFF2E5442) else Color(0xFF4F8E4C),
        foliageHighlight = if (isDarkTheme) Color(0xFF3E6F57) else Color(0xFF69AD61)
    )
    drawRoundTree(
        baseX = w * 0.24f,
        baseY = h * 0.70f,
        scale = treeScale * 0.78f,
        foliageMain = if (isDarkTheme) Color(0xFF3B6651) else Color(0xFF62A358),
        foliageHighlight = if (isDarkTheme) Color(0xFF4F8267) else Color(0xFF81C274)
    )
    drawRoundTree(
        baseX = w * 0.86f,
        baseY = h * 0.68f,
        scale = treeScale * 0.95f,
        foliageMain = if (isDarkTheme) Color(0xFF2E5442) else Color(0xFF569450),
        foliageHighlight = if (isDarkTheme) Color(0xFF43765B) else Color(0xFF72B567)
    )

    // Foreground cozy ground terrace where Effy stands
    val frontGround = Path().apply {
        moveTo(0f, h * 0.79f)
        quadraticTo(w * 0.50f, h * 0.74f, w, h * 0.79f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(frontGround, color = if (isDarkTheme) Color(0xFF364B41) else Color(0xFF689F57))

    // Winding warm garden path under Effy
    val pathRibbon = Path().apply {
        moveTo(w * 0.34f, h)
        quadraticTo(w * 0.45f, h * 0.85f, w * 0.50f, h * 0.77f)
        quadraticTo(w * 0.56f, h * 0.85f, w * 0.68f, h)
        close()
    }
    drawPath(pathRibbon, color = if (isDarkTheme) Color(0xFF6B5D4D) else Color(0xFFEBD9B8))

    // Tiny wildflower accents
    val flowerColor1 = Color(0xFFFDE68A)
    val flowerColor2 = Color(0xFFFDA4AF)
    listOf(0.18f to 0.86f, 0.27f to 0.82f, 0.76f to 0.84f, 0.84f to 0.89f).forEachIndexed { idx, (fx, fy) ->
        drawCircle(
            color = if (idx % 2 == 0) flowerColor1 else flowerColor2,
            radius = 3.5f * treeScale,
            center = Offset(w * fx, h * fy)
        )
    }
}

// ── 2. Cozy Study Loft ────────────────────────────────────────────────────────

private fun DrawScope.drawCozyStudyLoft(
    w: Float,
    h: Float,
    skyTime: SkyTimeOfDay,
    isDarkTheme: Boolean,
    phase: Float
) {
    val wallColor = if (isDarkTheme) Color(0xFF282430) else Color(0xFFF3E7D3)
    val trimColor = if (isDarkTheme) Color(0xFF3F3545) else Color(0xFFD4B594)
    drawRect(color = wallColor, size = size)

    // Centered large cozy window showing live time-of-day sky
    val winLeft = w * 0.20f
    val winTop = h * 0.14f
    val winW = w * 0.60f
    val winH = h * 0.56f
    val (skyTop, skyBottom) = skyPalette(skyTime, isDarkTheme)

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBottom), startY = winTop, endY = winTop + winH),
        topLeft = Offset(winLeft, winTop),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(24f, 24f)
    )

    // Subtle cloud or stars inside the window
    if (skyTime == SkyTimeOfDay.NIGHT || isDarkTheme) {
        drawCircle(Color(0xFFFEF3C7), radius = 10f, center = Offset(winLeft + winW * 0.76f, winTop + winH * 0.28f))
        drawCircle(Color.White.copy(alpha = 0.7f), radius = 2.2f, center = Offset(winLeft + winW * 0.26f, winTop + winH * 0.26f))
        drawCircle(Color.White.copy(alpha = 0.5f), radius = 1.8f, center = Offset(winLeft + winW * 0.45f, winTop + winH * 0.18f))
    } else {
        val drift = (sin(phase * 2.0 * PI).toFloat()) * 10f
        drawSoftCloud(winLeft + winW * 0.35f + drift, winTop + winH * 0.34f, scale = 0.7f, alpha = 0.6f)
    }

    // Window panes & wooden frame
    drawLine(trimColor, Offset(winLeft + winW * 0.5f, winTop), Offset(winLeft + winW * 0.5f, winTop + winH), strokeWidth = 6f)
    drawLine(trimColor, Offset(winLeft, winTop + winH * 0.52f), Offset(winLeft + winW, winTop + winH * 0.52f), strokeWidth = 6f)
    drawRoundRect(
        color = trimColor,
        topLeft = Offset(winLeft, winTop),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(24f, 24f),
        style = Stroke(width = 8f)
    )

    // Hanging warm pendant lamp glow on right
    val lampX = w * 0.86f
    val lampY = h * 0.32f
    drawLine(Color(0xFF6B5B50), Offset(lampX, 0f), Offset(lampX, lampY - 10f), strokeWidth = 3f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.42f), Color.Transparent),
            center = Offset(lampX, lampY + 14f),
            radius = h * 0.24f
        ),
        radius = h * 0.24f,
        center = Offset(lampX, lampY + 14f)
    )
    val shade = Path().apply {
        moveTo(lampX - 18f, lampY + 8f)
        lineTo(lampX + 18f, lampY + 8f)
        lineTo(lampX + 10f, lampY - 12f)
        lineTo(lampX - 10f, lampY - 12f)
        close()
    }
    drawPath(shade, color = Color(0xFFD97706))

    // Potted plant on left side
    val potX = w * 0.11f
    val potY = h * 0.77f
    drawCircle(Color(0xFF4F8A5B), radius = 16f, center = Offset(potX - 8f, potY - 26f))
    drawCircle(Color(0xFF68A874), radius = 14f, center = Offset(potX + 8f, potY - 22f))
    drawCircle(Color(0xFF3E7549), radius = 13f, center = Offset(potX, potY - 35f))
    drawRoundRect(
        color = Color(0xFFC96F4B),
        topLeft = Offset(potX - 14f, potY - 16f),
        size = Size(28f, 20f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Cozy wooden desk surface in foreground
    drawRect(
        color = if (isDarkTheme) Color(0xFF4A372B) else Color(0xFFC49A6C),
        topLeft = Offset(0f, h * 0.77f),
        size = Size(w, h * 0.23f)
    )
    drawRect(
        color = if (isDarkTheme) Color(0xFF5D4638) else Color(0xFFD5B084),
        topLeft = Offset(0f, h * 0.77f),
        size = Size(w, 8f)
    )
}

// ── 3. Autumn Riverside Park (Inspired by Cozy City Park Walks) ───────────────

private fun DrawScope.drawAutumnRiverside(
    w: Float,
    h: Float,
    skyTime: SkyTimeOfDay,
    isDarkTheme: Boolean,
    phase: Float
) {
    val (skyTop, skyBottom) = skyPalette(skyTime, isDarkTheme)
    drawSkyGradient(skyTop, skyBottom)

    if (skyTime == SkyTimeOfDay.NIGHT || isDarkTheme) {
        drawTwinklingStars(w, h, phase, 0.36f)
    }

    // Soft pastel skyline buildings + distant mountain
    val cityColor = if (isDarkTheme) Color(0xFF3B4D61) else Color(0xFF79A8A9)
    drawRect(cityColor.copy(alpha = 0.72f), Offset(w * 0.44f, h * 0.24f), Size(w * 0.14f, h * 0.42f))
    drawRect(cityColor.copy(alpha = 0.55f), Offset(w * 0.04f, h * 0.30f), Size(w * 0.10f, h * 0.36f))

    // Snowy distant peak on far right
    val peak = Path().apply {
        moveTo(w * 0.72f, h * 0.52f)
        lineTo(w * 0.94f, h * 0.18f)
        lineTo(w * 1.05f, h * 0.52f)
        close()
    }
    drawPath(peak, color = if (isDarkTheme) Color(0xFF4A6678) else Color(0xFF9AC5CE))

    // Faceted glass geodesic dome on left-center
    val domeCenter = Offset(w * 0.29f, h * 0.42f)
    val domeR = (h * 0.165f).coerceAtMost(w * 0.15f)
    drawCircle(
        color = if (isDarkTheme) Color(0xFF4E7CA3) else Color(0xFF8CC4E8),
        radius = domeR,
        center = domeCenter
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.65f),
        radius = domeR,
        center = domeCenter,
        style = Stroke(width = 2.2f)
    )
    // Geometric facets inside dome
    for (angleDeg in listOf(0, 60, 120)) {
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = (cos(rad) * domeR).toFloat()
        val dy = (sin(rad) * domeR).toFloat()
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(domeCenter.x - dx, domeCenter.y - dy),
            end = Offset(domeCenter.x + dx, domeCenter.y + dy),
            strokeWidth = 1.6f
        )
    }

    // Warm autumn hillside on right + pavilion silhouette
    val parkBank = Path().apply {
        moveTo(0f, h * 0.60f)
        quadraticTo(w * 0.5f, h * 0.52f, w, h * 0.57f)
        lineTo(w, h * 0.72f)
        lineTo(0f, h * 0.72f)
        close()
    }
    drawPath(parkBank, color = if (isDarkTheme) Color(0xFF5D5A44) else Color(0xFFE3D38E))

    // Autumn orange, gold & pine trees
    val s = (w / 390f).coerceIn(0.8f, 1.3f)
    drawRoundTree(w * 0.09f, h * 0.62f, s * 0.95f, Color(0xFF567D46), Color(0xFF729E5D))
    drawRoundTree(w * 0.78f, h * 0.61f, s * 0.95f, Color(0xFFD97724), Color(0xFFF59E0B))
    drawRoundTree(w * 0.90f, h * 0.62f, s * 0.82f, Color(0xFFBE4B32), Color(0xFFE0694E))

    // Calm riverside water strip with gently drifting ripple lines
    drawRect(
        color = if (isDarkTheme) Color(0xFF335C73) else Color(0xFF8CC4CF),
        topLeft = Offset(0f, h * 0.65f),
        size = Size(w, h * 0.16f)
    )
    val rippleOffset = sin(phase * 2.0 * PI).toFloat() * 8f
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(w * 0.14f + rippleOffset, h * 0.71f),
        end = Offset(w * 0.27f + rippleOffset, h * 0.71f),
        strokeWidth = 2.5f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.30f),
        start = Offset(w * 0.68f - rippleOffset, h * 0.75f),
        end = Offset(w * 0.84f - rippleOffset, h * 0.75f),
        strokeWidth = 2.5f,
        cap = StrokeCap.Round
    )

    // Warm stone embankment & promenade foreground
    drawRect(
        color = if (isDarkTheme) Color(0xFF756858) else Color(0xFFDFC8A6),
        topLeft = Offset(0f, h * 0.80f),
        size = Size(w, 10f)
    )
    drawRect(
        color = if (isDarkTheme) Color(0xFF3A3C44) else Color(0xFF7A7C7E),
        topLeft = Offset(0f, h * 0.80f + 10f),
        size = Size(w, h * 0.20f)
    )
}

// ── 4. Snowy Hollow Cabin ─────────────────────────────────────────────────────

private fun DrawScope.drawSnowyHollow(
    w: Float,
    h: Float,
    skyTime: SkyTimeOfDay,
    isDarkTheme: Boolean,
    phase: Float
) {
    val topSky = if (isDarkTheme || skyTime == SkyTimeOfDay.NIGHT) Color(0xFF223047) else Color(0xFF7CA4C7)
    val botSky = if (isDarkTheme || skyTime == SkyTimeOfDay.NIGHT) Color(0xFF3A4E6C) else Color(0xFFD6E6F2)
    drawSkyGradient(topSky, botSky)

    // Back snow ridge
    val backRidge = Path().apply {
        moveTo(0f, h * 0.68f)
        quadraticTo(w * 0.30f, h * 0.50f, w * 0.62f, h * 0.64f)
        quadraticTo(w * 0.85f, h * 0.54f, w, h * 0.62f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(backRidge, color = if (isDarkTheme) Color(0xFF475C72) else Color(0xFFC5D8E8))

    // Evergreen pine trees
    val s = (w / 380f).coerceIn(0.8f, 1.3f)
    val pineDark = if (isDarkTheme) Color(0xFF284244) else Color(0xFF416B62)
    val pineMid = if (isDarkTheme) Color(0xFF345658) else Color(0xFF538277)
    drawPineTree(w * 0.12f, h * 0.72f, s * 1.15f, pineDark)
    drawPineTree(w * 0.23f, h * 0.75f, s * 0.9f, pineMid)
    drawPineTree(w * 0.88f, h * 0.73f, s * 1.1f, pineDark)

    // Cozy wooden cabin with warm glowing arched window
    val cabX = w * 0.64f
    val cabY = h * 0.50f
    val cabW = w * 0.22f
    val cabH = h * 0.23f
    drawRoundRect(
        color = Color(0xFF6B4C3B),
        topLeft = Offset(cabX, cabY),
        size = Size(cabW, cabH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Snow-laden pitched roof
    val roof = Path().apply {
        moveTo(cabX - 10f, cabY + 4f)
        lineTo(cabX + cabW * 0.5f, cabY - cabH * 0.45f)
        lineTo(cabX + cabW + 10f, cabY + 4f)
        close()
    }
    drawPath(roof, color = Color(0xFFF8FAFC))
    // Glowing amber window
    drawRoundRect(
        color = Color(0xFFFCD34D),
        topLeft = Offset(cabX + cabW * 0.26f, cabY + cabH * 0.28f),
        size = Size(cabW * 0.48f, cabH * 0.42f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawLine(
        color = Color(0xFF6B4C3B),
        start = Offset(cabX + cabW * 0.50f, cabY + cabH * 0.28f),
        end = Offset(cabX + cabW * 0.50f, cabY + cabH * 0.70f),
        strokeWidth = 3f
    )

    // Foreground smooth snow mound
    val frontSnow = Path().apply {
        moveTo(0f, h * 0.78f)
        quadraticTo(w * 0.50f, h * 0.71f, w, h * 0.78f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(frontSnow, color = if (isDarkTheme) Color(0xFF70859B) else Color(0xFFEDF4FA))

    // Gentle falling snow particles
    val flakes = listOf(0.08f, 0.19f, 0.31f, 0.44f, 0.57f, 0.69f, 0.81f, 0.92f)
    flakes.forEachIndexed { idx, fx ->
        val yProgress = (phase + idx * 0.13f) % 1f
        val sway = sin((phase * 2.0 * PI + idx).toDouble()).toFloat() * 6f
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = if (idx % 2 == 0) 3f else 2.1f,
            center = Offset(w * fx + sway, h * yProgress * 0.88f)
        )
    }
}

// ── 5. Hanoi Lantern Night ────────────────────────────────────────────────────

private fun DrawScope.drawHanoiLanternNight(
    w: Float,
    h: Float,
    isDarkTheme: Boolean,
    phase: Float
) {
    val skyTop = if (isDarkTheme) Color(0xFF1A152B) else Color(0xFF282042)
    val skyBottom = if (isDarkTheme) Color(0xFF3E2846) else Color(0xFF633A5A)
    drawSkyGradient(skyTop, skyBottom)
    drawTwinklingStars(w, h, phase, 0.46f)

    // Warm crescent moon
    val moonCenter = Offset(w * 0.80f, h * 0.24f)
    drawCircle(Color(0xFFFEF3C7), radius = h * 0.085f, center = moonCenter)
    drawCircle(skyTop.copy(alpha = 0.95f), radius = h * 0.075f, center = Offset(moonCenter.x + h * 0.032f, moonCenter.y - h * 0.015f))

    // Distant old-quarter tiled rooftops silhouette
    val roofColor = Color(0xFF2A1F38)
    val rooftops = Path().apply {
        moveTo(0f, h * 0.64f)
        lineTo(w * 0.12f, h * 0.52f)
        lineTo(w * 0.26f, h * 0.60f)
        lineTo(w * 0.38f, h * 0.54f)
        lineTo(w * 0.52f, h * 0.63f)
        lineTo(w * 0.70f, h * 0.53f)
        lineTo(w * 0.86f, h * 0.59f)
        lineTo(w, h * 0.54f)
        lineTo(w, h * 0.72f)
        lineTo(0f, h * 0.72f)
        close()
    }
    drawPath(rooftops, color = roofColor)

    // Lantern string curved across the upper sky
    val stringPath = Path().apply {
        moveTo(0f, h * 0.18f)
        quadraticTo(w * 0.50f, h * 0.33f, w, h * 0.18f)
    }
    drawPath(stringPath, color = Color(0xFF1E162B), style = Stroke(width = 2.2f))

    val lanternSpots = listOf(0.14f to 0.23f, 0.31f to 0.27f, 0.69f to 0.27f, 0.86f to 0.23f)
    val lanternColors = listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFFBBF24), Color(0xFFF97316))
    lanternSpots.forEachIndexed { idx, (lx, ly) ->
        val sway = sin((phase * 2.0 * PI + idx * 0.9).toDouble()).toFloat() * 3.5f
        val cx = w * lx + sway
        val cy = h * ly + 10f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lanternColors[idx].copy(alpha = 0.45f), Color.Transparent),
                center = Offset(cx, cy),
                radius = 30f
            ),
            radius = 30f,
            center = Offset(cx, cy)
        )
        drawOval(
            color = lanternColors[idx],
            topLeft = Offset(cx - 10f, cy - 12f),
            size = Size(20f, 24f)
        )
        drawRect(Color(0xFF451A03), Offset(cx - 5f, cy - 14f), Size(10f, 3f))
        drawRect(Color(0xFF451A03), Offset(cx - 5f, cy + 11f), Size(10f, 3f))
    }

    // Lake water reflection band + stone terrace
    drawRect(Color(0xFF282442), Offset(0f, h * 0.68f), Size(w, h * 0.14f))
    // Shimmering warm lantern reflection stripes
    lanternSpots.forEachIndexed { idx, (lx, _) ->
        val shimmer = 0.25f + 0.25f * sin((phase * 2.0 * PI + idx).toDouble()).toFloat()
        drawRoundRect(
            color = lanternColors[idx].copy(alpha = shimmer),
            topLeft = Offset(w * lx - 14f, h * 0.72f),
            size = Size(28f, 4f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
    drawRect(Color(0xFF3E354A), Offset(0f, h * 0.80f), Size(w, h * 0.20f))
}

// ── 6. Starlight Aurora Ridge ─────────────────────────────────────────────────

private fun DrawScope.drawStarlightAurora(w: Float, h: Float, phase: Float) {
    drawSkyGradient(Color(0xFF0F172A), Color(0xFF1E293B))
    drawTwinklingStars(w, h, phase, 0.58f)

    // Smooth undulating northern lights ribbons
    val waveShift = sin(phase * 2.0 * PI).toFloat() * h * 0.04f
    val aurora1 = Path().apply {
        moveTo(0f, h * 0.36f + waveShift)
        cubicTo(w * 0.25f, h * 0.14f - waveShift, w * 0.62f, h * 0.44f + waveShift, w, h * 0.22f - waveShift)
        lineTo(w, h * 0.36f - waveShift)
        cubicTo(w * 0.62f, h * 0.56f + waveShift, w * 0.25f, h * 0.28f - waveShift, 0f, h * 0.48f + waveShift)
        close()
    }
    drawPath(
        path = aurora1,
        brush = Brush.horizontalGradient(
            listOf(
                Color(0xFF34D399).copy(alpha = 0.35f),
                Color(0xFF38BDF8).copy(alpha = 0.30f),
                Color(0xFFA78BFA).copy(alpha = 0.34f)
            )
        )
    )

    // Layered dark mountain ridges
    val backMt = Path().apply {
        moveTo(0f, h * 0.68f)
        lineTo(w * 0.22f, h * 0.44f)
        lineTo(w * 0.46f, h * 0.64f)
        lineTo(w * 0.74f, h * 0.42f)
        lineTo(w, h * 0.62f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(backMt, color = Color(0xFF27354F))

    val frontRidge = Path().apply {
        moveTo(0f, h * 0.78f)
        quadraticTo(w * 0.50f, h * 0.70f, w, h * 0.78f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(frontRidge, color = Color(0xFF1E2A3E))

    // Silhouetted pines along ridge
    val s = (w / 420f).coerceIn(0.75f, 1.2f)
    drawPineTree(w * 0.11f, h * 0.78f, s, Color(0xFF152033))
    drawPineTree(w * 0.20f, h * 0.76f, s * 0.8f, Color(0xFF19263D))
    drawPineTree(w * 0.86f, h * 0.77f, s * 0.95f, Color(0xFF152033))
}
