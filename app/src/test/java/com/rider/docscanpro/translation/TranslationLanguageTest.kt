package com.rider.docscanpro.translation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TranslationLanguageTest {
    @Test fun englishAndHindiUseMlKitLanguageCodes() {
        assertEquals("en", TranslationLanguage.ENGLISH.mlKitCode)
        assertEquals("hi", TranslationLanguage.HINDI.mlKitCode)
    }

    @Test fun supportedDirectionsAreDistinct() {
        assertNotEquals(TranslationLanguage.ENGLISH, TranslationLanguage.HINDI)
        assertNotEquals(TranslationLanguage.HINDI, TranslationLanguage.ENGLISH)
    }
}
