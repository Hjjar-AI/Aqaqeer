package com.aqaqeer.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/** Home search field and its fetched/filter controls, split out of [HomeBrowseBars]. */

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
    val keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false,
        capitalization = KeyboardCapitalization.None)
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
            modifier = Modifier.testTag("clear_search"), tooltip = uiText(R.string.home_clear_search_description)) {
            AppIcon(UiIcon.CLOSE, description = uiText(R.string.home_clear_search_description))
        } else AppIcon(UiIcon.SEARCH)
    }
    // Filters stay last, with their clear action alongside them inside the field.
    val filterAction: @Composable () -> Unit = {
        AppIconButton(onClick = openFilters, modifier = Modifier.size(UiSpacing.filterButton).semantics {
            contentDescription = uiText(R.string.home_filters_selection_description_format) +
                if (filterCount > 0) uiText.plural(R.plurals.home_selected_count_suffix, filterCount,
                    MedicationPresentation.displayDigits(filterCount.toString())) else ""
        }, tooltip = uiText(R.string.home_filters_action)) {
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
                if (compactFetchedControl) AppTooltip(uiText(R.string.review_whats_new)) {
                    IconToggleButton(checked = filters.fetchedOnly, onCheckedChange = { toggleFetched() },
                        modifier = Modifier.size(UiSpacing.touch).semantics {
                            selected = filters.fetchedOnly
                            contentDescription = if (fetchedCount > 0) uiText(R.string.home_whats_new_count_description,
                                MedicationPresentation.displayDigits(fetchedCount.toString())) else uiText(R.string.review_whats_new)
                        }) {
                        if (fetchedCount == 0) AppIcon(UiIcon.CHANGES)
                        else Box(Modifier.fillMaxSize()) {
                            AppIcon(UiIcon.CHANGES, Modifier.align(Alignment.BottomCenter).padding(bottom = UiSpacing.hair),
                                size = Size.iconM)
                            Badge(Modifier.align(Alignment.TopEnd).clearAndSetSemantics { }) {
                                val count = if (fetchedCount > 99) "99+" else MedicationPresentation.displayDigits(fetchedCount.toString())
                                Text(count, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                } else CompactFilterChip(filters.fetchedOnly, uiText(R.string.review_whats_new), toggleFetched)
            }
            if (hasFilters) AppIconButton(onClick = clearFilters,
                modifier = Modifier.size(UiSpacing.touch).testTag("clear_filters"),
                tooltip = uiText(R.string.history_clear_filters_action)) {
                AppIcon(UiIcon.FILTER_CLEAR, description = uiText(R.string.history_clear_filters_action))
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
                        // OutlinedTextFieldDefaults.DecorationBox is Material's own decoration builder; pinned to Compose BOM 2026.09.00.
                        // Re-check this call when the BOM moves (it is the only direct use of the Material defaults box in the app).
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
                AppTooltip(uiText(R.string.navigation_add_medication_title)) {
                    FilledIconButton(onClick = add, enabled = addEnabled,
                        modifier = Modifier.size(UiSpacing.touch), shape = MaterialTheme.shapes.medium) {
                        AppIcon(UiIcon.ADD, description = uiText(R.string.navigation_add_medication_title))
                    }
                }
            }
        }
    }
}

@Composable private fun CompactFilterChip(selected: Boolean, label: String, toggle: () -> Unit) {
    AppChip(selected = selected, onClick = toggle,
        label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) })
}
