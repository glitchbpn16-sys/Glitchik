package com.glitchik.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DesignProfileCardTapTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun tapsOnTextAndPreviewAreasSelectTheWholeCard() {
        composeRule.onNodeWithText("Настройки").performClick()

        val kodaCard = composeRule.onNodeWithTag("design-profile-KODA")
        kodaCard.performScrollTo()

        // Tap in the text region near the left side of the card.
        kodaCard.performTouchInput {
            click(Offset(x = 24.dp.toPx(), y = size.height / 2f))
        }
        composeRule.waitForIdle()
        kodaCard.assertTextContains("Активен целиком")

        // Tap in the independent preview region near the right side.
        kodaCard.performTouchInput {
            click(Offset(x = size.width - 24.dp.toPx(), y = size.height / 2f))
        }
        composeRule.waitForIdle()
        kodaCard.assertTextContains("Активен целиком")
    }

    @Test
    fun miniPlayerDockMovesToSideWhenSelected() {
        composeRule.onNodeWithText("Настройки").performClick()

        val positionSection = composeRule.onNodeWithText("Расположение мини-плеера")
        positionSection.performScrollTo()
        composeRule.onNodeWithText("Слева").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mini-player-left").assertExists()
    }
}
