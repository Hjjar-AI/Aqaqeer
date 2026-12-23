package com.aqaqeer.app.ui

import androidx.compose.ui.Modifier

import com.aqaqeer.app.uiText
import com.aqaqeer.app.R

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aqaqeer.app.data.*
import com.aqaqeer.app.maintenance.*

/** Every ViewModel entry point Maintenance needs; keeps the screen body stateless and previewable. */
internal class MaintenanceActions(
    val stageReplacement: (android.net.Uri, CharArray) -> Unit = { _, _ -> },
    val changePin: (CharArray, CharArray, CharArray) -> Unit = { _, _, _ -> },
    val begin: (MaintenanceKind) -> Unit = {},
    val verifyReplacement: () -> Unit = {},
    val activateReplacement: () -> Unit = {},
    val finishReaderReplacement: () -> Unit = {},
    val replacementReview: (Map<String, Boolean>) -> Unit = {},
    val prepareSource: (Boolean, Map<String, Boolean>) -> Unit = { _, _ -> },
    val revocationGuide: () -> Unit = {},
    val rotationToken: (String) -> Unit = {},
    val reviewCancellation: (Map<String, Boolean>) -> Unit = {},
    val publishMaintenance: () -> Unit = {},
    val reviewDestination: (Map<String, Boolean>) -> Unit = {},
    val complete: () -> Unit = {},
    val inspectDestination: (String, Long, (String) -> Unit) -> Unit = { _, _, _ -> },
    val confirmDestination: (String, Long, String) -> Unit = { _, _, _ -> },
    val cancel: () -> Unit = {},
    val navigate: (Route) -> Unit = {},
    val reviewPending: () -> Unit = {},
    val cancelOperation: () -> Unit = {},
    val exportBackup: (String, CharArray, CharArray) -> Unit = { _, _, _ -> },
    val pickReplacement: ((android.net.Uri) -> Unit) -> Unit = { _ -> },
)

@Composable internal fun maintenanceActions(vm: CatalogViewModel): MaintenanceActions {
    val uiText = rememberUiText()
    val pending = remember { mutableStateOf<Pair<String, Pair<CharArray, CharArray>>?>(null) }
    val replacementSink = remember { mutableStateOf<((android.net.Uri) -> Unit)?>(null) }
    val picker = rememberDocumentPicker(
        onPicked = { uri -> val sink = replacementSink.value; replacementSink.value = null; if (uri != null) sink?.invoke(uri) },
        onFailure = {
            replacementSink.value = null
            vm.adminMessage.value = uiText(R.string.maintenance_file_picker_failed_message)
        })
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val held = pending.value; pending.value = null
        val flow = held?.first; val p = held?.second?.first; val c = held?.second?.second
        if (uri == null || flow == null || p == null || c == null) { p?.fill('\u0000'); c?.fill('\u0000') }
        else vm.secretCommand(null, p, c, queueOffline = false) { vm.maintenance.backup(uri, p, c, flow) }
    }
    return maintenanceActions(vm,
        pickReplacement = { sink -> replacementSink.value = sink; picker.launch() },
        exportBackup = { flow, password, confirmation ->
            pending.value = flow to (password to confirmation)
            try { save.launch("aqaqeer-maintenance-backup.aqbak") }
            catch (_: Exception) { pending.value = null; password.fill('\u0000'); confirmation.fill('\u0000'); vm.adminMessage.value = uiText(R.string.exchange_report_save_picker_failed_message) }
        })
}

@Composable internal fun maintenanceActions(vm: CatalogViewModel,
    pickReplacement: ((android.net.Uri) -> Unit) -> Unit, exportBackup: (String, CharArray, CharArray) -> Unit): MaintenanceActions = MaintenanceActions(
    exportBackup = exportBackup, pickReplacement = pickReplacement,
    stageReplacement = { uri, secret -> vm.secretCommand(null, secret, queueOffline = false) { vm.maintenance.stageReplacement(uri, secret) } },
    changePin = { a, b, c -> vm.secretCommand(null, a, b, c) { vm.pinChanges.change(a, b, c) } },
    begin = { kind -> vm.command(queueOffline = false) { vm.maintenance.begin(kind) } },
    verifyReplacement = { vm.command(queueOffline = false) { vm.maintenance.verifyReplacement() } },
    activateReplacement = { vm.command(queueOffline = false) { vm.maintenance.activateReplacement() } },
    finishReaderReplacement = { vm.command(queueOffline = false) { vm.maintenance.finishReaderReplacement() } },
    replacementReview = { choices -> vm.command(queueOffline = false) { vm.maintenance.replacementReview(choices) } },
    prepareSource = { retained, choices -> vm.command(queueOffline = false) { vm.maintenance.prepareSource(retained, choices) } },
    revocationGuide = { vm.command(queueOffline = false) { vm.maintenance.revocationGuide() } },
    rotationToken = { token -> vm.command(queueOffline = false) { vm.maintenance.rotationToken(token) } },
    reviewCancellation = { choices -> vm.command(queueOffline = false) { vm.maintenance.reviewCancellation(choices) } },
    publishMaintenance = { vm.command(queueOffline = false) { vm.maintenance.publishMaintenance() } },
    reviewDestination = { choices -> vm.command(queueOffline = false) { vm.maintenance.reviewDestination(choices) } },
    complete = { vm.command(queueOffline = false) { vm.maintenance.complete() } },
    inspectDestination = { token, group, done -> vm.command(queueOffline = false) { done(vm.maintenance.inspectDestination(token, group)) } },
    confirmDestination = { token, group, name -> vm.command(queueOffline = false) { vm.maintenance.confirmDestination(token, group, name) } },
    cancel = { vm.command(queueOffline = false) { vm.maintenance.cancel() } },
    navigate = vm::navigate,
    reviewPending = vm::review,
    cancelOperation = vm::cancelAdminOperation)

@Composable internal fun MaintenanceScreen(ready: CatalogState.Ready?, vm: CatalogViewModel) {
    if (ready?.isDemo == true) { DemoConnectionScreen(ready, vm); return }
    val status by vm.maintenance.status.collectAsStateWithLifecycle(initialValue = MaintenanceStatus(loading = true))
    val conflicts by vm.maintenance.conflicts.collectAsStateWithLifecycle()
    val busy by vm.adminBusy.collectAsStateWithLifecycle()
    val message by vm.adminMessage.collectAsStateWithLifecycle()
    MaintenanceContent(ready, status, conflicts, busy, message, maintenanceActions(vm))
}

/** Stateless rendering for previews; [MaintenanceActions] carries every ViewModel effect. */
@Composable internal fun MaintenanceContent(ready: CatalogState.Ready?, status: MaintenanceStatus,
    conflicts: List<com.aqaqeer.app.admin.EditConflict>, busy: Boolean, message: String?,
    actions: MaintenanceActions) {
    val uiText = rememberUiText()
    if (ready == null || ready.catalog.pharmacy == null) {
        FormPage { InformationCard(uiText(R.string.maintenance_title), uiText(R.string.maintenance_real_pharmacy_required_message)) }
        return
    }
    val j = status.journal
    if (ready.maintenanceRecoveryRequired || status.unreadable || (j != null && j.pharmacyId != ready.catalog.pharmacy.pharmacyId)) {
        FormPage { InformationCard(uiText(R.string.maintenance_protected_state_unreadable_title), uiText(R.string.maintenance_protected_state_retained_help)) }
        return
    }
    if (status.loading) { Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { AppSpinner() }; return }
    var choices by remember(j?.id) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    FormPage(showFieldConvention = true) {
        OperationStatus(busy, message, cancel = { actions.cancelOperation() })
        GroupedCard {
            LabeledValue(uiText(R.string.catalog_pharmacy_name_label), ready.catalog.pharmacy.name)
            if (ready.admin && (j == null || j.kind != MaintenanceKind.REPLACEMENT)) {
                NoticeStrip(Notice(uiText(R.string.maintenance_coordination), NoticeSeverity.WARNING))
            }
        }
        if (ready.restorePaused) {
            InformationCard(uiText(R.string.maintenance_restore_review_required_title), uiText(R.string.maintenance_restore_review_required_help))
            NavigationCard(uiText(R.string.backup_review_restore_action), { actions.navigate(Route.Backup) })
            return@FormPage
        }
        if (j == null) {
            var openTask by rememberSaveable(ready.catalog.pharmacy.pharmacyId) { mutableStateOf<String?>(null) }
            fun toggle(task: String) { openTask = if (openTask == task) null else task }
            val canChangePin = ready.admin && !ready.requiresUpdate
            if (ready.lifecycle == "SHARED" || canChangePin) GroupedCard(title = uiText(R.string.admin_maintenance_tasks_heading)) {
                if (ready.lifecycle == "SHARED") CollapsibleGroup(uiText(R.string.maintenance_replace_local_connection_title), openTask == "replacement", { toggle("replacement") }) {
                    ReplacementFileFields(busy, actions)
                }
                if (canChangePin) {
                    CollapsibleGroup(uiText(R.string.maintenance_change_admin_pin_title), openTask == "pin", { toggle("pin") }) { PinChangeFields(busy, actions) }
                    if (ready.lifecycle == "SHARED") listOf(MaintenanceKind.ROTATION, MaintenanceKind.MIGRATION).forEach { kind ->
                        val key = kind.name
                        CollapsibleGroup(uiText(if (kind == MaintenanceKind.ROTATION) R.string.maintenance_start_token_key_rotation_action else R.string.maintenance_start_relocation_action),
                            openTask == key, { toggle(key) }) {
                            NoticeStrip(Notice(uiText(R.string.review_sensitive), NoticeSeverity.WARNING))
                            SupportingText(uiText(R.string.maintenance_fresh_backup_required_help))
                            if (ready.pendingCount > 0 || ready.uncertain) {
                                SupportingText(uiText(R.string.maintenance_reconcile_pending_first_message))
                                AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { actions.reviewPending() }) { Text(uiText(R.string.navigation_publication_review_title)) }
                            }
                            AppButton(enabled = !busy && ready.pendingCount == 0 && !ready.uncertain,
                                onClick = { actions.begin(kind) }) {
                                Text(uiText(if (kind == MaintenanceKind.ROTATION) R.string.maintenance_start_token_key_rotation_action else R.string.maintenance_start_relocation_action))
                            }
                        }
                    }
                }
            }
            return@FormPage
        }
        val phases = if (j.kind == MaintenanceKind.REPLACEMENT) listOf(MaintenancePhase.PREPARING, MaintenancePhase.STAGED,
            MaintenancePhase.VERIFIED, MaintenancePhase.ACTIVATING, MaintenancePhase.REVIEW, MaintenancePhase.COMPLETE)
        else listOf(MaintenancePhase.PREPARING, MaintenancePhase.SOURCE_READY, MaintenancePhase.BACKED_UP) +
            (if (j.kind == MaintenanceKind.ROTATION) listOf(MaintenancePhase.TOKEN_CHANGE) else emptyList()) +
            listOf(MaintenancePhase.DESTINATION_READY, MaintenancePhase.PREPARED, MaintenancePhase.UPLOAD_STARTED,
                MaintenancePhase.UPLOADED, MaintenancePhase.WRITE_STARTED, MaintenancePhase.ACTIVATING, MaintenancePhase.COMPLETE)
        if (j.phase in phases) StepHeader(phases.map { maintenancePhaseLabel(it, uiText) }, phases.indexOf(j.phase))
        else NoticeStrip(Notice(maintenancePhaseLabel(j.phase, text = uiText), NoticeSeverity.WARNING))
        MaintenanceIdentity(uiText(R.string.maintenance_source_heading), j.sourceTitle, j.sourceBotId, j.sourceGroupId, j.sourceId, j.sourceTime)
        if (j.sourceUnavailable) NoticeStrip(Notice(uiText(R.string.maintenance_source_unverified_warning), NoticeSeverity.WARNING))
        if (j.destinationGroupId != null) MaintenanceIdentity(uiText(R.string.maintenance_destination_heading), j.destinationTitle, j.destinationBotId,
            j.destinationGroupId, j.candidateId, j.candidateTime)
        if (ready.admin && !ready.requiresUpdate) ConflictChoices(conflicts, choices, ready.catalog) { choices = it }
        ContentSection(title = uiText(R.string.maintenance_current_step_label)) {
            if (j.kind == MaintenanceKind.REPLACEMENT) {
                when (j.phase) {
                    MaintenancePhase.PREPARING -> ReplacementFileFields(busy, actions)
                    MaintenancePhase.STAGED, MaintenancePhase.VERIFIED -> {
                        AppButton(enabled = !busy, onClick = { actions.verifyReplacement() }) { Text(uiText(R.string.maintenance_verify_replacement_action)) }
                        if (j.phase == MaintenancePhase.VERIFIED) {
                            Text(uiText(R.string.maintenance_replacement_activation_help))
                            AppButton(enabled = !busy, onClick = { actions.activateReplacement() }) { Text(uiText(R.string.maintenance_activate_reader_connection_action)) }
                        }
                    }
                    MaintenancePhase.ACTIVATING -> AppButton(enabled = !busy, onClick = { actions.activateReplacement() }) { Text(uiText(R.string.maintenance_resume_activation_action)) }
                    MaintenancePhase.REVIEW, MaintenancePhase.COMPLETE -> {
                        if (ready.pendingCount == 0 && !ready.uncertain)
                            AppButton(enabled = !busy, onClick = { actions.finishReaderReplacement() }) { Text(uiText(R.string.maintenance_finish_reader_replacement_action)) }
                        if (ready.admin && !ready.requiresUpdate) {
                            Text(uiText(R.string.maintenance_retained_work_review_help))
                            AppButton(enabled = !busy, onClick = { actions.replacementReview(choices) }) { Text(uiText(R.string.maintenance_reconcile_without_publishing_action)) }
                        } else AuthorizationNeeded(busy, actions)
                    }
                    else -> Text(uiText(R.string.maintenance_retained_connection_help))
                }
            } else if (!ready.admin || ready.requiresUpdate) AuthorizationNeeded(busy, actions)
            else {
                if (j.phase in setOf(MaintenancePhase.PREPARING, MaintenancePhase.SOURCE_READY, MaintenancePhase.BACKED_UP, MaintenancePhase.TOKEN_CHANGE)) {
                    var retained by remember(j.id) { mutableStateOf(false) }
                    if (j.kind == MaintenanceKind.MIGRATION) CheckChoiceRow(retained,
                        uiText(R.string.maintenance_use_retained_recovery_label), enabled = !busy) { retained = it }
                    AppButton(enabled = !busy, onClick = { actions.prepareSource(retained, choices) }) { Text(uiText(R.string.maintenance_inspect_source_action)) }
                    if (j.sourceDigest != null) MaintenanceBackupFields(j, busy, actions)
                    if (j.receipt != null) Text(uiText(R.string.maintenance_backup_completed_message))
                }
                if (j.kind == MaintenanceKind.ROTATION) {
                    if (j.phase == MaintenancePhase.BACKED_UP) AppButton(enabled = !busy, onClick = { actions.revocationGuide() }) { Text(uiText(R.string.maintenance_continue_to_botfather_action)) }
                    if (j.phase == MaintenancePhase.TOKEN_CHANGE) {
                        Text(uiText(R.string.maintenance_token_revocation_help))
                        var token by remember(j.id) { mutableStateOf("") }
                        SecretField(uiText(R.string.maintenance_replacement_bot_token_label), token, { token = it }, required = true)
                        AppButton(enabled = !busy && token.isNotBlank() && j.receipt != null, onClick = {
                            val submitted = token; token = ""; actions.rotationToken(submitted)
                        }) { Text(uiText(R.string.maintenance_prepare_rotated_key_action)) }
                    }
                    if (j.phase in setOf(MaintenancePhase.TOKEN_CHANGE, MaintenancePhase.DESTINATION_READY, MaintenancePhase.PREPARED,
                            MaintenancePhase.UPLOAD_STARTED, MaintenancePhase.UPLOADED))
                        AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { actions.reviewCancellation(choices) }) { Text(uiText(R.string.maintenance_review_keep_key_action)) }
                } else if (j.phase == MaintenancePhase.BACKED_UP) DestinationFields(j, busy, actions)
                if (j.phase in setOf(MaintenancePhase.DESTINATION_READY, MaintenancePhase.PREPARED, MaintenancePhase.UPLOAD_STARTED,
                        MaintenancePhase.UPLOADED, MaintenancePhase.WRITE_STARTED, MaintenancePhase.ACTIVATING)) {
                    Text(uiText(R.string.maintenance_retry_verification_help))
                    AppButton(enabled = !busy, onClick = { actions.publishMaintenance() }) { Text(uiText(R.string.maintenance_verify_publish_continue_action)) }
                    if (j.phase in setOf(MaintenancePhase.WRITE_STARTED, MaintenancePhase.ACTIVATING)) {
                        AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { actions.reviewDestination(choices) }) { Text(uiText(R.string.maintenance_review_destination_snapshot_action)) }
                        AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { actions.reviewCancellation(choices) }) { Text(uiText(R.string.maintenance_review_cancellation_action)) }
                    }
                }
                if (j.phase == MaintenancePhase.COMPLETE) {
                    Text(uiText(R.string.maintenance_activation_completed_help))
                    AppButton(enabled = !busy, onClick = { actions.complete() }) { Text(uiText(R.string.maintenance_confirm_completion_action)) }
                }
            }
        }
        if (j.phase !in setOf(MaintenancePhase.WRITE_STARTED, MaintenancePhase.ACTIVATING, MaintenancePhase.REVIEW, MaintenancePhase.COMPLETE))
            AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { actions.cancel() }) { Text(uiText(R.string.maintenance_cancel_safely_action)) }
        else NoticeStrip(Notice(uiText(R.string.maintenance_possible_remote_changes_warning), NoticeSeverity.WARNING))
    }
}
