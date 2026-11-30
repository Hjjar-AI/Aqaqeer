package com.aqaqeer.app.ui

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Null selects the clock icon; the caller handles missing/draft/demo/future states. */
internal fun homeRefreshTimeLabel(last: Instant, now: Instant, timezone: String): String? =
    if (Duration.between(last, now).seconds in 0L until 86_400L)
        DateTimeFormatter.ofPattern("hh:mm a", Locale.US).format(last.atZone(ZoneId.of(timezone)))
    else null
