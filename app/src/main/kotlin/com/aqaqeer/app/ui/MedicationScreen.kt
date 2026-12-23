package com.aqaqeer.app.ui

import com.aqaqeer.app.uiText

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aqaqeer.app.R
import com.aqaqeer.app.data.*
import kotlinx.coroutines.launch

/** The chips row is the single LazyColumn item emitted before the section cards. */
private const val CHIPS_ITEM_COUNT = 1

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun MedicationScreen(ready: CatalogState.Ready, medication: Medication, now: java.time.Instant, showHijri: Boolean,
    pageHeader: (@Composable () -> Unit)?, vm: CatalogViewModel, openRelatedMedication: (String) -> Unit = {}) {
    val uiText = rememberUiText()
    val catalog = ready.catalog
    var editor by rememberSaveable(catalog.pharmacy?.pharmacyId, medication.id, stateSaver = AvailabilitySelectionSaver) { mutableStateOf<AvailabilitySelection?>(null) }
    val busy by vm.adminBusy.collectAsStateWithLifecycle()
    val message by vm.adminMessage.collectAsStateWithLifecycle()
    val canEdit = ready.canEditCatalog
    LaunchedEffect(canEdit, catalog.pharmacy?.pharmacyId) { if (!canEdit || editor?.pharmacyId != catalog.pharmacy?.pharmacyId) editor = null }
    SideEffect { if (editor?.restored == true) editor = editor?.resolve(catalog) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Section cards are emitted in catalog order directly after the keyed chips row; derive the
    // scroll target from the same keys the cards use instead of trusting forEachIndexed + 1.
    val sectionCardKeys = catalog.sections.map { "section_${it.id}" }
    val related = remember(catalog, medication, ready.admin) { relatedMedications(catalog, medication, ready.admin) }
    LazyColumn(Modifier.fillMaxSize().testTag("medication_detail"), state = listState, contentPadding = PaddingValues(UiSpacing.page),
        verticalArrangement = Arrangement.spacedBy(UiSpacing.group)) {
        item(key = "section_chips") {
            WrappingContent {
                catalog.sections.forEach { section ->
                    AssistChip(onClick = {
                        scope.launch { listState.animateScrollToItem(CHIPS_ITEM_COUNT + keyIndex(sectionCardKeys, "section_${section.id}")) }
                    }, label = {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(UiSpacing.hair),
                            verticalArrangement = Arrangement.spacedBy(UiSpacing.hair)) {
                            Text(section.nameAr, Modifier.align(Alignment.CenterVertically))
                            StatusBadge(catalog.status(medication.id, section.id), dense = true)
                        }
                    }, modifier = Modifier.heightIn(min = UiSpacing.touch))
                }
            }
        }
        items(catalog.sections, key = { "section_${it.id}" }) { section ->
            var expanded by rememberSaveable(medication.id, section.id) { mutableStateOf(false) }
            val record = catalog.availability(medication.id, section.id)
            val captured = editor?.takeIf { it.section.id == section.id }
            val current = captured != null && !captured.restored && captured.expected[medication.id] == catalog.status(medication.id, section.id)
            GroupedCard {
                SectionHeading(section.nameAr + if (section.isActive) "" else uiText(R.string.catalog_closed_section_suffix))
                EditableStatusPill(catalog.status(medication.id, section.id), onOpen = if (canEdit && section.isActive && !busy) ({
                    editor = AvailabilitySelection(requireNotNull(catalog.pharmacy).pharmacyId, section, listOf(medication),
                        mapOf(medication.id to catalog.status(medication.id, section.id)), false)
                }) else null, expanded = captured != null, dismiss = { if (!busy) editor = null }, enabled = !busy && (captured == null || current),
                    editable = canEdit && section.isActive, saving = busy && captured != null,
                    choose = { status -> if (current && !vm.adminBusy.value) vm.saveAvailability(captured, BulkMedicationChanges(status = status)) { if (editor == captured) editor = null } })
                if (record == null) SupportingText(uiText(R.string.history_update_time_missing_message))
                else {
                    SupportingText(relativeTime(record.updatedAt, now, text = uiText))
                    CollapsibleGroup(uiText(R.string.history_technical_details_title), expanded, { expanded = !expanded }) {
                        SupportingText(bidi(MedicationPresentation.timestamp(record.updatedAt, catalog.pharmacy?.timezone ?: DEFAULT_PRESENTATION_TIMEZONE)))
                    }
                }
                if (captured != null) InlineOperationStatus(busy, message)
            }
        }
        if (pageHeader != null) item { ContentSection { pageHeader() } }
        if (ready.isDemo) item { DemoNotice() }
        item {
            GroupedCard {
                MedicationPresentation.names(medication.genericAr, medication.genericEn, NameDisplay.BOTH).drop(1).forEach { Text(bidi(it.text)) }
                if (medication.nameAr != null || medication.nameEn != null)
                    Text(uiText(R.string.catalog_trade_name_description_format, bidi(metaJoin(MedicationPresentation.names(medication.nameAr, medication.nameEn, NameDisplay.BOTH).map { it.text }))))
                LabeledValue(uiText(R.string.catalog_dosage_form_label), catalog.formsById[medication.formId]?.nameAr.orEmpty())
                LabeledValue(uiText(R.string.catalog_category_label), catalog.categoriesById[medication.categoryId]?.nameAr.orEmpty())
                medication.expiryDate?.let { LabeledValue(uiText(R.string.catalog_gregorian_expiry_date_label), bidi(it.toString())); SecondaryHijriDate(it, showHijri) }
                ExpiryBadge(medication, MedicationPresentation.today(now, catalog.pharmacy?.timezone ?: DEFAULT_PRESENTATION_TIMEZONE))
                medication.brand?.let { LabeledValue(uiText(R.string.catalog_brand_label), bidi(it)) }
            }
        }
        medication.note?.let { note -> item { InformationCard(uiText(R.string.catalog_notes_heading), note) } }
        if (related.isNotEmpty()) item(key = "related_heading") { SectionHeading(uiText(R.string.catalog_same_scientific_name)) }
        items(related, key = { "related_${it.medication.id}" }) { entry ->
            val other = entry.medication
            val form = catalog.formsById[other.formId]?.nameAr ?: uiText(R.string.catalog_unknown_dosage_form_label)
            AppCard(Modifier.fillMaxWidth().clickable(enabled = !busy && editor == null, role = Role.Button,
                onClick = { openRelatedMedication(other.id) })) {
                ContentSection(Modifier.padding(UiSpacing.section)) {
                    Text(metaJoin(bidi(MedicationPresentation.westernDigits(other.strength)), bidi(form)),
                        style = MaterialTheme.typography.titleSmall)
                    entry.sections.forEach { (section, status) ->
                        WrappingContent {
                            Text(section.nameAr)
                            StatusBadge(status, dense = true)
                        }
                    }
                }
            }
        }
    }
}

private data class RelatedMedication(val medication: Medication, val sections: List<Pair<Section, AvailabilityStatus>>)

private fun relatedMedications(catalog: CatalogSnapshot, current: Medication, admin: Boolean): List<RelatedMedication> {
    val arabic = normalizedName(current.genericAr.orEmpty())
    val english = normalizedName(current.genericEn.orEmpty())
    if (arabic.isEmpty() && english.isEmpty()) return emptyList()
    val currentStrength = MedicationDuplicates.strengthKey(current.strength)
    val sections = catalog.sections.filter { it.isActive }
    return catalog.medications.mapNotNull { candidate ->
        if (candidate.id == current.id ||
            (candidate.formId == current.formId && MedicationDuplicates.strengthKey(candidate.strength) == currentStrength)
        ) return@mapNotNull null
        val sameName = (arabic.isNotEmpty() && arabic == normalizedName(candidate.genericAr.orEmpty())) ||
            (english.isNotEmpty() && english == normalizedName(candidate.genericEn.orEmpty()))
        if (!sameName) return@mapNotNull null
        val statuses = sections.mapNotNull { section ->
            val status = catalog.status(candidate.id, section.id)
            if (admin || status == AvailabilityStatus.AVAILABLE || status == AvailabilityStatus.LOW) section to status else null
        }
        if (statuses.isEmpty()) null else RelatedMedication(candidate, statuses)
    }
}
