package com.aqaqeer.app

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.aqaqeer.app.admin.SharingStatus
import com.aqaqeer.app.data.*
import com.aqaqeer.app.fixtures.M3Fixtures as F
import com.aqaqeer.app.fixtures.homeProjection
import com.aqaqeer.app.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import kotlin.math.abs

class RecentUiUpdatesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun clearFiltersLivesInsideSearchAndPreservesQueryInBothFieldVariants() {
        var filters by mutableStateOf(HomeFilters(categoryIds = setOf("category"), expiringSoon = true, fetchedOnly = true))
        var query by mutableStateOf(TextFieldValue("Needle", TextRange(2)))
        var compact by mutableStateOf(false)
        var mode by mutableStateOf(ThemeChoice.LIGHT)
        var opens = 0
        compose.setContent {
            AqaqeerTheme(mode) {
                Box(Modifier.width(320.dp)) {
                    HomeSearchControls(query, { query = it }, filters, { opens++ }, { filters = HomeFilters() },
                        compact = compact, showFetchedChip = true)
                }
            }
        }
        for (theme in listOf(ThemeChoice.LIGHT, ThemeChoice.DARK, ThemeChoice.AMOLED)) {
            for (bottom in listOf(false, true)) {
                compose.runOnIdle {
                    mode = theme; compact = bottom
                    filters = HomeFilters(categoryIds = setOf("category"), expiringSoon = true, fetchedOnly = true)
                }
                val clear = compose.onNodeWithTag("clear_filters")
                clear.assertIsDisplayed().assertContentDescriptionEquals(uiText(R.string.history_clear_filters_action))
                val field = compose.onNodeWithTag("search").fetchSemanticsNode().boundsInRoot
                val action = clear.fetchSemanticsNode().boundsInRoot
                assertTrue(action.left >= field.left && action.right <= field.right)
                assertTrue(action.top >= field.top && action.bottom <= field.bottom)
                clear.performClick()
                compose.runOnIdle {
                    assertEquals(HomeFilters(), filters)
                    assertEquals(TextFieldValue("Needle", TextRange(2)), query)
                }
                compose.onNodeWithTag("clear_filters").assertDoesNotExist()
                compose.onNodeWithContentDescription(uiText(R.string.home_filters_action), substring = true).performClick()
                compose.onNodeWithTag("clear_search").performClick()
                compose.runOnIdle { assertEquals("", query.text) }
                compose.runOnIdle { query = TextFieldValue("Needle", TextRange(2)) }
            }
        }
        compose.runOnIdle { assertEquals(6, opens) }
    }

    @Test fun clearingFiltersPreservesHomeSectionAndGrouping() {
        val catalog = F.catalog()
        var state by mutableStateOf(AppUiState(sectionId = catalog.sections.single().id, query = "Fixture", appliedQuery = "Fixture",
            filters = HomeFilters(categoryIds = setOf(catalog.medications.single().categoryId), fetchedOnly = true),
            homePreferences = HomePreferences(grouping = HomeGrouping.DOSAGE_FORM)))
        val before = state
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            HomeScreen(CatalogState.Ready(catalog, false), state, F.time,
                projection = homeProjection(catalog, state, readerStockOnly = true),
                actions = rememberHomeActions(HomeCallbacks({}, {}, {}, {}, { state = state.copy(filters = HomeFilters()) }, {}, {})))
        } }
        compose.onNodeWithTag("clear_filters").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(before.copy(filters = HomeFilters()), state) }
        compose.onNodeWithTag("search").assertTextContains("Fixture", substring = true)
        compose.onNodeWithTag("section_${catalog.sections.single().id}").assertIsSelected()
        compose.onNodeWithTag("med_Fixture medication").assertIsDisplayed()
    }

    @Test fun pharmacyTitleTimeAndPublishStayCenteredAndDoNotOverlapAtLargeRtlText() {
        var mode by mutableStateOf(ThemeChoice.LIGHT)
        var scale by mutableStateOf(1f)
        var ready by mutableStateOf(CatalogState.Ready(F.catalog(), false, lastSuccessfulRefreshAt = Instant.now().minusSeconds(3600),
            admin = true, pendingCount = 3))
        var reviews = 0; var details = 0
        val reviewLabel = uiText(R.string.publication_pending_review_action)
        val pendingCountLabel = uiText(R.string.publication_pending_count_format, "3")
        val publish = compose.onNodeWithContentDescription("$reviewLabel. $pendingCountLabel")
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                AqaqeerTheme(mode) {
                    Box(Modifier.width(320.dp)) {
                        AppTopBar("صيدلية ذات اسم طويل للمراجعة", null, ready, true, true, true, false,
                            false, false, false, SharingStatus(), { details++ }, {}, {}, { reviews++ }, { _, _ -> })
                    }
                }
            }
        }
        for (theme in listOf(ThemeChoice.LIGHT, ThemeChoice.DARK, ThemeChoice.AMOLED)) {
            for (fontScale in listOf(1f, 1.6f)) {
                compose.runOnIdle { mode = theme; scale = fontScale }
                val title = compose.onNodeWithTag("screen_title", useUnmergedTree = true)
                val time = compose.onNodeWithContentDescription(uiText(R.string.home_data_times_description), substring = true)
                title.assertIsDisplayed(); time.assertIsDisplayed(); publish.assertIsDisplayed()
                val t = title.fetchSemanticsNode().boundsInRoot
                val b = time.fetchSemanticsNode().boundsInRoot
                val p = publish.fetchSemanticsNode().boundsInRoot
                assertTrue("Title and time share the row center", abs(t.center.y - b.center.y) <= 2f)
                assertTrue("Time must not cover Publish", b.right <= p.left || p.right <= b.left)
                assertTrue("Title must not cover time", t.right <= b.left || b.right <= t.left)
                time.performClick(); publish.performClick()
            }
        }
        compose.runOnIdle { assertEquals(6, reviews); assertEquals(6, details) }
        compose.runOnIdle { ready = ready.copy(lastSuccessfulRefreshAt = Instant.now().minusSeconds(86_400)) }
        compose.onNodeWithContentDescription(uiText(R.string.home_data_times_description), substring = true).assertIsDisplayed()
        compose.runOnIdle { ready = ready.copy(admin = false, pendingCount = 0) }
        compose.onNodeWithContentDescription(reviewLabel, substring = true).assertDoesNotExist()
        compose.runOnIdle { ready = ready.copy(lastSuccessfulRefreshAt = null) }
        compose.onNodeWithContentDescription(uiText(R.string.home_never_refreshed_label), substring = true).assertIsDisplayed()
        compose.runOnIdle { ready = ready.copy(lifecycle = "LOCAL_DRAFT") }
        compose.onNodeWithContentDescription(uiText(R.string.publication_unpublished_local_draft_label), substring = true).assertIsDisplayed()
        compose.runOnIdle { ready = ready.copy(isDemo = true) }
        compose.onNodeWithContentDescription(uiText(R.string.home_demo_data_label), substring = true).assertIsDisplayed()
    }

    @Test fun sectionTitlesStayCenteredWhenSearchMatchesChange() {
        val sections = listOf(Section("first", "الأول"), Section("second", "الثاني"))
        var matches by mutableStateOf(emptySet<String>())
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            Box(Modifier.width(320.dp)) { HomeSectionsBar(sections, "first", {}, matches) }
        } }
        for (marked in listOf(emptySet(), setOf("first", "second"))) {
            compose.runOnIdle { matches = marked }
            for (section in sections) {
                val label = compose.onNodeWithText(section.nameAr, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                val tab = compose.onNodeWithTag("section_${section.id}").fetchSemanticsNode().boundsInRoot
                assertTrue(abs(label.center.x - tab.center.x) <= 2f)
            }
        }
    }

    @Test fun readerGuideIsARegularScrollablePageWithAllTwentyHeadings() {
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) { ReaderGuideScreen() } }
        val headings = listOf(R.string.reader_guide_purpose_heading, R.string.reader_guide_join_heading,
            R.string.reader_guide_home_heading, R.string.reader_guide_sections_heading, R.string.reader_guide_identity_heading,
            R.string.reader_guide_availability_heading, R.string.reader_guide_search_heading, R.string.reader_guide_filters_heading,
            R.string.reader_guide_grouping_heading, R.string.reader_guide_details_heading, R.string.reader_guide_expiry_heading,
            R.string.reader_guide_refresh_heading, R.string.reader_guide_changes_heading, R.string.reader_guide_appearance_heading,
            R.string.reader_guide_elsewhere_heading, R.string.reader_guide_navigation_heading, R.string.reader_guide_connection_heading,
            R.string.reader_guide_updates_heading, R.string.reader_guide_privacy_heading, R.string.reader_guide_troubleshooting_heading)
        for (heading in headings) {
            compose.onNodeWithTag("reader_guide").performScrollToNode(hasText(uiText(heading)))
            compose.onNodeWithText(uiText(heading)).assertIsDisplayed()
        }
        compose.onNodeWithTag("reader_guide").performScrollToNode(hasText(uiText(R.string.reader_guide_troubleshooting_3)))
        compose.onNodeWithText(uiText(R.string.reader_guide_troubleshooting_3)).assertIsDisplayed()
    }

    @Test fun welcomeKeepsRestoreInAdminAreaAndGuideAtTheBottom() {
        var destination: Route? = null
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            FormPage { WelcomeScreen({}, {}, { destination = Route.Create }, { destination = Route.Backup }, { destination = Route.ReaderGuide }) }
        } }
        compose.onNodeWithText(uiText(R.string.welcome_admin_heading)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(uiText(R.string.welcome_admin_restore_help)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(uiText(R.string.backup_restore_welcome_action)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(Route.Backup, destination) }
        compose.onNodeWithText(uiText(R.string.reader_guide_title)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(Route.ReaderGuide, destination) }
        compose.onNodeWithTag("create_pharmacy").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(Route.Create, destination) }
    }

    @Test fun aboutKeepsVersionAndContactWithoutRepeatingTheWordmarkTitleOrLegend() {
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) { AboutScreen {} } }
        compose.onNodeWithTag("about").assertIsDisplayed()
        compose.onAllNodesWithText(uiText(R.string.navigation_app_title)).assertCountEquals(0)
        compose.onAllNodesWithText(uiText(R.string.review_legend)).assertCountEquals(0)
        compose.onNodeWithText(bidi(BuildConfig.VERSION_NAME)).assertIsDisplayed()
        compose.onNodeWithTag("about").performScrollToNode(hasTestTag("developer_email"))
        compose.onNodeWithTag("developer_email").assertIsDisplayed()
    }

    @Test fun dosageGroupingCollapsesWithoutHidingOtherFormsOrLosingSearch() {
        val seed = F.catalog(); val original = seed.medications.single()
        val another = original.copy(id = F.otherPharmacyId, nameEn = "Fixture tablet",
            genericEn = "Fixture tablet", formId = CatalogSeeds.TABLET_FORM_ID)
        val catalog = seed.copy(medications = listOf(original, another), availability = seed.availability +
            Availability(another.id, seed.sections.single().id, AvailabilityStatus.AVAILABLE, F.time))
        val state = AppUiState(sectionId = seed.sections.single().id, query = "Fixture", appliedQuery = "Fixture",
            homePreferences = HomePreferences(grouping = HomeGrouping.DOSAGE_FORM))
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            HomeScreen(CatalogState.Ready(catalog, false), state, F.time,
                projection = homeProjection(catalog, state, readerStockOnly = true),
                actions = rememberHomeActions(HomeCallbacks({}, {}, {}, {}, {}, {}, {})))
        } }
        val label = catalog.formsById.getValue(CatalogSeeds.OTHER_FORM_ID).nameAr
        compose.onNodeWithText(label).performClick()
        compose.onNodeWithTag("med_Fixture medication").assertDoesNotExist()
        compose.onNodeWithTag("med_Fixture tablet").assertIsDisplayed()
        compose.onNodeWithTag("search").assertTextContains("Fixture", substring = true)
        compose.onNodeWithText(label).performClick()
        compose.onNodeWithTag("med_Fixture medication").assertIsDisplayed()
    }
}
