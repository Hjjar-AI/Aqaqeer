package com.aqaqeer.app.ui

import com.aqaqeer.app.uiText
import com.aqaqeer.app.R

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aqaqeer.app.data.*

@Composable internal fun NewMedicationAvailabilityControls(catalog: CatalogSnapshot,
    choices: Map<String, AvailabilityStatus>, busy: Boolean, reset: () -> Unit,
    change: (String, AvailabilityStatus) -> Unit) {
    val uiText = rememberUiText()
    GroupedCard(title = uiText(R.string.new_availability_title)) {
        SupportingText(uiText(R.string.new_availability_hint))
        if (catalog.sections.isEmpty()) SupportingText(uiText(R.string.edit_availability_no_sections))
        catalog.sections.forEach { section ->
            key(section.id) {
                val current = choices[section.id] ?: AvailabilityStatus.AVAILABLE
                SectionAvailabilityChoices(section, current, busy) { status ->
                    if (!busy) change(section.id, status)
                }
            }
        }
        if (choices.isNotEmpty()) AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = reset) {
            Text(uiText(R.string.new_availability_reset))
        }
    }
}

/** Existing medications expose immediate per-section changes without a details/sheet navigation step. */
@Composable internal fun MedicationAvailabilityControls(catalog: CatalogSnapshot, medication: Medication,
    busy: Boolean, isSaving: () -> Boolean, save: (AvailabilitySelection, AvailabilityStatus) -> Unit) {
    val uiText = rememberUiText()
    val pharmacyId = catalog.pharmacy?.pharmacyId ?: return
    GroupedCard(title = uiText(R.string.availability_edit_action)) {
        SupportingText(uiText(R.string.edit_availability_immediate_hint))
        if (catalog.sections.isEmpty()) SupportingText(uiText(R.string.edit_availability_no_sections))
        catalog.sections.forEach { section ->
            key(section.id) {
                val current = catalog.status(medication.id, section.id)
                SectionAvailabilityChoices(section, current, busy) { status ->
                    if (!isSaving() && status != current) save(
                        AvailabilitySelection(pharmacyId, section, listOf(medication),
                            mapOf(medication.id to current), bulk = false), status)
                }
            }
        }
    }
}

@Composable private fun SectionAvailabilityChoices(section: Section, current: AvailabilityStatus,
    busy: Boolean, choose: (AvailabilityStatus) -> Unit) {
    val uiText = rememberUiText()
    Text(section.nameAr + if (section.isActive) "" else uiText(R.string.catalog_closed_section_suffix),
        style = MaterialTheme.typography.titleSmall)
    if (section.isActive) WrappingContent {
        MedicationPresentation.editableStatuses.forEach { status ->
            val label = statusLabel(status, text = uiText)
            val description = metaJoin(section.nameAr, label)
            AppChip(selected = current == status, enabled = !busy,
                onClick = { choose(status) }, label = { Text(label) },
                modifier = Modifier.heightIn(min = UiSpacing.touch).semantics {
                    contentDescription = description
                })
        }
    } else StatusBadge(current)
}
