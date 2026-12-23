package com.aqaqeer.app.ui

import com.aqaqeer.app.AppStrings
import com.aqaqeer.app.R

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Presentation only: arithmetic Islamic civil calendar, never an input or business date. */
internal object HijriDisplay {
    private val epoch = LocalDate.of(622, 7, 19)
    internal val monthResources = intArrayOf(R.string.hijri_month_1, R.string.hijri_month_2, R.string.hijri_month_3,
        R.string.hijri_month_4, R.string.hijri_month_5, R.string.hijri_month_6, R.string.hijri_month_7,
        R.string.hijri_month_8, R.string.hijri_month_9, R.string.hijri_month_10, R.string.hijri_month_11,
        R.string.hijri_month_12)
    /** Plain-JVM callers (no Resources instance) reuse the canonical names; the UI reads `strings_hijri.xml`. */
    private val fallbackMonths = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى",
        "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")

    fun date(gregorian: LocalDate): String? = date(gregorian) { month ->
        runCatching { AppStrings.resources.getString(monthResources[month - 1]) }.getOrElse { fallbackMonths[month - 1] }
    }

    /** [monthName] resolves the 1-based month number; composable callers pass `rememberUiText()`. */
    fun date(gregorian: LocalDate, monthName: (Int) -> String): String? {
        val elapsed = ChronoUnit.DAYS.between(epoch, gregorian)
        if (elapsed < 0) return null
        var year = elapsed / 10_631 * 30 + 1
        var remaining = elapsed % 10_631
        fun leap(year: Long) = (11 * year + 14) % 30 < 11
        while (true) {
            val length = if (leap(year)) 355 else 354
            if (remaining < length) break
            remaining -= length
            year++
        }
        var month = 1
        while (month < 12) {
            val length = if (month % 2 == 1) 30 else 29
            if (remaining < length) break
            remaining -= length
            month++
        }
        return "${remaining + 1} ${monthName(month)} $year"
    }
}

@Composable internal fun SecondaryHijriDate(gregorian: LocalDate, enabled: Boolean) {
    val uiText = rememberUiText()
    if (!enabled) return
    val date = HijriDisplay.date(gregorian) { uiText(HijriDisplay.monthResources[it - 1]) }
    Text(if (date == null) uiText(R.string.shared_hijri_before_epoch_message)
        else uiText(R.string.shared_hijri_date_format, bidi(date)), style = MaterialTheme.typography.bodySmall)
}
