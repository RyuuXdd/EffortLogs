package com.nguyenbaolong.myapplication.feature.shop.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.i18n.AppStrings
import com.nguyenbaolong.myapplication.core.ui.CoinBalancePill
import com.nguyenbaolong.myapplication.core.ui.EffortCoinIcon
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.FullScreenConfettiOverlay
import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.ScenicHabitatCanvas
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.shop.domain.CosmeticItem
import com.nguyenbaolong.myapplication.feature.shop.domain.CosmeticSlot
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotLoadout
import com.nguyenbaolong.myapplication.feature.shop.domain.PurchaseResult
import com.nguyenbaolong.myapplication.feature.shop.domain.ShopCategory
import com.nguyenbaolong.myapplication.feature.today.presentation.getCompanionStage
import com.nguyenbaolong.myapplication.ui.theme.CoinGold
import com.nguyenbaolong.myapplication.ui.theme.CoinGoldSoft
import com.nguyenbaolong.myapplication.ui.theme.LocalAppLanguage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ShopViolet
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import java.util.Calendar

/**
 * Playful Warm-Violet Boutique Shop Sheet inspired by Finch's clean 2x2 white-card shop:
 * - Live Try-On Stage at top (preview any hat, shades, prop, color, or habitat before buying)
 * - Clean 2x2 category cards (Icon + 1-word title ONLY — zero subtitles)
 * - 2-column item grid with golden coin prices & confetti purchase celebration
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopSheet(
    settingsManager: SettingsManager,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settings by settingsManager.settings.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current
    val isVi = LocalAppLanguage.current == AppLanguage.VI
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }

    var activeCategory by remember { mutableStateOf<ShopCategory?>(null) }
    var previewItem by remember { mutableStateOf<CosmeticItem?>(null) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    val stage = remember(settings.companionXp) { getCompanionStage(settings.companionXp) }
    val equippedHabitat = HabitatTheme.fromId(settings.selectedHabitatId)

    // Compute live Try-On preview loadout & habitat
    val displayLoadout: MascotLoadout = remember(settings.equippedLoadout, previewItem) {
        val item = previewItem
        if (item != null && item.slot != CosmeticSlot.HABITAT) {
            settings.equippedLoadout.withItem(item)
        } else {
            settings.equippedLoadout
        }
    }
    val displayHabitat: HabitatTheme = remember(equippedHabitat, previewItem) {
        val item = previewItem
        if (item != null && item.slot == CosmeticSlot.HABITAT) {
            HabitatTheme.fromId(item.id)
        } else {
            equippedHabitat
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ShopViolet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.45f))
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── Top Header: Back/Close + Yellow Ribbon "Shop" + Live Coin Pill ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeCategory != null) {
                        IconButton(
                            onClick = {
                                activeCategory = null
                                previewItem = null
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.White
                            )
                        }
                    }

                    // Yellow boutique ribbon badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFDE047),
                        border = BorderStroke(1.5.dp, Color(0xFFEAB308))
                    ) {
                        Text(
                            text = activeCategory?.let { localizedCategoryLabel(it, strings) } ?: strings.shopTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF422006),
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)
                        )
                    }

                    CoinBalancePill(
                        coins = settings.effortCoins,
                        onClick = {},
                        frostedDark = true
                    )
                }

                // ── Live Try-On Stage ────────────────────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    ScenicHabitatCanvas(
                        theme = displayHabitat,
                        hourOfDay = hour,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.fillMaxSize()
                    )

                    EffortMascot(
                        stageNumber = stage.stageNumber,
                        mood = if (previewItem != null) MascotMood.HAPPY else MascotMood.IDLE,
                        size = 108.dp,
                        interactive = true,
                        showSpeechBubbleOnTap = false,
                        loadout = displayLoadout,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    )

                    previewItem?.let { item ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF131520).copy(alpha = 0.56f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = MascotCatalog.localizedName(item, isVi),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // ── Home: Clean 2x2 Category Cards OR Selected Category Grid ─────
                val currentCat = activeCategory
                if (currentCat == null) {
                    val categories = ShopCategory.entries
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (rowIndex in 0..1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                for (colIndex in 0..1) {
                                    val cat = categories[rowIndex * 2 + colIndex]
                                    ShopCategoryCard(
                                        category = cat,
                                        label = localizedCategoryLabel(cat, strings),
                                        onClick = {
                                            activeCategory = cat
                                            previewItem = null
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val items = remember(currentCat) {
                        MascotCatalog.itemsForShopCategory(currentCat, includeFreeNone = false)
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        items(items, key = { it.id }) { item ->
                            val isOwned = item.isDefaultFree || item.id in settings.ownedCosmeticIds
                            val isEquipped = isItemEquipped(item, settings.equippedLoadout, settings.selectedHabitatId)
                            val isSelected = previewItem?.id == item.id

                            ShopItemGridCard(
                                item = item,
                                displayName = MascotCatalog.localizedName(item, isVi),
                                ownedLabel = strings.owned,
                                equippedLabel = strings.equipped,
                                isOwned = isOwned,
                                isEquipped = isEquipped,
                                isSelected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    soundEffects.play(SoundEffect.SOFT_TAP)
                                    previewItem = item
                                }
                            )
                        }
                    }

                    // Bottom Action Bar for the currently tapped item
                    previewItem?.let { item ->
                        val isOwned = item.isDefaultFree || item.id in settings.ownedCosmeticIds
                        val isEquipped = isItemEquipped(item, settings.equippedLoadout, settings.selectedHabitatId)
                        val canAfford = settings.effortCoins >= item.priceCoins

                        Button(
                            onClick = {
                                when {
                                    isEquipped -> Unit
                                    isOwned -> {
                                        settingsManager.equipCosmetic(item)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        soundEffects.play(SoundEffect.SOFT_TAP)
                                    }
                                    canAfford -> {
                                        if (settingsManager.purchaseCosmetic(item) is PurchaseResult.Success) {
                                            settingsManager.equipCosmetic(item)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            soundEffects.play(SoundEffect.CELEBRATION)
                                            confettiTrigger++
                                        }
                                    }
                                    else -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        soundEffects.play(SoundEffect.SOFT_ERROR)
                                    }
                                }
                            },
                            enabled = !isEquipped,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    isEquipped -> Color.White.copy(alpha = 0.28f)
                                    isOwned -> ProgressHigh
                                    canAfford -> Color(0xFFFDE047)
                                    else -> Color.White.copy(alpha = 0.22f)
                                },
                                contentColor = when {
                                    isEquipped -> Color.White
                                    isOwned -> Color.White
                                    canAfford -> Color(0xFF422006)
                                    else -> Color.White.copy(alpha = 0.85f)
                                },
                                disabledContainerColor = Color.White.copy(alpha = 0.22f),
                                disabledContentColor = Color.White.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            when {
                                isEquipped -> {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.equipped, fontWeight = FontWeight.Bold)
                                }
                                isOwned -> {
                                    Text(strings.equipNow, fontWeight = FontWeight.Bold)
                                }
                                canAfford -> {
                                    Text("${strings.buyLabel} • ", fontWeight = FontWeight.ExtraBold)
                                    EffortCoinIcon(size = 16.dp)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${item.priceCoins}",
                                        style = MaterialTheme.typography.bodyLarge.withTabularNumbers(),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                else -> {
                                    val missing = item.priceCoins - settings.effortCoins
                                    Text(
                                        text = strings.needMoreFormat(missing),
                                        style = MaterialTheme.typography.bodyMedium.withTabularNumbers(),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FullScreenConfettiOverlay(
                triggerKey = confettiTrigger,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun ShopCategoryCard(
    category: ShopCategory,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
            .height(104.dp)
            .bounceClick(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ShopCategoryIcon(category = category, size = 38.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF18181B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShopItemGridCard(
    item: CosmeticItem,
    displayName: String,
    ownedLabel: String,
    equippedLabel: String,
    isOwned: Boolean,
    isEquipped: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = if (isSelected) Color(0xFFFDE047) else Color(0xFFE5E7EB)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CosmeticItemSwatch(item = item, size = 40.dp)

            Text(
                text = displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF18181B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            when {
                isEquipped -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ProgressHigh.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = equippedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ProgressHigh,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                isOwned -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = ownedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CoinGoldSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            EffortCoinIcon(size = 13.dp)
                            Text(
                                text = "${item.priceCoins}",
                                style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                                fontWeight = FontWeight.Bold,
                                color = CoinGold
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun localizedCategoryLabel(category: ShopCategory, strings: AppStrings): String = when (category) {
    ShopCategory.OUTFITS -> strings.catOutfits
    ShopCategory.PROPS -> strings.catProps
    ShopCategory.COLORS -> strings.catColors
    ShopCategory.HABITATS -> strings.catHabitats
}

internal fun isItemEquipped(
    item: CosmeticItem,
    loadout: MascotLoadout,
    selectedHabitatId: String
): Boolean = if (item.slot == CosmeticSlot.HABITAT) {
    selectedHabitatId == item.id
} else {
    loadout.equippedIdFor(item.slot) == item.id
}
