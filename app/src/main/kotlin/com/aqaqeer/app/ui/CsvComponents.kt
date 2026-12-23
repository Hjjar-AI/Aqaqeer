package com.aqaqeer.app.ui

import com.aqaqeer.app.R
import com.aqaqeer.app.META_SEPARATOR
import com.aqaqeer.app.joinMeta
import com.aqaqeer.app.uiText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.aqaqeer.app.data.*
import com.aqaqeer.app.reports.*

/** CSV import row cards and field-change rows, split out of [CsvImportScreen]. */

@Composable internal fun CsvPreviewCard(row: CsvPreviewRow, session: CsvImportSession, result: CsvRowResult?, locked: Boolean,
    busy: Boolean,
    change: (CsvDecision) -> Unit) {
    val uiText = rememberUiText()
    var expanded by remember(session.id, row.record.number) { mutableStateOf(false) }
    val decision = row.decision
    GroupedCard {
        Text(uiText(R.string.exchange_csv_row_number_format, MedicationPresentation.displayDigits(row.record.number.toString())))
        row.plan?.let { plan -> MedicationSummary(plan.medication, prominent = true,
            form = plan.form?.nameAr ?: session.baseline.forms.find { it.id == plan.medication.formId }?.nameAr) }
            ?: Text(bidi(metaJoin(row.record.cells.take(2)).take(512)))
        row.error?.let { FieldError(it) }
        row.warnings.forEach { Text(bidi(it)) }
        result?.let { Text(uiText(R.string.exchange_csv_result_format, csvOutcomeLabel(it.outcome))); if (it.error.isNotEmpty()) FieldError(it.error) }
        if (!locked) {
            CheckChoiceRow(decision.selected, uiText(R.string.exchange_csv_select_row_description),
                enabled = !busy && row.plan != null && row.error == null &&
                    ((row.plan.category == null && row.plan.form == null) || decision.approveTaxonomy)) {
                change(decision.copy(selected = it))
            }
            if (row.duplicates.size == 1) AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = {
                change(decision.copy(action = CsvAction.UPDATE, targetId = row.duplicates.single(), selected = false))
            }) { Text(uiText(R.string.logic_csv_update_match)) }
            ChoicePicker(uiText(R.string.exchange_csv_decision_label), CsvAction.entries, decision.action, ::csvActionLabel,
                enabled = !busy, itemKey = { it.name }) { change(decision.copy(action = it, selected = false)) }
            if (decision.action == CsvAction.UPDATE) ChoicePicker(uiText(R.string.exchange_csv_target_medication_label),
                session.baseline.medications,
                session.baseline.medications.find { it.id == decision.targetId }, { joinMeta(META_SEPARATOR,
                    MedicationPresentation.identity(it, session.baseline.forms.find { form -> form.id == it.formId }?.nameAr),
                    bidi(it.id)) }, enabled = !busy, itemKey = { it.id }) {
                change(decision.copy(targetId = it.id, selected = false))
            }
            if (row.plan?.category != null || row.plan?.form != null) {
                CheckChoiceRow(decision.approveTaxonomy, uiText(R.string.exchange_csv_create_taxonomy_consent_label), enabled = !busy) {
                    change(decision.copy(approveTaxonomy = it, selected = false))
                }
            }
        }
        AppButton(variant = AppButtonVariant.QUIET, onClick = { expanded = !expanded }) { Text(if (expanded) uiText(R.string.exchange_csv_hide_details_action) else uiText(R.string.exchange_csv_values_changes_heading)) }
        if (expanded) {
            session.table.headers.zip(row.record.cells).forEach { (header, value) ->
                LabeledValue(bidi(header), bidi(historyPreview(value).let { it.text.orEmpty() + if (it.shortened) uiText(R.string.exchange_csv_truncated_suffix) else "" }))
            }
            row.duplicates.forEach { id -> Text(uiText(R.string.exchange_csv_existing_match_format,
                bidi(session.baseline.medications.find { it.id == id }?.let { metaJoin(MedicationPresentation.identity(it,
                session.baseline.forms.find { form -> form.id == it.formId }?.nameAr), id) } ?: id))) }
            FieldChangeRows(row.changes, session.baseline)
            if (!locked && decision.action == CsvAction.UPDATE) clearableCsvFields.forEach { field ->
                CheckChoiceRow(field in decision.clear,
                    uiText(R.string.exchange_csv_clear_value_format, fieldLabel(field, text = uiText)), enabled = !busy) { clear ->
                    change(decision.copy(clear = if (clear) decision.clear + field else decision.clear - field, selected = false))
                }
            }
        }
    }
}

internal fun csvActionLabel(action: CsvAction): String = when (action) {
    CsvAction.CREATE -> uiText(R.string.exchange_csv_create_action_label); CsvAction.CREATE_ANOTHER -> uiText(R.string.exchange_csv_create_another_action_label); CsvAction.UPDATE -> uiText(R.string.exchange_csv_update_selected_action_label); CsvAction.SKIP -> uiText(R.string.exchange_csv_skip_action_label)
}
internal fun csvOutcomeLabel(outcome: CsvOutcome): String = when (outcome) {
    CsvOutcome.CREATED -> uiText(R.string.exchange_report_created_at_label); CsvOutcome.UPDATED -> uiText(R.string.exchange_csv_updated_outcome_label); CsvOutcome.UNCHANGED -> uiText(R.string.availability_bulk_unchanged_label); CsvOutcome.SKIPPED -> uiText(R.string.exchange_csv_skipped_outcome_label); CsvOutcome.FAILED -> uiText(R.string.exchange_csv_failed_outcome_label)
}

@Composable internal fun FieldChangeRows(changes: List<CsvFieldChange>, catalog: CatalogSnapshot) {
    val uiText = rememberUiText()
    changes.forEach { value ->
        val section = value.field.removePrefix("section:").takeIf { value.field.startsWith("section:") }
        val label = if (section == null) fieldLabel(value.field, text = uiText) else uiText(R.string.exchange_csv_availability_format,
            catalog.sections.find { it.id == section }?.nameAr ?: section)
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(uiText(R.string.exchange_csv_before_format, bidi(reviewValue(if (section == null) value.field else "status", value.before,
            catalog, text = uiText))))
        Text(uiText(R.string.exchange_csv_after_format, bidi(reviewValue(if (section == null) value.field else "status", value.after,
            catalog, text = uiText))))
    }
}
