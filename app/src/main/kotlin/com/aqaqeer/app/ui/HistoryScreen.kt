package com.aqaqeer.app.ui

import com.aqaqeer.app.uiText
import com.aqaqeer.app.R
import com.aqaqeer.app.META_SEPARATOR
import com.aqaqeer.app.joinMeta

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aqaqeer.app.data.*
import java.time.LocalDate

@Composable internal fun HistoryScreen(ready: CatalogState.Ready?, medicationId: String?, vm: CatalogViewModel, showHijri: Boolean = false) {
    val observed by vm.history.collectAsStateWithLifecycle()
    HistoryContent(ready, medicationId, observed, showHijri,
        applyFilter = vm::filterHistory, retry = vm::retryHistory, page = vm::historyPage,
        navigate = vm::navigate)
}

/** Stateless rendering for previews; the ViewModel adapter owns history loading, filters and pagination. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun HistoryContent(ready: CatalogState.Ready?, medicationId: String?, observed: HistoryUiState,
    showHijri: Boolean = false, applyFilter: (HistoryFilter) -> Unit = {}, retry: () -> Unit = {},
    page: (Int) -> Unit = {}, navigate: (Route) -> Unit = {}) {
    val uiText = rememberUiText()
    if (ready == null || !ready.admin) {
        FormPage { InformationCard(uiText(R.string.navigation_history_title), uiText(R.string.history_admin_required_message)) }
        return
    }
    val state = observed.takeIf { it.pharmacyId == ready.catalog.pharmacy?.pharmacyId && it.medicationScope == medicationId }
        ?: HistoryUiState(request = HistoryRequest(HistoryFilter(medicationId = medicationId)), loading = true)
    val page = state.page
    val medicationNames = remember(page?.medications) { page?.medications.orEmpty().associate { it.id to it.name } }
    val listState = rememberLazyListState()
    var filtersOpen by rememberSaveable(pharmacyKey(ready), medicationId) { mutableStateOf(false) }
    LaunchedEffect(state.request.page, state.request.filter) { listState.scrollToItem(0) }
    if (filtersOpen) AppBottomSheet(dismiss = { filtersOpen = false },
        state = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        scroll = Modifier.verticalScroll(rememberScrollState()), maxHeight = viewportHeight(0.65f)) {
        HistoryFilters(state.request.filter, medicationId, page?.medications.orEmpty(), ready.catalog.pharmacy?.timezone ?: DEFAULT_PRESENTATION_TIMEZONE) {
            applyFilter(it)
            filtersOpen = false
        }
    }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(UiSpacing.page), verticalArrangement = Arrangement.spacedBy(UiSpacing.section)) {
        item {
            GroupedCard {
                val activeFilter = state.request.filter.let {
                    it.from != null || it.through != null || it.entityType != null ||
                        (medicationId == null && it.medicationId != null)
                }
                AppChip(activeFilter, onClick = { filtersOpen = true },
                    label = { Text(uiText(R.string.history_filter_title)) },
                    leadingIcon = { AppIcon(UiIcon.FILTER, size = Size.iconS) })
                ExpandableInformation(uiText(R.string.history_local_history_title), uiText(R.string.history_local_history_help))
                InlineOperationStatus(state.loading, state.error)
                if (state.error != null) {
                    AppButton(variant = AppButtonVariant.QUIET, onClick = { retry() }) {
                        Text(uiText(R.string.history_retry_action))
                    }
                }
            }
        }
        if (!state.loading && state.error == null && page?.entries?.isEmpty() == true) item {
            EmptyState(uiText(R.string.history_empty_title), uiText(R.string.history_empty_help))
        }
        val zone = java.time.ZoneId.of(page?.timezone ?: ready.catalog.pharmacy?.timezone ?: DEFAULT_PRESENTATION_TIMEZONE)
        val today = java.time.Instant.now().atZone(zone).toLocalDate()
        page?.entries.orEmpty().groupBy { (it.editedAt ?: it.observedAt)?.atZone(zone)?.toLocalDate() }.forEach { (day, entries) ->
            item(key = "day_$day") { SectionHeading(when (day) {
                today -> uiText(R.string.review_today)
                today.minusDays(1) -> uiText(R.string.review_yesterday)
                null -> uiText(R.string.history_unknown_time_label)
                else -> bidi(day.toString())
            }) }
            items(entries, key = { it.id }) { entry ->
                HistoryEntryCard(entry, ready.catalog, zone.id, medicationNames = medicationNames, showHijri = showHijri,
                    editMedication = if (ready.requiresUpdate || ready.maintenancePaused) null else ({ id -> navigate(Route.EditMedication(id)) }))
            }
        }
        item {
            ActionGroup {
                AppButton(variant = AppButtonVariant.QUIET, enabled = !state.loading && state.request.page > 0,
                    onClick = { page(state.request.page - 1) }) { Text(uiText(R.string.history_newer_action)) }
                Text(uiText(R.string.history_page_format, MedicationPresentation.displayDigits((state.request.page + 1).toString())))
                AppButton(variant = AppButtonVariant.QUIET, enabled = !state.loading && page?.hasMore == true,
                    onClick = { page(state.request.page + 1) }) { Text(uiText(R.string.history_older_action)) }
            }
        }
    }
}

@Composable internal fun HistoryFilters(filter: HistoryFilter, medicationScope: String?, medications: List<HistoryOption>,
    timezone: String, apply: (HistoryFilter) -> Unit) {
    val uiText = rememberUiText()
    var from by rememberSaveable(filter.from, medicationScope) { mutableStateOf(filter.from?.toString().orEmpty()) }
    var through by rememberSaveable(filter.through, medicationScope) { mutableStateOf(filter.through?.toString().orEmpty()) }
    var medication by rememberSaveable(filter.medicationId, medicationScope) { mutableStateOf(filter.medicationId) }
    var entityType by rememberSaveable(filter.entityType, medicationScope) { mutableStateOf(filter.entityType) }
    val fromDate = historyDate(from)
    val throughDate = historyDate(through)
    val valid = (from.isBlank() || fromDate != null) && (through.isBlank() || throughDate != null) &&
        (fromDate == null || throughDate == null || fromDate <= throughDate)
    GroupedCard(title = uiText(R.string.history_filter_title)) {
        val today = rememberPresentationTime(timezone).atZone(java.time.ZoneId.of(timezone)).toLocalDate()
        val ranges = listOf(R.string.review_today to today, R.string.review_7_days to today.minusDays(6),
            R.string.review_since_sunday to today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.SUNDAY)))
        var custom by rememberSaveable(filter.from, filter.through) { mutableStateOf(ranges.none { it.second == filter.from && filter.through == today }) }
        WrappingContent {
            ranges.forEach { (label, start) -> AppChip(selected = !custom && from == start.toString() && through == today.toString(),
                onClick = { custom = false; from = start.toString(); through = today.toString() }, label = { Text(uiText(label)) }) }
            AppChip(selected = custom, onClick = { custom = true }, label = { Text(uiText(R.string.review_custom)) })
        }
        if (custom) {
        GregorianDateField(uiText(R.string.history_date_from_label), from, { from = it })
        GregorianDateField(uiText(R.string.history_date_through_label), through, { through = it })
        }
        HistoryFilterPicker(uiText(R.string.logic_history_type), listOf(HistoryOption("availability", uiText(R.string.logic_history_availability)), HistoryOption("medication", uiText(R.string.logic_history_medication)),
            HistoryOption("taxonomy", uiText(R.string.logic_history_taxonomy)), HistoryOption("pharmacy", uiText(R.string.logic_history_pharmacy)), HistoryOption("snapshot", uiText(R.string.logic_history_publication)),
            HistoryOption("maintenance", uiText(R.string.logic_history_maintenance))), entityType) { entityType = it }
        if (medicationScope == null) HistoryFilterPicker(uiText(R.string.history_medication_filter_label), medications, medication) { medication = it }
        if (!valid) FieldError(uiText(R.string.history_date_range_error))
        ActionGroup {
            AppButton(enabled = valid, onClick = { apply(HistoryFilter(fromDate, throughDate, medicationScope ?: medication, entityType)) }) { Text(uiText(R.string.history_apply_filters_action)) }
            AppButton(variant = AppButtonVariant.QUIET, onClick = {
                from = ""; through = ""; medication = medicationScope
                apply(HistoryFilter(medicationId = medicationScope))
            }) { Text(uiText(R.string.history_clear_filters_action)) }
        }
    }
}

@Composable private fun HistoryFilterPicker(label: String, values: List<HistoryOption>, selectedId: String?, choose: (String?) -> Unit) {
    val uiText = rememberUiText()
    val all = HistoryOption("", uiText(R.string.history_all_filter_label))
    val selected = if (selectedId == null) all else values.find { it.id == selectedId } ?: HistoryOption(selectedId, uiText(R.string.history_identifier_format, selectedId))
    ChoicePicker(label, listOf(all) + values, selected, {
        if (it.id.isEmpty()) it.name else joinMeta(META_SEPARATOR, bidi(it.name), bidi(it.id))
    }, itemKey = { it.id }) { choose(it.id.takeIf(String::isNotEmpty)) }
}

private fun historyDate(value: String): LocalDate? = runCatching {
    require(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value))
    LocalDate.parse(value).also { require(it.year in 1..9999) }
}.getOrNull()

private fun pharmacyKey(ready: CatalogState.Ready) = ready.catalog.pharmacy?.pharmacyId
