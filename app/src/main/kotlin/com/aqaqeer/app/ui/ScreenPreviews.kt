package com.aqaqeer.app.ui

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.aqaqeer.app.admin.SharingStatus
import com.aqaqeer.app.data.CatalogSeeds
import com.aqaqeer.app.data.CatalogState
import com.aqaqeer.app.data.HistoryFilter
import com.aqaqeer.app.data.PendingOperation
import com.aqaqeer.app.maintenance.MaintenanceJournal
import com.aqaqeer.app.maintenance.MaintenanceKind
import com.aqaqeer.app.maintenance.MaintenancePhase
import com.aqaqeer.app.maintenance.MaintenanceReceipt
import com.aqaqeer.app.maintenance.MaintenanceStatus
import com.aqaqeer.app.reports.CsvImportState
import com.aqaqeer.app.reports.ReportRequest
import com.aqaqeer.app.reports.ReportSource
import com.aqaqeer.app.reports.ReportStep
import com.aqaqeer.app.data.HomePreferences
import com.aqaqeer.app.data.ThemeAccent
import com.aqaqeer.app.data.ThemeChoice
import java.time.Instant

/**
 * One RTL night preview per top-level screen, rendered through the stateless `*Content`
 * seams so no ViewModel, repository, picker launcher or credential store is created.
 */
@Preview(name = "Settings RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun SettingsScreenPreview() = RtlNightSurface {
    SettingsScreen(theme = ThemeChoice.DARK, preferences = HomePreferences(), accent = ThemeAccent.default,
        actions = rememberSettingsActions(SettingsCallbacks(
            setTheme = {}, setSort = {}, setLayout = {}, setNames = {}, setSecondaryHijri = {}, setAccent = {},
            setTwoColumns = {}, setSectionsAtBottom = {}, setSearchAtBottom = {}, setGroupingEnabled = {},
            setGrouping = {}, openBackup = {}, openAbout = {})))
}

@Preview(name = "Backup RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun BackupScreenPreview() {
    val ready = previewReady()
    RtlNightSurface {
        BackupContent(ready, busy = false, message = null, sharing = SharingStatus(),
            form = remember { BackupScreenState() })
    }
}

@Preview(name = "Reports RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun ReportsScreenPreview() {
    val ready = previewReady(admin = true)
    val pharmacy = ready.catalog.pharmacy?.pharmacyId
    RtlNightSurface {
        ReportsContent(ready, draft = ReportRequest(pharmacyId = pharmacy), storedOptions = null,
            writingOptions = false, sourceState = ReportSource(ready.catalog, includeUnpublished = false, publishedAt = null),
            saved = null, sessionStep = ReportStep.SOURCE, busy = false, message = null, export = {})
    }
}

@Preview(name = "History RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun HistoryScreenPreview() {
    val ready = previewReady(admin = true)
    RtlNightSurface {
        HistoryContent(ready, medicationId = null, observed = HistoryUiState(
            request = HistoryRequest(HistoryFilter()),
            pharmacyId = ready.catalog.pharmacy?.pharmacyId,
            medicationScope = null), showHijri = true)
    }
}

@Preview(name = "Maintenance RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun MaintenanceScreenPreview() {
    val ready = previewReady(admin = true)
    val journal = MaintenanceJournal(id = "00000000-0000-4000-8000-000000000501",
        pharmacyId = ready.catalog.pharmacy?.pharmacyId ?: "preview", kind = MaintenanceKind.ROTATION,
        phase = MaintenancePhase.BACKED_UP, receipt = MaintenanceReceipt("flow", "source", "digest", 0L))
    RtlNightSurface {
        MaintenanceContent(ready, MaintenanceStatus(journal = journal), conflicts = emptyList(),
            busy = false, message = null, actions = MaintenanceActions())
    }
}

@Preview(name = "CsvImport RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun CsvImportScreenPreview() {
    val ready = previewReady(admin = true)
    RtlNightSurface {
        CsvImportContent(ready, state = CsvImportState(), busy = false, message = null)
    }
}

@Preview(name = "ConnectionImport RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun ConnectionImportScreenPreview() = RtlNightSurface {
    ConnectionImportContent(ConnectionImportUiState(loading = false, storageReady = true),
        CatalogState.Ready(CatalogSeeds.unconfigured(), isDemo = false),
        select = {}, stage = {}, cancel = {}, discard = {}, retryStorage = {}, verify = {}, activate = {},
        chooseFile = {})
}

@Preview(name = "ConnectionExport RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun ConnectionExportScreenPreview() = RtlNightSurface {
    ConnectionExportContent(shared = true, busy = false, launch = {})
}

@Preview(name = "About RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun AboutScreenPreview() = RtlNightSurface { AboutScreen(contact = {}) }

@Preview(name = "ReaderGuide RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun ReaderGuideScreenPreview() = RtlNightSurface { ReaderGuideScreen() }

@Preview(name = "Taxonomy RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun TaxonomyScreenPreview() {
    val ready = previewReady(admin = true)
    RtlNightSurface {
        TaxonomyEditorContent(ready.catalog, busy = false, save = { _, _, _, _, _ -> }, delete = { _, _, _ -> })
    }
}

@Preview(name = "PublicationReview RTL night", locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, heightDp = 800)
@Composable private fun PublicationReviewScreenPreview() {
    val ready = previewReady(admin = true, pendingCount = 1)
    val operation = PendingOperation(id = "op-1", transactionId = "tx-1", entityType = "medication",
        targetId = "${ready.catalog.medications.first().id}/nameAr", field = "nameAr",
        baseValueJson = "\"باراسيتامول\"", intendedValueJson = "\"بنادول\"", authoredAt = Instant.EPOCH,
        basePublishId = null)
    RtlNightSurface {
        PublicationReviewContent(ready, busy = false, message = null, sharing = SharingStatus(),
            pending = listOf(operation))
    }
}

@Composable private fun RtlNightSurface(content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AqaqeerTheme(ThemeChoice.DARK) {
            Surface { content() }
        }
    }
}
