package com.aqaqeer.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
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
                    Tab(selected = selected, onClick = { selectSection(section.id) },
                        selectedContentColor = colors.onPrimaryContainer,
                        unselectedContentColor = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = Space.xs)
                            .clip(MaterialTheme.shapes.medium)
                            .drawBehind { drawRect(fill.value) }
                            .testTag("section_${section.id}").semantics {
                            contentDescription = section.nameAr + if (searchMatch) " · " + uiText(R.string.review_section_search_stock) else ""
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

@Composable internal fun HomeSearchControls(query: TextFieldValue, changeQuery: (TextFieldValue) -> Unit,
    filters: HomeFilters,
    openFilters: () -> Unit, clearFilters: () -> Unit, compact: Boolean = false,
    showFetchedChip: Boolean = false, toggleFetched: () -> Unit = {},
    addMedication: (() -> Unit)? = null, addEnabled: Boolean = true, fetchedCount: Int = 0) {
    HomeSearchControls(rememberUpdatedState(query), changeQuery, filters, openFilters, clearFilters, compact,
        showFetchedChip, toggleFetched, addMedication, addEnabled, fetchedCount)
}

@Composable internal fun HomeSearchControls(query: State<TextFieldValue>, changeQuery: (TextFieldValue) -> Unit,
    filters: HomeFilters,
    openFilters: () -> Unit, clearFilters: () -> Unit, compact: Boolean = false,
    showFetchedChip: Boolean = false, toggleFetched: () -> Unit = {},
    addMedication: (() -> Unit)? = null, addEnabled: Boolean = true, fetchedCount: Int = 0) {
    val compactWidth = LayoutTokens.searchControlsCompactWidth * maxOf(1f, LocalLayoutMetrics.current.fontScale) +
        if (filters.hasAny) UiSpacing.touch + UiSpacing.hair else Space.none
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        HomeSearchField(query, changeQuery, filters, openFilters, clearFilters, compact,
            showFetchedChip, maxWidth < compactWidth, toggleFetched, addMedication, addEnabled, fetchedCount)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun HomeSearchField(queryState: State<TextFieldValue>, changeQuery: (TextFieldValue) -> Unit,
    filters: HomeFilters, openFilters: () -> Unit, clearFilters: () -> Unit, compact: Boolean,
    showFetchedChip: Boolean, compactFetchedControl: Boolean, toggleFetched: () -> Unit,
    addMedication: (() -> Unit)?, addEnabled: Boolean, fetchedCount: Int) {
    val uiText = rememberUiText()
    val focus = LocalFocusManager.current
    val query by queryState
    val keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false, capitalization = KeyboardCapitalization.None)
    val keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })
    val searchShape = AppShapeTokens.search
    val hasFilters = filters.hasAny
    val filterCount = filters.statuses.size + filters.categoryIds.size +
        listOf(filters.expiringSoon, filters.unpublishedOnly, filters.fetchedOnly).count { it }
    val leadingAction: @Composable () -> Unit = {
        if (query.text.isNotEmpty()) AppIconButton(
            onClick = {
                // Finish the focused field's pending edit before replacing its value.
                focus.clearFocus()
                changeQuery(TextFieldValue(""))
            },
            modifier = Modifier.testTag("clear_search")) {
            AppIcon(UiIcon.CLOSE, description = uiText(R.string.home_clear_search_description))
        } else AppIcon(UiIcon.SEARCH)
    }
    // Filters stay last, with their clear action alongside them inside the field.
    val filterAction: @Composable () -> Unit = {
        AppIconButton(onClick = openFilters, modifier = Modifier.size(UiSpacing.filterButton).semantics {
            contentDescription = uiText(R.string.home_filters_action) +
                if (filterCount > 0) uiText(R.string.home_selected_count_suffix, MedicationPresentation.displayDigits(filterCount.toString())) else ""
        }) {
            BadgedBox(badge = {
                if (filterCount > 0) Badge(Modifier.clearAndSetSemantics { }) {
                    Text(MedicationPresentation.displayDigits(filterCount.toString()))
                }
            }) { AppIcon(UiIcon.FILTER) }
        }
    }
    val trailingActions: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiSpacing.hair)) {
            if (showFetchedChip) {
                if (compactFetchedControl) TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(uiText(R.string.review_whats_new)) } },
                    state = rememberTooltipState()) {
                    IconToggleButton(checked = filters.fetchedOnly, onCheckedChange = { toggleFetched() },
                        modifier = Modifier.size(UiSpacing.touch).semantics {
                            selected = filters.fetchedOnly
                            contentDescription = if (fetchedCount > 0) uiText(R.string.home_whats_new_count_description,
                                MedicationPresentation.displayDigits(fetchedCount.toString())) else uiText(R.string.review_whats_new)
                        }) {
                        if (fetchedCount == 0) AppIcon(UiIcon.CHANGES)
                        else Box(Modifier.fillMaxSize()) {
                            AppIcon(UiIcon.CHANGES, Modifier.align(Alignment.BottomCenter).padding(bottom = UiSpacing.hair), size = Size.iconM)
                            Badge(Modifier.align(Alignment.TopEnd).clearAndSetSemantics { }) {
                                val count = if (fetchedCount > 99) "99+" else MedicationPresentation.displayDigits(fetchedCount.toString())
                                Text(bidi(count), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                } else CompactFilterChip(filters.fetchedOnly, uiText(R.string.review_whats_new), toggleFetched)
            }
            if (hasFilters) TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text(uiText(R.string.history_clear_filters_action)) } },
                state = rememberTooltipState()) {
                AppIconButton(onClick = clearFilters,
                    modifier = Modifier.size(UiSpacing.touch).testTag("clear_filters")) {
                    AppIcon(UiIcon.FILTER_CLEAR, description = uiText(R.string.history_clear_filters_action))
                }
            }
            filterAction()
        }
    }
    ContentSection {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
            if (compact) {
                val interaction = remember { MutableInteractionSource() }
                BasicTextField(value = query, onValueChange = changeQuery, singleLine = true,
                    modifier = Modifier.weight(1f).heightIn(min = UiSpacing.touch).testTag("search"),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), interactionSource = interaction,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    decorationBox = { innerTextField ->
                        OutlinedTextFieldDefaults.DecorationBox(value = query.text, innerTextField = innerTextField,
                            enabled = true, singleLine = true, visualTransformation = VisualTransformation.None,
                            interactionSource = interaction, placeholder = { Text(uiText(R.string.home_search_placeholder)) },
                            leadingIcon = leadingAction, trailingIcon = trailingActions,
                            contentPadding = PaddingValues(horizontal = UiSpacing.section, vertical = UiSpacing.related),
                            container = {
                                OutlinedTextFieldDefaults.Container(enabled = true, isError = false,
                                    interactionSource = interaction, colors = OutlinedTextFieldDefaults.colors(), shape = searchShape)
                            })
                    })
            } else OutlinedTextField(value = query, onValueChange = changeQuery, singleLine = true, shape = searchShape,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                placeholder = { Text(uiText(R.string.home_search_placeholder)) },
                modifier = Modifier.weight(1f).testTag("search"), leadingIcon = leadingAction, trailingIcon = trailingActions)
            addMedication?.let { add ->
                FilledIconButton(onClick = add, enabled = addEnabled,
                    modifier = Modifier.size(UiSpacing.touch), shape = MaterialTheme.shapes.medium) {
                    AppIcon(UiIcon.ADD, description = uiText(R.string.navigation_add_medication_title))
                }
            }
        }
    }
}

@Composable private fun CompactFilterChip(selected: Boolean, label: String, toggle: () -> Unit) {
    AppChip(selected = selected, onClick = toggle,
        label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) })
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
