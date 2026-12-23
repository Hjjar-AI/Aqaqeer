package com.aqaqeer.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.aqaqeer.app.data.ThemeChoice
import com.aqaqeer.app.ui.AqaqeerTheme
import com.aqaqeer.app.ui.SegmentedTabs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SegmentedTabsUiTest {
    @get:Rule val compose = createComposeRule()
    private val labels = mapOf("a" to "Alpha", "b" to "Beta", "c" to "Gamma")

    private fun content(selected: () -> String, enabled: Boolean = true, widthDp: Int = 480,
        tabLabels: Map<String, String> = labels, onSelect: (String) -> Unit) {
        compose.setContent {
            AqaqeerTheme(ThemeChoice.DARK) {
                Column(Modifier.width(widthDp.dp)) {
                    SegmentedTabs(listOf("a", "b", "c"), selected(), { tabLabels.getValue(it) }, onSelect, enabled)
                }
            }
        }
    }

    @Test fun selectedTabIsExposedAsSelected() {
        content(selected = { "b" }) { }
        compose.onNodeWithText("Beta").assertIsSelected()
        compose.onNodeWithText("Alpha").assertIsNotSelected()
        compose.onNodeWithText("Gamma").assertIsNotSelected()
    }

    @Test fun clickingUnselectedTabReportsAndMovesSelection() {
        var selected by mutableStateOf("a")
        val picked = mutableListOf<String>()
        content(selected = { selected }) { picked += it; selected = it }
        compose.onNodeWithText("Gamma").performClick()
        compose.runOnIdle { assertEquals(listOf("c"), picked) }
        compose.onNodeWithText("Gamma").assertIsSelected()
        compose.onNodeWithText("Alpha").assertIsNotSelected()
    }

    @Test fun disabledTabsExposeNoClickAction() {
        val picked = mutableListOf<String>()
        content(selected = { "a" }, enabled = false) { picked += it }
        compose.onNodeWithText("Alpha").assertIsNotEnabled()
        compose.onNodeWithText("Beta").assertIsNotEnabled()
        compose.onNodeWithText("Gamma").assertIsNotEnabled()
        // Current Material3 keeps an OnClick semantics action on disabled tabs
        // (so they remain focusable); activating it must stay a no-op.
        compose.onNodeWithText("Beta").performClick()
        compose.runOnIdle { assertEquals(emptyList<String>(), picked) }
        compose.onNodeWithText("Alpha").assertIsSelected()
    }

    @Test fun selectedTabStaysSelectedInScrollableRow() {
        var selected by mutableStateOf("b")
        val picked = mutableListOf<String>()
        val longLabels = mapOf(
            "a" to "AlphaLongCategoryLabel",
            "b" to "BetaLongCategoryLabel",
            "c" to "GammaLongCategoryLabel",
        )
        content(selected = { selected }, widthDp = 240, tabLabels = longLabels) { picked += it; selected = it }
        compose.onNodeWithText("BetaLongCategoryLabel").assertIsSelected()
        compose.onNodeWithText("AlphaLongCategoryLabel").performClick()
        compose.runOnIdle { assertEquals(listOf("a"), picked) }
        compose.onNodeWithText("AlphaLongCategoryLabel").assertIsSelected()
        compose.onNodeWithText("BetaLongCategoryLabel").assertIsNotSelected()
    }
}
