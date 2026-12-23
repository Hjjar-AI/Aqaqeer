package com.aqaqeer.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import com.aqaqeer.app.R
import com.aqaqeer.app.uiText
import com.aqaqeer.app.data.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun HomeSectionsBar(active: List<Section>, selectedId: String?,
    selectSection: (String) -> Unit, availableSearchSections: Set<String> = emptySet()) {
    val uiText = rememberUiText()
    if (active.isNotEmpty()) BoxWithConstraints(Modifier.fillMaxWidth()) {
        val colors = MaterialTheme.colorScheme
        val measurer = rememberTextMeasurer()
        val style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        val density = LocalDensity.current
        val labelWidths = remember(active, style, density, measurer) {
            active.associate { section ->
                section.id to with(density) { measurer.measure(AnnotatedString(section.nameAr), style).size.width.toDp() }
            }
        }
        val required = (labelWidths.values.max() + UiSpacing.tabMeasurementAllowance) * active.size
        val selectedIndex = active.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
        val matchFill = lerp(colors.background, colors.secondaryContainer, 0.35f)
        val tabs: @Composable () -> Unit = {
            active.forEach { section ->
                key(section.id) {
                    val selected = active[selectedIndex].id == section.id
                    val searchMatch = section.id in availableSearchSections
                    val fill = animateColorAsState(
                        targetValue = when {
                            selected -> colors.primaryContainer
                            searchMatch -> matchFill
                            else -> colors.background
                        },
                        animationSpec = tween(Motion.standard),
                        label = "section tab fill",
                    )
                    val description = if (searchMatch) metaJoin(section.nameAr, uiText(R.string.review_section_search_stock)) else section.nameAr
                    Tab(selected = selected, onClick = { selectSection(section.id) },
                        selectedContentColor = colors.onPrimaryContainer,
                        unselectedContentColor = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = Space.xs)
                            .clip(MaterialTheme.shapes.medium)
                            .drawBehind { drawRect(fill.value) }
                            .testTag("section_${section.id}").semantics {
                            contentDescription = description
                        }) {
                        Box(Modifier.heightIn(min = UiSpacing.touch).padding(horizontal = UiSpacing.related),
                            contentAlignment = Alignment.Center) {
                            Text(section.nameAr, style = style, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }
        Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
            color = colors.background, border = BorderStroke(AppStroke.hairline, colors.outlineVariant)) {
            // Material slides the primary-color indicator underneath the tonal tab fill.
            if (required <= maxWidth) PrimaryTabRow(selectedTabIndex = selectedIndex,
                containerColor = colors.background, divider = {}, tabs = tabs)
            else PrimaryScrollableTabRow(selectedTabIndex = selectedIndex, edgePadding = Space.none,
                containerColor = colors.background, divider = {}, tabs = tabs)
        }
    }
}

@Composable internal fun HomeExtraFilters(filters: HomeFilters, admin: Boolean, toggle: (String) -> Unit) {
    WrappingContent { ExtraFilterChips(filters, admin, toggle) }
}
@Composable private fun ExtraFilterChips(filters: HomeFilters, admin: Boolean, toggle: (String) -> Unit) {
    val uiText = rememberUiText()
    AppChip(filters.expiringSoon, onClick = { toggle("expiry") }, label = { Text(uiText(R.string.review_expiry_soon)) })
    if (admin) AppChip(filters.unpublishedOnly, onClick = { toggle("unpublished") }, label = { Text(uiText(R.string.review_unpublished)) })
    AppChip(filters.fetchedOnly, onClick = { toggle("fetched") }, label = { Text(uiText(R.string.review_whats_new)) })
}
