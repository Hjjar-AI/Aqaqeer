package com.aqaqeer.app.ui

import com.aqaqeer.app.uiText
import com.aqaqeer.app.R

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aqaqeer.app.data.*
import com.aqaqeer.app.reports.*

@Composable internal fun CsvImportScreen(ready: CatalogState.Ready?, vm: CatalogViewModel) {
    val state by vm.csvImport.collectAsStateWithLifecycle()
    val busy by vm.adminBusy.collectAsStateWithLifecycle()
    val message by vm.adminMessage.collectAsStateWithLifecycle()
    val uiText = rememberUiText()
    val pick = rememberDocumentPicker(onPicked = { uri -> uri?.let(vm::loadCsv) },
        onFailure = { vm.adminMessage.value = uiText(R.string.maintenance_file_picker_failed_message) })
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv"), vm::saveCsv)
    fun export(kind: CsvSaveKind) {
        vm.beginCsvSave(kind)
        try { save.launch(when (kind) { CsvSaveKind.TEMPLATE -> "aqaqeer-template.csv"; CsvSaveKind.RESULTS -> "aqaqeer-import-results.csv"; CsvSaveKind.RETRY -> "aqaqeer-retry.csv" }) }
        catch (_: Exception) { vm.saveCsv(null); vm.adminMessage.value = uiText(R.string.exchange_report_save_picker_failed_message) }
    }
    CsvImportContent(ready, state, busy, message,
        chooseFile = { pick.launch() }, export = ::export,
        updateDuplicates = vm::chooseCsvDuplicates, selectValid = vm::selectValidCsv, revise = vm::reviseCsv,
        commit = vm::commitCsv, cancelOperation = vm::cancelAdminOperation)
}

/** Stateless rendering for previews; the ViewModel adapter owns pickers and CSV mutations. */
@Composable internal fun CsvImportContent(ready: CatalogState.Ready?, state: CsvImportState, busy: Boolean, message: String?,
    chooseFile: () -> Unit = {}, export: (CsvSaveKind) -> Unit = {},
    updateDuplicates: (Boolean) -> Unit = {}, selectValid: () -> Unit = {}, revise: (Int, CsvDecision) -> Unit = { _, _ -> },
    commit: () -> Unit = {}, cancelOperation: () -> Unit = {}) {
    val uiText = rememberUiText()
    if (ready == null || !ready.admin || ready.requiresUpdate) {
        FormPage { InformationCard(uiText(R.string.navigation_csv_import_title), uiText(R.string.exchange_report_access_required_message)) }
        return
    }
    val session = state.session?.takeIf { it.pharmacyId == ready.catalog.pharmacy?.pharmacyId }
    var confirm by remember(session?.id) { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(UiSpacing.page), verticalArrangement = Arrangement.spacedBy(UiSpacing.section)) {
        item { StepHeader(listOf(uiText(R.string.review_select_file), uiText(R.string.exchange_csv_session_title), uiText(R.string.exchange_csv_results_step)),
            if (state.finished) 2 else if (session != null) 1 else 0) }
        item {
            GroupedCard {
                SupportingText(uiText(R.string.exchange_csv_import_limits_help))
                InlineOperationStatus(busy, message, cancel = { cancelOperation() })
                ActionGroup {
                    AppButton(enabled = !busy, onClick = { chooseFile() }) { Text(uiText(R.string.exchange_csv_choose_preview_action)) }
                    AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { export(CsvSaveKind.TEMPLATE) }) { Text(uiText(R.string.exchange_csv_save_template_action)) }
                }
            }
        }
        item(key = "csv_template_help") {
            var expanded by rememberSaveable { mutableStateOf(false) }
            GroupedCard {
                CollapsibleGroup(uiText(R.string.admin_csv_template_heading), expanded, { expanded = !expanded }) {
                    SupportingText(uiText(R.string.exchange_csv_template_section_ids_help))
                    ready.catalog.sections.forEach { LabeledValue(it.nameAr, bidi("section:${it.id}")) }
                    SupportingText(uiText(R.string.exchange_csv_save_completion_help))
                    SupportingText(uiText(R.string.exchange_csv_optional_clear_help))
                }
            }
        }
        if (session != null) {
            item {
                GroupedCard(title = uiText(R.string.exchange_csv_session_title)) {
                    Text(uiText(R.string.exchange_csv_row_count_format, MedicationPresentation.displayDigits(session.rows.size.toString())))
                    if (!state.finished) {
                        Text(uiText(R.string.exchange_csv_row_selection_help))
                        ActionGroup {
                            AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { updateDuplicates(true) }) { Text(uiText(R.string.logic_csv_update_matches)) }
                            AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { updateDuplicates(false) }) { Text(uiText(R.string.logic_csv_skip_duplicates)) }
                        }
                        AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { selectValid() }) { Text(uiText(R.string.exchange_csv_select_valid_rows_action)) }
                        AppButton(enabled = !busy && session.rows.isNotEmpty(), onClick = { confirm = true }) {
                            Text(if (session.rows.any { it.decision.selected && it.error == null }) uiText(R.string.exchange_csv_review_commit_action) else uiText(R.string.exchange_csv_finish_without_saving_action))
                        }
                    } else {
                        Text(uiText(R.string.exchange_csv_session_finished_help))
                        ExportButtons(!busy, listOf(uiText(R.string.exchange_csv_save_results_action) to { export(CsvSaveKind.RESULTS) }))
                        AppButton(variant = AppButtonVariant.QUIET, enabled = !busy && state.results.values.any { it.outcome == CsvOutcome.FAILED }, onClick = { export(CsvSaveKind.RETRY) }) { Text(uiText(R.string.exchange_csv_save_retry_action)) }
                        Text(uiText(R.string.exchange_csv_retry_formula_warning))
                    }
                }
            }
            items(session.rows, key = { "${session.id}:${it.record.number}" }) { row ->
                CsvPreviewCard(row, session, state.results[row.record.number], state.finished, busy) { decision ->
                    revise(row.record.number, decision)
                }
            }
        }
    }
    if (confirm && session != null) AppDialog(onDismissRequest = { confirm = false },
        title = { Text(uiText(R.string.exchange_csv_confirm_import_title)) },
        body = {
            val selected = session.rows.count { it.decision.selected && it.error == null }
            Text(uiText.plural(R.plurals.exchange_csv_confirm_import_help_format, selected, MedicationPresentation.displayDigits(selected.toString()), ready.catalog.pharmacy?.name))
        },
        confirmButton = { AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { confirm = false; commit() }) { Text(uiText(R.string.exchange_csv_save_selected_rows_action)) } },
        dismissButton = { AppButton(variant = AppButtonVariant.QUIET, onClick = { confirm = false }) { Text(uiText(R.string.availability_bulk_cancel_action)) } })
}
