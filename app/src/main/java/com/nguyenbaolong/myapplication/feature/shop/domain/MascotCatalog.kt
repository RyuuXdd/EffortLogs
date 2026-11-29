package com.nguyenbaolong.myapplication.feature.shop.domain

import androidx.compose.ui.graphics.Color
import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.ui.theme.MascotCream
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.MascotOrangeDeep

enum class CosmeticSlot {
    HEADWEAR,
    EYEWEAR,
    NECK_OUTFIT,
    HANDHELD,
    FEATHER_COLOR,
    HABITAT
}

enum class ShopCategory(val label: String) {
    OUTFITS("Outfits"),
    PROPS("Props"),
    COLORS("Colors"),
    HABITATS("Habitats")
}

data class FeatherPalette(
    val body: Color,
    val wing: Color,
    val belly: Color
)

data class CosmeticItem(
    val id: String,
    val slot: CosmeticSlot,
    val name: String,
    val priceCoins: Int,
    val previewAccentHex: Long,
    val isDefaultFree: Boolean = false
)

data class MascotLoadout(
    val headwearId: String = MascotCatalog.NONE_HEADWEAR,
    val eyewearId: String = MascotCatalog.NONE_EYEWEAR,
    val neckOutfitId: String = MascotCatalog.NONE_NECK,
    val handheldId: String = MascotCatalog.NONE_HANDHELD,
    val featherColorId: String = MascotCatalog.COLOR_TANGERINE
) {
    fun withItem(item: CosmeticItem): MascotLoadout = when (item.slot) {
        CosmeticSlot.HEADWEAR -> copy(headwearId = item.id)
        CosmeticSlot.EYEWEAR -> copy(eyewearId = item.id)
        CosmeticSlot.NECK_OUTFIT -> copy(neckOutfitId = item.id)
        CosmeticSlot.HANDHELD -> copy(handheldId = item.id)
        CosmeticSlot.FEATHER_COLOR -> copy(featherColorId = item.id)
        CosmeticSlot.HABITAT -> this
    }

    fun equippedIdFor(slot: CosmeticSlot): String? = when (slot) {
        CosmeticSlot.HEADWEAR -> headwearId
        CosmeticSlot.EYEWEAR -> eyewearId
        CosmeticSlot.NECK_OUTFIT -> neckOutfitId
        CosmeticSlot.HANDHELD -> handheldId
        CosmeticSlot.FEATHER_COLOR -> featherColorId
        CosmeticSlot.HABITAT -> null
    }

    companion object {
        val Default = MascotLoadout()
    }
}

sealed interface PurchaseResult {
    data object Success : PurchaseResult
    data object AlreadyOwned : PurchaseResult
    data class InsufficientCoins(val missing: Int) : PurchaseResult
}

/**
 * Curated 100% offline catalog of Effort Mascot outfits, props, feather palettes, and habitats.
 * All visuals are rendered natively via Compose Canvas (zero external assets).
 */
object MascotCatalog {
    // Default free IDs
    const val NONE_HEADWEAR = "head_none"
    const val NONE_EYEWEAR = "eye_none"
    const val NONE_NECK = "neck_none"
    const val NONE_HANDHELD = "hand_none"

    // Headwear IDs
    const val HEAD_BEANIE = "head_beanie"
    const val HEAD_EXPLORER = "head_explorer"
    const val HEAD_EARMUFFS = "head_earmuffs"
    const val HEAD_CAT_HOOD = "head_cat_hood"
    const val HEAD_WIZARD = "head_wizard"
    const val HEAD_CROWN = "head_crown"

    // Eyewear IDs
    const val EYE_COOL_SHADES = "eye_cool_shades"
    const val EYE_ROUND_GLASSES = "eye_round_glasses"
    const val EYE_STAR_SHADES = "eye_star_shades"

    // Neck / Outfit IDs
    const val NECK_SCARF = "neck_scarf"
    const val NECK_BOWTIE = "neck_bowtie"
    const val NECK_HOODIE = "neck_hoodie"
    const val NECK_CAPE = "neck_cape"

    // Handheld Prop IDs
    const val HAND_BOOK = "hand_book"
    const val HAND_COFFEE = "hand_coffee"
    const val HAND_DUMBBELL = "hand_dumbbell"
    const val HAND_PENCIL_WAND = "hand_pencil_wand"
    const val HAND_SWORD = "hand_sword"

    // Feather Color IDs
    const val COLOR_TANGERINE = "color_tangerine"
    const val COLOR_SKY_BLUE = "color_sky_blue"
    const val COLOR_MATCHA = "color_matcha"
    const val COLOR_LAVENDER = "color_lavender"
    const val COLOR_SAKURA = "color_sakura"
    const val COLOR_MIDNIGHT = "color_midnight"

    val allItems: List<CosmeticItem> = listOf(
        // ── Headwear (7) ─────────────────────────────────────────────────────
        CosmeticItem(NONE_HEADWEAR, CosmeticSlot.HEADWEAR, "No Hat", 0, 0xFFCBD5E1, isDefaultFree = true),
        CosmeticItem(HEAD_BEANIE, CosmeticSlot.HEADWEAR, "Cozy Beanie", 45, 0xFFEF4444),
        CosmeticItem(HEAD_EXPLORER, CosmeticSlot.HEADWEAR, "Explorer Hat", 60, 0xFFD97706),
        CosmeticItem(HEAD_EARMUFFS, CosmeticSlot.HEADWEAR, "Earmuffs", 75, 0xFF8B5A3C),
        CosmeticItem(HEAD_CAT_HOOD, CosmeticSlot.HEADWEAR, "Cat Hood", 90, 0xFFF472B6),
        CosmeticItem(HEAD_WIZARD, CosmeticSlot.HEADWEAR, "Wizard Hat", 120, 0xFF6366F1),
        CosmeticItem(HEAD_CROWN, CosmeticSlot.HEADWEAR, "Gold Crown", 200, 0xFFF59E0B),

        // ── Eyewear (4) ──────────────────────────────────────────────────────
        CosmeticItem(NONE_EYEWEAR, CosmeticSlot.EYEWEAR, "No Glasses", 0, 0xFFCBD5E1, isDefaultFree = true),
        CosmeticItem(EYE_ROUND_GLASSES, CosmeticSlot.EYEWEAR, "Scholar", 50, 0xFF334155),
        CosmeticItem(EYE_COOL_SHADES, CosmeticSlot.EYEWEAR, "Cool Shades", 55, 0xFF1E293B),
        CosmeticItem(EYE_STAR_SHADES, CosmeticSlot.EYEWEAR, "Star Shades", 85, 0xFFEC4899),

        // ── Neck / Outfit (5) ────────────────────────────────────────────────
        CosmeticItem(NONE_NECK, CosmeticSlot.NECK_OUTFIT, "No Outfit", 0, 0xFFCBD5E1, isDefaultFree = true),
        CosmeticItem(NECK_BOWTIE, CosmeticSlot.NECK_OUTFIT, "Bowtie", 40, 0xFFEF4444),
        CosmeticItem(NECK_SCARF, CosmeticSlot.NECK_OUTFIT, "Knit Scarf", 45, 0xFF0EA5E9),
        CosmeticItem(NECK_HOODIE, CosmeticSlot.NECK_OUTFIT, "Hoodie", 70, 0xFF10B981),
        CosmeticItem(NECK_CAPE, CosmeticSlot.NECK_OUTFIT, "Hero Cape", 130, 0xFF7C3AED),

        // ── Handheld Props (6) ───────────────────────────────────────────────
        CosmeticItem(NONE_HANDHELD, CosmeticSlot.HANDHELD, "No Prop", 0, 0xFFCBD5E1, isDefaultFree = true),
        CosmeticItem(HAND_BOOK, CosmeticSlot.HANDHELD, "Mini Book", 35, 0xFF3B82F6),
        CosmeticItem(HAND_COFFEE, CosmeticSlot.HANDHELD, "Coffee Mug", 40, 0xFFB45309),
        CosmeticItem(HAND_DUMBBELL, CosmeticSlot.HANDHELD, "Dumbbell", 55, 0xFF475569),
        CosmeticItem(HAND_PENCIL_WAND, CosmeticSlot.HANDHELD, "Magic Pencil", 75, 0xFFF59E0B),
        CosmeticItem(HAND_SWORD, CosmeticSlot.HANDHELD, "Hero Sword", 110, 0xFF9333EA),

        // ── Feather Colors (6) ───────────────────────────────────────────────
        CosmeticItem(COLOR_TANGERINE, CosmeticSlot.FEATHER_COLOR, "Tangerine", 0, 0xFFF97316, isDefaultFree = true),
        CosmeticItem(COLOR_SKY_BLUE, CosmeticSlot.FEATHER_COLOR, "Sky Blue", 60, 0xFF60A5FA),
        CosmeticItem(COLOR_MATCHA, CosmeticSlot.FEATHER_COLOR, "Matcha", 60, 0xFF4ADE80),
        CosmeticItem(COLOR_LAVENDER, CosmeticSlot.FEATHER_COLOR, "Lavender", 75, 0xFFA78BFA),
        CosmeticItem(COLOR_SAKURA, CosmeticSlot.FEATHER_COLOR, "Sakura", 85, 0xFFF472B6),
        CosmeticItem(COLOR_MIDNIGHT, CosmeticSlot.FEATHER_COLOR, "Midnight", 110, 0xFF475569),

        // ── Scenic Habitats (6 — synced with HabitatTheme IDs) ───────────────
        CosmeticItem(HabitatTheme.SUNNY_MEADOW.id, CosmeticSlot.HABITAT, HabitatTheme.SUNNY_MEADOW.displayName, 0, HabitatTheme.SUNNY_MEADOW.previewColorHex, isDefaultFree = true),
        CosmeticItem(HabitatTheme.COZY_STUDY_LOFT.id, CosmeticSlot.HABITAT, HabitatTheme.COZY_STUDY_LOFT.displayName, 90, HabitatTheme.COZY_STUDY_LOFT.previewColorHex),
        CosmeticItem(HabitatTheme.AUTUMN_RIVERSIDE.id, CosmeticSlot.HABITAT, HabitatTheme.AUTUMN_RIVERSIDE.displayName, 110, HabitatTheme.AUTUMN_RIVERSIDE.previewColorHex),
        CosmeticItem(HabitatTheme.SNOWY_HOLLOW.id, CosmeticSlot.HABITAT, HabitatTheme.SNOWY_HOLLOW.displayName, 130, HabitatTheme.SNOWY_HOLLOW.previewColorHex),
        CosmeticItem(HabitatTheme.HANOI_LANTERN_NIGHT.id, CosmeticSlot.HABITAT, HabitatTheme.HANOI_LANTERN_NIGHT.displayName, 160, HabitatTheme.HANOI_LANTERN_NIGHT.previewColorHex),
        CosmeticItem(HabitatTheme.STARLIGHT_AURORA.id, CosmeticSlot.HABITAT, HabitatTheme.STARLIGHT_AURORA.displayName, 220, HabitatTheme.STARLIGHT_AURORA.previewColorHex)
    )

    val defaultFreeIds: Set<String> = allItems.filter { it.isDefaultFree }.map { it.id }.toSet()

    fun findById(id: String?): CosmeticItem? = allItems.firstOrNull { it.id == id }

    fun itemsForShopCategory(category: ShopCategory, includeFreeNone: Boolean): List<CosmeticItem> {
        val slots = when (category) {
            ShopCategory.OUTFITS -> setOf(CosmeticSlot.HEADWEAR, CosmeticSlot.NECK_OUTFIT)
            ShopCategory.PROPS -> setOf(CosmeticSlot.EYEWEAR, CosmeticSlot.HANDHELD)
            ShopCategory.COLORS -> setOf(CosmeticSlot.FEATHER_COLOR)
            ShopCategory.HABITATS -> setOf(CosmeticSlot.HABITAT)
        }
        return allItems.filter { item ->
            item.slot in slots && (includeFreeNone || !isNoneItem(item.id))
        }
    }

    fun isNoneItem(id: String): Boolean =
        id == NONE_HEADWEAR || id == NONE_EYEWEAR || id == NONE_NECK || id == NONE_HANDHELD

    fun localizedName(item: CosmeticItem, isVietnamese: Boolean): String {
        if (!isVietnamese) return item.name
        return when (item.id) {
            NONE_HEADWEAR -> "Không đội mũ"
            HEAD_BEANIE -> "Mũ len ấm"
            HEAD_EXPLORER -> "Mũ thám hiểm"
            HEAD_EARMUFFS -> "Tai nghe ấm"
            HEAD_CAT_HOOD -> "Tai mèo"
            HEAD_WIZARD -> "Mũ phù thủy"
            HEAD_CROWN -> "Vương miện"

            NONE_EYEWEAR -> "Không đeo kính"
            EYE_ROUND_GLASSES -> "Kính học giả"
            EYE_COOL_SHADES -> "Kính râm ngầu"
            EYE_STAR_SHADES -> "Kính ngôi sao"

            NONE_NECK -> "Không phụ kiện"
            NECK_BOWTIE -> "Nơ lịch lãm"
            NECK_SCARF -> "Khăn len xanh"
            NECK_HOODIE -> "Cổ áo Hoodie"
            NECK_CAPE -> "Áo choàng"

            NONE_HANDHELD -> "Trống tay"
            HAND_BOOK -> "Sách nhỏ"
            HAND_COFFEE -> "Cốc cà phê"
            HAND_DUMBBELL -> "Tạ tay"
            HAND_PENCIL_WAND -> "Bút phép thuật"
            HAND_SWORD -> "Kiếm phiêu lưu"

            COLOR_TANGERINE -> "Cam ấm"
            COLOR_SKY_BLUE -> "Xanh trời"
            COLOR_MATCHA -> "Trà xanh"
            COLOR_LAVENDER -> "Tím oải hương"
            COLOR_SAKURA -> "Hồng anh đào"
            COLOR_MIDNIGHT -> "Xám đêm"

            HabitatTheme.SUNNY_MEADOW.id -> "Đồng cỏ nắng"
            HabitatTheme.COZY_STUDY_LOFT.id -> "Góc học ấm"
            HabitatTheme.AUTUMN_RIVERSIDE.id -> "Công viên thu"
            HabitatTheme.SNOWY_HOLLOW.id -> "Nhà gỗ tuyết"
            HabitatTheme.HANOI_LANTERN_NIGHT.id -> "Phố đèn lồng"
            HabitatTheme.STARLIGHT_AURORA.id -> "Đỉnh cực quang"
            else -> item.name
        }
    }

    fun localizedHabitatName(theme: HabitatTheme, isVietnamese: Boolean): String {
        val item = findById(theme.id)
        return if (item != null) localizedName(item, isVietnamese) else theme.displayName
    }

    fun featherPaletteFor(colorId: String): FeatherPalette = when (colorId) {
        COLOR_SKY_BLUE -> FeatherPalette(
            body = Color(0xFF64A6DF),
            wing = Color(0xFF4281BD),
            belly = Color(0xFFDFF4FF)
        )
        COLOR_MATCHA -> FeatherPalette(
            body = Color(0xFF5FB878),
            wing = Color(0xFF3E9458),
            belly = Color(0xFFECFDF3)
        )
        COLOR_LAVENDER -> FeatherPalette(
            body = Color(0xFF9B7CEB),
            wing = Color(0xFF7B5CD6),
            belly = Color(0xFFF5F1FF)
        )
        COLOR_SAKURA -> FeatherPalette(
            body = Color(0xFFF288B4),
            wing = Color(0xFFD96295),
            belly = Color(0xFFFFF1F6)
        )
        COLOR_MIDNIGHT -> FeatherPalette(
            body = Color(0xFF475569),
            wing = Color(0xFF334155),
            belly = Color(0xFFE2E8F0)
        )
        else -> FeatherPalette(
            body = MascotOrange,
            wing = MascotOrangeDeep,
            belly = MascotCream
        )
    }
}
