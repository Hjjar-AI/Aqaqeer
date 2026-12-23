package com.aqaqeer.app

/**
 * Non-composable twin of `ui.MetaLine`. UI code reads `shared_meta_separator` /
 * `shared_arabic_list_separator`; data, report and merge formatters can run before (or without)
 * resources being installed, so they use these same-value fallbacks instead of open-coding
 * separators at each call site.
 */
internal const val META_SEPARATOR = " · "
internal const val ARABIC_LIST_SEPARATOR = "، "

/** Joins non-blank parts with [separator]; null and blank parts are dropped. */
internal fun joinMeta(separator: String, vararg parts: String?): String =
    parts.filterNot { it.isNullOrBlank() }.joinToString(separator)

/** Joins non-blank items with [separator]; null and blank items are dropped. */
internal fun joinMeta(separator: String, parts: Iterable<String?>): String =
    parts.filterNot { it.isNullOrBlank() }.joinToString(separator)
