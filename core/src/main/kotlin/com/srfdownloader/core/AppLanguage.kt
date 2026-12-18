package com.srfdownloader.core

object AppLanguage {
    const val FRENCH = "fr"
    const val GERMAN = "de"
    const val ITALIAN = "it"

    fun resolveDefault(languageTag: String?): String {
        val tag = languageTag
            ?.trim()
            ?.lowercase()
            ?.replace('_', '-')
            .orEmpty()
        return when {
            tag == GERMAN || tag.startsWith("$GERMAN-") -> GERMAN
            tag == ITALIAN || tag.startsWith("$ITALIAN-") -> ITALIAN
            else -> FRENCH
        }
    }
}
