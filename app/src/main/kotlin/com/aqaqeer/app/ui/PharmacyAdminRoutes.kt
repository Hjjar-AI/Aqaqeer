package com.aqaqeer.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.aqaqeer.app.R
import com.aqaqeer.app.data.*

/** Routes that render through [FormPage]'s field convention. */
internal val AdminFormRoutes = setOf(Route.Create, Route.Promote, Route.Setup, Route.ExportConnection, Route.Taxonomy)

private val ReviewOrAdminRoutes = setOf(Route.Review, Route.Admin)
private val AdminOnlyRoutes = setOf(Route.Admin)

/** Dispatches pharmacy-admin destinations; extracted from [PharmacyAdminScreen] so the screen stays a shell. */
@Composable internal fun AdminRouteContent(state: AppUiState, ready: CatalogState.Ready, vm: CatalogViewModel,
    busy: Boolean, submitted: MutableState<Boolean>, revealInvalid: () -> Unit,
    leaveNameState: MutableState<String>, confirmedLeaveState: MutableState<Boolean>) {
    val uiText = rememberUiText()
    val catalog = ready.catalog
    val formSubmitted = submitted
    when {
        state.destination == Route.Create -> { CreatePharmacyContent(state, ready, vm, busy, formSubmitted, revealInvalid) }
        state.destination == Route.Promote -> { PromoteAdminContent(vm, busy, formSubmitted, revealInvalid) }
        state.destination == Route.Leave -> { LeavePharmacyContent(ready, vm, busy, formSubmitted, revealInvalid, leaveNameState,
            confirmedLeaveState) }
        (!ready.admin && state.destination != Route.Admin) -> NoticeStrip(Notice(uiText(R.string.shared_admin_authorization_required_message), NoticeSeverity.WARNING))
        ready.requiresUpdate && state.destination !in ReviewOrAdminRoutes -> NoticeStrip(Notice(uiText(R.string.shared_compatible_version_required_message), NoticeSeverity.WARNING))
        ready.maintenancePaused && state.destination !in setOf(Route.Admin,
            Route.Review) -> NoticeStrip(Notice(uiText(R.string.maintenance_complete_before_editing_message), NoticeSeverity.WARNING))
        state.destination == Route.Setup -> TelegramSetup(vm, busy, catalog.medications.isEmpty())
        state.destination == Route.ExportConnection -> ConnectionExport(vm, ready.lifecycle == "SHARED", busy)
        state.destination == Route.Taxonomy -> TaxonomyEditor(catalog, vm, busy)
        else -> { AdminHubContent(ready, vm) }
    }
}
