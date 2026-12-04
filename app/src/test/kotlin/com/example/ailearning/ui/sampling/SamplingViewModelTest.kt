package com.example.ailearning.ui.sampling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SamplingViewModelTest {

  @Test
  fun slidersUpdateStateAndShortlistLive() {
    val viewModel = SamplingViewModel()

    viewModel.onTemperatureChange(0.5f)
    viewModel.onTopKChange(2f)
    viewModel.onTopPChange(1.0f)

    val state = viewModel.uiState.value
    assertEquals(0.5, state.temperature, 1e-6)
    assertEquals(2, state.topK)
    assertEquals(1.0, state.topP, 1e-6)
    assertEquals(1.0, state.probabilities.values.sum(), 1e-6)
    assertEquals(2, state.shortlistedWords.size)
    assertTrue("flexible" in state.shortlistedWords)
  }

  @Test
  fun pickTwentyWords_picksTotalOfTwentyFromShortlist() {
    val viewModel = SamplingViewModel()
    viewModel.onTopKChange(1f)

    viewModel.pickTwentyWords()

    val state = viewModel.uiState.value
    assertEquals(20, state.pickCounts.values.sum())
    assertEquals(20, state.pickCounts["flexible"])
  }
}
