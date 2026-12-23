package com.aqaqeer.app.ui

import com.aqaqeer.app.data.MedicationPresentation

import com.aqaqeer.app.uiText
import com.aqaqeer.app.R

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aqaqeer.app.data.CatalogState
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Screen-scoped form state for BackupScreen. One remembered holder instead of scattered locals;
 * the export secrets share its lifecycle and are cleared when the holder leaves composition.
 */
@Stable internal class BackupScreenState {
    var password by mutableStateOf("")
    var confirmation by mutableStateOf("")
    var restorePassword by mutableStateOf("")
    var selected by mutableStateOf<Uri?>(null)
    var typedName by mutableStateOf("")
    var confirmed by mutableStateOf(false)
    var exportSucceeded by mutableStateOf(false)
    val secrets = BackupExportSecrets()
}

@Composable internal fun rememberBackupScreenState(): BackupScreenState = remember { BackupScreenState() }

@Composable internal fun BackupScreen(state: AppUiState, vm: CatalogViewModel) {
    val uiText = rememberUiText()
    val ready = state.catalog as? CatalogState.Ready ?: return
    val busy by vm.adminBusy.collectAsStateWithLifecycle()
    val message by vm.adminMessage.collectAsStateWithLifecycle()
    val sharing by vm.sharing.status.collectAsStateWithLifecycle()
    val form = rememberBackupScreenState()
    DisposableEffect(form) { onDispose { form.secrets.clear() } }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val p = form.secrets.password; val c = form.secrets.confirmation; form.secrets.password = null; form.secrets.confirmation = null
        if (uri == null || p == null || c == null) { p?.fill('\u0000'); c?.fill('\u0000') }
        else vm.secretCommand(null, p, c) { if (ready.isDemo) vm.demoFiles.exportBackup(uri, p, c) else vm.backups.export(uri, p, c); form.exportSucceeded = true }
    }
    val pick = rememberDocumentPicker(onPicked = { form.selected = it },
        onFailure = { vm.adminMessage.value = uiText(R.string.backup_file_picker_failed_message) })
    BackupContent(ready, busy, message, sharing, form,
        cancelOperation = vm::cancelAdminOperation,
        navigate = vm::navigate,
        pickFile = { pick.launch() },
        launchExport = { name ->
            form.exportSucceeded = false
            form.secrets.clear(); form.secrets.password = form.password.toCharArray(); form.secrets.confirmation = form.confirmation.toCharArray(); form.password = ""; form.confirmation = ""
            try { export.launch(name) } catch (_: Exception) { form.secrets.clear(); vm.adminMessage.value = uiText(R.string.backup_file_picker_failed_message) }
        },
        restore = { uri, pass, typed, confirmed ->
            vm.secretCommand(Route.Home, pass) { if (ready.isDemo) vm.demoFiles.restoreBackup(uri, pass, typed, confirmed) else vm.backups.restore(uri, pass, typed, confirmed) }
        },
        onResumeDemoRestore = { vm.command(queueOffline = false) { com.aqaqeer.app.admin.DemoSession.resumeRestore() } },
        onInspectConnection = { token, done -> vm.command { done(vm.sharing.inspectRestoredConnection(token)) } },
        onConfirmConnection = { token, name -> vm.command { vm.sharing.confirmRestoredConnection(token, name) } },
        onReconcile = { replace, name, choices -> vm.command(queueOffline = false) { vm.sharing.reconcileRestore(replace, name, choices) } })
}

/** Stateless rendering for previews; the ViewModel adapter owns pickers, secrets and restore commands. */
@Composable internal fun BackupContent(ready: CatalogState.Ready, busy: Boolean, message: String?,
    sharing: com.aqaqeer.app.admin.SharingStatus, form: BackupScreenState,
    cancelOperation: () -> Unit = {}, navigate: (Route) -> Unit = {}, pickFile: () -> Unit = {},
    launchExport: (String) -> Unit = {}, restore: (Uri, CharArray, String, Boolean) -> Unit = { _, _, _, _ -> },
    onResumeDemoRestore: () -> Unit = {}, onInspectConnection: (String, (String?) -> Unit) -> Unit = { _, _ -> },
    onConfirmConnection: (String, String) -> Unit = { _, _ -> },
    onReconcile: (Boolean, String, Map<String, Boolean>) -> Unit = { _, _, _ -> }) {
    val uiText = rememberUiText()
    val restoreSteps = listOf(uiText(R.string.review_select_file), uiText(R.string.backup_restore_verify_step),
        uiText(R.string.backup_restore_paused_title))
    FormPage(Modifier.testTag("backup_screen"), showFieldConvention = true) {
        OperationStatus(busy || sharing.busy, message,
            if (form.exportSucceeded) uiText(R.string.backup_export_success_message) else if (ready.restorePaused) sharing.message else null,
            cancelOperation)
        if (ready.isDemo) NoticeStrip(Notice(uiText(R.string.demo_backup_help)))
        if (ready.restorePaused) {
            StepHeader(restoreSteps, 2)
            NoticeStrip(Notice(uiText(R.string.backup_restore_admin_reconciliation_help), NoticeSeverity.WARNING))
            if (!ready.admin) {
                NavigationCard(uiText(R.string.backup_authorize_admin_action), { navigate(Route.Promote) })
                return@FormPage
            }
            RestoreReview(ready, sharing, busy || sharing.busy, onResumeDemoRestore, onReconcile, onInspectConnection, onConfirmConnection)
        }
        if (ready.admin) {
            GroupedCard(title = uiText(R.string.backup_export_heading)) {
                SupportingText(uiText(R.string.backup_export_contents_help))
                SupportingText(uiText(R.string.backup_file_size_limit_help))
                BackupPassphraseFields(form.password, form.confirmation, { form.password = it }, { form.confirmation = it })
                AppButton(enabled = !busy && com.aqaqeer.app.security.files.PassphraseRule.isAcceptable(form.password, form.confirmation), onClick = {
                    val time = ZonedDateTime.now(ZoneId.of(ready.catalog.pharmacy?.timezone ?: DEFAULT_PRESENTATION_TIMEZONE))
                    launchExport("aqaqeer-${if (ready.isDemo) "demo-" else ""}backup-${time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm"))}.aqbak")
                }) { Text(uiText(R.string.backup_choose_export_destination_action)) }
            }
        }
        if (ready.maintenancePaused) {
            InformationCard(uiText(R.string.backup_restore_maintenance_blocked_title), uiText(R.string.backup_restore_maintenance_blocked_help))
            NavigationCard(uiText(R.string.backup_review_maintenance_action), { navigate(Route.Maintenance) })
            return@FormPage
        }
        if (ready.catalog.pharmacy == null || ready.admin) {
            ContentSection(title = uiText(R.string.backup_restore_welcome_action)) {
                StepHeader(restoreSteps, if (form.selected != null) 1 else 0)
                GroupedCard {
                    Text(uiText(R.string.backup_restore_validation_help))
                    AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { pickFile() }) { Text(if (form.selected == null) uiText(R.string.backup_choose_restore_file_action) else uiText(R.string.backup_change_restore_file_action)) }
                    if (form.selected != null) {
                        if (ready.catalog.pharmacy != null) {
                            NoticeStrip(Notice(uiText(R.string.backup_replace_local_data_warning_format,
                                MedicationPresentation.displayDigits(ready.pendingCount.toString())), NoticeSeverity.WARNING))
                        }
                        SecretField(uiText(R.string.backup_restore_passphrase_label), form.restorePassword, { form.restorePassword = it }, required = true)
                        if (ready.catalog.pharmacy != null) {
                            FormField(uiText(R.string.backup_current_pharmacy_confirmation_label), form.typedName, { form.typedName = it }, required = true)
                            CheckChoiceRow(form.confirmed, uiText(R.string.backup_replace_local_data_acknowledgement_label)) { form.confirmed = it }
                        }
                        DestructiveConfirmButton(enabled = !busy && form.restorePassword.isNotEmpty() &&
                            (ready.catalog.pharmacy == null || form.confirmed && form.typedName == ready.catalog.pharmacy.name), onClick = {
                            val uri = form.selected ?: return@DestructiveConfirmButton; val p = form.restorePassword.toCharArray(); form.restorePassword = ""
                            restore(uri, p, form.typedName, form.confirmed); form.selected = null
                        }, label = uiText(R.string.backup_validate_restore_action))
                    }
                }
            }
        } else NoticeStrip(Notice(uiText(R.string.backup_restore_admin_only_message)))
    }
}

@Composable private fun RestoreReview(ready: CatalogState.Ready, sharing: com.aqaqeer.app.admin.SharingStatus, busy: Boolean,
    onResumeDemoRestore: () -> Unit, onReconcile: (Boolean, String, Map<String, Boolean>) -> Unit,
    onInspectConnection: (String, (String?) -> Unit) -> Unit, onConfirmConnection: (String, String) -> Unit) {
    val uiText = rememberUiText()
    if (ready.isDemo) {
        SupportingText(uiText(R.string.demo_restore_review_help))
        AppButton(enabled = !busy, onClick = onResumeDemoRestore) {
            Text(uiText(R.string.backup_inspect_reconciliation_action))
        }
        return
    }
    var replace by remember { mutableStateOf(false) }; var typedName by remember { mutableStateOf("") }
    var choices by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    if (ready.restoreHasConnection) RestoreConnectionCheck(ready.restoreConnectionConfirmed, busy, onInspectConnection, onConfirmConnection)
    ConflictChoices(sharing.conflicts, choices, ready.catalog) { choices = it }
    if (ready.lifecycle == "LOCAL_DRAFT") {
        AppButton(enabled = !busy && (!ready.restoreHasConnection || ready.restoreConnectionConfirmed),
            onClick = { onReconcile(false, "", choices) }) { Text(uiText(R.string.backup_continue_local_draft_action)) }
        return
    }
    GroupedCard(title = uiText(R.string.history_restore_reconciled_label)) {
        CheckChoiceRow(replace, uiText(R.string.backup_replace_published_contents_label)) { replace = it; choices = emptyMap() }
        if (replace) FormField(uiText(R.string.backup_restored_pharmacy_confirmation_label), typedName, { typedName = it }, required = true)
        AppButton(enabled = !busy && ready.restoreConnectionConfirmed && (!replace || typedName == ready.catalog.pharmacy?.name), onClick = {
            onReconcile(replace, typedName, choices)
        }) { Text(uiText(R.string.backup_inspect_reconciliation_action)) }
    }
}

@Composable private fun RestoreConnectionCheck(confirmed: Boolean, busy: Boolean,
    onInspectConnection: (String, (String?) -> Unit) -> Unit, onConfirmConnection: (String, String) -> Unit) {
    val uiText = rememberUiText()
    var token by remember { mutableStateOf("") }; var title by remember(token) { mutableStateOf<String?>(null) }
    GroupedCard(title = uiText(R.string.backup_confirm_restored_connection_title)) {
        SecretField(uiText(R.string.backup_replacement_bot_token_label), token, { token = it }, required = false, rule = uiText(R.string.backup_replacement_bot_token_rule), tag = uiText(R.string.backup_replacement_bot_token_label_with_guidance))
        Text(uiText(R.string.backup_replacement_bot_token_help))
        AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { onInspectConnection(token) { title = it } }) { Text(uiText(R.string.backup_verify_connection_group_action)) }
        title?.let { name ->
            LabeledValue(uiText(R.string.backup_confirm_group_title), name)
            AppButton(enabled = !busy, onClick = { onConfirmConnection(token, name); token = ""; title = null }) { Text(uiText(R.string.backup_confirm_correct_group_action)) }
        }
        Text(if (confirmed) uiText(R.string.backup_group_confirmed_message) else uiText(R.string.backup_connection_unconfirmed_message))
    }
}
