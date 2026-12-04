package com.example.ailearning.ui.roast

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoastViewModelTest {

  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun defaultStyle_isExamples() {
    val viewModel = RoastViewModel()
    assertEquals(Style.EXAMPLES, viewModel.uiState.value.selectedStyle)
  }

  @Test
  fun roastCode_streamsReplyAndParsesFinalCard() = runTest(testDispatcher) {
    var capturedStyle: Style? = null
    var capturedCode: String? = null
    val viewModel =
      RoastViewModel(
        streamRoast = { style, code ->
          capturedStyle = style
          capturedCode = code
          flowOf(
            "Roast: Too many bangs.\n",
            "Fix: val name = user?.name ?: \"Guest\"\n",
            "Score: 8/10",
          )
        },
      )

    viewModel.onCodeChange("  val name = user!!.name!!  ")
    viewModel.roastCode()
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertEquals(Style.EXAMPLES, capturedStyle)
    assertEquals("val name = user!!.name!!", capturedCode)
    assertFalse(state.isLoading)
    assertNotNull(state.parsedRoast)
    assertEquals("Too many bangs.", state.parsedRoast?.roast)
    assertEquals("""val name = user?.name ?: "Guest"""", state.parsedRoast?.fix)
    assertEquals(8, state.parsedRoast?.score)
    assertNull(state.errorMessage)
  }

  @Test
  fun roastCode_plainStyleMissingLabels_keepsPlainReplyWithoutCrashing() = runTest(testDispatcher) {
    val viewModel =
      RoastViewModel(
        streamRoast = { _, _ ->
          flowOf("This uses GlobalScope which can leak work.")
        },
      )

    viewModel.onStyleSelected(Style.PLAIN)
    viewModel.onCodeChange("GlobalScope.launch {}")
    viewModel.roastCode()
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertEquals("This uses GlobalScope which can leak work.", state.reply)
    assertNull(state.parsedRoast)
    assertNull(state.errorMessage)
  }

  @Test
  fun roastCode_whenStreamThrows_setsErrorMessage() = runTest(testDispatcher) {
    val viewModel =
      RoastViewModel(
        streamRoast = { _, _ ->
          flow { throw IllegalStateException("Network error") }
        },
      )

    viewModel.onCodeChange("val x = 1")
    viewModel.roastCode()
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertEquals("Network error", state.errorMessage)
  }
}
