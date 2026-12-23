package com.aqaqeer.app

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.PluralsRes
import java.util.Locale

/** Application resources also serve non-composable UI formatters. V1 has one Arabic interface. */
internal object AppStrings {
    lateinit var resources: Resources
}
internal fun uiText(id: Int, vararg arguments: Any?): String = if (arguments.isEmpty())
    AppStrings.resources.getString(id) else String.format(java.util.Locale.ROOT, AppStrings.resources.getString(id), *arguments)
internal fun uiPlural(@PluralsRes id: Int, quantity: Int, vararg arguments: Any?): String {
    // The interface is Arabic-only (see MainActivity), but the application
    // resources follow the device locale, whose plural rules would pick the
    // wrong Arabic quantity form. Always select quantities as Arabic.
    val resources = AppStrings.resources.arabicVariant()
    return if (arguments.isEmpty()) resources.getQuantityString(id, quantity)
    else String.format(Locale.ROOT, resources.getQuantityString(id, quantity), *arguments)
}

/** A [Resources] view pinned to the Arabic locale so plural quantity selection is deterministic. */
@Suppress("DEPRECATION")
internal fun Resources.arabicVariant(): Resources = try {
    val configuration = Configuration(this.configuration)
    configuration.setLocale(Locale.forLanguageTag("ar"))
    Resources(assets, displayMetrics, configuration)
} catch (failure: Exception) {
    // Unit tests drive formatters with mocked Resources whose configuration is
    // unstubbed; their stubbed quantity strings already encode the selection.
    this
}
