package com.aqaqeer.app.ui

import com.aqaqeer.app.uiText

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aqaqeer.app.R
import com.aqaqeer.app.data.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun HomeRoute(state: AppUiState, catalogState: CatalogState.Ready, viewModel: CatalogViewModel, now: java.time.Instant,
    adminBusy: Boolean, adminMessage: String?, availabilitySavedId: String?, sharing: com.aqaqeer.app.admin.SharingStatus,
    dualPane: Boolean, homeModalOpen: Boolean, dataTimesOpen: Boolean,
    onHomeModalChanged: (Boolean) -> Unit, canOpenHomeModal: () -> Boolean, navigate: (Route) -> Unit, back: () -> Unit,
    medicationActions: @Composable (CatalogState.Ready, Medication) -> Unit) {
    val uiText = rememberUiText()

    val selectedMedication = (state.destination as? Route.Medication)?.id
    val medication = catalogState.catalog.medications.firstOrNull { it.id == selectedMedication }
    val showReminder = catalogState.backupReminderAt != null
    val noticeHeader: (@Composable (Set<NoticeKind>) -> Unit)? = if (catalogState.maintenancePaused || catalogState.restorePaused ||
        showReminder || catalogState.admin && !catalogState.isDemo && catalogState.lifecycle == "LOCAL_DRAFT") ({ visible ->
        if (catalogState.maintenancePaused && NoticeKind.MAINTENANCE in visible) {
            InformationCard(uiText(R.string.maintenance_publication_paused_title), uiText(R.string.maintenance_paused_browsing_help))
            NavigationCard(uiText(R.string.maintenance_continue_action), { navigate(Route.Maintenance) })
        }
        if (catalogState.restorePaused && NoticeKind.RESTORE in visible) {
            InformationCard(uiText(R.string.backup_restore_publication_paused_title), uiText(R.string.backup_restore_paused_browsing_help))
            NavigationCard(uiText(R.string.backup_review_restore_action), { navigate(Route.Backup) })
        }
        if (showReminder && NoticeKind.BACKUP in visible) DueBackupReminder(catalogState,
            { navigate(Route.Backup) }, { viewModel.command { viewModel.backups.dismissReminder() } })
        if (catalogState.admin && !catalogState.isDemo && catalogState.lifecycle == "LOCAL_DRAFT" && NoticeKind.LOCAL_DRAFT in visible)
            SupportingText(uiText(R.string.publication_local_draft_label))
    }) else null
    val pageHeader: (@Composable () -> Unit)? = if (noticeHeader == null) null else ({
        noticeHeader(setOf(NoticeKind.MAINTENANCE, NoticeKind.RESTORE, NoticeKind.BACKUP, NoticeKind.LOCAL_DRAFT))
    })
    Box(Modifier.fillMaxSize()) {
        val browseContent: @Composable () -> Unit = {
            val pullResult by viewModel.pullRefreshResult.collectAsStateWithLifecycle()
            HomeStateContent(viewModel) { state, browse, highlighted -> HomeScreen(ready = catalogState,
                state = state,
                savedQuery = viewModel.query,
                now = now,
                availabilityBusy = adminBusy,
                availabilityMessage = adminMessage,
                pageHeader = noticeHeader,
                availabilitySavedId = availabilitySavedId,
                publicationBusy = sharing.busy,
                publicationBlockReason = publicationBlockedReason(catalogState, sharing, adminBusy || sharing.busy),
                projection = browse,
                highlightedMedication = highlighted,
                pullResult = pullResult?.takeIf { it.pharmacyId == catalogState.catalog.pharmacy?.pharmacyId },
                dismissPullResult = viewModel::dismissPullResult,
                actions = rememberHomeActions(HomeCallbacks(
                    selectSection = viewModel::selectSection,
                    setQuery = viewModel::setQuery,
                    toggleStatus = viewModel::toggleStatus,
                    toggleCategory = viewModel::toggleCategory,
                    clearFilters = viewModel::clearFilters,
                    openMedication = { navigate(Route.Medication(it)) },
                    openSettings = { navigate(Route.Settings) },
                    openGuide = { navigate(Route.ReaderGuide) },
                    openConnection = { viewModel.openConnectionImport() },
                    refresh = if (!catalogState.canRefreshCatalog) null else ({ viewModel.refreshCatalog() }),
                    pullRefresh = if (catalogState.canRefreshCatalog) viewModel::pullToRefresh else null,
                    openCreate = { navigate(Route.Create) },
                    openRestore = { navigate(Route.Backup) },
                    saveAvailability = { selection, status, complete ->
                    viewModel.saveAvailability(selection, BulkMedicationChanges(status = status), complete)
                },
                    openAddMedication = { viewModel.newMedicationName = ""; navigate(Route.EditMedication()) },
                    onModalVisibilityChanged = onHomeModalChanged,
                    availabilityInProgress = { viewModel.adminBusy.value },
                    canOpenHomeModal = canOpenHomeModal,
                    setGroupingEnabled = viewModel::setGroupingEnabled,
                    setGrouping = viewModel::setGrouping,
                    saveBulk = viewModel::saveAvailability,
                    prefillMedication = { query -> viewModel.newMedicationName = query; navigate(Route.EditMedication()) },
                    toggleExtraFilter = viewModel::toggleExtraFilter,
                    toggleAvailableFilter = viewModel::toggleAvailableFilter,
                    editMedication = { id -> navigate(Route.EditMedication(id)) }))) }
        }
        val detailContent: @Composable () -> Unit = {
            if (medication != null) key(medication.id) {
                MedicationScreen(catalogState, medication, now,
                    state.homePreferences.secondaryHijri, pageHeader, viewModel,
                    openRelatedMedication = { id ->
                        val current = viewModel.state.value.catalog as? CatalogState.Ready
                        if (current != null && current.catalog.pharmacy?.pharmacyId == catalogState.catalog.pharmacy?.pharmacyId &&
                            !viewModel.adminBusy.value && canOpenHomeModal() && current.catalog.medications.any { it.id == id } &&
                            (current.admin || current.catalog.sections.any { it.isActive && current.catalog.status(id, it.id) != AvailabilityStatus.OUT })
                        ) navigate(Route.Medication(id))
                    })
            }
            else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyState(uiText(R.string.catalog_detail_choose_medication_message)) }
        }
        HomeDetailLayout(dualPane = dualPane, showDetail = medication != null,
            list = browseContent, detail = detailContent,
            detailHeader = if (medication != null) ({
                    Row(Modifier.fillMaxWidth().padding(horizontal = UiSpacing.related),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
                        AppIconButton(enabled = !adminBusy && !homeModalOpen && !dataTimesOpen,
                            onClick = back, modifier = Modifier.testTag("back")) {
                            AppIcon(UiIcon.BACK, description = uiText(R.string.navigation_back_description))
                        }
                        MedicationTitle(medication, modifier = Modifier.weight(1f))
                        medicationActions(catalogState, medication)
                    }
            }) else null)

    }
}
