package com.vishnu.campalette.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.vishnu.campalette.ui.theme.CampaletteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AtelierToggleTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val changes = mutableListOf<Boolean>()

    @Test
    fun scrollingAcrossTheToggleLeavesItAlone() {
        setToggleInScrollingRow()

        toggle().performTouchInput { swipeUp(startY = centerY, endY = centerY - 200.dp.toPx()) }

        composeRule.runOnIdle { assertEquals(emptyList<Boolean>(), changes) }
    }

    @Test
    fun tapChangesItOnceEvenInsideAClickableRow() {
        setToggleInScrollingRow()

        toggle().performTouchInput {
            down(center)
            up()
        }

        composeRule.runOnIdle { assertEquals(listOf(true), changes) }
    }

    @Test
    fun draggingTheThumbStillWorks() {
        setToggleInScrollingRow()

        toggle().performTouchInput { swipeRight() }

        composeRule.runOnIdle { assertEquals(listOf(true), changes) }
    }

    private fun toggle() = composeRule.onNodeWithContentDescription("Haptics", useUnmergedTree = true)

    private fun setToggleInScrollingRow() {
        composeRule.setContent {
            CampaletteTheme {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Spacer(modifier = Modifier.height(400.dp))
                    Row(modifier = Modifier.fillMaxWidth().clickable { changes += true }) {
                        AtelierToggle(checked = false, label = "Haptics", onCheckedChange = { changes += it })
                    }
                    Spacer(modifier = Modifier.height(2000.dp))
                }
            }
        }
    }
}
