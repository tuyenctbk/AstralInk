package com.example.data.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import com.example.widget.DailyEnergyWidgetStore
import java.util.Locale

data class AppLocaleOption(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val shortCode: String
)

object AppLocaleManager {
    const val SYSTEM_DEFAULT_TAG: String = ""

    private const val PREFS_NAME = "astral_locale_prefs"
    private const val KEY_APP_LOCALE_TAG = "app_locale_tag"

    val supportedLocales: List<AppLocaleOption> = listOf(
        AppLocaleOption("en", "English", "English", "EN"),
        AppLocaleOption("vi", "Tiếng Việt", "Vietnamese", "VI"),
        AppLocaleOption("es", "Español", "Spanish", "ES"),
        AppLocaleOption("fr", "Français", "French", "FR"),
        AppLocaleOption("de", "Deutsch", "German", "DE"),
        AppLocaleOption("pt", "Português", "Portuguese", "PT"),
        AppLocaleOption("it", "Italiano", "Italian", "IT"),
        AppLocaleOption("ja", "日本語", "Japanese", "JA"),
        AppLocaleOption("ko", "한국어", "Korean", "KO"),
        AppLocaleOption("zh-CN", "简体中文", "Chinese (Simplified)", "简中"),
        AppLocaleOption("zh-TW", "繁體中文", "Chinese (Traditional)", "繁中"),
        AppLocaleOption("hi", "हिन्दी", "Hindi", "HI"),
        AppLocaleOption("id", "Bahasa Indonesia", "Indonesian", "ID"),
        AppLocaleOption("th", "ไทย", "Thai", "TH"),
        AppLocaleOption("ar", "العربية", "Arabic", "AR"),
        AppLocaleOption("tr", "Türkçe", "Turkish", "TR"),
        AppLocaleOption("ru", "Русский", "Russian", "RU"),
        AppLocaleOption("pl", "Polski", "Polish", "PL"),
        AppLocaleOption("nl", "Nederlands", "Dutch", "NL"),
        AppLocaleOption("uk", "Українська", "Ukrainian", "UK")
    )

    fun normalizeTag(rawTag: String?): String {
        val trimmed = rawTag?.trim().orEmpty()
        if (trimmed.isEmpty()) return SYSTEM_DEFAULT_TAG

        val canonical = trimmed.replace('_', '-')
        supportedLocales.firstOrNull { it.tag.equals(canonical, ignoreCase = true) }?.let {
            return it.tag
        }

        val lower = canonical.lowercase(Locale.ROOT)
        return when {
            lower == "in" || lower.startsWith("in-") -> "id"
            lower.startsWith("zh-hant") || lower.startsWith("zh-tw") || lower.startsWith("zh-hk") || lower.startsWith("zh-mo") -> "zh-TW"
            lower.startsWith("zh") -> "zh-CN"
            else -> {
                val primary = lower.substringBefore('-')
                supportedLocales.firstOrNull { it.tag.equals(primary, ignoreCase = true) }?.tag
                    ?: SYSTEM_DEFAULT_TAG
            }
        }
    }

    fun findOptionByTag(tag: String?): AppLocaleOption? {
        val normalized = normalizeTag(tag)
        if (normalized.isEmpty()) return null
        return supportedLocales.firstOrNull { it.tag == normalized }
    }

    fun getSelectedLocaleTag(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val appLocales = localeManager?.applicationLocales
            if (appLocales != null && !appLocales.isEmpty) {
                return normalizeTag(appLocales[0]?.toLanguageTag())
            }
            return SYSTEM_DEFAULT_TAG
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return normalizeTag(prefs.getString(KEY_APP_LOCALE_TAG, SYSTEM_DEFAULT_TAG))
    }

    fun applyLocale(context: Context, tag: String) {
        val normalized = normalizeTag(tag)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_LOCALE_TAG, normalized)
            .apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            localeManager?.applicationLocales = if (normalized.isEmpty()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(normalized)
            }
            DailyEnergyWidgetStore.requestWidgetRefresh(context.applicationContext)
        } else {
            DailyEnergyWidgetStore.requestWidgetRefresh(context.applicationContext)
            context.findActivity()?.recreate()
        }
    }

    fun wrapContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val prefs = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedTag = normalizeTag(prefs.getString(KEY_APP_LOCALE_TAG, SYSTEM_DEFAULT_TAG))
        if (savedTag.isEmpty()) {
            val sysLocale = Resources.getSystem().configuration.locales[0]
            Locale.setDefault(sysLocale)
            return base
        }

        val locale = Locale.forLanguageTag(savedTag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    private fun Context.findActivity(): Activity? {
        var current: Context? = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}
