package com.aqaqeer.app.ui

import com.aqaqeer.app.AppStrings
import com.aqaqeer.app.R
import com.aqaqeer.app.data.MedicationPresentation
import java.time.LocalDate
import java.time.ZoneId

/**
 * Presentation hints reuse domain parsers; commands remain the authority. No secrets are retained.
 * Composable callers pass the composition-scoped [UiText]; the single-argument overloads are the
 * non-UI entry point (application resources, one Arabic locale) for tests and non-composable code.
 */
internal object FormGuidance {
    fun pin(value: String, text: UiText): String? = if (value.length >= 4 && value.all { Character.digit(it, 10) in 0..9 }) null
        else text(R.string.shared_pin_digits_error)
    fun pin(value: String): String? = pin(value, UiText(AppStrings.resources))
    fun simpleNumericPattern(value: String): Boolean {
        val digits = MedicationPresentation.westernDigits(value)
        if (digits.isEmpty()) return false
        return digits.toSet().size == 1 || digits.zipWithNext().all { (a, b) -> b - a == 1 } ||
            digits.zipWithNext().all { (a, b) -> a - b == 1 } ||
            (1..digits.length / 2).any { size -> digits.length % size == 0 && digits.chunked(size).distinct().size == 1 }
    }
    fun timezone(value: String, text: UiText): String? = if (runCatching { ZoneId.of(value) }.isSuccess) null
        else text(R.string.shared_timezone_invalid_error)
    fun timezone(value: String): String? = timezone(value, UiText(AppStrings.resources))
    fun date(value: String, text: UiText): String? = if (value.isBlank() || runCatching { LocalDate.parse(value.trim()) }.isSuccess) null
        else text(R.string.shared_gregorian_date_invalid_error)
    fun date(value: String): String? = date(value, UiText(AppStrings.resources))
    fun threshold(value: String, text: UiText): String? = if (value.toIntOrNull()?.let { it >= 0 } == true) null
        else text(R.string.shared_nonnegative_days_error)
    fun threshold(value: String): String? = threshold(value, UiText(AppStrings.resources))
    fun group(value: String, text: UiText): String? = if (value.toLongOrNull()?.let { it < 0 } == true) null
        else text(R.string.shared_telegram_group_id_error)
    fun group(value: String): String? = group(value, UiText(AppStrings.resources))
}
