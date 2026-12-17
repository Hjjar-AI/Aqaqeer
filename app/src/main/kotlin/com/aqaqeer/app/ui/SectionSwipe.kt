package com.aqaqeer.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalDensity
import com.aqaqeer.app.data.*
import kotlinx.coroutines.flow.first

internal class SectionSlide(val from: String, val to: String, val direction: Float)

@Composable internal fun Modifier.sectionSwipe(canSwipe: Boolean, active: List<Section>, selected: Section?, onSwipe: (SectionSlide) -> Unit): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val swipeThreshold = with(LocalDensity.current) { LayoutTokens.swipeDistance.toPx() }
    val drawerEdge = with(LocalDensity.current) { LayoutTokens.drawerEdge.toPx() }
    val dispatch by rememberUpdatedState(onSwipe)
    if (!canSwipe || selected == null) return this
    return pointerInput(active.map { it.id }, selected.id, rtl, swipeThreshold, drawerEdge) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val fromDrawerEdge = if (rtl) down.position.x >= size.width - drawerEdge else down.position.x <= drawerEdge
            if (fromDrawerEdge) return@awaitEachGesture
            var distance = 0f
            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                distance += overSlop
                change.consume()
            } ?: return@awaitEachGesture
            val completed = horizontalDrag(drag.id) { change ->
                distance += change.position.x - change.previousPosition.x
                change.consume()
            }
            if (completed && kotlin.math.abs(distance) >= swipeThreshold) {
                val next = active.indexOf(selected) + if ((distance > 0) == rtl) 1 else -1
                active.getOrNull(next)?.let { dispatch(SectionSlide(selected.id, it.id, if (distance > 0) 1f else -1f)) }
            }
        }
    }
}

/** Shift only the target grid once its projected rows are ready. */
@Composable internal fun Modifier.slideSection(slide: SectionSlide?, selectedId: String?, projectionReady: Boolean,
    finish: (SectionSlide) -> Unit): Modifier {
    val animate = animationsEnabled(LocalContext.current)
    val ready by rememberUpdatedState(projectionReady)
    val complete by rememberUpdatedState(finish)
    val offset = remember(slide) { Animatable(-0.2f * (slide?.direction ?: 0f)) }
    LaunchedEffect(slide, selectedId, animate) {
        if (slide == null || selectedId == slide.from) return@LaunchedEffect
        if (animate && selectedId == slide.to) {
            snapshotFlow { ready }.first { it }
            offset.animateTo(0f, tween(Motion.standard))
        }
        complete(slide)
    }
    return if (animate && slide != null && selectedId == slide.to) graphicsLayer {
        translationX = size.width * offset.value
    } else this
}
