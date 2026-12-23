package com.aqaqeer.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aqaqeer.app.R
import com.aqaqeer.app.data.*
import com.aqaqeer.app.reports.*

/** Keep the document callbacks registered while a picker is open, even if Reports leaves composition. */
@Composable internal fun rememberReportDocumentPicker(vm: CatalogViewModel): (ReportFormat) -> Unit {
    val text = rememberUiText()
    val excel = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"), vm::saveReport)
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf"), vm::saveReport)
    return { format ->
        if (vm.beginReportSave(format)) {
            try {
                when (format) {
                    ReportFormat.PDF -> pdf.launch("aqaqeer-report.pdf")
                    ReportFormat.XLSX -> excel.launch("aqaqeer-report.xlsx")
                }
            } catch (_: Exception) {
                vm.saveReport(null)
                vm.adminMessage.value = text(R.string.exchange_report_save_picker_failed_message)
            }
        }
    }
}

@Composable internal fun ReportsScreen(ready: CatalogState.Ready?, vm: CatalogViewModel, export: (ReportFormat) -> Unit) {
    val draft by vm.reportDraft.collectAsStateWithLifecycle()
    val storedOptions by vm.reportOptions.collectAsStateWithLifecycle()
    val writingOptions by vm.reportOptionsWriting.collectAsStateWithLifecycle()
    val sourceState by vm.reportSource.collectAsStateWithLifecycle()
    val saved by vm.reportSnapshot.collectAsStateWithLifecycle()
    val sessionStep by vm.reportStep.collectAsStateWithLifecycle()
    val busy by vm.adminBusy.collectAsStateWithLifecycle()
    val message by vm.adminMessage.collectAsStateWithLifecycle()
    ReportsContent(ready, draft, storedOptions, writingOptions, sourceState, saved, sessionStep, busy, message, export,
        revise = vm::reviseReport, moveStep = vm::moveReportStep, loadSource = vm::loadReportSource,
        prepare = vm::prepareReport, setOptions = vm::setReportOptions, cancelOperation = vm::cancelAdminOperation)
}

/** Stateless rendering for previews; the ViewModel adapter owns report sources, drafts and saves. */
@Composable internal fun ReportsContent(ready: CatalogState.Ready?, draft: ReportRequest,
    storedOptions: ReportOptions?, writingOptions: Boolean, sourceState: ReportSource?, saved: ReportSnapshot?,
    sessionStep: ReportStep, busy: Boolean, message: String?, export: (ReportFormat) -> Unit = {},
    revise: (ReportRequest) -> Unit = {}, moveStep: (Boolean) -> Unit = {}, loadSource: () -> Unit = {},
    prepare: (ReportRequest) -> Unit = {}, setOptions: (ReportOptions) -> Unit = {}, cancelOperation: () -> Unit = {}) {
    val text = rememberUiText()
    if (ready == null || !ready.admin || ready.requiresUpdate || ready.maintenancePaused) {
        FormPage { InformationCard(text(R.string.navigation_reports_title), text(R.string.exchange_report_access_required_message)) }
        return
    }
    val pharmacy = ready.catalog.pharmacy?.pharmacyId ?: return
    val options = storedOptions ?: ReportOptions()
    val pharmacyDraft = draft.takeIf { it.pharmacyId == pharmacy } ?: ReportRequest(pharmacyId = pharmacy)
    val request = pharmacyDraft.copy(options = options)
    val source = sourceState?.takeIf { it.pharmacyId == pharmacy && it.includeUnpublished == request.includeUnpublished }
    val step = if (draft.pharmacyId == pharmacy) sessionStep else ReportStep.SOURCE
    var attempted by remember(pharmacy, request.includeUnpublished) { mutableStateOf(false) }
    LaunchedEffect(step, pharmacy, request.includeUnpublished, busy) {
        if (step == ReportStep.SOURCE && !attempted && !busy && source == null) {
            attempted = true
            loadSource()
        }
    }

    val current = saved?.takeIf { step == ReportStep.PREVIEW && storedOptions != null &&
        !writingOptions && source != null && it.pharmacyId == pharmacy && it.request == request }
    val columns = remember(current) { current?.columns().orEmpty() }
    var filtersOpen by rememberSaveable(pharmacy) { mutableStateOf(false) }
    var showAll by remember(current) { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    fun change(value: ReportRequest) = revise(value.copy(pharmacyId = pharmacy))
    fun move(forward: Boolean) {
        focus.clearFocus()
        moveStep(forward)
    }
    key(pharmacy) {
        val listState = rememberLazyListState()
        var lastOpenedStep by rememberSaveable(pharmacy) { mutableStateOf<String?>(null) }
        val stepKeys = remember { ReportStep.entries.map { "report_step_${it.name}" } }
        LaunchedEffect(step, stepKeys) {
            if (lastOpenedStep != step.name) {
                listState.scrollToItem(keyIndex(stepKeys, "report_step_${step.name}"))
                lastOpenedStep = step.name
            }
        }
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(UiSpacing.page),
            verticalArrangement = Arrangement.spacedBy(UiSpacing.section)) {
            items(ReportStep.entries, key = { stepKeys[it.ordinal] }) { panel ->
                val title = text(when (panel) {
                    ReportStep.SOURCE -> R.string.report_source_step
                    ReportStep.SCOPE -> R.string.report_scope_step
                    ReportStep.OPTIONS -> R.string.report_options_step
                    ReportStep.PREVIEW -> R.string.exchange_report_preview_title
                })
                WorkflowStepCard(title, panel.ordinal, step.ordinal) {
                    when (panel) {
                        ReportStep.SOURCE -> {
                            ChoicePicker(text(R.string.report_summary_source), listOf(false, true),
                                request.includeUnpublished, {
                                    text(if (it) R.string.report_source_local else R.string.report_source_published)
                                }, enabled = !busy, itemKey = { it.toString() }) { include ->
                                change(ReportRequest(includeUnpublished = include, pharmacyId = pharmacy))
                            }
                            SupportingText(text(R.string.report_source_help))
                            AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { loadSource() }) {
                                Text(text(R.string.report_reload_source))
                            }
                        }
                        ReportStep.SCOPE -> if (source != null) {
                            ReportScopeControls(source.catalog, request, busy, filtersOpen, { filtersOpen = !filtersOpen }, ::change)
                        }
                        ReportStep.OPTIONS -> {
                            ReportPresentationControls(options, busy || writingOptions || storedOptions == null, { setOptions(it) })
                            SupportingText(text(R.string.report_default_fields, listJoin(options.selectedFieldsInOrder.map { text(it.label) })))
                        }
                        ReportStep.PREVIEW -> if (current != null) {
                            ContentSection(title = text(R.string.report_summary_title)) {
                                current.summary().forEach { (label, value) -> LabeledValue(label, value) }
                            }
                            SupportingText(text.plural(R.plurals.exchange_report_save_full_count_format, current.medications.size, current.medications.size.toString()))
                            if (current.medications.isNotEmpty()) {
                                SectionHeading(text(R.string.report_preview_medications_heading))
                                (if (showAll) current.medications else current.medications.take(5)).forEach { med ->
                                    GroupedCard {
                                        columns.forEach { column ->
                                            val value = column.value(current, med)
                                            if (value.isNotEmpty()) LabeledValue(column.title, value)
                                        }
                                    }
                                }
                                if (current.medications.size > 5) {
                                    AppButton(variant = AppButtonVariant.QUIET, onClick = { showAll = !showAll }) {
                                        Text(text(if (showAll) R.string.exchange_report_show_first_five_action else R.string.exchange_report_show_all_action))
                                    }
                                }
                            }
                        }
                    }

                    AppDivider()
                    InlineOperationStatus(busy, message, cancel = { cancelOperation() })
                    if (!busy) ActionGroup {
                        if (panel != ReportStep.SOURCE) {
                            AppButton(variant = AppButtonVariant.QUIET, onClick = { move(forward = false) }) {
                                Text(text(R.string.report_previous_step_action))
                            }
                        }
                        when (panel) {
                            ReportStep.SOURCE, ReportStep.SCOPE -> {
                                AppButton(enabled = source != null, onClick = { move(forward = true) }) {
                                    Text(text(R.string.report_next_step_action))
                                }
                            }
                            ReportStep.OPTIONS -> {
                                AppButton(enabled = !writingOptions && storedOptions != null && source != null, onClick = {
                                    focus.clearFocus()
                                    prepare(request)
                                }) { Text(text(R.string.exchange_report_prepare_preview_action)) }
                            }
                            ReportStep.PREVIEW -> {
                                AppButton(enabled = current != null, onClick = { export(ReportFormat.XLSX) }) {
                                    Text(text(R.string.report_save_excel))
                                }
                                AppButton(enabled = current != null, onClick = { export(ReportFormat.PDF) }) {
                                    Text(text(R.string.exchange_report_save_pdf_action))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
