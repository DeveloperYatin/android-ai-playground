package com.example.ailearning.ui.roast

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.ailearning.ui.theme.AILearningTheme
import org.junit.Rule
import org.junit.Test

class RoastScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun defaultStyleChip_isPersonaPlusExamples() {
    composeTestRule.setContent {
      AILearningTheme {
        RoastScreenContent(
          uiState = RoastUiState(),
          cardGraphicsLayer = rememberGraphicsLayer(),
          isSharing = false,
          onCodeChange = {},
          onStyleSelected = {},
          onRoastClick = {},
          onShareClick = {},
          onBackClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Plain").assertExists()
    composeTestRule.onNodeWithText("Persona").assertExists()
    composeTestRule.onNodeWithText("Persona + examples").assertIsSelected()
    composeTestRule.onNodeWithText("Roast me").assertExists()
  }

  @Test
  fun parsedRoastCard_displaysRoastFixScoreFooterAndShare() {
    composeTestRule.setContent {
      AILearningTheme {
        RoastScreenContent(
          uiState =
            RoastUiState(
              code = "val name = user!!.name!!",
              roastedCode = "val name = user!!.name!!",
              reply = "Roast: Too many bangs.\nFix: val name = user?.name\nScore: 3/10",
              parsedRoast =
                ParsedRoast(
                  roast = "Too many bangs.",
                  fix = "val name = user?.name",
                  score = 3,
                ),
            ),
          cardGraphicsLayer = rememberGraphicsLayer(),
          isSharing = false,
          onCodeChange = {},
          onStyleSelected = {},
          onRoastClick = {},
          onShareClick = {},
          onBackClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Too many bangs.").assertExists()
    composeTestRule.onNodeWithText("val name = user?.name").assertExists()
    composeTestRule.onNodeWithText("Roasted by my own AI app · #31DaysOfAndroidAI").assertExists()
    composeTestRule.onNodeWithText("Share").assertExists()
  }

  @Test
  fun missingLabelsAndError_displaysPlainReplyAndErrorText() {
    composeTestRule.setContent {
      AILearningTheme {
        RoastScreenContent(
          uiState =
            RoastUiState(
              code = "val x = 1",
              roastedCode = "val x = 1",
              reply = "Just a plain reply without labels.",
              parsedRoast = null,
              errorMessage = "Something went wrong",
            ),
          cardGraphicsLayer = rememberGraphicsLayer(),
          isSharing = false,
          onCodeChange = {},
          onStyleSelected = {},
          onRoastClick = {},
          onShareClick = {},
          onBackClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Just a plain reply without labels.").assertExists()
    composeTestRule.onNodeWithText("Something went wrong").assertExists()
  }
}
