package org.ghostsinthelab.app.simpletungshing.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** [WidgetLocale.sameLocale]: which locale differences make the widget re-resolve its strings. */
class WidgetLocaleTest {
    private fun same(a: String, b: String) =
        WidgetLocale.sameLocale(Locale.forLanguageTag(a), Locale.forLanguageTag(b))

    @Test
    fun identicalLocalesMatch() {
        assertTrue(same("zh-Hant-TW", "zh-Hant-TW"))
    }

    @Test
    fun regionalPreferenceExtensionsAreIgnored() {
        assertTrue(same("zh-Hant-TW", "zh-Hant-TW-u-fw-mon"))
        assertTrue(same("en-US-u-mu-celsius", "en-US"))
    }

    @Test
    fun differentLanguageOrRegionDiffers() {
        assertFalse(same("zh-Hant-TW", "en-US"))
        assertFalse(same("en-US", "en-GB"))
    }

    @Test
    fun scriptCounts() {
        assertFalse(same("zh-Hant-TW", "zh-TW"))
    }
}
