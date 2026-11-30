package com.aqaqeer.app.ui

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Numeric scales include spare steps; role aliases preserve existing component dimensions. */
internal object Space {
    val none = 0.dp
    val xxs = 2.dp
    val xs = 4.dp
    val xsPlus = 6.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}
internal object Size {
    val checkbox = 24.dp
    val stripeSpacing = 16.dp
    val dotS = 8.dp
    val dotM = 12.dp
    val dotL = 16.dp
    val drawerMin = 1.dp
    val layoutPreviewDivider = 72.dp
    val badgePadding = 10.dp
    val iconXS = 12.dp
    val iconS = 14.dp
    val iconM = 18.dp
    val iconControl = 20.dp
    val iconL = 24.dp
    val dosageForm = iconL * 1.1f
    val iconXL = 32.dp
    val avatarS = 32.dp
    val avatarM = 40.dp
    val avatarL = 64.dp
    val avatarXL = 96.dp
    val touchMin = 48.dp
    val illustrationSmall = 64.dp
    val illustrationLarge = 96.dp
    val emblemCompact = 120.dp
    val emblemLarge = 160.dp
    val launchArtwork = 190.dp
    val drawerMax = 320.dp
    val drawerOutside = 72.dp
    val gridCellMin = 140.dp
}
internal object Radius {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val materialExtraLarge = 28.dp
    val pill = 999.dp
}
internal object AppStroke {
    val hairline = 1.dp
    val badge = 1.5.dp
    val emphasis = 2.dp
    val accent = 4.dp
}
internal object Alpha {
    const val stripe = 0.04f
    const val ghost = 0.30f
    const val disabled = 0.38f
}
internal object Motion {
    const val fast = 120
    const val standard = 180
    const val slow = 300
}
internal object Leading {
    val compact = 16.sp
    val small = 20.sp
    val body = 23.sp
    val relaxed = 26.sp
    val medium = 28.sp
    val large = 32.sp
    val title = 34.sp
    val headlineSmall = 36.sp
    val headlineMedium = 42.sp
    val headlineLarge = 48.sp
    val displaySmall = 56.sp
    val displayLarge = 64.sp
}
internal object LayoutTokens {
    val compactHeight = 480.dp
    val welcomeCompactHeight = 640.dp
    val pickerStackWidth = 480.dp
    val searchControlsCompactWidth = 480.dp
    val bulkHeaderStackWidth = 480.dp
    val mediumWidth = 600.dp
    val expandedWidth = 840.dp
    val contentMaxWidth = 840.dp
    val formMaxWidth = 640.dp
    val swipeDistance = 64.dp
    val drawerEdge = 24.dp
    const val largeFontScale = 1.4f
}
