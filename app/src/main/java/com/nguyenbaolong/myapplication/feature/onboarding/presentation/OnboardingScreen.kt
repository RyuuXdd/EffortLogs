package com.nguyenbaolong.myapplication.feature.onboarding.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.ScenicHabitatCanvas
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotLoadout
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoral
import com.nguyenbaolong.myapplication.ui.theme.ShopViolet
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers

private data class OnboardingVisualSpec(
    val mascotMood: MascotMood,
    val mascotStage: Int,
    val habitat: HabitatTheme,
    val previewHour: Int,
    val previewLoadout: MascotLoadout,
    val badgeIcon: ImageVector,
    val accentColor: Color
)

private val slideVisuals = listOf(
    OnboardingVisualSpec(
        mascotMood = MascotMood.IDLE,
        mascotStage = 1,
        habitat = HabitatTheme.SUNNY_MEADOW,
        previewHour = 9,
        previewLoadout = MascotLoadout.Default,
        badgeIcon = AppIcons.Bolt,
        accentColor = MascotOrange
    ),
    OnboardingVisualSpec(
        mascotMood = MascotMood.HAPPY,
        mascotStage = 2,
        habitat = HabitatTheme.AUTUMN_RIVERSIDE,
        previewHour = 15,
        previewLoadout = MascotLoadout(
            headwearId = MascotCatalog.HEAD_EARMUFFS,
            eyewearId = MascotCatalog.EYE_COOL_SHADES,
            handheldId = MascotCatalog.HAND_SWORD,
            featherColorId = MascotCatalog.COLOR_SKY_BLUE
        ),
        badgeIcon = AppIcons.Sparkle,
        accentColor = ShopViolet
    ),
    OnboardingVisualSpec(
        mascotMood = MascotMood.WORKOUT,
        mascotStage = 3,
        habitat = HabitatTheme.COZY_STUDY_LOFT,
        previewHour = 17,
        previewLoadout = MascotLoadout(
            headwearId = MascotCatalog.HEAD_BEANIE,
            handheldId = MascotCatalog.HAND_DUMBBELL,
            featherColorId = MascotCatalog.COLOR_MATCHA
        ),
        badgeIcon = AppIcons.Fitness,
        accentColor = QuickMoveCoral
    ),
    OnboardingVisualSpec(
        mascotMood = MascotMood.CHEERING,
        mascotStage = 4,
        habitat = HabitatTheme.HANOI_LANTERN_NIGHT,
        previewHour = 21,
        previewLoadout = MascotLoadout(
            headwearId = MascotCatalog.HEAD_CROWN,
            neckOutfitId = MascotCatalog.NECK_CAPE,
            featherColorId = MascotCatalog.COLOR_TANGERINE
        ),
        badgeIcon = AppIcons.Receipt,
        accentColor = ProgressHigh
    )
)

/**
 * Airy, visual-first 4-step Onboarding Walkthrough & Settings Replay.
 * Fully bilingual (EN / VI) with scenic Canvas backdrops and minimal text.
 */
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val reduceMotion = LocalReduceMotion.current
    val isDark = isSystemInDarkTheme()
    var currentStepIndex by remember { mutableIntStateOf(0) }
    val totalSteps = slideVisuals.size
    val visual = slideVisuals[currentStepIndex]
    val isLastStep = currentStepIndex == totalSteps - 1

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = strings.stepOfFormat(currentStepIndex + 1, totalSteps),
                        style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                TextButton(
                    onClick = onFinish,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = strings.skip,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        slideVisuals.forEachIndexed { index, item ->
                            val isSelected = index == currentStepIndex
                            val dotWidth by animateDpAsState(
                                targetValue = if (isSelected) 28.dp else 8.dp,
                                animationSpec = tween(if (reduceMotion) 0 else 220),
                                label = "onboardingDotWidth"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(8.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) item.accentColor
                                        else MaterialTheme.colorScheme.outline
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (currentStepIndex > 0) {
                            OutlinedButton(
                                onClick = { currentStepIndex-- },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = strings.back,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastStep) onFinish() else currentStepIndex++
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = visual.accentColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(if (currentStepIndex > 0) 1.5f else 1f)
                                .height(50.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isLastStep) strings.getStarted else strings.next,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = currentStepIndex,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(140)).togetherWith(fadeOut(tween(120)))
                } else if (targetState > initialState) {
                    (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(220)) { -it / 3 } + fadeOut(tween(220)))
                } else {
                    (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(220)))
                }
            },
            label = "onboardingSlide",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) { idx ->
            val itemVisual = slideVisuals[idx]
            val badgeText = strings.onboardingBadges.getOrElse(idx) { "" }
            val titleText = strings.onboardingTitles.getOrElse(idx) { "" }
            val subtitleText = strings.onboardingSubtitles.getOrElse(idx) { "" }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Visual-first Scenic Window + Dressed Effy Showcase
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    ScenicHabitatCanvas(
                        theme = itemVisual.habitat,
                        hourOfDay = itemVisual.previewHour,
                        isDarkTheme = isDark,
                        modifier = Modifier.fillMaxSize()
                    )
                    EffortMascot(
                        mood = itemVisual.mascotMood,
                        stageNumber = itemVisual.mascotStage,
                        size = 128.dp,
                        interactive = true,
                        showSpeechBubbleOnTap = false,
                        loadout = itemVisual.previewLoadout,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    )
                }

                Spacer(Modifier.height(26.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = itemVisual.accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, itemVisual.accentColor.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = itemVisual.badgeIcon,
                            contentDescription = null,
                            tint = itemVisual.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = itemVisual.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }
    }
}
