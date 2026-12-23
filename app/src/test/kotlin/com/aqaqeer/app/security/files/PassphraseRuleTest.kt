package com.aqaqeer.app.security.files

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PassphraseRuleTest {

    @Test fun lengthCountsCodePointsNotChars() {
        assertFalse(PassphraseRule.isValidLength("1234567"))
        assertTrue(PassphraseRule.isValidLength("12345678"))
        // Each emoji is one code point but two chars: 8 emoji pass, 7 do not.
        assertFalse(PassphraseRule.isValidLength("😀".repeat(7)))
        assertTrue(PassphraseRule.isValidLength("😀".repeat(8)))
        assertFalse(PassphraseRule.isValidLength("1234567".toCharArray()))
        assertTrue(PassphraseRule.isValidLength("12345678".toCharArray()))
    }

    @Test fun acceptableRequiresMatchingLongEnoughConfirmation() {
        assertTrue(PassphraseRule.isAcceptable("correct horse", "correct horse"))
        assertFalse(PassphraseRule.isAcceptable("correct horse", "correct Horse"))
        assertFalse(PassphraseRule.isAcceptable("short", "short"))
        assertFalse(PassphraseRule.isAcceptable("12345678", "123456789"))
    }

    @Test fun charArrayAcceptanceRejectsUnpairedSurrogates() {
        assertTrue(PassphraseRule.isAcceptable("12345678".toCharArray()))
        assertTrue(PassphraseRule.isAcceptable("😀".repeat(8).toCharArray()))
        assertFalse(PassphraseRule.isAcceptable("1234567\uD800".toCharArray()))
        assertFalse(PassphraseRule.isAcceptable("1234567\uDC00".toCharArray()))
        assertFalse(PassphraseRule.isAcceptable("1234\uD800123".toCharArray()))
        assertTrue(PassphraseRule.validSurrogates("😀😀".toCharArray()))
        assertFalse(PassphraseRule.validSurrogates("😀\uD800".toCharArray()))
    }
}
