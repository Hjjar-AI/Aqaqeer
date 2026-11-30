package com.aqaqeer.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.aqaqeer.app.data.DisplayPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@dagger.hilt.android.testing.HiltAndroidTest
class BottomPlacementSettingsUiTest {
    @get:Rule(order = 0) val hilt = dagger.hilt.android.testing.HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun placementSwitch(tag: String): SemanticsNodeInteraction {
        compose.onNodeWithTag("settings").performScrollToNode(hasTestTag(tag))
        return compose.onNodeWithTag(tag)
    }

    @Test fun otherSectionHintsSwitchPersistsAcrossRecreationAndCanBeDisabled() {
        org.junit.Assume.assumeTrue(BuildConfig.IS_DEMO)
        val preferences = DisplayPreferences(compose.activity.applicationContext)
        val original = runBlocking { preferences.home.first() }
        try {
            runBlocking { preferences.setOtherSectionAvailability(false) }
            compose.waitUntil(15000) { compose.onAllNodesWithTag("home").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("home_menu").performClick()
            compose.onNodeWithText(uiText(R.string.navigation_settings_title)).performClick()
            compose.onNodeWithTag("settings").performScrollToNode(hasText(uiText(R.string.review_list_display)))
            compose.onNodeWithText(uiText(R.string.review_list_display)).performClick()
            placementSwitch("other_section_availability").assertIsOff().performClick()
            compose.waitUntil(10000) { runBlocking { preferences.home.first() }.showOtherSectionAvailability }
            compose.activityRule.scenario.recreate()
            compose.waitUntil(15000) { compose.onAllNodesWithTag("settings").fetchSemanticsNodes().isNotEmpty() }
            placementSwitch("other_section_availability").assertIsOn().performClick()
            compose.waitUntil(10000) { !runBlocking { preferences.home.first() }.showOtherSectionAvailability }
            val restored = runBlocking { DisplayPreferences(compose.activity.applicationContext).home.first() }
            assertEquals(original.copy(showOtherSectionAvailability = false), restored)
        } finally { runBlocking { preferences.setOtherSectionAvailability(original.showOtherSectionAvailability) } }
    }

    @Test fun independentSwitchesPersistAcrossActivityRecreationAndNewPreferenceReader() {
        org.junit.Assume.assumeTrue(BuildConfig.IS_DEMO)
        val preferences = DisplayPreferences(compose.activity.applicationContext)
        val original = runBlocking { preferences.home.first() }
        try {
            runBlocking { preferences.setSectionsAtBottom(true); preferences.setSearchAtBottom(true) }
            compose.waitUntil(15000) { compose.onAllNodesWithTag("home").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("home_menu").performClick()
            compose.onNodeWithText(uiText(R.string.navigation_settings_title)).assertIsDisplayed().performClick()
            compose.onNodeWithTag("settings").performScrollToNode(hasText(uiText(R.string.review_dates_placement)))
            compose.onNodeWithText(uiText(R.string.review_dates_placement)).performClick()
            placementSwitch("sections_at_bottom").assertIsOn().performClick()
            compose.waitUntil(10000) { !runBlocking { preferences.home.first() }.sectionsAtBottom }
            placementSwitch("search_at_bottom").assertIsOn().performClick()
            compose.waitUntil(10000) { !runBlocking { preferences.home.first() }.searchAtBottom }
            compose.activityRule.scenario.recreate()
            compose.waitUntil(15000) { compose.onAllNodesWithTag("settings").fetchSemanticsNodes().isNotEmpty() }
            placementSwitch("sections_at_bottom").assertIsOff()
            placementSwitch("search_at_bottom").assertIsOff()
            placementSwitch("sections_at_bottom").performClick()
            compose.waitUntil(10000) { runBlocking { preferences.home.first() }.sectionsAtBottom }
            val restored = runBlocking { DisplayPreferences(compose.activity.applicationContext).home.first() }
            assertTrue(restored.sectionsAtBottom); assertFalse(restored.searchAtBottom)
            assertEquals(original.copy(sectionsAtBottom = true, searchAtBottom = false), restored)
        } finally {
            runBlocking {
                preferences.setSectionsAtBottom(original.sectionsAtBottom)
                preferences.setSearchAtBottom(original.searchAtBottom)
            }
        }
    }
    @Test fun dosageFormGroupingPersistsAcrossRecreationAndCanBeDisabled() {
        org.junit.Assume.assumeTrue(BuildConfig.IS_DEMO)
        val preferences = DisplayPreferences(compose.activity.applicationContext)
        val original = runBlocking { preferences.home.first() }
        try {
            runBlocking { preferences.setGroupingEnabled(true); preferences.setGrouping(com.aqaqeer.app.data.HomeGrouping.CATEGORY) }
            compose.waitUntil(15000) { compose.onAllNodesWithTag("home").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("home_menu").performClick()
            compose.onNodeWithText(uiText(R.string.navigation_settings_title)).performClick()
            compose.onNodeWithTag("settings").performScrollToNode(hasText(uiText(R.string.review_list_display)))
            compose.onNodeWithText(uiText(R.string.review_list_display)).performClick()
            compose.onNodeWithTag("settings").performScrollToNode(hasTestTag("grouping_DOSAGE_FORM"))
            compose.onNodeWithTag("grouping_DOSAGE_FORM").performClick().assertIsSelected()
            compose.waitUntil(10000) { runBlocking { preferences.home.first() }.grouping == com.aqaqeer.app.data.HomeGrouping.DOSAGE_FORM }
            compose.activityRule.scenario.recreate()
            compose.waitUntil(15000) { compose.onAllNodesWithTag("settings").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("settings").performScrollToNode(hasTestTag("grouping_DOSAGE_FORM"))
            compose.onNodeWithTag("grouping_DOSAGE_FORM").assertIsSelected()
            compose.onAllNodesWithText(uiText(R.string.settings_grouping_scientific_letter_label)).assertCountEquals(0)
            compose.onNodeWithTag("settings").performScrollToNode(hasText(uiText(R.string.settings_grouping_label)))
            compose.onNodeWithText(uiText(R.string.settings_grouping_label)).assertIsOn().performClick()
            compose.waitUntil(10000) { !runBlocking { preferences.home.first() }.groupingEnabled }
            assertEquals(original.copy(grouping = com.aqaqeer.app.data.HomeGrouping.DOSAGE_FORM, groupingEnabled = false),
                runBlocking { DisplayPreferences(compose.activity.applicationContext).home.first() })
        } finally { runBlocking { preferences.setGrouping(original.grouping); preferences.setGroupingEnabled(original.groupingEnabled) } }
    }

    @Test fun readerGuideOpensFromDrawerSurvivesRecreationAndBackReturnsHome() {
        org.junit.Assume.assumeTrue(BuildConfig.IS_DEMO)
        compose.waitUntil(15000) { compose.onAllNodesWithTag("home").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("home_menu").performClick()
        compose.onNodeWithText(uiText(R.string.navigation_drawer_application_heading)).performScrollTo().performClick()
        val guide = compose.onNodeWithText(uiText(R.string.reader_guide_title))
        val about = compose.onNodeWithText(uiText(R.string.navigation_about_title))
        about.performScrollTo().assertIsDisplayed()
        guide.assertIsDisplayed()
        assertTrue(guide.fetchSemanticsNode().boundsInRoot.bottom <= about.fetchSemanticsNode().boundsInRoot.top)
        guide.performClick()
        compose.onNodeWithTag("reader_guide").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(15000) { compose.onAllNodesWithTag("reader_guide").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("back").performClick()
        compose.onNodeWithTag("home").assertIsDisplayed()
    }

}
