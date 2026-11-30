package com.aqaqeer.app.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.junit.Assert.*
import org.junit.Test

class DisplayGroupingPreferencesTest {
    @Test fun absentPreferencesUseTheSameEnabledCategoryDefaultsAsTheUiModel() {
        val decoded = DisplayPreferences.decodeHomePreferences(emptyPreferences())
        assertEquals(HomePreferences(), decoded)
        assertTrue(decoded.groupingEnabled)
        assertEquals(HomeGrouping.CATEGORY, decoded.grouping)
        assertEquals(HomeSort.SCIENTIFIC_NAME, decoded.sort)
    }

    @Test fun removedLetterModeFallsBackWithoutOverwritingExplicitDisabledOrSort() {
        val decoded = DisplayPreferences.decodeHomePreferences(preferencesOf(
            stringPreferencesKey("home_grouping") to "SCIENTIFIC_LETTER",
            booleanPreferencesKey("home_grouping_enabled") to false,
            stringPreferencesKey("home_sort") to "ENGLISH_NAME"))
        assertFalse(decoded.groupingEnabled)
        assertEquals(HomeGrouping.CATEGORY, decoded.grouping)
        assertEquals(HomeSort.ENGLISH_NAME, decoded.sort)
    }

    @Test fun supportedModesAndExplicitToggleValuesRetainIndependentDisplayChoices() {
        for (mode in HomeGrouping.entries) for (enabled in listOf(false, true)) {
            val decoded = DisplayPreferences.decodeHomePreferences(preferencesOf(
                stringPreferencesKey("home_grouping") to mode.name,
                booleanPreferencesKey("home_grouping_enabled") to enabled,
                stringPreferencesKey("home_sort") to "ARABIC_NAME",
                booleanPreferencesKey("home_sections_at_bottom") to false,
                booleanPreferencesKey("home_search_at_bottom") to true,
                booleanPreferencesKey("home_two_columns") to false))
            assertEquals(HomePreferences(sort = HomeSort.ARABIC_NAME, groupingEnabled = enabled, grouping = mode,
                sectionsAtBottom = false, searchAtBottom = true, twoColumns = false), decoded)
        }
    }
}
