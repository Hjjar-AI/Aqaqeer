package com.aqaqeer.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.aqaqeer.app.R
import com.aqaqeer.app.data.*
import com.aqaqeer.app.maintenance.*

/** Stateless maintenance sub-forms; every effect is supplied through [MaintenanceActions]. */

@Composable internal fun ReplacementFileFields(busy: Boolean, actions: MaintenanceActions) {
    val uiText = rememberUiText()
    var selected by remember { mutableStateOf<android.net.Uri?>(null) }
    var password by remember { mutableStateOf("") }
    AppButton(variant = AppButtonVariant.QUIET, enabled = !busy, onClick = { actions.pickReplacement { selected = it } }) {
        Text(uiText(R.string.maintenance_choose_replacement_file_action))
    }
    SecretField(uiText(R.string.maintenance_replacement_file_password_label), password, { password = it }, required = true)
    AppButton(enabled = !busy && selected != null && password.isNotEmpty(), onClick = {
        val uri = selected ?: return@AppButton; val secret = password.toCharArray(); password = ""
        actions.stageReplacement(uri, secret)
    }) { Text(uiText(R.string.maintenance_stage_replacement_file_action)) }
}

@Composable internal fun PinChangeFields(busy: Boolean, actions: MaintenanceActions) {
    val uiText = rememberUiText()
    var current by remember { mutableStateOf("") }; var next by remember { mutableStateOf("") }; var confirmation by remember { mutableStateOf("") }
    SecretField(uiText(R.string.maintenance_current_admin_pin_label), current, { current = it }, required = true, numericSecret = true,
        validate = { FormGuidance.pin(it, uiText) })
    SecretField(uiText(R.string.maintenance_new_admin_pin_label), next, { next = it }, required = true, numericSecret = true,
        validate = { FormGuidance.pin(it, uiText) }, rule = uiText(R.string.maintenance_new_admin_pin_rule),
        tag = uiText(R.string.maintenance_new_admin_pin_label_with_guidance))
    SecretField(uiText(R.string.maintenance_confirm_new_admin_pin_label), confirmation, { confirmation = it }, required = true,
        numericSecret = true, validate = { if (it.map { c -> Character.digit(c, 10) } == next.map { c -> Character.digit(c,
        10) }) null else uiText(R.string.catalog_admin_pin_mismatch_error) })
    SupportingText(uiText(R.string.maintenance_admin_pin_propagation_help))
    AppButton(enabled = !busy && current.isNotEmpty() && next.isNotEmpty() && confirmation.isNotEmpty(), onClick = {
        val a = current.toCharArray(); val b = next.toCharArray(); val c = confirmation.toCharArray()
        current = ""; next = ""; confirmation = ""
        actions.changePin(a, b, c)
    }) { Text(uiText(R.string.maintenance_save_admin_pin_change_action)) }
}

@Composable internal fun AuthorizationNeeded(busy: Boolean, actions: MaintenanceActions) {
    val uiText = rememberUiText()
    Text(uiText(R.string.maintenance_admin_authorization_required_help))
    NavigationCard(uiText(R.string.maintenance_authorize_admin_action), { actions.navigate(Route.Promote) }, enabled = !busy)
}

@Composable internal fun MaintenanceIdentity(label: String, title: String?, bot: Long?, group: Long?, publication: String?, time: String?) {
    val uiText = rememberUiText()
    var expanded by rememberSaveable(label, publication) { mutableStateOf(false) }
    CollapsibleGroup(label, expanded, { expanded = !expanded }) {
        title?.let { Text(it) }
        bot?.let { CopyableValue(uiText(R.string.maintenance_bot_label), it.toString()) }
        group?.let { CopyableValue(uiText(R.string.maintenance_group_label), it.toString()) }
        publication?.let { CopyableValue(uiText(R.string.maintenance_publication_label), it) }
        time?.let { LabeledValue(uiText(R.string.maintenance_publication_time_utc_label), bidi(it)) }
    }
}

@Composable internal fun MaintenanceBackupFields(j: MaintenanceJournal, busy: Boolean, actions: MaintenanceActions) {
    val uiText = rememberUiText()
    var password by remember(j.id) { mutableStateOf("") }; var confirmation by remember(j.id) { mutableStateOf("") }
    GroupedCard(title = uiText(R.string.maintenance_fresh_backup_title)) {
        BackupPassphraseFields(password, confirmation, { password = it }, { confirmation = it })
        SupportingText(uiText(R.string.maintenance_backup_limits_help))
        AppButton(enabled = !busy && com.aqaqeer.app.security.files.PassphraseRule.isAcceptable(password, confirmation), onClick = {
            val p = password.toCharArray(); val c = confirmation.toCharArray()
            password = ""; confirmation = ""
            actions.exportBackup(j.id, p, c)
        }) { Text(uiText(R.string.maintenance_export_verified_backup_action)) }
    }
}

@Composable internal fun DestinationFields(j: MaintenanceJournal, busy: Boolean, actions: MaintenanceActions) {
    val uiText = rememberUiText()
    var token by remember(j.id) { mutableStateOf("") }; var group by remember(j.id) { mutableStateOf("") }
    var title by remember(token, group) { mutableStateOf<String?>(null) }
    GroupedCard(title = uiText(R.string.maintenance_destination_connection_title)) {
        SecretField(uiText(R.string.maintenance_destination_bot_token_label), token, { token = it }, required = true)
        FormField(uiText(R.string.maintenance_destination_group_id_label), group, { group = groupIdInput(it) }, required = true,
            validate = { FormGuidance.group(it, uiText) }, ltr = true,
            supportingText = uiText(R.string.maintenance_destination_group_id_help))
        Text(uiText(R.string.maintenance_empty_destination_help))
        AppButton(variant = AppButtonVariant.QUIET, enabled = !busy && token.isNotBlank() && group.toLongOrNull()?.let { it < 0 } == true,
            onClick = {
            val t = token; val g = group.toLong()
            actions.inspectDestination(t, g) { title = it }
        }) { Text(uiText(R.string.maintenance_verify_destination_action)) }
        title?.let { name ->
            LabeledValue(uiText(R.string.maintenance_confirm_destination_title), name + "\n" + bidi(group))
            AppButton(enabled = !busy, onClick = {
                val t = token; val g = group.toLong(); token = ""; title = null
                actions.confirmDestination(t, g, name)
            }) { Text(uiText(R.string.maintenance_relocation_confirmation_label)) }
        }
    }
}

internal fun maintenancePhaseLabel(phase: MaintenancePhase, text: UiText): String = run {
    val uiText = text
    when (phase) {
    MaintenancePhase.PREPARING -> uiText(R.string.maintenance_prepare_keep_current_connection_action)
    MaintenancePhase.STAGED -> uiText(R.string.maintenance_phase_replacement_pending_message)
    MaintenancePhase.VERIFIED -> uiText(R.string.maintenance_phase_replacement_verified_message)
    MaintenancePhase.SOURCE_READY -> uiText(R.string.maintenance_phase_source_reviewed_message)
    MaintenancePhase.BACKED_UP -> uiText(R.string.maintenance_phase_backup_saved_message)
    MaintenancePhase.TOKEN_CHANGE -> uiText(R.string.maintenance_phase_token_revocation_message)
    MaintenancePhase.DESTINATION_READY -> uiText(R.string.maintenance_phase_destination_ready_message)
    MaintenancePhase.PREPARED -> uiText(R.string.maintenance_phase_publication_prepared_message)
    MaintenancePhase.UPLOAD_STARTED -> uiText(R.string.maintenance_phase_upload_started_message)
    MaintenancePhase.UPLOADED -> uiText(R.string.maintenance_phase_uploaded_message)
    MaintenancePhase.WRITE_STARTED -> uiText(R.string.maintenance_phase_write_started_message)
    MaintenancePhase.ACTIVATING -> uiText(R.string.maintenance_phase_activating_message)
    MaintenancePhase.REVIEW -> uiText(R.string.maintenance_phase_review_message)
    MaintenancePhase.COMPLETE -> uiText(R.string.maintenance_phase_complete_message)
    MaintenancePhase.CANCELLING -> uiText(R.string.maintenance_phase_cancelling_message)
}
}
