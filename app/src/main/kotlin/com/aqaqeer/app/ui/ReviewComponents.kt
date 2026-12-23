package com.aqaqeer.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.Dp
import com.aqaqeer.app.R
import com.aqaqeer.app.uiText

/** Screen-owned expansion lets drawers, accordions and settings use different policies. */
@Composable internal fun CollapsibleGroup(title: String, expanded: Boolean, toggle: () -> Unit,
    modifier: Modifier = Modifier, contentSpacing: Dp = UiSpacing.related, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().animateContentSize()) {
        DisclosureHeader(title, expanded, toggle)
        if (expanded) ContentSection(spacing = contentSpacing, content = content)
    }
}

internal enum class NoticeSeverity { INFO, WARNING, ERROR }
internal data class Notice(val text: String, val severity: NoticeSeverity = NoticeSeverity.INFO,
    val actionLabel: String? = null, val action: (() -> Unit)? = null)

@Composable internal fun NoticeStrip(notice: Notice, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
        color = when (notice.severity) {
            NoticeSeverity.ERROR -> colors.errorContainer
            NoticeSeverity.WARNING -> LocalStatusColors.current.warning.container
            NoticeSeverity.INFO -> colors.surfaceVariant
        }) {
        Column(Modifier.padding(UiSpacing.related), verticalArrangement = Arrangement.spacedBy(UiSpacing.hair)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
                AppIcon(if (notice.severity == NoticeSeverity.INFO) UiIcon.INFO else UiIcon.WARNING)
                Text(notice.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
            if (notice.actionLabel != null && notice.action != null)
                AppButton(variant = AppButtonVariant.QUIET, enabled = enabled, onClick = notice.action) { Text(notice.actionLabel) }
        }
    }
}

@Composable internal fun AdaptivePickers(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    BoxWithConstraints {
        if (maxWidth < LayoutTokens.pickerStackWidth * LocalLayoutMetrics.current.fontScale) Column(verticalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
            first(); second()
        } else Row(horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
            Box(Modifier.weight(1f)) { first() }; Box(Modifier.weight(1f)) { second() }
        }
    }
}

@Composable internal fun EmptyState(title: String, body: String? = null, actions: (@Composable () -> Unit)? = null) {
    val compactHeight = compactHeight()
    Column(Modifier.fillMaxWidth().padding(if (compactHeight) UiSpacing.section else UiSpacing.group), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UiSpacing.section)) {
        EmptyCapsule(Modifier.size(if (compactHeight) Size.illustrationSmall else Size.illustrationLarge))
        Text(title, style = MaterialTheme.typography.titleMedium)
        body?.let { SupportingText(it) }
        actions?.invoke()
    }
}

@Composable internal fun CopyableValue(label: String, value: String) {
    val uiText = rememberUiText()
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember(value) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { SupportingText(label); Text(bidi(value)) }
        AppButton(variant = AppButtonVariant.QUIET, onClick = { scope.launch {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, value)))
            copied = true
        } }) {
            Text(uiText(if (copied) R.string.review_copied else R.string.review_copy))
        }
    }
}

@Composable internal fun DestructiveConfirmButton(enabled: Boolean = true, onClick: () -> Unit, label: String) {
    AppButton(onClick = onClick, enabled = enabled, variant = AppButtonVariant.DESTRUCTIVE) { Text(label) }
}

/** Anchored menu; the screen freezes and validates its selection when opening it. */
@Composable internal fun EditableStatusPill(status: com.aqaqeer.app.data.AvailabilityStatus,
    onOpen: (() -> Unit)?, expanded: Boolean, dismiss: () -> Unit,
    choose: (com.aqaqeer.app.data.AvailabilityStatus) -> Unit, enabled: Boolean = true, dense: Boolean = false,
    editable: Boolean = onOpen != null, saving: Boolean = false) {
    val uiText = rememberUiText()
    Box(if (editable) Modifier.sizeIn(minWidth = UiSpacing.touch, minHeight = UiSpacing.touch) else Modifier, contentAlignment = Alignment.Center) {
        StatusBadge(status, onOpen, dense = dense, editable = editable, enabled = enabled, saving = saving)
        AppPopupMenu(expanded = expanded, onDismissRequest = dismiss) {
            com.aqaqeer.app.data.MedicationPresentation.editableStatuses.forEach { candidate ->
                DropdownMenuItem(text = { Text(statusLabel(candidate, text = uiText)) }, enabled = enabled && !saving && candidate != status,
                    onClick = { choose(candidate) }, trailingIcon = if (candidate == status) ({ AppIcon(UiIcon.CHECK) }) else null)
            }
        }
    }
}

@Composable internal fun SetupChecklist(ready: com.aqaqeer.app.data.CatalogState.Ready, navigate: (Route) -> Unit) {
    val uiText = rememberUiText()
    val context = androidx.compose.ui.platform.LocalContext.current
    val pharmacy = ready.catalog.pharmacy?.pharmacyId ?: return
    val prefs = remember { context.getSharedPreferences("setup_checklist", android.content.Context.MODE_PRIVATE) }
    var hidden by rememberSaveable(pharmacy) { mutableStateOf(prefs.getBoolean(pharmacy, false)) }
    val tasks = listOf(
        Triple(R.string.review_check_catalog, ready.catalog.medications.isNotEmpty(), Route.EditMedication()),
        Triple(R.string.review_check_connection, ready.hasPublicationConnection, Route.Setup),
        Triple(R.string.review_check_publish, ready.publishedAt != null, Route.Review),
        Triple(R.string.review_check_backup, ready.hasBackup, Route.Backup))
    if (hidden || ready.requiresUpdate || ready.maintenancePaused || ready.restorePaused) return

    var expanded by rememberSaveable(pharmacy) { mutableStateOf(false) }
    val completed = tasks.count { it.second }
    GroupedCard {
        CollapsibleGroup(uiText(R.string.admin_hub_checklist_progress, uiText(R.string.review_setup_checklist), completed, tasks.size), expanded,
            { expanded = !expanded }) {
            tasks.forEach { (label, complete, route) ->
                if (complete) {
                    Row(Modifier.fillMaxWidth().padding(vertical = UiSpacing.hair).semantics(mergeDescendants = true) {
                        stateDescription = uiText(R.string.shared_step_completed)
                    }, verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
                        AppIcon(UiIcon.CHECK)
                        SupportingText(uiText(label))
                    }
                } else {
                    NavigationRow(uiText(label), { navigate(route) }, modifier = Modifier.semantics {
                        stateDescription = uiText(R.string.shared_step_pending)
                    })
                }
            }
            if (completed == tasks.size) {
                AppButton(variant = AppButtonVariant.QUIET, onClick = {
                    prefs.edit().putBoolean(pharmacy, true).apply()
                    hidden = true
                }) { Text(uiText(R.string.review_hide_checklist)) }
            }
        }
    }
}
