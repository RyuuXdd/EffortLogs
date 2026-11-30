package com.nguyenbaolong.myapplication.feature.shop.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.ScenicHabitatCanvas
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.feature.shop.domain.ShopCategory
import com.nguyenbaolong.myapplication.feature.today.presentation.getCompanionStage
import com.nguyenbaolong.myapplication.ui.theme.BagTangerine
import com.nguyenbaolong.myapplication.ui.theme.LocalAppLanguage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ShopViolet
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import java.util.Calendar

/**
 * Playful Warm-Tangerine Wardrobe / Bag Sheet inspired by Finch's Bag screen:
 * - Dashed stitched yellow label ("Effy's Bag")
 * - Live Companion Preview Stage
 * - Clean 2x2 white category cards (Icon + 1-word label + owned count pill)
 * - 1-tap equip/unequip owned items or jump straight to the Shop
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeBagSheet(
    settingsManager: SettingsManager,
    isDarkTheme: Boolean,
    onOpenShop: () -> Unit,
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

    val stage = remember(settings.companionXp) { getCompanionStage(settings.companionXp) }
    val equippedHabitat = HabitatTheme.fromId(settings.selectedHabitatId)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BagTangerine,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.50f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Top Header: Back/Close + Dashed Stitched Yellow Badge ─────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeCategory != null) {
                    IconButton(
                        onClick = { activeCategory = null },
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

                // Dashed stitched yellow label (inspired by Finch's stitched bag tag!)
                StitchedBagLabel(
                    text = activeCategory?.let { localizedCategoryLabel(it, strings) }
                        ?: strings.bagTitleFormat(settings.companionName)
                )

                Spacer(Modifier.size(36.dp))
            }

            // ── Live Companion Preview Stage ─────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(162.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                ScenicHabitatCanvas(
                    theme = equippedHabitat,
                    hourOfDay = hour,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.fillMaxSize()
                )
                EffortMascot(
                    stageNumber = stage.stageNumber,
                    mood = MascotMood.HAPPY,
                    size = 104.dp,
                    interactive = true,
                    showSpeechBubbleOnTap = false,
                    loadout = settings.equippedLoadout,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                )
            }

            // ── Home: 2x2 Category Cards OR Owned Items Grid ─────────────────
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
                                val ownedCount = remember(cat, settings.ownedCosmeticIds) {
                                    MascotCatalog.itemsForShopCategory(cat, includeFreeNone = false)
                                        .count { it.isDefaultFree || it.id in settings.ownedCosmeticIds }
                                }
                                BagCategoryCard(
                                    category = cat,
                                    label = localizedCategoryLabel(cat, strings),
                                    ownedCount = ownedCount,
                                    onClick = { activeCategory = cat },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenShop()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShopViolet,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(strings.visitShop, fontWeight = FontWeight.Bold)
                }
            } else {
                val ownedItems = remember(currentCat, settings.ownedCosmeticIds) {
                    MascotCatalog.itemsForShopCategory(currentCat, includeFreeNone = true)
                        .filter { it.isDefaultFree || it.id in settings.ownedCosmeticIds }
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
                    items(ownedItems, key = { it.id }) { item ->
                        val isEquipped = isItemEquipped(item, settings.equippedLoadout, settings.selectedHabitatId)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(
                                width = if (isEquipped) 2.5.dp else 1.dp,
                                color = if (isEquipped) ProgressHigh else Color(0xFFE5E7EB)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick {
                                    settingsManager.equipCosmetic(item)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    soundEffects.play(SoundEffect.SOFT_TAP)
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CosmeticItemSwatch(item = item, size = 38.dp)
                                Text(
                                    text = MascotCatalog.localizedName(item, isVi),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF18181B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isEquipped) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ProgressHigh.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = ProgressHigh,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = strings.equipped,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = ProgressHigh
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
}

@Composable
private fun StitchedBagLabel(text: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFDE047))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = Color(0xFF92400E).copy(alpha = 0.55f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF422006),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun BagCategoryCard(
    category: ShopCategory,
    label: String,
    ownedCount: Int,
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
        Box(modifier = Modifier.fillMaxSize()) {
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

            if (ownedCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = BagTangerine.copy(alpha = 0.18f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "$ownedCount",
                        style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF9A3412),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
