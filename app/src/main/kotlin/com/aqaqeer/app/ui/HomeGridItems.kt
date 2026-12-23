package com.aqaqeer.app.ui

/** Full-span items HomeGrid renders before the medication cards, in order. */
internal enum class HomeLeadingItem { BULK_HELP, OPERATION, NO_SECTION, SEARCH_SECTION, REMOVED, FIRST_REFRESH, WHATS_NEW_EMPTY, EMPTY }

/**
 * Builds the leading-item sequence for one projection. Kept beside [HomeLeadingItem] so the order
 * (and therefore [homeGridItemIndex]'s leading count) changes in exactly one place.
 */
internal fun homeLeadingItems(canEdit: Boolean, hasSelected: Boolean, bulkMode: Boolean, contextValid: Boolean,
    editorOpen: Boolean, availabilityBusy: Boolean, availabilityMessage: String?, needsFirstRefresh: Boolean,
    searching: Boolean, showRemoved: Boolean, hasResults: Boolean, whatsNew: Boolean,
    projectionReady: Boolean): List<HomeLeadingItem> = buildList {
    if (canEdit && hasSelected && bulkMode && contextValid) add(HomeLeadingItem.BULK_HELP)
    if (!editorOpen && (availabilityBusy || availabilityMessage != null)) add(HomeLeadingItem.OPERATION)
    if (needsFirstRefresh) {
        add(HomeLeadingItem.FIRST_REFRESH)
    } else {
        if (!hasSelected) add(HomeLeadingItem.NO_SECTION)
        if (searching && hasSelected) add(HomeLeadingItem.SEARCH_SECTION)
        if (showRemoved) add(HomeLeadingItem.REMOVED)
        if (!hasResults && !showRemoved) {
            if (whatsNew && projectionReady) add(HomeLeadingItem.WHATS_NEW_EMPTY)
            if (!whatsNew) add(HomeLeadingItem.EMPTY)
        }
    }
}
