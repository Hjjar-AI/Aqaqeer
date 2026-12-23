package com.aqaqeer.app.ui

import androidx.lifecycle.SavedStateHandle
import com.aqaqeer.app.data.AvailabilityStatus
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseFilterStateTest {

    @Test fun initialSnapshotIsEmpty(): Unit = runTest {
        val state = BrowseFilterState(SavedStateHandle())
        val seen = mutableListOf<BrowseSnapshots>()
        backgroundScope.launch { state.browsing.collect { seen += it } }
        testScheduler.runCurrent()
        val first = seen.last()
        assertEquals("", first.query)
        assertEquals("", first.appliedQuery)
        assertFalse(first.filters.hasAny)
    }

    @Test fun savedInitialValuesAreHonored(): Unit = runTest {
        val handle = SavedStateHandle(mutableMapOf(
            "query" to "seed",
            "statuses" to arrayListOf("LOW"),
            "extraFilters" to arrayListOf("unpublished"),
        ))
        val state = BrowseFilterState(handle)
        val seen = mutableListOf<BrowseSnapshots>()
        backgroundScope.launch { state.browsing.collect { seen += it } }
        // The non-blank seed query holds the first combined snapshot until the debounce applies.
        testScheduler.advanceTimeBy(250)
        testScheduler.runCurrent()
        assertEquals("seed", seen.last().query)
        assertEquals("seed", seen.last().appliedQuery)
        assertEquals(setOf(AvailabilityStatus.LOW), seen.last().filters.statuses)
        assertTrue(seen.last().filters.unpublishedOnly)
    }

    @Test fun queryAppliesOnlyAfterDebounce(): Unit = runTest {
        val state = BrowseFilterState(SavedStateHandle())
        val seen = mutableListOf<BrowseSnapshots>()
        backgroundScope.launch { state.browsing.collect { seen += it } }
        testScheduler.runCurrent()
        state.setQuery("paracetamol")
        testScheduler.runCurrent()
        assertEquals("paracetamol", seen.last().query)
        assertEquals("", seen.last().appliedQuery)
        testScheduler.advanceTimeBy(249)
        assertEquals("", seen.last().appliedQuery)
        testScheduler.advanceTimeBy(1)
        testScheduler.runCurrent()
        assertEquals("paracetamol", seen.last().appliedQuery)
    }

    @Test fun rapidTypingCoalescesToLatestQuery(): Unit = runTest {
        val state = BrowseFilterState(SavedStateHandle())
        val seen = mutableListOf<BrowseSnapshots>()
        backgroundScope.launch { state.browsing.collect { seen += it } }
        testScheduler.runCurrent()
        state.setQuery("a")
        testScheduler.advanceTimeBy(100)
        state.setQuery("ab")
        testScheduler.advanceTimeBy(100)
        state.setQuery("abc")
        testScheduler.advanceTimeBy(250)
        testScheduler.runCurrent()
        assertTrue(seen.none { it.appliedQuery == "a" || it.appliedQuery == "ab" })
        assertEquals("abc", seen.last().appliedQuery)
    }

    @Test fun blankNormalizedQueryAppliesWithoutDebounceWait(): Unit = runTest {
        val state = BrowseFilterState(SavedStateHandle())
        val seen = mutableListOf<BrowseSnapshots>()
        backgroundScope.launch { state.browsing.collect { seen += it } }
        testScheduler.runCurrent()
        state.setQuery("abc")
        testScheduler.advanceTimeBy(250)
        testScheduler.runCurrent()
        assertEquals("abc", seen.last().appliedQuery)
        state.setQuery("   ")
        testScheduler.runCurrent()
        assertTrue(seen.last().appliedQuery.isBlank())
    }

    @Test fun statusTogglesAndAvailableOnlyPair(): Unit = runTest {
        val state = BrowseFilterState(SavedStateHandle())
        val seen = mutableListOf<BrowseSnapshots>()
        backgroundScope.launch { state.browsing.collect { seen += it } }
        testScheduler.runCurrent()
        state.toggleStatus(AvailabilityStatus.AVAILABLE)
        testScheduler.runCurrent()
        assertEquals(setOf(AvailabilityStatus.AVAILABLE), seen.last().filters.statuses)
        state.toggleStatus(AvailabilityStatus.AVAILABLE)
        testScheduler.runCurrent()
        assertTrue(seen.last().filters.statuses.isEmpty())
        state.toggleAvailableFilter()
        testScheduler.runCurrent()
        assertEquals(setOf(AvailabilityStatus.AVAILABLE, AvailabilityStatus.LOW), seen.last().filters.statuses)
        state.toggleAvailableFilter()
        testScheduler.runCurrent()
        assertTrue(seen.last().filters.statuses.isEmpty())
    }

    @Test fun quickCategoryReplacesSelectionAndClearFiltersResetsAll(): Unit = runTest {
        val state = BrowseFilterState(SavedStateHandle())
        val seen = mutableListOf<BrowseSnapshots>()
        backgroundScope.launch { state.browsing.collect { seen += it } }
        testScheduler.runCurrent()
        state.toggleStatus(AvailabilityStatus.OUT)
        state.toggleCategory("cat-1")
        state.toggleCategory("cat-2")
        state.toggleExtraFilter("expiry")
        state.toggleExtraFilter("fetched")
        testScheduler.runCurrent()
        assertEquals(setOf("cat-1", "cat-2"), seen.last().filters.categoryIds)
        assertTrue(seen.last().filters.expiringSoon)
        assertTrue(seen.last().filters.fetchedOnly)
        state.setQuickCategory("cat-3")
        testScheduler.runCurrent()
        assertEquals(setOf("cat-3"), seen.last().filters.categoryIds)
        assertEquals(setOf(AvailabilityStatus.OUT), seen.last().filters.statuses)
        assertTrue(seen.last().filters.expiringSoon)
        state.setQuickCategory(null)
        testScheduler.runCurrent()
        assertTrue(seen.last().filters.categoryIds.isEmpty())
        state.clearFilters()
        testScheduler.runCurrent()
        assertFalse(seen.last().filters.hasAny)
    }

    @Test fun togglesSurviveRecreationFromSameHandle(): Unit = runTest {
        val handle = SavedStateHandle()
        val first = BrowseFilterState(handle)
        first.setQuery("abc")
        first.toggleStatus(AvailabilityStatus.OUT)
        first.toggleCategory("cat-9")
        first.toggleExtraFilter("expiry")
        // A fresh delegate over the same handle (process-death restore) sees the same inputs.
        val restored = BrowseFilterState(handle)
        val seen = mutableListOf<BrowseSnapshots>()
        backgroundScope.launch { restored.browsing.collect { seen += it } }
        testScheduler.advanceTimeBy(250)
        testScheduler.runCurrent()
        assertEquals("abc", seen.last().appliedQuery)
        assertEquals(setOf(AvailabilityStatus.OUT), seen.last().filters.statuses)
        assertEquals(setOf("cat-9"), seen.last().filters.categoryIds)
        assertTrue(seen.last().filters.expiringSoon)
    }
}
