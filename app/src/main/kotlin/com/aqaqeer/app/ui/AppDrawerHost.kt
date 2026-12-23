package com.aqaqeer.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawRect

/** The navigation drawer chrome around the shell content, without owning drawer state or routing. */
@Composable internal fun AppDrawerHost(drawerState: DrawerState, drawerEligible: Boolean,
    homeModalOpen: Boolean, dataTimesOpen: Boolean,
    drawerContent: @Composable () -> Unit, content: @Composable () -> Unit) {
    val background = MaterialTheme.colorScheme.background
    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = Modifier.drawWithContent {
            // Material 3 reads the scrim offset during drawing, even while the drawer is closed.
            if (drawerState.currentOffset.isNaN()) drawRect(background) else drawContent()
        },
        gesturesEnabled = drawerEligible && !homeModalOpen && !dataTimesOpen,
        drawerContent = drawerContent,
        content = content,
    )
}
