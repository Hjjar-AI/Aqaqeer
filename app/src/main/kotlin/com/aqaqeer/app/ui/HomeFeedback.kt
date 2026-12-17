package com.aqaqeer.app.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import com.aqaqeer.app.R
import com.aqaqeer.app.data.CatalogState
import com.aqaqeer.app.data.RefreshOutcome
import kotlinx.coroutines.delay

internal val CatalogState.Ready.hasSavedCatalog: Boolean
    get() = publishedAt != null || lastSuccessfulRefreshAt != null || catalog.medications.isNotEmpty()

internal val CatalogState.Ready.needsFirstRefresh: Boolean
    get() = !isDemo && lifecycle == "SHARED" && !hasSavedCatalog

internal val RefreshOutcome.messageResource: Int
    get() = when (this) {
        RefreshOutcome.APPLIED -> R.string.logic_refresh_applied
        RefreshOutcome.UNCHANGED -> R.string.logic_refresh_current
    }

@Composable internal fun PullRefreshFeedback(result: PullRefreshResult, dismiss: (PullRefreshResult) -> Unit) {
    val text = rememberUiText()
    val timeout = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        4_000L, containsText = true,
    ) ?: 4_000L
    LaunchedEffect(result, timeout) {
        delay((timeout - (SystemClock.elapsedRealtime() - result.shownAt)).coerceAtLeast(0L))
        dismiss(result)
    }
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Text(text(result.outcome.messageResource), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = UiSpacing.page, vertical = UiSpacing.related))
    }
}

@Composable internal fun FirstRefreshCard(online: Boolean, state: RefreshUiState, refresh: (() -> Unit)?) {
    val text = rememberUiText()
    GroupedCard(title = text(R.string.home_first_refresh_title)) {
        SupportingText(text(if (online) R.string.home_first_refresh_help else R.string.home_first_refresh_offline_help))
        if (refresh != null) RefreshControls(state, refresh, enabled = online)
        else state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable internal fun WhatsNewEmptyCard(hasChanges: Boolean, turnOff: () -> Unit) {
    val text = rememberUiText()
    GroupedCard(title = text(if (hasChanges) R.string.home_whats_new_no_matches else R.string.home_whats_new_empty)) {
        AppButton(variant = AppButtonVariant.QUIET, onClick = turnOff) {
            Text(text(R.string.home_whats_new_turn_off))
        }
    }
}

@Composable internal fun RemovedMedicationsCard(names: List<String>, showAll: () -> Unit, dismiss: () -> Unit) {
    val text = rememberUiText()
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
        ContentSection(Modifier.padding(UiSpacing.section)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
                AppIcon(UiIcon.REMOVE, size = Size.iconM)
                SectionHeading(text(R.string.review_removed_heading), Modifier.weight(1f))
                AppIconButton(onClick = dismiss) {
                    AppIcon(UiIcon.CLOSE, description = text(R.string.home_removed_dismiss))
                }
            }
            SupportingText(text(R.string.review_removed_help))
            names.take(3).forEach { RemovedMedicationName(it) }
            if (names.size > 3) AppButton(variant = AppButtonVariant.QUIET, onClick = showAll) {
                Text(text(R.string.home_removed_show_all))
            }
        }
    }
}

@Composable internal fun RemovedMedicationsDialog(names: List<String>, dismiss: () -> Unit) {
    val text = rememberUiText()
    AppDialog(onDismissRequest = dismiss, title = { Text(text(R.string.review_removed_heading)) }, text = {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = minOf(maxHeight, viewportHeight(0.65f))),
                verticalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
                items(names) { RemovedMedicationName(it) }
            }
        }
    }, confirmButton = {
        AppButton(variant = AppButtonVariant.QUIET, onClick = dismiss) { Text(text(R.string.shared_close_action)) }
    })
}

@Composable private fun RemovedMedicationName(name: String) {
    Text(bidi(name), style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant, textDecoration = TextDecoration.LineThrough)
}
