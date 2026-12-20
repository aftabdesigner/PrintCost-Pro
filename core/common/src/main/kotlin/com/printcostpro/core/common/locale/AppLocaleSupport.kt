package com.printcostpro.core.common.locale

object AppLocaleSupport {
    private val rtlLanguages = setOf("ur", "ar", "fa")

    fun normalize(code: String?): String {
        val raw = code?.trim()?.lowercase().orEmpty()
        if (raw.isEmpty()) return "en"
        val language = raw.substringBefore('-').substringBefore('_')
        return if (LocaleCatalog.locales.any { it.code == language }) language else "en"
    }

    fun isRtl(code: String?): Boolean = normalize(code) in rtlLanguages

    fun languageTag(code: String?): String {
        val language = normalize(code)
        val region = LocaleCatalog.locales.firstOrNull { it.code == language }?.region
        return if (region.isNullOrBlank()) language else "$language-$region"
    }
}
