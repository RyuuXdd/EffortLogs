package com.nguyenbaolong.myapplication.core.i18n

import java.util.Locale

/**
 * User-selectable display and speech language preference.
 */
enum class AppLanguage {
    SYSTEM,
    VI,
    EN;

    companion object {
        fun fromName(name: String?): AppLanguage =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/**
 * Resolves [AppLanguage.SYSTEM] into a concrete language ([AppLanguage.VI] or [AppLanguage.EN])
 * based on [systemLocale].
 */
fun resolveEffectiveLanguage(
    language: AppLanguage,
    systemLocale: Locale = Locale.getDefault()
): AppLanguage = when (language) {
    AppLanguage.VI -> AppLanguage.VI
    AppLanguage.EN -> AppLanguage.EN
    AppLanguage.SYSTEM -> if (systemLocale.language.equals("vi", ignoreCase = true)) {
        AppLanguage.VI
    } else {
        AppLanguage.EN
    }
}

/**
 * Returns the BCP-47 speech recognition language tag ("vi-VN" or "en-US") matching [language].
 */
fun toSpeechLocaleTag(
    language: AppLanguage,
    systemLocale: Locale = Locale.getDefault()
): String = when (resolveEffectiveLanguage(language, systemLocale)) {
    AppLanguage.VI -> "vi-VN"
    else -> "en-US"
}

/**
 * Returns the [AppStrings] dictionary for [language].
 */
fun appStringsFor(
    language: AppLanguage,
    systemLocale: Locale = Locale.getDefault()
): AppStrings = when (resolveEffectiveLanguage(language, systemLocale)) {
    AppLanguage.VI -> ViStrings
    else -> EnStrings
}
