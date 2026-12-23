package com.aqaqeer.app.ui

import com.aqaqeer.app.uiText

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.aqaqeer.app.R
import com.aqaqeer.app.admin.SharingStatus
import com.aqaqeer.app.data.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun AppTopBar(title: String, titleMedication: Medication?, readyForTitle: CatalogState.Ready?, homeDestination: Boolean,
    configured: Boolean, drawerEligible: Boolean, dualPane: Boolean, homeModalOpen: Boolean, dataTimesOpen: Boolean,
    adminBusy: Boolean, sharing: SharingStatus, showDataTimes: () -> Unit, openMenu: () -> Unit,
    back: () -> Unit, review: () -> Unit, medicationActions: @Composable (CatalogState.Ready, Medication) -> Unit) {
    val uiText = rememberUiText()
    TopAppBar(title = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
            if (homeDestination && configured) BrandEmblem(Modifier.size(Space.xxl), description = null)
            Box(Modifier.weight(1f).then(if (drawerEligible) Modifier
                .heightIn(min = UiSpacing.touch)
                .clickable(enabled = !homeModalOpen && !dataTimesOpen,
                    onClickLabel = uiText(R.string.home_data_times_description), onClick = showDataTimes)
                else Modifier), contentAlignment = Alignment.CenterStart) {
                if (titleMedication != null && !dualPane) {
                    MedicationTitle(titleMedication, singleLine = true)
                } else Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("screen_title"))
            }
            if (drawerEligible) HomeRefreshBadge(requireNotNull(readyForTitle),
                enabled = !homeModalOpen && !dataTimesOpen, showDataTimes = showDataTimes)
        }
    }, navigationIcon = {
        if (homeDestination) AppIconButton(
            enabled = !homeModalOpen && !dataTimesOpen,
            onClick = {
                if (!homeModalOpen && !dataTimesOpen) openMenu()
            }, modifier = Modifier.testTag("home_menu"),
            tooltip = if (drawerEligible) uiText(R.string.navigation_open_drawer_description) else uiText(R.string.navigation_settings_title)) {
            AppIcon(if (drawerEligible) UiIcon.MENU else UiIcon.SETTINGS, description = if (drawerEligible) uiText(R.string.navigation_open_drawer_description) else uiText(R.string.navigation_settings_title))
        }
        if (!homeDestination) AppIconButton(enabled = !adminBusy, onClick = back, modifier = Modifier.testTag("back"),
            tooltip = uiText(R.string.navigation_back_description)) {
            AppIcon(UiIcon.BACK, description = uiText(R.string.navigation_back_description))
        }
    }, actions = {
        if (drawerEligible && readyForTitle != null && readyForTitle.admin && (readyForTitle.pendingCount > 0 || readyForTitle.uncertain || sharing.busy)) {
            PublicationReviewAction(readyForTitle, sharing, enabled = !adminBusy && !homeModalOpen && !dataTimesOpen, review = review)
        }
        if (!dualPane && readyForTitle != null && titleMedication != null)
            medicationActions(readyForTitle, titleMedication)
    }, expandedHeight = when {
        homeDestination && configured -> with(LocalDensity.current) {
            MaterialTheme.typography.titleLarge.lineHeight.toDp() + UiSpacing.related
        }.coerceAtLeast(UiSpacing.touch)
        titleMedication != null && !dualPane -> with(LocalDensity.current) {
            MaterialTheme.typography.titleLarge.lineHeight.toDp() +
                MaterialTheme.typography.labelLarge.lineHeight.toDp() + UiSpacing.hair * 3
        }.coerceAtLeast(UiSpacing.touch)
        else -> TopAppBarDefaults.TopAppBarExpandedHeight
    },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun PublicationReviewAction(ready: CatalogState.Ready, sharing: SharingStatus,
    enabled: Boolean, review: () -> Unit) {
    val text = rememberUiText()
    val count = MedicationPresentation.displayDigits(ready.pendingCount.toString())
    val blocked = publicationBlockedReason(ready, sharing, working = false)
    val hardBlock = ready.requiresUpdate || ready.maintenancePaused || ready.restorePaused || !ready.hasPublicationConnection
    val (icon, status) = when {
        sharing.busy -> UiIcon.CLOCK to text(R.string.home_publication_progress_notice)
        blocked != null && (hardBlock || !ready.uncertain) -> UiIcon.BLOCKED to blocked
        ready.uncertain -> UiIcon.WARNING to text(R.string.home_publication_review_notice)
        else -> UiIcon.PUBLISH to text(R.string.publication_toolbar_ready)
    }
    val pending = text(R.string.publication_pending_count_format, count)
    val label = text(R.string.shared_sentence_pair_format, text(R.string.publication_pending_review_action), pending)
    AppTooltip(text(R.string.shared_sentence_pair_format, text(R.string.publication_toolbar_pending_count_format, count), status)) {
        AppButton(variant = AppButtonVariant.QUIET, enabled = enabled, onClick = review,
            contentPadding = PaddingValues(horizontal = UiSpacing.related),
            modifier = Modifier.sizeIn(minWidth = UiSpacing.touch, minHeight = UiSpacing.touch).semantics {
                contentDescription = label
                stateDescription = status
            }) {
            val color = if (enabled) LocalContentColor.current else MaterialTheme.colorScheme.onSurfaceVariant
            CompositionLocalProvider(LocalContentColor provides color) {
                if (sharing.busy && animationsEnabled(LocalContext.current)) CircularProgressIndicator(
                    modifier = Modifier.size(Size.iconM).clearAndSetSemantics { },
                    strokeWidth = AppStroke.emphasis, color = color,
                ) else AppIcon(icon, size = Size.iconM)
                Spacer(Modifier.width(UiSpacing.hair))
                Text(bidi(count), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false,
                    modifier = Modifier.clearAndSetSemantics { })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun HomeRefreshBadge(ready: CatalogState.Ready,
    enabled: Boolean, showDataTimes: () -> Unit, modifier: Modifier = Modifier) {
    val text = rememberUiText()
    val timezone = ready.catalog.pharmacy?.timezone ?: DEFAULT_PRESENTATION_TIMEZONE
    val now = rememberPresentationTime(timezone)
    val last = ready.lastSuccessfulRefreshAt
    val seconds = last?.let { java.time.Duration.between(it, now).seconds }
    val description = when {
        ready.isDemo -> text(R.string.home_demo_data_label)
        ready.lifecycle == "LOCAL_DRAFT" -> text(R.string.publication_unpublished_local_draft_label)
        last == null -> text(R.string.home_never_refreshed_label)
        else -> text(R.string.shared_label_value_format, text(R.string.home_last_refresh_label), relativeTime(last, now, text))
    }
    val label = when {
        ready.isDemo -> text(R.string.home_demo_short_label)
        ready.lifecycle == "LOCAL_DRAFT" -> text(R.string.home_draft_short_label)
        seconds == null -> text(R.string.home_refresh_missing_short_label)
        seconds < 0 -> text(R.string.shared_empty_value_placeholder)
        else -> homeRefreshTimeLabel(requireNotNull(last), now, timezone)?.let(::bidi)
    }
    AppTooltip(description) {
        Surface(onClick = showDataTimes, enabled = enabled,
            modifier = modifier.sizeIn(minWidth = UiSpacing.touch, minHeight = UiSpacing.touch).semantics {
                contentDescription = text(R.string.shared_sentence_pair_format, description, text(R.string.home_data_times_description))
            }, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant) {
            Box(Modifier.padding(horizontal = UiSpacing.hair), contentAlignment = Alignment.Center) {
                if (label != null) Text(label, style = MaterialTheme.typography.labelSmall,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clearAndSetSemantics { })
                else AppIcon(UiIcon.CLOCK, size = Size.iconS)
            }
        }
    }
}
