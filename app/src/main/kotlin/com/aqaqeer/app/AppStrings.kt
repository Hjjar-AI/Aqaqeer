package com.aqaqeer.app

import android.content.res.Resources
import androidx.annotation.PluralsRes

/** Application resources also serve non-composable UI formatters. V1 has one Arabic interface. */
internal object AppStrings {
    lateinit var resources: Resources
}
internal fun uiText(id: Int, vararg arguments: Any?): String = if (arguments.isEmpty())
    AppStrings.resources.getString(id) else String.format(java.util.Locale.ROOT, AppStrings.resources.getString(id), *arguments)
internal fun uiPlural(@PluralsRes id: Int, quantity: Int, vararg arguments: Any?): String = if (arguments.isEmpty())
    AppStrings.resources.getQuantityString(id, quantity)
    else String.format(java.util.Locale.ROOT, AppStrings.resources.getQuantityString(id, quantity), *arguments)
