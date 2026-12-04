package com.example.ailearning.ui.prompt

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.ailearning.ui.theme.AILearningTheme
import org.junit.Rule
import org.junit.Test

class PromptScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun replyTokenCountAndTiming_areDisplayed() {
    composeTestRule.setContent {
      AILearningTheme {
        PromptScreenContent(
          uiState =
            PromptUiState(
              prompt = "What is Kotlin?",
              reply = "Kotlin is a modern programming language.",
              tokenCount = 4,
              ttftMs = 250L,
              totalTimeSeconds = 1.5,
            ),
          onPromptChange = {},
          onSendClick = {},
          onCancelClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Gemini's Reply").assertExists()
    composeTestRule.onNodeWithText("4 tokens").assertExists()
    composeTestRule.onNodeWithText("Kotlin is a modern programming language.").assertExists()
    composeTestRule.onNodeWithText("TTFT: 250 ms · Total: 1.50 s").assertExists()
    composeTestRule.onNodeWithText("Send").assertIsEnabled()
  }

  @Test
  fun streamingState_disablesSendAndShowsCancel() {
    composeTestRule.setContent {
      AILearningTheme {
        PromptScreenContent(
          uiState =
            PromptUiState(
              prompt = "Hello",
              isLoading = true,
              reply = "Partial reply",
              tokenCount = 2,
              ttftMs = 180L,
            ),
          onPromptChange = {},
          onSendClick = {},
          onCancelClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Partial reply").assertExists()
    composeTestRule.onNodeWithText("2 tokens").assertExists()
    composeTestRule.onNodeWithText("TTFT: 180 ms · Total: …").assertExists()
    composeTestRule.onNodeWithText("Cancel").assertIsEnabled()
    composeTestRule.onNodeWithText("Send").assertIsNotEnabled()
  }

  @Test
  fun errorState_displaysErrorText() {
    composeTestRule.setContent {
      AILearningTheme {
        PromptScreenContent(
          uiState = PromptUiState(prompt = "Hello", errorMessage = "Something went wrong"),
          onPromptChange = {},
          onSendClick = {},
          onCancelClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Error").assertExists()
    composeTestRule.onNodeWithText("Something went wrong").assertExists()
  }
}
