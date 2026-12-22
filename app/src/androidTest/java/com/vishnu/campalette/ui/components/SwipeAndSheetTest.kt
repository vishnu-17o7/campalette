package com.vishnu.campalette.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import com.vishnu.campalette.ui.theme.CampaletteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SwipeAndSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var calls = 0

    @Test
    fun aFullSwipeDeletesOnce() {
        setRow(enabled = true)
        composeRule.onNodeWithTag("row").performTouchInput { swipeLeft() }
        composeRule.runOnIdle { assertEquals(1, calls) }
    }

    @Test
    fun aShortSwipeReturnsWithoutDeleting() {
        setRow(enabled = true)
        composeRule.onNodeWithTag("row").performTouchInput {
            swipe(center, center.copy(x = center.x - width * 0.2f), durationMillis = 1_000)
        }
        composeRule.runOnIdle { assertEquals(0, calls) }
        composeRule.onNodeWithTag("row").assertIsDisplayed()
    }

    @Test
    fun aRowThatMustStayCannotBeSwipedAway() {
        setRow(enabled = false)
        composeRule.onNodeWithTag("row").performTouchInput { swipeLeft() }
        composeRule.runOnIdle { assertEquals(0, calls) }
    }

    @Test
    fun doneClosesTheSheetOnce() {
        setSheet()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.runOnIdle { assertEquals(1, calls) }
    }

    @Test
    fun pullingTheSheetDownClosesItOnce() {
        setSheet()
        composeRule.onNodeWithText("Sheet body").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 700.dp.toPx(), durationMillis = 200)
        }
        composeRule.runOnIdle { assertEquals(1, calls) }
    }

    private fun setRow(enabled: Boolean) = composeRule.setContent {
        CampaletteTheme {
            SwipeToDelete(onDelete = { calls++ }, enabled = enabled) {
                Box(Modifier.testTag("row").fillMaxWidth().height(64.dp).background(Color.White))
            }
        }
    }

    private fun setSheet() = composeRule.setContent {
        CampaletteTheme {
            AtelierSheet(
                title = "Sheet",
                subtitle = "Subtitle",
                dismissLabel = "Close",
                onDismiss = { calls++ }
            ) {
                Text("Sheet body", Modifier.weight(1f, fill = false).sheetContent().height(300.dp))
            }
        }
    }
}
