package com.aqaqeer.app.ui

import com.aqaqeer.app.uiText

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.core.text.BidiFormatter
import com.aqaqeer.app.R
import com.aqaqeer.app.data.*

internal fun bidi(value: String): String = BidiFormatter.getInstance(true).unicodeWrap(value)
/** Why publication is blocked, or null when it may proceed. Shared by the toolbar and Home. */
internal fun publicationBlockedReason(ready: CatalogState.Ready, sharing: com.aqaqeer.app.admin.SharingStatus, working: Boolean): String? = when {
    ready.requiresUpdate -> uiText(R.string.publication_pending_update_required_message)
    ready.maintenancePaused -> uiText(R.string.publication_maintenance_block_message)
    ready.restorePaused -> uiText(R.string.publication_restore_review_block_message)
    working -> uiText(R.string.publication_pending_busy_message)
    !ready.hasPublicationConnection -> uiText(R.string.publication_pending_setup_required_message)
    sharing.conflicts.isNotEmpty() -> uiText(R.string.publication_pending_conflicts_message)
    ready.uncertain -> uiText(R.string.publication_pending_attempt_review_message)
    else -> null
}

internal fun statusLabel(status: AvailabilityStatus, text: UiText): String = run {
    val uiText = text
    uiText(when (status) {
    AvailabilityStatus.AVAILABLE -> R.string.status_available
    AvailabilityStatus.LOW -> R.string.status_low
    AvailabilityStatus.OUT -> R.string.status_out
})
}

@Composable internal fun MedicationTitle(medication: Medication, singleLine: Boolean = false, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = UiSpacing.hair), verticalArrangement = Arrangement.spacedBy(UiSpacing.hair)) {
        Text(bidi(MedicationPresentation.scientificName(medication)), fontWeight = FontWeight.Bold,
            maxLines = if (singleLine) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge,
            modifier = if (singleLine) Modifier.testTag("screen_title") else Modifier)
        Text(bidi(MedicationPresentation.westernDigits(medication.strength)), style = MaterialTheme.typography.labelLarge)
    }
}
