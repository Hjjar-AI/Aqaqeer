package com.aqaqeer.app.ui

import androidx.compose.runtime.Composable
import com.aqaqeer.app.data.*

/**
 * Bulk-selection chrome: the bottom action bar and the bulk edit sheet. Home keeps the selection
 * state ([HomeSelectionState]) and passes the current frame's values in.
 */

@Composable internal fun HomeBulkBottomBar(selected: Section, selectedCount: Int, selectionValid: Boolean,
    availabilityBusy: Boolean, visibleCount: Int, exitBulk: () -> Unit, selectVisible: () -> Unit,
    clear: () -> Unit, openEditor: () -> Unit) {
    HomeBulkBar(HomeBulkPresentation(selected.nameAr, selectedCount, selectionValid, availabilityBusy, visibleCount),
        cancel = exitBulk, selectVisible = selectVisible, clear = clear, openEditor = openEditor)
}

@Composable internal fun HomeBulkEditorSheet(selection: AvailabilitySelection?, catalog: CatalogSnapshot,
    availabilityBusy: Boolean, availabilityMessage: String?, availabilityInProgress: () -> Boolean,
    filtersOpen: () -> Boolean, canOpenHomeModal: () -> Boolean,
    saveBulk: ((AvailabilitySelection, BulkMedicationChanges, () -> Unit) -> Unit)?,
    isCurrent: (AvailabilitySelection) -> Boolean, dismissSheet: () -> Unit, exitBulk: () -> Unit,
    complete: () -> Unit) {
    HomeBulkSheet(selection, catalog, availabilityBusy, availabilityMessage, availabilityInProgress,
        filtersOpen, canOpenHomeModal, saveBulk, isCurrent, dismissSheet, exitBulk, complete)
}
