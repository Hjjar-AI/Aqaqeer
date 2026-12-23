package com.aqaqeer.app.ui

import android.content.res.Resources
import android.os.SystemClock
import com.aqaqeer.app.AppStrings
import com.aqaqeer.app.R
import com.aqaqeer.app.data.CatalogState
import com.aqaqeer.app.data.ReaderRefreshCooldown
import com.aqaqeer.app.data.ReaderRefreshDeferred
import com.aqaqeer.app.data.RefreshOutcome
import com.aqaqeer.app.data.SnapshotRefreshRepository
import com.aqaqeer.app.fixtures.M3Fixtures as F
import io.mockk.*
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class RefreshControllerTest {
    // Local JVM tests do not start AqaqeerApplication. Stub only resource lookup and the
    // wall-clock read used by pull-result timestamps; guards/flows execute production code.
    @Before fun setupStubs() {
        val strings = mapOf(
            R.string.logic_offline to "offline-stub",
            R.string.shared_operation_busy_message to "busy-stub",
            R.string.logic_refresh_applied to "applied-stub",
            R.string.logic_refresh_current to "current-stub",
        )
        val resources = mockk<Resources>()
        every { resources.getString(any()) } answers { strings[firstArg()] ?: "stub" }
        every { resources.getQuantityString(any(), any()) } returns "cooldown-stub"
        mockkObject(AppStrings)
        every { AppStrings.resources } returns resources
        mockkStatic(SystemClock::class)
        every { SystemClock.elapsedRealtime() } returns 0L
    }
    @After fun restoreStubs() { unmockkStatic(SystemClock::class); unmockkObject(AppStrings) }

    private fun ready(admin: Boolean = true) = CatalogState.Ready(
        F.catalog(), isDemo = false, admin = admin, lastSuccessfulRefreshAt = F.time)

    private fun controller(
        scope: TestScope,
        repo: SnapshotRefreshRepository,
        catalog: () -> CatalogState,
        route: () -> String = { "home" },
        adminBusy: () -> Boolean = { false },
        sharingBusy: () -> Boolean = { false },
        online: () -> Boolean = { true },
        hasActiveNetwork: () -> Boolean = { true },
        feedback: MutableStateFlow<UiFeedback?> = MutableStateFlow(null),
    ) = RefreshController(scope, repo, catalog, route, adminBusy, sharingBusy, online,
        hasActiveNetwork, feedback) { }

    @Test fun refreshIsIgnoredUnlessSharedReadyStateAllowsIt(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        var state: CatalogState = CatalogState.Loading
        val controller = controller(this, repo, catalog = { state })
        controller.refreshCatalog()
        state = ready().copy(restorePaused = true)
        controller.refreshCatalog()
        state = ready().copy(maintenancePaused = true)
        controller.refreshCatalog()
        state = ready().copy(lifecycle = "LOCAL")
        controller.refreshCatalog()
        testScheduler.advanceUntilIdle()
        coVerify(exactly = 0) { repo.refresh() }
        coVerify(exactly = 0) { repo.refreshReader(any(), any(), any()) }
    }

    @Test fun automaticAdminRefreshSkipsFreshSync(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        val fresh = ready().copy(lastSuccessfulRefreshAt = Instant.now().minusSeconds(60))
        controller(this, repo, catalog = { fresh }).refreshCatalog(automatic = true)
        testScheduler.advanceUntilIdle()
        coVerify(exactly = 0) { repo.refresh() }
    }

    @Test fun manualRefreshWithoutNetworkReportsOffline(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        val feedback = MutableStateFlow<UiFeedback?>(null)
        controller(this, repo, catalog = { ready() }, hasActiveNetwork = { false },
            feedback = feedback).refreshCatalog()
        testScheduler.advanceUntilIdle()
        assertEquals("offline-stub", feedback.value?.message)
        assertEquals("home", feedback.value?.route)
        coVerify(exactly = 0) { repo.refresh() }
    }

    @Test fun manualAdminRefreshAppliesOutcomeFeedback(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refresh() } returns RefreshOutcome.APPLIED
        val feedback = MutableStateFlow<UiFeedback?>(null)
        val controller = controller(this, repo, catalog = { ready() }, feedback = feedback)
        controller.refreshCatalog()
        testScheduler.advanceUntilIdle()
        assertEquals("applied-stub", feedback.value?.message)
        assertFalse(controller.progress.value.busy)
        coVerify(exactly = 1) { repo.refresh() }
    }

    @Test fun pullResultIsScopedToPharmacyAndClearedOnRouteChange(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refresh() } returns RefreshOutcome.UNCHANGED
        val controller = controller(this, repo, catalog = { ready() })
        controller.pullToRefresh()
        testScheduler.advanceUntilIdle()
        val shown = controller.pullRefreshResult.value
        assertNotNull(shown)
        assertEquals(F.pharmacyId, shown!!.pharmacyId)
        assertEquals(RefreshOutcome.UNCHANGED, shown.outcome)
        controller.onRouteChanged()
        assertNull(controller.pullRefreshResult.value)
    }

    @Test fun readerCooldownWarnsManualOnly(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refreshReader(any(), any(), any()) } throws ReaderRefreshCooldown(7)
        val feedback = MutableStateFlow<UiFeedback?>(null)
        val controller = controller(this, repo, catalog = { ready(admin = false) }, feedback = feedback)
        controller.refreshCatalog(automatic = true)
        testScheduler.advanceUntilIdle()
        assertNull(feedback.value)
        controller.refreshCatalog()
        testScheduler.advanceUntilIdle()
        assertEquals("cooldown-stub", feedback.value?.message)
    }

    @Test fun readerDeferredReportsOfflineForManualOnly(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refreshReader(any(), any(), any()) } throws ReaderRefreshDeferred()
        val feedback = MutableStateFlow<UiFeedback?>(null)
        val controller = controller(this, repo, catalog = { ready(admin = false) }, feedback = feedback)
        controller.refreshCatalog(automatic = true)
        testScheduler.advanceUntilIdle()
        assertNull(feedback.value)
        controller.refreshCatalog()
        testScheduler.advanceUntilIdle()
        assertEquals("offline-stub", feedback.value?.message)
    }

    @Test fun refreshFailureRecordsPharmacyBoundProgress(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refresh() } throws RuntimeException("boom")
        val base = ready()
        val controller = controller(this, repo, catalog = { base })
        controller.refreshCatalog()
        testScheduler.advanceUntilIdle()
        val failure = controller.progress.value.failure
        assertNotNull(failure)
        assertEquals(F.pharmacyId, failure!!.pharmacyId)
        assertEquals(base.lastSuccessfulRefreshAt, failure.lastSuccess)
        assertFalse(controller.progress.value.busy)
        assertEquals(failure.message, controller.progress.value.presentation(base).error)
    }

    @Test fun refreshWhileBusyIsIgnored(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refresh() } coAnswers { delay(60_000); RefreshOutcome.APPLIED }
        val controller = controller(this, repo, catalog = { ready() })
        controller.refreshCatalog()
        controller.refreshCatalog()
        testScheduler.advanceUntilIdle()
        coVerify(exactly = 1) { repo.refresh() }
    }

    @Test fun manualRefreshWhileAdminBusyReportsBusy(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        val feedback = MutableStateFlow<UiFeedback?>(null)
        controller(this, repo, catalog = { ready() }, adminBusy = { true },
            feedback = feedback).refreshCatalog()
        testScheduler.advanceUntilIdle()
        assertEquals("busy-stub", feedback.value?.message)
        assertEquals("home", feedback.value?.route)
        coVerify(exactly = 0) { repo.refresh() }
    }

    @Test fun manualReaderRefreshAppliesUnchangedFeedback(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refreshReader(any(), any(), any()) } returns RefreshOutcome.UNCHANGED
        val feedback = MutableStateFlow<UiFeedback?>(null)
        controller(this, repo, catalog = { ready(admin = false) }, feedback = feedback).refreshCatalog()
        testScheduler.advanceUntilIdle()
        assertEquals("current-stub", feedback.value?.message)
        coVerify(exactly = 1) { repo.refreshReader(any(), any(), any()) }
    }

    @Test fun successFeedbackIsSuppressedAfterRouteChange(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refresh() } coAnswers { delay(60_000); RefreshOutcome.APPLIED }
        var route = "home"
        val feedback = MutableStateFlow<UiFeedback?>(null)
        val controller = controller(this, repo, catalog = { ready() }, route = { route }, feedback = feedback)
        controller.refreshCatalog()
        route = "details"
        testScheduler.advanceUntilIdle()
        assertNull(feedback.value)
    }

    @Test fun successFeedbackIsSuppressedAfterPharmacyChange(): Unit = runTest {
        val repo = mockk<SnapshotRefreshRepository>()
        coEvery { repo.refresh() } coAnswers { delay(60_000); RefreshOutcome.APPLIED }
        val base = ready()
        val other = base.copy(catalog = base.catalog.copy(
            pharmacy = base.catalog.pharmacy!!.copy(pharmacyId = F.otherPharmacyId)))
        var state: CatalogState = base
        val feedback = MutableStateFlow<UiFeedback?>(null)
        val controller = controller(this, repo, catalog = { state }, feedback = feedback)
        controller.refreshCatalog()
        state = other
        testScheduler.advanceUntilIdle()
        assertNull(feedback.value)
    }
}
