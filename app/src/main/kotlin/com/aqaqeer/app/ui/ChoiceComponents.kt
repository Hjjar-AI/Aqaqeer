package com.aqaqeer.app.ui

import com.aqaqeer.app.R

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import com.aqaqeer.app.data.MedicationPresentation
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer

/*
 * Generic choice rows, the searchable ChoicePicker, inline SegmentedTabs and decorative
 * chevrons shared across features. Feature-specific pickers stay in their feature files: SettingsChoiceRows and
 * CardLayoutPicker in SettingsComponents.kt, ReportMultiPicker in ReportControls.kt and
 * HistoryFilterPicker in HistoryScreen.kt.
 */

/** Callers own state and workflows; a row exposes just one selection target. */
@Composable internal fun <T> RadioChoiceRows(choices: List<T>, selected: T?, select: (T) -> Unit,
    label: (T) -> String, enabled: Boolean = true, choiceModifier: (T) -> Modifier = { Modifier }, choiceEnabled: (T) -> Boolean = { true },
    content: (@Composable (T) -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().selectableGroup()) {
        choices.forEach { choice ->
            val rowEnabled = enabled && choiceEnabled(choice)
            Row(Modifier.fillMaxWidth().background(if (selected == choice) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface, MaterialTheme.shapes.small)
                .selectable(selected = selected == choice, enabled = rowEnabled,
                    role = Role.RadioButton, onClick = { select(choice) }).then(choiceModifier(choice))
                .heightIn(min = UiSpacing.touch).padding(horizontal = UiSpacing.related, vertical = UiSpacing.hair),
                horizontalArrangement = Arrangement.spacedBy(UiSpacing.related), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected == choice, onClick = null, enabled = rowEnabled)
                if (content != null) Box(Modifier.weight(1f)) { content(choice) }
                else Text(label(choice), modifier = Modifier.weight(1f), color = if (rowEnabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable internal fun CheckChoiceRow(checked: Boolean, label: String, modifier: Modifier = Modifier,
    enabled: Boolean = true, supporting: String? = null, change: (Boolean) -> Unit) {
    Row(modifier.fillMaxWidth().toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = change)
        .heightIn(min = UiSpacing.touch).padding(vertical = UiSpacing.hair),
        horizontalArrangement = Arrangement.spacedBy(UiSpacing.related), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Column(Modifier.weight(1f)) {
            Text(label, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            supporting?.let { SupportingText(it) }
        }
    }
}

@Composable internal fun SwitchChoiceRow(checked: Boolean, label: String, supporting: String,
    modifier: Modifier = Modifier, change: (Boolean) -> Unit) {
    Row(modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = change)
        .heightIn(min = UiSpacing.touch).padding(vertical = UiSpacing.hair),
        horizontalArrangement = Arrangement.spacedBy(UiSpacing.related), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(label); SupportingText(supporting) }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable internal fun <T> ChoicePicker(label: String, values: List<T>, selected: T?, name: (T) -> String,
    enabled: Boolean = true, itemKey: (T) -> String = { it.toString() },
    choiceEnabled: (T) -> Boolean = { true }, choose: (T) -> Unit) {
    val uiText = rememberUiText()
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.clickable(enabled = enabled, role = Role.Button) { expanded = true }
                .heightIn(min = UiSpacing.touch).padding(horizontal = UiSpacing.section, vertical = UiSpacing.related), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
                Column(Modifier.weight(1f)) {
                    SupportingText(label)
                    Text(selected?.let(name) ?: uiText(R.string.shared_choose_label), color = if (enabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                RowChevron(down = true)
            }
        }
        if (expanded && enabled) {
            var query by rememberSaveable { mutableStateOf("") }
            val labeled = remember(values, name) { values.map { value -> val text = name(value); Triple(value, text, MedicationPresentation.normalizedSearch(text)) } }
            val visible = remember(labeled, query) {
                val normalized = MedicationPresentation.normalizedSearch(query)
                labeled.filter { it.third.contains(normalized) }
            }
            SearchableChoiceDialog(label, query, { query = it }, uiText(R.string.shared_search_label),
                showSearch = values.size > 8, empty = visible.isEmpty(), emptyMessage = uiText(R.string.shared_no_matches_message),
                dismiss = { expanded = false }) {
                items(visible, key = { itemKey(it.first) }) { (value, text, _) ->
                    AppButton(variant = AppButtonVariant.QUIET, enabled = choiceEnabled(value),
                        onClick = { choose(value); expanded = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(text, modifier = Modifier.weight(1f))
                        if (value == selected) AppIcon(UiIcon.CHECK)
                    }
                }
            }
        }
    }
}

/** A decorative disclosure indicator; the owning control exposes its expanded state. */
@Composable internal fun ExpansionChevron(expanded: Boolean) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, tween(Motion.standard), label = "disclosure")
    Box(Modifier.graphicsLayer { rotationZ = rotation }) { RowChevron(down = true) }
}

/** Decorative chevron follows navigation direction without adding a spoken label. */
@Composable internal fun RowChevron(down: Boolean = false) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(Size.iconControl)) {
        val a: Offset; val b: Offset; val c: Offset
        if (down) {
            a = Offset(size.width * .25f, size.height * .4f)
            b = Offset(size.width * .5f, size.height * .65f)
            c = Offset(size.width * .75f, size.height * .4f)
        } else {
            val start = if (rtl) .65f else .35f
            val end = if (rtl) .35f else .65f
            a = Offset(size.width * start, size.height * .25f)
            b = Offset(size.width * end, size.height * .5f)
            c = Offset(size.width * start, size.height * .75f)
        }
        drawLine(color, a, b, strokeWidth = AppStroke.emphasis.toPx())
        drawLine(color, b, c, strokeWidth = AppStroke.emphasis.toPx())
    }
}

/**
 * Inline tabs for a small fixed set of choices that should stay visible instead of opening a
 * dialog ([ChoicePicker]). Uses the scrollable variant when measured labels do not fit,
 * mirroring the Home sections bar fit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun <T> SegmentedTabs(items: List<T>, selected: T, name: (T) -> String,
    onSelect: (T) -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    if (items.isEmpty()) { Box(modifier); return }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val measurer = rememberTextMeasurer()
        val style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        val density = LocalDensity.current
        val labelWidths = remember(items, style, density, measurer) {
            items.map { item -> with(density) { measurer.measure(AnnotatedString(name(item)), style).size.width.toDp() } }
        }
        val required = (labelWidths.max() + UiSpacing.tabMeasurementAllowance) * items.size
        val selectedIndex = items.indexOf(selected).coerceAtLeast(0)
        val tabs: @Composable () -> Unit = {
            items.forEachIndexed { index, item ->
                key(item, index) {
                    Tab(selected = index == selectedIndex, onClick = { onSelect(item) }, enabled = enabled,
                        selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant) {
                        Box(Modifier.heightIn(min = UiSpacing.touch).padding(horizontal = UiSpacing.related),
                            contentAlignment = Alignment.Center) {
                            Text(name(item), style = style,
                                fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }
        Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(AppStroke.hairline, MaterialTheme.colorScheme.outlineVariant)) {
            if (required <= maxWidth) PrimaryTabRow(selectedTabIndex = selectedIndex,
                containerColor = MaterialTheme.colorScheme.surface, divider = {}, tabs = tabs)
            else PrimaryScrollableTabRow(selectedTabIndex = selectedIndex, edgePadding = Space.none,
                containerColor = MaterialTheme.colorScheme.surface, divider = {}, tabs = tabs)
        }
    }
}
