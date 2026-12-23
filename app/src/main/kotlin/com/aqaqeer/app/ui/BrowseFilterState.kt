package com.aqaqeer.app.ui

import androidx.lifecycle.SavedStateHandle
import com.aqaqeer.app.data.*
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce

/** Debounced browsing inputs: the live query, the applied query and the three filter sets. */
internal data class BrowseSnapshots(val query: String, val appliedQuery: String, val filters: HomeFilters)

/**
 * Owns the saved-state keys behind Home browsing ("query", "statuses", "categories",
 * "extraFilters"). [CatalogViewModel] keeps the resulting state flow and the authorization checks.
 */
@OptIn(FlowPreview::class)
internal class BrowseFilterState(private val savedState: SavedStateHandle) {
    val query: StateFlow<String> = savedState.getStateFlow("query", "")
    private val appliedQuery = query.debounce { if (MedicationPresentation.normalizedSearch(it).isEmpty()) 0L else 250L }
    private val statuses = savedState.getStateFlow("statuses", arrayListOf<String>())
    private val categories = savedState.getStateFlow("categories", arrayListOf<String>())
    private val extraFilters = savedState.getStateFlow("extraFilters", arrayListOf<String>())

    val browsing: Flow<BrowseSnapshots> = combine(query, appliedQuery, statuses, categories,
        extraFilters) { query, applied, statuses, categories, extra ->
        BrowseSnapshots(query, applied, HomeFilters(MedicationPresentation.editableStatuses.filter { it.name in statuses }.toSet(),
            categories.toSet(), "expiry" in extra, "unpublished" in extra, "fetched" in extra))
    }

    fun setQuery(value: String) { savedState["query"] = value }

    fun toggleStatus(value: AvailabilityStatus) {
        if (value !in MedicationPresentation.editableStatuses) return
        savedState["statuses"] = ArrayList(statuses.value.toSet().let { if (value.name in it) it - value.name else it + value.name })
    }

    fun toggleAvailableFilter() {
        val available = setOf(AvailabilityStatus.AVAILABLE.name, AvailabilityStatus.LOW.name)
        savedState["statuses"] = ArrayList(if (statuses.value.toSet() == available) emptySet() else available)
    }

    fun toggleCategory(id: String) {
        savedState["categories"] = ArrayList(categories.value.toSet().let { if (id in it) it - id else it + id })
    }

    /** Quick drawer choice replaces categories only; advanced filters retain multi-select. */
    fun setQuickCategory(id: String?) {
        savedState["categories"] = if (id == null) arrayListOf<String>() else arrayListOf(id)
    }

    fun toggleExtraFilter(key: String) {
        val current = extraFilters.value.toSet()
        savedState["extraFilters"] = ArrayList(if (key in current) current - key else current + key)
    }

    fun clearFilters() {
        savedState["statuses"] = arrayListOf<String>()
        savedState["categories"] = arrayListOf<String>()
        savedState["extraFilters"] = arrayListOf<String>()
    }
}
