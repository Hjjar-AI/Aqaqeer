package com.aqaqeer.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aqaqeer.app.R

/** Settings-only rows, pickers and card previews, shared by SettingsScreen and DemoModeControls. */

@Composable internal fun SettingsGroup(title: String, initiallyExpanded: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable("settings_group_$title") { mutableStateOf(initiallyExpanded) }
    GroupedCard {
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            DisclosureHeader(title, expanded, { expanded = !expanded }, style = DisclosureStyle.SETTINGS)
            if (expanded) ContentSection(modifier = Modifier.padding(top = UiSpacing.related), spacing = UiSpacing.group, content = content)
        }
    }
}

/** Settings choices keep a stable aligned row per value instead of mixing wrapped chips. */
@Composable internal fun <T> SettingsChoiceRows(title: String, choices: List<T>, selected: T,
    select: (T) -> Unit, label: (T) -> String, modifier: Modifier = Modifier,
    choiceModifier: (T) -> Modifier = { Modifier },
    swatch: ((T) -> androidx.compose.ui.graphics.Color)? = null) {
    ContentSection(modifier = modifier) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        RadioChoiceRows(choices, selected, select, label, choiceModifier = choiceModifier) { choice ->
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiSpacing.related)) {
                swatch?.let { Box(Modifier.size(Size.dotL).background(it(choice), CircleShape)) }
                Text(label(choice), Modifier.weight(1f))
            }
        }
    }
}

@Composable internal fun CardLayoutPicker(selected: com.aqaqeer.app.data.CardLayout, change: (com.aqaqeer.app.data.CardLayout) -> Unit) {
    val uiText = rememberUiText()
    ContentSection {
        Text(uiText(R.string.settings_medication_cards_label), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleSmall)
        AdaptivePickers(first = { LayoutChoice(com.aqaqeer.app.data.CardLayout.COMPACT, selected, change) },
            second = { LayoutChoice(com.aqaqeer.app.data.CardLayout.EXPANDED, selected, change) })
    }
}
@Composable private fun LayoutChoice(layout: com.aqaqeer.app.data.CardLayout, selected: com.aqaqeer.app.data.CardLayout,
    change: (com.aqaqeer.app.data.CardLayout) -> Unit) {
    val uiText = rememberUiText()
    AppChip(selected == layout, onClick = { change(layout) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        label = {
        Column { Text(uiText(if (layout == com.aqaqeer.app.data.CardLayout.COMPACT) R.string.settings_card_compact_label else R.string.settings_card_expanded_label))
            repeat(if (layout == com.aqaqeer.app.data.CardLayout.COMPACT) 2 else 4) {
                AppDivider(Modifier.width(Size.layoutPreviewDivider).padding(vertical = Space.xxs))
            }
        }
    })
}
@Composable internal fun MedicationLayoutPreview(layout: com.aqaqeer.app.data.CardLayout) {
    val uiText = rememberUiText()
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        border = BorderStroke(AppStroke.hairline, MaterialTheme.colorScheme.outlineVariant), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(UiSpacing.section), verticalArrangement = Arrangement.spacedBy(UiSpacing.hair)) {
            Text(uiText(R.string.settings_card_preview_label), style = MaterialTheme.typography.labelMedium)
            Text(uiText(R.string.settings_card_preview_scientific_name), style = if (layout == com.aqaqeer.app.data.CardLayout.COMPACT) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge)
            if (layout == com.aqaqeer.app.data.CardLayout.EXPANDED) SupportingText(uiText(R.string.settings_card_preview_details))
            StatusBadge(com.aqaqeer.app.data.AvailabilityStatus.AVAILABLE)
        }
    }
}
