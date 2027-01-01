package com.cosninja.darts.i18n

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

enum class AppLanguage(val tag: String) {
    SYSTEM("system"),
    ZH_TW("zh-TW"),
    ENGLISH("en");

    fun toLocaleOrNull(): Locale? = when (this) {
        SYSTEM -> null
        ZH_TW -> Locale.TRADITIONAL_CHINESE
        ENGLISH -> Locale.ENGLISH
    }

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: SYSTEM
    }
}

/**
 * Persists the user's in-app language preference (System / Traditional Chinese / English)
 * and produces a localized Context wrapper compatible with API 24+.
 */
object AppLanguageManager {

    private const val PREFS_NAME = "cosninja_language_prefs"
    private const val KEY_APP_LANGUAGE = "app_language"

    fun loadLanguage(context: Context): AppLanguage {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            AppLanguage.fromTag(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.SYSTEM.tag))
        }.getOrDefault(AppLanguage.SYSTEM)
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_APP_LANGUAGE, language.tag).apply()
    }

    fun wrapContext(base: Context): Context {
        val language = loadLanguage(base)
        return applyLanguage(base, language)
    }

    fun applyLanguage(base: Context, language: AppLanguage): Context {
        val targetLocale = language.toLocaleOrNull() ?: return base
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        config.setLocales(LocaleList(targetLocale))
        return base.createConfigurationContext(config)
    }
}
