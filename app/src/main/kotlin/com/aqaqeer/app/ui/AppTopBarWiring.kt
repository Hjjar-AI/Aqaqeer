package com.aqaqeer.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aqaqeer.app.R
import com.aqaqeer.app.admin.SharingStatus
import com.aqaqeer.app.data.*

/** Top-bar wiring only: resolves the title, routes the menu button and wires the medication actions. */
@Composable internal fun AppTopBarHost(title: String, titleMedication: Medication?, readyForTitle: CatalogState.Ready?,
    homeDestination: Boolean, configured: Boolean, drawerEligible: Boolean, dualPane: Boolean,
    homeModalOpen: Boolean, dataTimesOpen: Boolean, adminBusy: Boolean, sharing: SharingStatus,
    showDataTimes: () -> Unit, openDrawer: () -> Unit, openSettings: () -> Unit,
    back: () -> Unit, review: () -> Unit, medicationActions: @Composable (CatalogState.Ready, Medication) -> Unit) {
    AppTopBar(title, titleMedication, readyForTitle, homeDestination, configured, drawerEligible,
        dualPane, homeModalOpen, dataTimesOpen, adminBusy, sharing, showDataTimes = showDataTimes,
        openMenu = {
            if (!homeModalOpen && !dataTimesOpen) {
                if (drawerEligible) openDrawer() else openSettings()
            }
        }, back = back, review = review, medicationActions = medicationActions)
}

/** Shared top-bar title rule: the medication identity on compact detail, the pharmacy name on Home. */
@Composable internal fun appTopBarTitle(destination: Route, titleMedication: Medication?,
    readyForTitle: CatalogState.Ready?, homeDestination: Boolean, dualPane: Boolean, uiText: UiText): String = when {
    titleMedication != null && !dualPane -> bidi(MedicationPresentation.identity(titleMedication))
    homeDestination -> readyForTitle?.catalog?.pharmacy?.name ?: uiText(screenTitleResource(destination))
    else -> uiText(screenTitleResource(destination))
}

/** Medication detail actions: edit when authorized, and the admin overflow menu. */
@Composable internal fun rememberMedicationActions(viewModel: CatalogViewModel, adminBusy: Boolean,
    navigate: (Route) -> Unit): @Composable (CatalogState.Ready, Medication) -> Unit {
    val uiText = rememberUiText()
    return { ready, medication ->
        val editable = ready.canEditCatalog
        var detailMenuOpen by remember(medication.id) { mutableStateOf(false) }
        if (editable) AppIconButton(enabled = !adminBusy,
            onClick = { navigate(Route.EditMedication(medication.id)) }) {
            AppIcon(UiIcon.EDIT, description = uiText(R.string.catalog_edit_medication_availability_description))
        }
        if (ready.admin) Box {
            AppIconButton(onClick = { detailMenuOpen = true }) { AppIcon(UiIcon.MORE,
                description = uiText(R.string.catalog_medication_options_description)) }
            AppPopupMenu(expanded = detailMenuOpen, onDismissRequest = { detailMenuOpen = false }) {
                DropdownMenuItem(text = { Text(uiText(R.string.history_medication_history_action)) },
                    leadingIcon = { AppIcon(UiIcon.HISTORY) },
                    onClick = { detailMenuOpen = false; viewModel.openHistory(medication.id) })
            }
        }
    }
}

/** One mount point for the data-times dialog, shared between the title tap and the refresh badge. */
@Composable internal fun AppDataTimesDialog(ready: CatalogState.Ready, now: java.time.Instant,
    viewModel: CatalogViewModel, dismiss: () -> Unit) {
    val refresh by viewModel.refreshUiState.collectAsStateWithLifecycle()
    DataTimesDialog(ready, now, refresh = if (ready.canRefreshCatalog) ({ viewModel.refreshCatalog() }) else null,
        busy = refresh.busy, dismiss = dismiss)
}
