package com.aqaqeer.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aqaqeer.app.R
import com.aqaqeer.app.joinMeta

/** Joins secondary metadata parts with the localized `shared_meta_separator` resource. */
@Composable internal fun metaJoin(vararg parts: String?): String =
    joinMeta(rememberUiText()(R.string.shared_meta_separator), parts.asList())

@Composable internal fun metaJoin(parts: List<String?>): String =
    joinMeta(rememberUiText()(R.string.shared_meta_separator), parts)

/** Joins Arabic list items with the localized `shared_arabic_list_separator` resource. */
@Composable internal fun listJoin(parts: List<String?>): String =
    joinMeta(rememberUiText()(R.string.shared_arabic_list_separator), parts)

/** A secondary metadata line: parts joined by the shared meta separator, omitted when empty. */
@Composable internal fun MetaLine(vararg parts: String?, modifier: Modifier = Modifier) {
    val line = metaJoin(*parts)
    if (line.isNotEmpty()) Text(line, modifier = modifier,
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
