package com.aqaqeer.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.aqaqeer.app.R

private data class ReaderGuideSection(@StringRes val heading: Int, val paragraphs: List<Int>)

private val readerGuideSections = listOf(
    ReaderGuideSection(R.string.reader_guide_purpose_heading, listOf(
        R.string.reader_guide_purpose_1, R.string.reader_guide_purpose_2, R.string.reader_guide_purpose_3)),
    ReaderGuideSection(R.string.reader_guide_join_heading, listOf(
        R.string.reader_guide_join_1, R.string.reader_guide_join_2, R.string.reader_guide_join_3)),
    ReaderGuideSection(R.string.reader_guide_home_heading, listOf(
        R.string.reader_guide_home_1, R.string.reader_guide_home_2, R.string.reader_guide_home_3)),
    ReaderGuideSection(R.string.reader_guide_sections_heading, listOf(
        R.string.reader_guide_sections_1, R.string.reader_guide_sections_2, R.string.reader_guide_sections_3)),
    ReaderGuideSection(R.string.reader_guide_identity_heading, listOf(
        R.string.reader_guide_identity_1, R.string.reader_guide_identity_2, R.string.reader_guide_identity_3)),
    ReaderGuideSection(R.string.reader_guide_availability_heading, listOf(
        R.string.reader_guide_availability_1, R.string.reader_guide_availability_2, R.string.reader_guide_availability_3)),
    ReaderGuideSection(R.string.reader_guide_search_heading, listOf(
        R.string.reader_guide_search_1, R.string.reader_guide_search_2, R.string.reader_guide_search_3)),
    ReaderGuideSection(R.string.reader_guide_filters_heading, listOf(
        R.string.reader_guide_filters_1, R.string.reader_guide_filters_2, R.string.reader_guide_filters_3)),
    ReaderGuideSection(R.string.reader_guide_grouping_heading, listOf(
        R.string.reader_guide_grouping_1, R.string.reader_guide_grouping_2, R.string.reader_guide_grouping_3)),
    ReaderGuideSection(R.string.reader_guide_details_heading, listOf(
        R.string.reader_guide_details_1, R.string.reader_guide_details_2, R.string.reader_guide_details_3)),
    ReaderGuideSection(R.string.reader_guide_expiry_heading, listOf(
        R.string.reader_guide_expiry_1, R.string.reader_guide_expiry_2, R.string.reader_guide_expiry_3)),
    ReaderGuideSection(R.string.reader_guide_refresh_heading, listOf(
        R.string.reader_guide_refresh_1, R.string.reader_guide_refresh_2, R.string.reader_guide_refresh_3)),
    ReaderGuideSection(R.string.reader_guide_changes_heading, listOf(
        R.string.reader_guide_changes_1, R.string.reader_guide_changes_2, R.string.reader_guide_changes_3)),
    ReaderGuideSection(R.string.reader_guide_appearance_heading, listOf(
        R.string.reader_guide_appearance_1, R.string.reader_guide_appearance_2, R.string.reader_guide_appearance_3)),
    ReaderGuideSection(R.string.reader_guide_elsewhere_heading, listOf(
        R.string.reader_guide_elsewhere_1, R.string.reader_guide_elsewhere_2)),
    ReaderGuideSection(R.string.reader_guide_navigation_heading, listOf(
        R.string.reader_guide_navigation_1, R.string.reader_guide_navigation_2, R.string.reader_guide_navigation_3)),
    ReaderGuideSection(R.string.reader_guide_connection_heading, listOf(
        R.string.reader_guide_connection_1, R.string.reader_guide_connection_2, R.string.reader_guide_connection_3)),
    ReaderGuideSection(R.string.reader_guide_updates_heading, listOf(
        R.string.reader_guide_updates_1, R.string.reader_guide_updates_2, R.string.reader_guide_updates_3)),
    ReaderGuideSection(R.string.reader_guide_privacy_heading, listOf(
        R.string.reader_guide_privacy_1, R.string.reader_guide_privacy_2, R.string.reader_guide_privacy_3)),
    ReaderGuideSection(R.string.reader_guide_troubleshooting_heading, listOf(
        R.string.reader_guide_troubleshooting_1, R.string.reader_guide_troubleshooting_2, R.string.reader_guide_troubleshooting_3)),
)

/** Reader documentation uses ordinary headings and paragraphs, available without a catalog. */
@Composable internal fun ReaderGuideScreen() {
    val text = rememberUiText()
    LazyColumn(Modifier.fillMaxSize().testTag("reader_guide"),
        contentPadding = PaddingValues(UiSpacing.page),
        verticalArrangement = Arrangement.spacedBy(UiSpacing.group)) {
        item(key = "reader_guide_intro") {
            Text(text(R.string.reader_guide_intro), style = MaterialTheme.typography.bodyLarge)
        }
        readerGuideSections.forEach { section ->
            item(key = section.heading) {
                ContentSection(title = text(section.heading)) {
                    section.paragraphs.forEach { paragraph ->
                        Text(text(paragraph), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
