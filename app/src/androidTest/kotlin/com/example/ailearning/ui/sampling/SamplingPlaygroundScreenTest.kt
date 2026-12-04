package com.example.ailearning.ui.sampling

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.ailearning.ui.theme.AILearningTheme
import org.junit.Rule
import org.junit.Test

class SamplingPlaygroundScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun sentenceSlidersBarsAndPickButton_areDisplayed() {
    val probabilities = Sampler.probabilities(Sampler.scores, temperature = 1.0)
    val shortlisted = Sampler.shortlist(probabilities, topK = 3, topP = 0.9).keys

    composeTestRule.setContent {
      AILearningTheme {
        SamplingPlaygroundContent(
          uiState =
            SamplingUiState(
              temperature = 1.0,
              topK = 3,
              topP = 0.9,
              probabilities = probabilities,
              shortlistedWords = shortlisted,
              pickCounts = mapOf("flexible" to 12, "open" to 8),
            ),
          onTemperatureChange = {},
          onTopKChange = {},
          onTopPChange = {},
          onPickTwentyClick = {},
          onBackClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("The best thing about Android is that it's ___").assertExists()
    composeTestRule.onNodeWithText("Temperature").assertExists()
    composeTestRule.onNodeWithText("Top-K").assertExists()
    composeTestRule.onNodeWithText("Top-P").assertExists()
    composeTestRule.onNodeWithText("Pick 20 words").assertExists()
    composeTestRule.onNodeWithText("flexible: 12").assertExists()
    composeTestRule.onNodeWithText("open: 8").assertExists()
  }
}
