package com.example.ailearning.ui.prompt

import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class PromptViewModelTest {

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
  fun sendPrompt_blankPrompt_doesNotCallModel() = runTest(testDispatcher) {
    var countTokensCalled = false
    var generateCalled = false
    val viewModel =
      PromptViewModel(
        modelNames = listOf("gemini-3.5-flash"),
        countPromptTokens = { _, _ ->
          countTokensCalled = true
          0
        },
        generateReplyStream = { _, _ ->
          generateCalled = true
          flowOf("reply")
        },
      )

    viewModel.onPromptChange("   ")
    viewModel.sendPrompt()
    advanceUntilIdle()

    assertFalse(countTokensCalled)
    assertFalse(generateCalled)
    assertFalse(viewModel.uiState.value.isLoading)
  }

  @Test
  fun sendPrompt_streamsChunks_andMeasuresTtftAndTotalTime() = runTest(testDispatcher) {
    val timeSource = TestTimeSource()
    val firstChunkGate = CompletableDeferred<Unit>()
    val secondChunkGate = CompletableDeferred<Unit>()
    val callOrder = mutableListOf<String>()

    val viewModel =
      PromptViewModel(
        modelNames = listOf("gemini-3.5-flash"),
        timeSource = timeSource,
        countPromptTokens = { modelName, prompt ->
          callOrder.add("countTokens:$modelName:$prompt")
          12
        },
        generateReplyStream = { modelName, prompt ->
          flow {
            callOrder.add("generateContentStream:$modelName:$prompt")
            firstChunkGate.await()
            timeSource += 250.milliseconds
            emit("Hello ")
            secondChunkGate.await()
            timeSource += 750.milliseconds
            emit("Gemini!")
          }
        },
      )

    viewModel.onPromptChange("  Hello Gemini  ")
    viewModel.sendPrompt()
    testDispatcher.scheduler.runCurrent()

    assertTrue(viewModel.uiState.value.isLoading)
    assertNull(viewModel.uiState.value.reply)

    firstChunkGate.complete(Unit)
    testDispatcher.scheduler.runCurrent()

    assertTrue(viewModel.uiState.value.isLoading)
    assertEquals("Hello ", viewModel.uiState.value.reply)
    assertEquals(250L, viewModel.uiState.value.ttftMs)
    assertNull(viewModel.uiState.value.totalTimeSeconds)

    secondChunkGate.complete(Unit)
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertEquals("Hello Gemini!", state.reply)
    assertEquals(12, state.tokenCount)
    assertEquals(250L, state.ttftMs)
    assertEquals(1.0, state.totalTimeSeconds!!, 0.001)
    assertNull(state.errorMessage)
    assertEquals(
      listOf(
        "countTokens:gemini-3.5-flash:Hello Gemini",
        "generateContentStream:gemini-3.5-flash:Hello Gemini",
      ),
      callOrder,
    )
  }

  @Test
  fun cancelStreaming_stopsStreamAndKeepsPartialReply() = runTest(testDispatcher) {
    val timeSource = TestTimeSource()
    val firstChunkGate = CompletableDeferred<Unit>()
    val hangGate = CompletableDeferred<Unit>()

    val viewModel =
      PromptViewModel(
        modelNames = listOf("gemini-3.5-flash"),
        timeSource = timeSource,
        countPromptTokens = { _, _ -> 8 },
        generateReplyStream = { _, _ ->
          flow {
            firstChunkGate.await()
            timeSource += 150.milliseconds
            emit("Partial ")
            hangGate.await()
            emit("never reached")
          }
        },
      )

    viewModel.onPromptChange("Hello")
    viewModel.sendPrompt()
    firstChunkGate.complete(Unit)
    testDispatcher.scheduler.runCurrent()

    assertTrue(viewModel.uiState.value.isLoading)
    assertEquals("Partial ", viewModel.uiState.value.reply)

    timeSource += 350.milliseconds
    viewModel.cancelStreaming()
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertEquals("Partial ", state.reply)
    assertEquals(8, state.tokenCount)
    assertEquals(150L, state.ttftMs)
    assertEquals(0.5, state.totalTimeSeconds!!, 0.001)
    assertNull(state.errorMessage)
  }

  @Test
  fun sendPrompt_whenModelOverloaded_retriesAndFallsBack() = runTest(testDispatcher) {
    val attempts = mutableListOf<String>()
    val viewModel =
      PromptViewModel(
        modelNames = listOf("gemini-3.5-flash", "gemini-3.5-flash-lite"),
        countPromptTokens = { _, _ -> 7 },
        generateReplyStream = { modelName, _ ->
          flow {
            attempts.add(modelName)
            if (modelName == "gemini-3.5-flash") {
              throw IllegalStateException("Developer API is overloaded")
            }
            emit("Fallback ")
            emit("reply")
          }
        },
      )

    viewModel.onPromptChange("Hi")
    viewModel.sendPrompt()
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertEquals("Fallback reply", state.reply)
    assertEquals(7, state.tokenCount)
    assertNull(state.errorMessage)
    assertEquals(
      listOf("gemini-3.5-flash", "gemini-3.5-flash", "gemini-3.5-flash-lite"),
      attempts,
    )
  }

  @Test
  fun sendPrompt_whenModelHitsLimit_immediatelyFallsBackToNextModel() = runTest(testDispatcher) {
    val attempts = mutableListOf<String>()
    val viewModel =
      PromptViewModel(
        modelNames = listOf("gemini-3.5-flash", "gemini-3.5-flash-lite"),
        countPromptTokens = { _, _ -> 5 },
        generateReplyStream = { modelName, _ ->
          flow {
            attempts.add(modelName)
            if (modelName == "gemini-3.5-flash") {
              throw IllegalStateException("gemini-3.5-flash limit is reached")
            }
            emit("Lite reply")
          }
        },
      )

    viewModel.onPromptChange("Hi")
    viewModel.sendPrompt()
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertEquals("Lite reply", state.reply)
    assertEquals(5, state.tokenCount)
    assertNull(state.errorMessage)
    assertEquals(listOf("gemini-3.5-flash", "gemini-3.5-flash-lite"), attempts)
  }

  @Test
  fun sendPrompt_whenModelThrows_setsErrorMessageWithoutCrashing() = runTest(testDispatcher) {
    val viewModel =
      PromptViewModel(
        modelNames = listOf("gemini-3.5-flash"),
        countPromptTokens = { _, _ -> 5 },
        generateReplyStream = { _, _ ->
          flow { throw IllegalStateException("Network unavailable") }
        },
      )

    viewModel.onPromptChange("Hi")
    viewModel.sendPrompt()
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertNull(state.reply)
    assertEquals("Network unavailable", state.errorMessage)
  }
}
