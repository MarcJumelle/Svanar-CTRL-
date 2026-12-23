package com.svanar.control

import com.svanar.control.ui.AppLanguage
import com.svanar.control.ui.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppLocaleManagerTest {

    @Test
    fun fromTagMapsAllSupportedLanguagesAndFallbacks() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("   "))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("de"))

        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTag("fr"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTag("FR"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromTag("zh-CN"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromTag("zh-cn"))
    }

    @Test
    fun resolvedForTagRespectsExplicitTagOrSystemLocale() {
        assertEquals(
            AppLanguage.SPANISH,
            AppLanguage.resolvedForTag("es", Locale.FRENCH)
        )
        assertEquals(
            AppLanguage.FRENCH,
            AppLanguage.resolvedForTag("", Locale.FRENCH)
        )
        assertEquals(
            AppLanguage.SPANISH,
            AppLanguage.resolvedForTag("", Locale.forLanguageTag("es"))
        )
        assertEquals(
            AppLanguage.CHINESE_SIMPLIFIED,
            AppLanguage.resolvedForTag("", Locale.SIMPLIFIED_CHINESE)
        )
        assertEquals(
            AppLanguage.CHINESE_SIMPLIFIED,
            AppLanguage.resolvedForTag("", Locale.TRADITIONAL_CHINESE)
        )
        assertEquals(
            AppLanguage.ENGLISH,
            AppLanguage.resolvedForTag("", Locale.GERMAN)
        )
    }

    @Test
    fun resolveLocaleReturnsTargetLocaleSafely() {
        assertEquals(Locale.FRENCH, AppLocaleManager.resolveLocale("fr"))
        assertEquals(Locale.ENGLISH, AppLocaleManager.resolveLocale("en"))
        assertEquals(Locale.forLanguageTag("es"), AppLocaleManager.resolveLocale("es"))
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleManager.resolveLocale("zh-CN"))
        assertEquals(Locale.ENGLISH, AppLocaleManager.resolveLocale(""))
    }

    @Test
    fun supportedLanguagesHaveDistinctShortCodesFlagsAndLabels() {
        val codes = AppLanguage.entries.map { it.shortCode }
        assertEquals(AppLanguage.entries.size, codes.toSet().size)
        AppLanguage.entries.forEach { lang ->
            assertTrue(lang.flag.isNotBlank())
            assertTrue(lang.nativeLabel.isNotBlank())
            assertTrue(lang.shortCode.isNotBlank())
        }
    }
}
