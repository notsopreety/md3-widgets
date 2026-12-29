package dev.md3.widgets.engine

/** The languages of the translator, by their codes. */
object Languages {
    val all = listOf("en", "es", "de", "fr", "it", "pt", "nl", "pl", "tr", "ru", "uk", "ar", "hi", "bn", "ur", "id", "ja", "ko", "zh-CN", "vi", "sv", "el")
        .associateWith { java.util.Locale.forLanguageTag(it).getDisplayLanguage(java.util.Locale.ENGLISH) }

    fun name(code: String) = if (code == "auto") "Detect" else all[code] ?: java.util.Locale.forLanguageTag(code).getDisplayLanguage(java.util.Locale.ENGLISH).ifEmpty { code }
}
