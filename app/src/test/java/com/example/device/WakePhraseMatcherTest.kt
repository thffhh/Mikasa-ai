package com.example.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WakePhraseMatcherTest {
    @Test
    fun recognizesEnglishCompanionPhrases() {
        assertEquals("mikasa", WakePhraseMatcher.companionId("Hey Mikasa"))
        assertEquals("eren", WakePhraseMatcher.companionId("Hey Eren, are you there?"))
    }

    @Test
    fun recognizesBanglaCompanionPhrases() {
        assertEquals("mikasa", WakePhraseMatcher.companionId("হেই মিকাসা"))
        assertEquals("eren", WakePhraseMatcher.companionId("হে এরেন"))
    }

    @Test
    fun ignoresUnrelatedSpeech() {
        assertNull(WakePhraseMatcher.companionId("Open YouTube please"))
        assertNull(WakePhraseMatcher.companionId("Mikasa"))
    }
}
