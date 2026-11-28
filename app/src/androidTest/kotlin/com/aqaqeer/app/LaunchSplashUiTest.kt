package com.aqaqeer.app

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.Settings
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import com.aqaqeer.app.data.ThemeChoice
import com.aqaqeer.app.ui.AqaqeerTheme
import com.aqaqeer.app.ui.LaunchSplash
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class LaunchSplashUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting() {
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        val options = BitmapFactory.Options().apply { inScaled = false }
        val launcher = requireNotNull(BitmapFactory.decodeResource(resources, R.drawable.aqaqeer_launcher, options))
        try {
            val emblem = requireNotNull(BitmapFactory.decodeResource(resources, R.drawable.aqaqeer_logo, options))
            try {
                assertEquals(1254, launcher.width)
                assertEquals(1254, launcher.height)
                assertEquals(0, android.graphics.Color.alpha(launcher.getPixel(0, 0)))
                assertTrue("Packaged launcher and app/PDF emblem should contain the same artwork", launcher.sameAs(emblem))
            } finally {
                emblem.recycle()
            }
        } finally {
            launcher.recycle()
        }
        assertHandoff(animationSetting())
    }

    @Test fun readyDestinationTakesOverDuringSplashWithNormalAnimationScale() {
        assertTrue("The owned emulator must enable animations for this invocation", animationSetting())
        assertHandoff(animated = true)
    }

    private fun animationSetting(): Boolean = if (Build.VERSION.SDK_INT >= 26) {
        ValueAnimator.areAnimatorsEnabled()
    } else {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }

    private fun capturePixels(tag: String): PixelMap {
        val interaction = compose.onNodeWithTag(tag)
        if (Build.VERSION.SDK_INT >= 26) return interaction.captureToImage().toPixelMap()
        awaitLegacyDisplayFrame()
        val node = interaction.fetchSemanticsNode()
        val position = node.positionOnScreen
        val left = position.x.roundToInt()
        val top = position.y.roundToInt()
        val screenshot = requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        try {
            val cropped = Bitmap.createBitmap(screenshot, left, top, node.size.width, node.size.height)
            return try { cropped.asImageBitmap().toPixelMap() }
            finally { if (cropped !== screenshot) cropped.recycle() }
        } finally { screenshot.recycle() }
    }

    private fun awaitLegacyDisplayFrame() {
        compose.waitForIdle()
        val drawn = CountDownLatch(1)
        val view = compose.activity.window.decorView
        val listener = ViewTreeObserver.OnDrawListener {
            // The display screenshot reads the surface after Android finishes drawing.
            view.postOnAnimation { drawn.countDown() }
        }
        compose.runOnUiThread {
            view.viewTreeObserver.addOnDrawListener(listener)
            view.invalidate()
        }
        try {
            assertTrue("Android did not draw the splash test frame", drawn.await(5, TimeUnit.SECONDS))
        } finally {
            compose.runOnUiThread { view.viewTreeObserver.removeOnDrawListener(listener) }
        }
    }

    private fun assertHandoff(animated: Boolean) {
        var waiting by mutableStateOf(true)
        var dismissed by mutableStateOf(false)
        val marker = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.MAGENTA)
        }.asImageBitmap()
        val host = "splash-timing"
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AqaqeerTheme(ThemeChoice.LIGHT) {
                Box(Modifier.fillMaxSize().testTag(host)) {
                    if (!waiting) Box(Modifier.fillMaxSize().background(Color.Green)) { Text("Ready destination") }
                    if (!dismissed) LaunchSplash(waiting, marker) { dismissed = true }
                }
            }
        }

        fun markerHeight(): Int {
            val pixels = capturePixels(host)
            return (0 until pixels.height).count { y -> pixels[pixels.width / 2, y] == Color.Magenta }
        }

        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val resting = markerHeight()
        assertTrue("The rendered splash must contain the marker at rest", resting > 0)
        val launch = capturePixels(host)
        val blank = launch[0, 0]

        if (animated) {
            compose.mainClock.advanceTimeBy(360)
            val rising = markerHeight().toFloat() / resting
            assertTrue("The first half-leg was still rising, ratio=$rising", rising in 1.30f..1.58f)

            compose.mainClock.advanceTimeBy(360)
            val turnaround = markerHeight().toFloat() / resting
            assertTrue("The logo reached the 1.65× turnaround, ratio=$turnaround", turnaround in 1.60f..1.69f)

            compose.mainClock.advanceTimeBy(720)
            val returned = markerHeight().toFloat() / resting
            assertTrue("The logo returned after the full pulse, ratio=$returned", returned in 0.98f..1.06f)
        } else {
            compose.mainClock.advanceTimeBy(360)
            assertEquals(resting, markerHeight())
        }

        compose.mainClock.advanceTimeBy(208)
        compose.runOnIdle { waiting = false }
        repeat(if (animated) 10 else 2) {
            compose.mainClock.advanceTimeByFrame()
            val pixels = capturePixels(host)
            val center = pixels[pixels.width / 2, pixels.height / 2]
            assertTrue("Handoff frame shows only the launch background: $center", center != blank)
        }
        compose.runOnIdle { assertTrue(dismissed) }
        compose.onNodeWithText("Ready destination").assertIsDisplayed()
        assertEquals(0, markerHeight())
    }
}
