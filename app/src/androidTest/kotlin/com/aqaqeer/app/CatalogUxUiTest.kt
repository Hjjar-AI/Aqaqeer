package com.aqaqeer.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.aqaqeer.app.admin.SharingStatus
import com.aqaqeer.app.data.*
import com.aqaqeer.app.fixtures.M3Fixtures as F
import com.aqaqeer.app.fixtures.homeProjection
import com.aqaqeer.app.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import java.time.Instant
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

class CatalogUxUiTest {
    @get:Rule(order = 0) val compose = createComposeRule()
    @get:Rule(order = 1) val captures = TestRule { base, description ->
        if (BuildConfig.IS_DEMO) CiFailureCaptureRule().apply(base, description) else base
    }

    private val source = F.catalog()
    private val section = source.sections.single()
    private val sourceMedication = source.medications.single()
    private val noActions = HomeCallbacks({}, {}, {}, {}, {}, {}, {})

    @Composable
    private fun Home(
        catalog: CatalogSnapshot,
        state: AppUiState,
        callbacks: HomeCallbacks,
        lastRefresh: Instant? = Instant.now(),
        admin: Boolean = false,
        pullResult: PullRefreshResult? = null,
    ) {
        Box(Modifier.width(320.dp)) {
            HomeScreen(CatalogState.Ready(catalog, false, lastSuccessfulRefreshAt = lastRefresh, admin = admin),
                state, F.time, projection = homeProjection(catalog, state, readerStockOnly = !admin),
                actions = rememberHomeActions(callbacks), pullResult = pullResult)
        }
    }

    private fun deletedNames(): List<String> = (1..4).map { "دواء محذوف $it" }

    private fun openRemovedList() = compose.onNodeWithText(uiText(R.string.home_removed_show_all)).assertIsDisplayed().performClick()

    @Test fun removedPreviewShowsAllAndDismissalResetsForChangedNames() {
        val id = UUID.randomUUID().toString()
        val catalog = source.copy(pharmacy = requireNotNull(source.pharmacy).copy(pharmacyId = id))
        val names = deletedNames()
        var state by mutableStateOf(AppUiState(
            filters = HomeFilters(fetchedOnly = true), fetchedRemoved = names, fetchedIds = setOf(sourceMedication.id),
        ))
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) { Home(catalog, state, noActions) } }
        try {
            compose.onNodeWithText(uiText(R.string.review_removed_heading)).assertIsDisplayed()
            compose.onNodeWithText(uiText(R.string.review_removed_help)).assertIsDisplayed()
            names.take(3).forEach { compose.onNodeWithText(bidi(it)).assertIsDisplayed() }
            compose.onNodeWithText(bidi(names.last())).assertDoesNotExist()
            compose.onNodeWithContentDescription(uiText(R.string.home_whats_new_count_description, "5"))
                .assertIsSelected().assertHasClickAction()
            openRemovedList()
            compose.onNode(isDialog()).assertIsDisplayed()
            compose.onNodeWithText(bidi(names.last())).assertIsDisplayed()
            compose.onNodeWithText(uiText(R.string.shared_close_action)).performClick()
            compose.onNodeWithContentDescription(uiText(R.string.home_removed_dismiss)).performClick()
            compose.onNodeWithText(uiText(R.string.review_removed_heading)).assertDoesNotExist()
            compose.runOnIdle { state = state.copy(filters = state.filters.copy(fetchedOnly = false)) }
            compose.runOnIdle { state = state.copy(filters = state.filters.copy(fetchedOnly = true)) }
            compose.onNodeWithText(uiText(R.string.review_removed_heading)).assertDoesNotExist()
            compose.runOnIdle { state = state.copy(fetchedRemoved = listOf("دواء محذوف إضافي") + names.drop(1)) }
            compose.onNodeWithText(bidi("دواء محذوف إضافي")).assertIsDisplayed()
            compose.runOnIdle { state = state.copy(appliedQuery = "Fixture", query = "Fixture") }
            compose.onNodeWithText(uiText(R.string.review_removed_heading)).assertDoesNotExist()
        } finally {
            compose.runOnIdle { UiSession.reconcile(listOf(id, "removed-medications"), emptyMap()) }
        }
    }

    @Test fun whatsNewEmptyActionKeepsSearchAndOtherFilters() {
        val query = "Fixture"
        val filters = HomeFilters(categoryIds = setOf(sourceMedication.categoryId), fetchedOnly = true)
        var state by mutableStateOf(AppUiState(query = query, appliedQuery = query, filters = filters))
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            Home(source, state, noActions.copy(toggleExtraFilter = { key ->
                assertEquals("fetched", key)
                state = state.copy(filters = state.filters.copy(fetchedOnly = !state.filters.fetchedOnly))
            }))
        } }
        compose.onNodeWithContentDescription(uiText(R.string.review_whats_new)).assertIsSelected()
        compose.onNodeWithText(uiText(R.string.home_whats_new_empty)).assertIsDisplayed()
        compose.runOnIdle { state = state.copy(fetchedIds = setOf("changed-in-another-section")) }
        compose.onNodeWithText(uiText(R.string.home_whats_new_no_matches)).assertIsDisplayed()
        compose.onNodeWithText(uiText(R.string.home_whats_new_turn_off)).performClick()
        compose.runOnIdle {
            assertEquals(filters.copy(fetchedOnly = false), state.filters)
            assertEquals(query, state.query)
            assertEquals(query, state.appliedQuery)
        }
        compose.onNodeWithContentDescription(uiText(R.string.home_whats_new_count_description, "1")).assertIsNotSelected()
        compose.onNodeWithTag("med_Fixture medication").assertIsDisplayed()
        compose.onNodeWithTag("clear_filters").assertIsDisplayed()
    }

    @Test fun fullRemovalDialogClosesWhenARefreshLeavesOnlyThreeNames() {
        val names = deletedNames()
        var state by mutableStateOf(AppUiState(
            filters = HomeFilters(fetchedOnly = true), fetchedRemoved = names.take(3),
        ))
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) { Home(source, state, noActions) } }
        compose.onNodeWithText(bidi(names[2])).assertIsDisplayed()
        compose.onNodeWithText(uiText(R.string.home_removed_show_all)).assertDoesNotExist()
        compose.runOnIdle { state = state.copy(fetchedRemoved = names) }
        openRemovedList()
        compose.onNode(isDialog()).assertIsDisplayed()
        compose.onNodeWithText(bidi(names.last())).assertIsDisplayed()
        compose.runOnIdle { state = state.copy(fetchedRemoved = names.take(3), fetchedIds = setOf(sourceMedication.id)) }
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText(bidi(names.last())).assertDoesNotExist()
        compose.onNodeWithText(uiText(R.string.home_removed_show_all)).assertDoesNotExist()
        compose.onNodeWithContentDescription(uiText(R.string.home_whats_new_count_description, "4"))
            .assertIsSelected().assertHasClickAction()
    }

    @Test fun pullShowsAppliedUnchangedAndFailureWithSavedData() {
        val refreshFailure = "تعذّر الاتصال بالصيدلية التجريبية"
        var state by mutableStateOf(AppUiState())
        var result by mutableStateOf<PullRefreshResult?>(null)
        var pulls = 0
        val callbacks = noActions.copy(refresh = {}, pullRefresh = {
            pulls++
            result = when (pulls) {
                1 -> PullRefreshResult(F.pharmacyId, RefreshOutcome.APPLIED)
                2 -> PullRefreshResult(F.pharmacyId, RefreshOutcome.UNCHANGED)
                else -> null
            }
            if (pulls == 3) state = state.copy(refresh = RefreshUiState(error = refreshFailure))
        })
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            Home(source, state, callbacks, pullResult = result)
        } }
        fun pull() = compose.onNodeWithTag("home").performTouchInput {
            swipeDown(startY = 10f, endY = height.toFloat() - 10f, durationMillis = 500)
        }
        for (resource in listOf(R.string.logic_refresh_applied, R.string.logic_refresh_current)) {
            pull()
            compose.onNodeWithText(uiText(resource)).assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        }
        pull()
        compose.onNodeWithText(uiText(R.string.logic_refresh_current)).assertDoesNotExist()
        compose.onNodeWithText(uiText(R.string.home_refresh_failed_notice)).performClick()
        compose.onNodeWithTag("refresh_error").performScrollTo().assertTextEquals(refreshFailure)
        compose.onNodeWithTag("home").performScrollToNode(hasTestTag("med_Fixture medication"))
        compose.onNodeWithTag("med_Fixture medication").assertIsDisplayed()
        compose.runOnIdle { assertEquals(3, pulls) }
    }

    @Test fun firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog() {
        var catalog by mutableStateOf(source.copy(medications = emptyList(), availability = emptyList()))
        var state by mutableStateOf(AppUiState(online = false))
        var lastRefresh by mutableStateOf<Instant?>(null)
        var requests = 0
        val keyboardVisible = AtomicBoolean(false)
        compose.setContent {
            val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            SideEffect { keyboardVisible.set(imeVisible) }
            AqaqeerTheme(ThemeChoice.LIGHT) {
                Box(Modifier.fillMaxSize().imePadding()) {
                    Home(catalog, state, noActions.copy(refresh = { requests++ }, setQuery = {
                        state = state.copy(query = it, appliedQuery = it)
                    }), lastRefresh = lastRefresh)
                }
            }
        }
        compose.onNodeWithText(uiText(R.string.home_first_refresh_title)).assertIsDisplayed()
        compose.onNodeWithText(uiText(R.string.home_first_refresh_offline_help)).assertIsDisplayed()
        compose.onNodeWithTag("refresh_catalog").assertIsNotEnabled()
        compose.runOnIdle { state = state.copy(online = true) }
        compose.onNodeWithTag("refresh_catalog").assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals(1, requests)
            lastRefresh = Instant.now()
            state = state.copy(online = false)
        }
        compose.onNodeWithText(uiText(R.string.home_first_refresh_title)).assertDoesNotExist()
        compose.onNodeWithText(uiText(R.string.home_empty_catalog_title)).assertIsDisplayed()
        compose.onNodeWithText(uiText(R.string.home_offline_notice)).assertIsDisplayed()
        compose.runOnIdle { catalog = source }
        val search = compose.onNodeWithTag("search")
        search.performTextReplacement("no match")
        compose.onNodeWithTag("med_Fixture medication").assertDoesNotExist()
        search.performTextReplacement("Fixture")
        search.performImeAction()
        search.assertIsNotFocused()
        compose.waitUntil(10_000) { !keyboardVisible.get() }
        search.assertTextContains("Fixture", substring = true)
        compose.onNodeWithTag("home").performScrollToNode(hasTestTag("med_Fixture medication"))
        compose.onNodeWithTag("med_Fixture medication").assertIsDisplayed()
    }

    @Test fun publicationButtonExposesFourStatesWithPendingCount() {
        var ready by mutableStateOf(CatalogState.Ready(source, false, admin = true, pendingCount = 3,
            hasPublicationConnection = true))
        var sharing by mutableStateOf(SharingStatus())
        var reviews = 0
        val label = uiText(R.string.publication_pending_review_action) + ". " +
            uiText(R.string.publication_pending_count_format, "3")
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) { Box(Modifier.width(320.dp)) {
            AppTopBar("صيدلية الاختبار", null, ready, true, true, true, false,
                false, false, false, sharing, {}, {}, {}, { reviews++ }, { _, _ -> })
        } } }
        val publish = compose.onNodeWithContentDescription(label)
        fun assertState(resource: Int) = publish.assertIsDisplayed().assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, uiText(resource)))
        assertState(R.string.publication_toolbar_ready)
        compose.runOnIdle { ready = ready.copy(hasPublicationConnection = false) }
        assertState(R.string.publication_pending_setup_required_message)
        compose.runOnIdle { ready = ready.copy(hasPublicationConnection = true, uncertain = true) }
        assertState(R.string.home_publication_review_notice)
        compose.runOnIdle { sharing = SharingStatus(busy = true) }
        assertState(R.string.home_publication_progress_notice)
        publish.performClick()
        compose.runOnIdle { assertEquals(1, reviews) }
        val noPending = compose.onNodeWithContentDescription(uiText(R.string.publication_pending_review_action) + ". " +
            uiText(R.string.publication_pending_count_format, "0"))
        compose.runOnIdle { ready = ready.copy(pendingCount = 0) }
        noPending.assertIsDisplayed().assert(SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription, uiText(R.string.home_publication_progress_notice)))
        compose.runOnIdle { sharing = SharingStatus() }
        noPending.assertIsDisplayed().assert(SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription, uiText(R.string.home_publication_review_notice)))
        compose.runOnIdle { ready = ready.copy(uncertain = false) }
        noPending.assertDoesNotExist()
    }

    @Test fun quickSaveOutlinesOnlyCommittedCardWithoutMovingIt() {
        val neighbor = sourceMedication.copy(id = "neighbor", nameEn = "Neighbor medication", genericEn = "Neighbor medication")
        var catalog by mutableStateOf(source.copy(medications = source.medications + neighbor,
            availability = source.availability + Availability(neighbor.id, section.id, AvailabilityStatus.AVAILABLE, F.time)))
        var primary = Color.Unspecified
        var applyCommit: (() -> Unit)? = null
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            val accent = MaterialTheme.colorScheme.primary
            SideEffect { primary = accent }
            Home(catalog, AppUiState(homePreferences = HomePreferences(twoColumns = true)), noActions.copy(
                saveAvailability = { selection, status, complete ->
                    assertEquals(section.id, selection.section.id)
                    assertEquals(listOf(sourceMedication.id), selection.medications.map { it.id })
                    assertEquals(AvailabilityStatus.LOW, status)
                    applyCommit = {
                        catalog = catalog.copy(availability = catalog.availability.map {
                            if (it.medicationId == sourceMedication.id && it.sectionId == section.id) it.copy(status = status) else it
                        })
                        complete()
                    }
                }), admin = true)
        } }
        val target = compose.onNodeWithTag("med_Fixture medication")
        val other = compose.onNodeWithTag("med_Neighbor medication")
        val position = target.fetchSemanticsNode().boundsInRoot
        fun hasTopOutline(node: SemanticsNodeInteraction): Boolean {
            val pixels = node.captureToImage().toPixelMap()
            return (0 until minOf(3, pixels.height)).any { y ->
                val color = pixels[pixels.width / 2, y]
                abs(color.red - primary.red) < 0.02f && abs(color.green - primary.green) < 0.02f &&
                    abs(color.blue - primary.blue) < 0.02f
            }
        }
        assertFalse(hasTopOutline(target))
        compose.onNode(hasContentDescription(MedicationPresentation.statusLabel(AvailabilityStatus.AVAILABLE), substring = true) and
            hasAnyAncestor(hasTestTag("med_Fixture medication")), useUnmergedTree = true).performClick()
        compose.onNodeWithText(MedicationPresentation.statusLabel(AvailabilityStatus.LOW)).performClick()
        compose.runOnIdle { assertNotNull(applyCommit) }
        assertFalse(hasTopOutline(target))
        compose.mainClock.autoAdvance = false
        try {
            compose.runOnIdle { requireNotNull(applyCommit).invoke() }
            compose.mainClock.advanceTimeBy(80)
            assertTrue("The committed card should have the accent outline", hasTopOutline(target))
            assertFalse("The adjacent card should not be highlighted", hasTopOutline(other))
            assertEquals(position.top, target.fetchSemanticsNode().boundsInRoot.top, 1f)
            compose.mainClock.advanceTimeBy(700)
            assertFalse("The outline should clear after the confirmation", hasTopOutline(target))
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun sectionSwipesSlideInBothDirectionsWithAnimationsEnabled() = sectionSwipes(animate = true)

    @Test fun sectionSwipesSwitchWithoutOffsetWithAnimationsDisabled() = sectionSwipes(animate = false)

    @Test fun sectionSwipesRespectDrawerEdgeShortDragsAndSectionBoundaries() {
        val sections = listOf(section, Section("next", "قسم آخر"))
        var selected by mutableStateOf(sections.first())
        var allowed by mutableStateOf(true)
        var switches = 0
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.size(320.dp, 120.dp).sectionSwipe(allowed, sections, selected) { change ->
                    selected = sections.single { it.id == change.to }
                    switches++
                }.testTag("swipe_bounds"))
            }
        }
        val surface = compose.onNodeWithTag("swipe_bounds")
        surface.performTouchInput { swipeLeft(startX = width * .8f, endX = width * .2f) }
        surface.performTouchInput { swipeRight(startX = width * .4f, endX = width * .48f) }
        compose.runOnIdle { assertEquals(0, switches) }
        surface.performTouchInput { swipeRight(startX = width * .2f, endX = width * .8f) }
        compose.runOnIdle { assertEquals(sections.last(), selected); assertEquals(1, switches) }
        surface.performTouchInput { swipeRight(startX = width * .2f, endX = width * .8f) }
        surface.performTouchInput { swipeLeft(startX = width - 2f, endX = width * .2f) }
        compose.runOnIdle { assertEquals(sections.last(), selected); assertEquals(1, switches); allowed = false }
        surface.performTouchInput { swipeLeft(startX = width * .8f, endX = width * .2f) }
        compose.runOnIdle { assertEquals(1, switches); allowed = true }
        surface.performTouchInput { swipeLeft(startX = width * .8f, endX = width * .2f) }
        compose.runOnIdle { assertEquals(sections.first(), selected); assertEquals(2, switches) }
    }

    private fun sectionSwipes(animate: Boolean) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("The owned CI emulator must use the requested animation setting", animate, animationsEnabled(context))
        val sections = listOf(section, Section("next", "قسم آخر"))
        var selected by mutableStateOf(sections.first())
        var layout by mutableStateOf(LayoutDirection.Rtl)
        var slide by mutableStateOf<SectionSlide?>(null)
        var projectionReady by mutableStateOf(true)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layout) {
                Box(Modifier.size(320.dp, 120.dp).sectionSwipe(true, sections, selected) { change ->
                    slide = change
                    selected = sections.single { it.id == change.to }
                }.testTag("section_swipe_viewport"), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(220.dp, 90.dp).slideSection(slide, selected.id, projectionReady) { slide = null }
                        .testTag("section_swipe_moving"))
                }
            }
        }
        val viewport = compose.onNodeWithTag("section_swipe_viewport")
        val moving = compose.onNodeWithTag("section_swipe_moving")
        fun swipe(right: Boolean, expected: Section, waitForProjection: Boolean = false) {
            val restingX = moving.fetchSemanticsNode().boundsInRoot.left
            if (waitForProjection) compose.runOnIdle { projectionReady = false }
            viewport.performTouchInput {
                if (right) swipeRight(startX = width * .15f, endX = width * .85f)
                else swipeLeft(startX = width * .85f, endX = width * .15f)
            }
            compose.mainClock.advanceTimeBy(48)
            compose.runOnIdle { assertEquals(expected, selected) }
            val offset = moving.fetchSemanticsNode().boundsInRoot.left - restingX
            if (animate) {
                assertTrue("The incoming grid should approach from the swipe origin", if (right) offset < -1f else offset > 1f)
            } else assertEquals(0f, offset, 1f)
            if (waitForProjection) {
                compose.mainClock.advanceTimeBy(240)
                assertEquals(restingX + offset, moving.fetchSemanticsNode().boundsInRoot.left, 1f)
                compose.runOnIdle { projectionReady = true }
            }
            compose.mainClock.advanceTimeBy(240)
            assertEquals(restingX, moving.fetchSemanticsNode().boundsInRoot.left, 1f)
        }
        compose.mainClock.autoAdvance = false
        try {
            swipe(true, sections.last(), waitForProjection = animate)
            swipe(false, sections.first())
            compose.runOnIdle { layout = LayoutDirection.Ltr }
            compose.mainClock.advanceTimeByFrame()
            swipe(false, sections.last())
            swipe(true, sections.first())
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun capturesRemovedCatalogAtLargeArabicTextInSelectedTheme() {
        check(BuildConfig.IS_DEMO)
        val theme = ThemeChoice.valueOf(requireNotNull(InstrumentationRegistry.getArguments().getString("ciTheme")))
        var fontScale = 0f
        var direction = LayoutDirection.Ltr
        val medications = source.medications + (1..95).map { index ->
            sourceMedication.copy(id = "changed-$index", nameEn = "Changed fixture $index", genericEn = "Changed fixture $index")
        }
        val catalog = source.copy(medications = medications, availability = medications.map {
            Availability(it.id, section.id, AvailabilityStatus.AVAILABLE, F.time)
        })
        val state = AppUiState(filters = HomeFilters(fetchedOnly = true), fetchedRemoved = deletedNames(),
            fetchedIds = medications.map { it.id }.toSet())
        compose.setContent { AqaqeerTheme(theme) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val layout = LocalLayoutDirection.current
            SideEffect { fontScale = density.fontScale; direction = layout }
            Home(catalog, state, noActions)
        } }
        compose.onNodeWithText(uiText(R.string.review_removed_heading)).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(LayoutDirection.Rtl, direction)
            assertTrue("The requested large font scale should be applied", fontScale >= 1.29f)
        }
        compose.onNodeWithContentDescription(uiText(R.string.home_whats_new_count_description, "100"))
            .assertIsDisplayed().assertIsSelected()
        captureCiScreen("catalog-ux-${theme.name.lowercase()}-removed")
        openRemovedList()
        compose.onNode(isDialog()).assertIsDisplayed()
        compose.onNodeWithText(bidi(deletedNames().last())).assertIsDisplayed()
        captureCiScreen("catalog-ux-${theme.name.lowercase()}-show-all")
    }
}
