package com.aqaqeer.app.ui

import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * One SAF open-file picker for the whole UI layer: the MIME filter, the launcher and the
 * launch-failure handling live here instead of being copied into each screen.
 */
internal class DocumentPicker internal constructor(
    private val launcher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    private val onFailure: () -> Unit) {
    fun launch() {
        try {
            launcher.launch(arrayOf("*/*"))
        } catch (_: Exception) {
            onFailure()
        }
    }
}

@Composable internal fun rememberDocumentPicker(
    onPicked: (Uri?) -> Unit,
    onFailure: () -> Unit = {}): DocumentPicker {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { onPicked(it) }
    val failure by rememberUpdatedState(onFailure)
    return remember(launcher) { DocumentPicker(launcher) { failure() } }
}
