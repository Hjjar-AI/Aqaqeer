package com.aqaqeer.app.ui

import java.time.Instant
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class HomeRefreshTimeTest {
    @Test fun timeRemainsVisibleUntilTheExactTwentyFourHourBoundary() {
        val last = Instant.parse("2026-11-29T08:05:00Z")
        assertEquals("11:05 AM", homeRefreshTimeLabel(last, last, "Asia/Damascus"))
        assertEquals("11:05 AM", homeRefreshTimeLabel(last, last.plusSeconds(86_399).plusNanos(999_999_999), "Asia/Damascus"))
        assertNull(homeRefreshTimeLabel(last, last.plusSeconds(86_400), "Asia/Damascus"))
        assertNull(homeRefreshTimeLabel(last, last.plusSeconds(172_800), "Asia/Damascus"))
        assertNull(homeRefreshTimeLabel(last, last.minusNanos(1), "Asia/Damascus"))
    }

    @Test fun pharmacyTimezoneControlsTimeAndMidnightNoonUseTwelve() {
        val cases = listOf(
            "2026-11-30T21:05:00Z" to "12:05 AM",
            "2026-11-30T09:05:00Z" to "12:05 PM",
            "2026-11-30T08:05:00Z" to "11:05 AM",
            "2026-11-30T20:05:00Z" to "11:05 PM")
        for ((instant, expected) in cases) {
            val last = Instant.parse(instant)
            assertEquals(expected, homeRefreshTimeLabel(last, last.plusSeconds(30), "Asia/Damascus"))
        }
        val last = Instant.parse("2026-11-30T00:05:00Z")
        assertEquals("05:50 AM", homeRefreshTimeLabel(last, last.plusSeconds(1), "Asia/Kathmandu"))
        assertEquals("12:05 AM", homeRefreshTimeLabel(last, last.plusSeconds(1), "UTC"))
    }

    @Test fun westernDigitsAndAmPmAreIndependentOfDeviceLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-SY"))
            val last = Instant.parse("2026-11-30T10:07:00Z")
            assertEquals("01:07 PM", homeRefreshTimeLabel(last, last.plusSeconds(1), "Asia/Damascus"))
        } finally { Locale.setDefault(previous) }
    }

    @Test fun daylightSavingDayDoesNotReplaceTheElapsedTwentyFourHourRule() {
        val last = Instant.parse("2026-11-01T05:30:00Z")
        assertEquals("01:30 AM", homeRefreshTimeLabel(last, last.plusSeconds(86_399), "America/New_York"))
        assertNull(homeRefreshTimeLabel(last, last.plusSeconds(86_400), "America/New_York"))
    }
}
