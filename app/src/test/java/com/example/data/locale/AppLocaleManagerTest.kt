package com.example.data.locale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLocaleManagerTest {

    @Test
    fun supportedLocales_containsAllTwentyExpectedTags() {
        val expected = listOf(
            "en", "vi", "es", "fr", "de", "pt", "it", "ja", "ko",
            "zh-CN", "zh-TW", "hi", "id", "th", "ar", "tr", "ru", "pl", "nl", "uk"
        )
        assertEquals(20, AppLocaleManager.supportedLocales.size)
        assertEquals(expected, AppLocaleManager.supportedLocales.map { it.tag })
        assertTrue(AppLocaleManager.supportedLocales.all { it.nativeName.isNotBlank() && it.englishName.isNotBlank() })
    }

    @Test
    fun normalizeTag_handlesVariantsLegacyIndonesianAndChineseScripts() {
        assertEquals("", AppLocaleManager.normalizeTag(""))
        assertEquals("", AppLocaleManager.normalizeTag(null))
        assertEquals("en", AppLocaleManager.normalizeTag("en-US"))
        assertEquals("vi", AppLocaleManager.normalizeTag("vi_VN"))
        assertEquals("id", AppLocaleManager.normalizeTag("in"))
        assertEquals("id", AppLocaleManager.normalizeTag("in-ID"))
        assertEquals("zh-CN", AppLocaleManager.normalizeTag("zh-Hans-CN"))
        assertEquals("zh-CN", AppLocaleManager.normalizeTag("zh"))
        assertEquals("zh-TW", AppLocaleManager.normalizeTag("zh-Hant-TW"))
        assertEquals("zh-TW", AppLocaleManager.normalizeTag("zh-HK"))
        assertEquals("", AppLocaleManager.normalizeTag("zz-UNKNOWN"))
    }

    @Test
    fun findOptionByTag_resolvesSupportedOptionsAndReturnsNullForSystemDefault() {
        assertNull(AppLocaleManager.findOptionByTag(AppLocaleManager.SYSTEM_DEFAULT_TAG))
        val vi = AppLocaleManager.findOptionByTag("vi")
        assertNotNull(vi)
        assertEquals("Tiếng Việt", vi?.nativeName)
        val zhTw = AppLocaleManager.findOptionByTag("zh_TW")
        assertNotNull(zhTw)
        assertEquals("繁體中文", zhTw?.nativeName)
    }
}
