package com.aqaqeer.app.ui

import com.aqaqeer.app.BuildConfig
import com.aqaqeer.app.R
import com.aqaqeer.app.uiPlural
import com.aqaqeer.app.uiText
import com.aqaqeer.app.admin.DemoSession
import com.aqaqeer.app.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

data class RefreshUiState(val busy: Boolean = false, val error: String? = null)

internal class PullRefreshResult(val pharmacyId: String, val outcome: RefreshOutcome) {
    val shownAt = android.os.SystemClock.elapsedRealtime()
}

internal data class RefreshFailure(val pharmacyId: String, val lastSuccess: Instant?, val message: String)

internal data class RefreshProgress(val busy: Boolean = false, val failure: RefreshFailure? = null) {
    fun presentation(ready: CatalogState.Ready?): RefreshUiState = RefreshUiState(
        busy = busy,
        error = failure?.takeIf {
            ready != null && ready.catalog.pharmacy?.pharmacyId == it.pharmacyId && ready.lastSuccessfulRefreshAt == it.lastSuccess
        }?.message,
    )
}

/**
 * Owns the catalog refresh job, its progress/error state and the pull-to-refresh outcome.
 * Everything it needs from the ViewModel arrives as lambdas so the controller has no lifecycle of its own.
 */
internal class RefreshController(
    private val scope: CoroutineScope,
    private val refreshes: SnapshotRefreshRepository,
    private val catalog: () -> CatalogState,
    private val route: () -> String,
    private val adminBusy: () -> Boolean,
    private val sharingBusy: () -> Boolean,
    private val online: () -> Boolean,
    private val hasActiveNetwork: () -> Boolean,
    private val feedback: MutableStateFlow<UiFeedback?>,
    private val runOfflineCommand: (suspend () -> Unit) -> Unit,
) {
    private val refreshState = MutableStateFlow(RefreshProgress())
    private val pullResult = MutableStateFlow<PullRefreshResult?>(null)
    val progress: StateFlow<RefreshProgress> = refreshState.asStateFlow()
    internal val pullRefreshResult: StateFlow<PullRefreshResult?> = pullResult.asStateFlow()
    private var refreshJob: Job? = null
    private var routeVisit = 0L

    fun cancel() { refreshJob?.cancel() }

    fun onRouteChanged() {
        routeVisit++
        pullResult.value = null
    }

    fun clearPullResult() { pullResult.value = null }

    internal suspend fun cancelReaderWorkIfIneligible() {
        if (BuildConfig.IS_DEMO) return
        try { refreshes.cancelReaderWorkIfIneligible() }
        catch (error: CancellationException) { throw error }
        catch (_: Exception) { /* The worker rechecks eligibility before contacting Telegram. */ }
    }

    fun refreshCatalog(automatic: Boolean = false) = refreshCatalog(automatic, fromPull = false)

    internal fun pullToRefresh() {
        pullResult.value = null
        refreshCatalog(automatic = false, fromPull = true)
    }

    internal fun dismissPullResult(result: PullRefreshResult) {
        pullResult.compareAndSet(result, null)
    }

    private fun refreshCatalog(automatic: Boolean, fromPull: Boolean) {
        val ready = catalog() as? CatalogState.Ready ?: return
        if (ready.restorePaused || ready.maintenancePaused || ready.lifecycle != "SHARED" ||
            ready.catalog.pharmacy == null || refreshJob?.isActive == true) return
        val origin = route()
        val visit = routeVisit
        val pharmacyId = ready.catalog.pharmacy.pharmacyId
        fun reportSuccess(result: RefreshOutcome) {
            if (automatic || route() != origin ||
                (catalog() as? CatalogState.Ready)?.catalog?.pharmacy?.pharmacyId != pharmacyId) return
            if (fromPull) {
                if (routeVisit == visit) pullResult.value = PullRefreshResult(pharmacyId, result)
            } else {
                feedback.value = UiFeedback(uiText(result.messageResource), origin)
            }
        }
        if (ready.isDemo) {
            if (!automatic && !adminBusy()) runOfflineCommand {
                DemoSession.refresh()
                reportSuccess(RefreshOutcome.UNCHANGED)
            }
            return
        }
        val offline = if (automatic) !online() else !hasActiveNetwork()
        if (adminBusy() || sharingBusy() || (offline && (ready.admin || !automatic))) {
            if (!automatic) feedback.value = UiFeedback(if (offline) uiText(R.string.logic_offline) else uiText(R.string.shared_operation_busy_message), route())
            return
        }
        val age = ready.lastSuccessfulRefreshAt?.let { java.time.Duration.between(it, Instant.now()).toMillis() }
        if (ready.admin && automatic && age != null && age in 0 until 5 * 60 * 1000L) return
        refreshJob = scope.launch {
            try {
                val result = if (ready.admin) {
                    refreshState.value = RefreshProgress(busy = true)
                    refreshes.refresh()
                } else {
                    refreshes.refreshReader(automatic) { refreshState.value = RefreshProgress(busy = true) }
                }
                result?.let(::reportSuccess)
            }
            catch (error: CancellationException) { throw error }
            catch (error: ReaderRefreshCooldown) {
                if (!automatic && route() == origin)
                    feedback.value = UiFeedback(uiPlural(R.plurals.logic_reader_refresh_cooldown,
                        error.minutesRemaining.toInt(), MedicationPresentation.displayDigits(error.minutesRemaining.toString())), origin)
            }
            catch (_: ReaderRefreshDeferred) {
                if (!automatic && route() == origin) feedback.value = UiFeedback(uiText(R.string.logic_offline), origin)
            }
            catch (error: Exception) {
                if ((catalog() as? CatalogState.Ready)?.catalog?.pharmacy?.pharmacyId == pharmacyId)
                    refreshState.value = RefreshProgress(failure = RefreshFailure(pharmacyId, ready.lastSuccessfulRefreshAt,
                        refreshMessage(error)))
            }
            finally { refreshState.update { it.copy(busy = false) } }
        }
    }
}
