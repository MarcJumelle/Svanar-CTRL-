package com.svanar.control.ui

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import com.svanar.control.data.SvanarRepository
import java.util.Locale

enum class AppLanguage(
    val tag: String,
    val flag: String,
    val nativeLabel: String,
    val shortCode: String
) {
    SYSTEM("", "🌐", "System", "AUTO"),
    FRENCH("fr", "🇫🇷", "Français", "FR"),
    ENGLISH("en", "🇬🇧", "English", "EN"),
    SPANISH("es", "🇪🇸", "Español", "ES"),
    CHINESE_SIMPLIFIED("zh-CN", "🇨🇳", "简体中文", "中文");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank()) return SYSTEM
            return entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: SYSTEM
        }

        fun resolvedForTag(tag: String?, systemLocale: Locale = systemLocale()): AppLanguage {
            val selected = fromTag(tag)
            if (selected != SYSTEM) return selected
            return when (systemLocale.language.lowercase(Locale.US)) {
                "fr" -> FRENCH
                "es" -> SPANISH
                "zh" -> CHINESE_SIMPLIFIED
                else -> ENGLISH
            }
        }

        private fun systemLocale(): Locale {
            val locales = Resources.getSystem()?.configuration?.locales
            return if (locales == null || locales.isEmpty) Locale.ENGLISH else locales[0]
        }
    }
}

object AppLocaleManager {
    fun resolveLocale(languageTag: String?): Locale {
        return when (AppLanguage.fromTag(languageTag)) {
            AppLanguage.SYSTEM -> {
                val locales = Resources.getSystem()?.configuration?.locales
                if (locales == null || locales.isEmpty) Locale.ENGLISH else locales[0]
            }

            AppLanguage.FRENCH -> Locale.FRENCH
            AppLanguage.ENGLISH -> Locale.ENGLISH
            AppLanguage.SPANISH -> Locale.forLanguageTag("es")
            AppLanguage.CHINESE_SIMPLIFIED -> Locale.SIMPLIFIED_CHINESE
        }
    }

    fun applyPersistedLocale(base: Context): Context {
        val tag = SvanarRepository.readSavedLanguageTag(base)
        return wrapContext(base, tag)
    }

    fun wrapContext(base: Context, languageTag: String?): Context {
        val target = resolveLocale(languageTag)
        Locale.setDefault(target)
        val config = Configuration(base.resources.configuration)
        config.setLocale(target)
        config.setLocales(LocaleList(target))
        return base.createConfigurationContext(config)
    }

    fun localizedContext(context: Context): Context {
        val tag = SvanarRepository.readSavedLanguageTag(context)
        return wrapContext(context, tag)
    }
}
