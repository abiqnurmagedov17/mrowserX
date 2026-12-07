package net.mrowser.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * The app's display languages and the pure mapping from the stored [Settings.language]
 * code to a [Locale]. The names the picker shows are endonyms — each language's own name
 * for itself — held here as constants precisely so they are never translated: a German
 * speaker hunting for "Deutsch" in an Indonesian UI must still find the word "Deutsch".
 */
object AppLanguage {

    /** The stored code for "follow the device". */
    const val SYSTEM = "system"

    data class Choice(val code: String, val endonym: String)

    /** The picker's rows after "System default", in the order they are offered. */
    val CHOICES: List<Choice> = listOf(
        Choice("en", "English"),
        Choice("in", "Bahasa Indonesia"),
        Choice(CHOICE_ZH, "简体中文"),
        Choice("ja", "日本語"),
        Choice("vi", "Tiếng Việt"),
        Choice("de", "Deutsch"),
        Choice("ko", "한국어"),
        Choice("es", "Español")
    )

    /** Simplified Chinese, matched by the `values-zh-rCN` resources. */
    private const val CHOICE_ZH = "zh"

    /** The codes the picker can store: [SYSTEM] plus every [CHOICES] code. */
    val CODES: List<String> = listOf(SYSTEM) + CHOICES.map { it.code }

    /** A stored code snapped to a known one; anything unlisted reads as [SYSTEM], so a
     *  hand-edited or downgrade-written settings file can never strand the UI. */
    fun snap(code: String?): String = if (code != null && code in CODES) code else SYSTEM

    /**
     * The locale a stored code selects, or null for [SYSTEM] (leave the device's alone).
     * The stored code for Indonesian is "in" — the legacy ISO code Android's `values-in`
     * resource folders use; [Locale.forLanguageTag] canonicalises it to the modern "id"
     * internally, which Android's resource matching treats as the same language.
     */
    fun localeFor(code: String): Locale? = when (snap(code)) {
        SYSTEM -> null
        "en" -> Locale.ENGLISH
        "in" -> Locale.forLanguageTag("in")
        CHOICE_ZH -> Locale.SIMPLIFIED_CHINESE
        "ja" -> Locale.JAPANESE
        "vi" -> Locale.forLanguageTag("vi")
        "de" -> Locale.GERMAN
        "ko" -> Locale.KOREAN
        "es" -> Locale.forLanguageTag("es")
        else -> null
    }

    /**
     * The context an Activity's `attachBaseContext` installs: [base] re-configured with
     * the chosen locale, or [base] itself for the system default. Resource lookup, the
     * WebView and framework dialogs all read the configuration from this context, so one
     * wrap at each activity covers the whole UI.
     */
    fun wrap(base: Context, code: String): Context {
        val locale = localeFor(code) ?: return base
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
