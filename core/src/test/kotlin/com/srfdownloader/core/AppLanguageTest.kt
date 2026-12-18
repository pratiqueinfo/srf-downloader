package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test
    fun followsGermanOrItalianAndDefaultsToFrench() {
        assertEquals(AppLanguage.FRENCH, AppLanguage.resolveDefault(null))
        assertEquals(AppLanguage.FRENCH, AppLanguage.resolveDefault(""))
        assertEquals(AppLanguage.FRENCH, AppLanguage.resolveDefault("en-US"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.resolveDefault("fr"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.resolveDefault("fr-CH"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.resolveDefault("id-ID"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.resolveDefault("de"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.resolveDefault("de-CH"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.resolveDefault("DE_AT"))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.resolveDefault("it"))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.resolveDefault("it-CH"))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.resolveDefault("IT_CH"))
    }
}
