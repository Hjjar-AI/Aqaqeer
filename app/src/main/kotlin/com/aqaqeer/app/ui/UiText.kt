package com.aqaqeer.app.ui

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.aqaqeer.app.arabicVariant
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/** A configuration-scoped reader can also be safely used by non-composable event/label callbacks. */
internal class UiText(private val resources: Resources) {
    operator fun invoke(@StringRes id: Int, vararg arguments: Any?): String = if (arguments.isEmpty())
        resources.getString(id) else String.format(java.util.Locale.ROOT, resources.getString(id), *arguments)
    private val arabicResources: Resources by lazy { resources.arabicVariant() }

    /** Selects the Arabic quantity form (zero/one/two/few/many/other) from a `<plurals>` resource. */
    fun plural(@PluralsRes id: Int, quantity: Int, vararg arguments: Any?): String = if (arguments.isEmpty())
        arabicResources.getQuantityString(id, quantity)
        else String.format(java.util.Locale.ROOT, arabicResources.getQuantityString(id, quantity), *arguments)
}

@Composable internal fun rememberUiText(): UiText {
    val resources = LocalContext.current.resources
    val configuration = LocalConfiguration.current
    return remember(resources, configuration) { UiText(resources) }
}
