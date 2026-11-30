package com.nguyenbaolong.myapplication.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.nguyenbaolong.myapplication.core.audio.NoOpSoundEffectsPlayer
import com.nguyenbaolong.myapplication.core.audio.SoundEffectsPlayer
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.i18n.AppStrings
import com.nguyenbaolong.myapplication.core.i18n.EnStrings
import com.nguyenbaolong.myapplication.core.i18n.appStringsFor
import com.nguyenbaolong.myapplication.core.i18n.resolveEffectiveLanguage
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotLoadout

/**
 * CompositionLocal propagating the user's "Reduce Motion" accessibility preference
 * so all custom motion primitives and mascot animations degrade gracefully.
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * CompositionLocal propagating the user's currently equipped [MascotLoadout] so Effy wears
 * their outfit, eyewear, handheld prop, and feather palette consistently across every screen.
 */
val LocalMascotLoadout = staticCompositionLocalOf { MascotLoadout.Default }

/**
 * CompositionLocal providing instant reactive bilingual strings ([EnStrings] / [ViStrings])
 * with zero Activity restart when switching language in Settings.
 */
val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnStrings }

/**
 * CompositionLocal providing the resolved concrete [AppLanguage] ([AppLanguage.VI] or [AppLanguage.EN]).
 */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }

/**
 * CompositionLocal providing low-latency tactile sound effect playback across all Composables.
 */
val LocalSoundEffects = staticCompositionLocalOf<SoundEffectsPlayer> { NoOpSoundEffectsPlayer }

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark
)

@Composable
fun EffortLogsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = false,
    mascotLoadout: MascotLoadout = MascotLoadout.Default,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    soundEffects: SoundEffectsPlayer = NoOpSoundEffectsPlayer,
    dynamicColor: Boolean = false, // Disabled so the curated Editorial Minimalist palette applies consistently
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val resolvedLanguage = resolveEffectiveLanguage(appLanguage)
    val strings = appStringsFor(appLanguage)

    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalMascotLoadout provides mascotLoadout,
        LocalAppLanguage provides resolvedLanguage,
        LocalAppStrings provides strings,
        LocalSoundEffects provides soundEffects
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
