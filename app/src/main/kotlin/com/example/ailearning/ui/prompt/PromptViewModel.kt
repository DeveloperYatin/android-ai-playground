package com.example.ailearning.ui.prompt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.TimeSource

class PromptViewModel internal constructor(
  private val modelNames: List<String> = DEFAULT_MODELS,
  private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
  private val countPromptTokens: suspend (modelName: String, prompt: String) -> Int,
  private val generateReplyStream: (modelName: String, prompt: String) -> Flow<String?>,
) : ViewModel() {

  constructor() :
    this(
      modelNames = DEFAULT_MODELS,
      timeSource = TimeSource.Monotonic,
      countPromptTokens = { modelName, prompt ->
        modelFor(modelName).countTokens(prompt).totalTokens
      },
      generateReplyStream = { modelName, prompt ->
        modelFor(modelName).generateContentStream(prompt).map { it.text }
      },
    )

  private val _uiState = MutableStateFlow(PromptUiState())
  val uiState: StateFlow<PromptUiState> = _uiState.asStateFlow()

  private var streamingJob: Job? = null

  fun onPromptChange(newPrompt: String) {
    _uiState.update { it.copy(prompt = newPrompt, errorMessage = null) }
  }

  fun sendPrompt() {
    val trimmedPrompt = _uiState.value.prompt.trim()
    if (trimmedPrompt.isEmpty() || _uiState.value.isLoading) return

    streamingJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            isLoading = true,
            reply = null,
            tokenCount = null,
            ttftMs = null,
            totalTimeSeconds = null,
            errorMessage = null,
          )
        }

        try {
          streamWithRetryAndFallback(trimmedPrompt)
        } catch (e: CancellationException) {
          _uiState.update { it.copy(isLoading = false) }
          throw e
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              isLoading = false,
              errorMessage = e.localizedMessage ?: e.toString(),
            )
          }
        } finally {
          streamingJob = null
        }
      }
  }

  fun cancelStreaming() {
    streamingJob?.cancel()
    streamingJob = null
    _uiState.update { it.copy(isLoading = false) }
  }

  private suspend fun streamWithRetryAndFallback(prompt: String) {
    var lastFallbackError: Exception? = null

    for (modelName in modelNames) {
      for (attempt in 0..MAX_RETRIES_PER_MODEL) {
        var receivedAnyChunk = false
        var streamStartMark: ComparableTimeMark? = null

        try {
          val tokens = countPromptTokens(modelName, prompt)
          _uiState.update { it.copy(tokenCount = tokens) }

          val activeStreamStartMark = timeSource.markNow()
          streamStartMark = activeStreamStartMark
          var firstTokenRecorded = false

          generateReplyStream(modelName, prompt).collect { chunkText ->
            if (!chunkText.isNullOrEmpty()) {
              receivedAnyChunk = true
              val ttft =
                if (!firstTokenRecorded) {
                  firstTokenRecorded = true
                  activeStreamStartMark.elapsedNow().inWholeMilliseconds
                } else {
                  null
                }

              _uiState.update { state ->
                state.copy(
                  reply = (state.reply ?: "") + chunkText,
                  ttftMs = state.ttftMs ?: ttft,
                )
              }
            }
          }

          val totalSeconds = activeStreamStartMark.elapsedNow().toDouble(DurationUnit.SECONDS)
          if (_uiState.value.reply.isNullOrBlank()) {
            _uiState.update {
              it.copy(
                isLoading = false,
                totalTimeSeconds = totalSeconds,
                errorMessage = "Gemini returned an empty reply.",
              )
            }
          } else {
            _uiState.update {
              it.copy(
                isLoading = false,
                totalTimeSeconds = totalSeconds,
                errorMessage = null,
              )
            }
          }
          return
        } catch (e: CancellationException) {
          val mark = streamStartMark
          if (mark != null && _uiState.value.reply != null && _uiState.value.totalTimeSeconds == null) {
            val elapsed = mark.elapsedNow().toDouble(DurationUnit.SECONDS)
            _uiState.update { it.copy(isLoading = false, totalTimeSeconds = elapsed) }
          }
          throw e
        } catch (e: Exception) {
          if (receivedAnyChunk) throw e

          val isTransientOverload = isOverloadedError(e)
          val isQuotaOrServerError = isQuotaError(e) || e is ServerException
          if (!isTransientOverload && !isQuotaOrServerError) throw e

          lastFallbackError = e
          val canRetrySameModel = isTransientOverload && (attempt < MAX_RETRIES_PER_MODEL)
          if (canRetrySameModel) {
            delay(1.seconds * (attempt + 1))
          } else {
            break
          }
        }
      }
    }

    throw lastFallbackError ?: IllegalStateException("All Gemini models failed.")
  }

  private fun isOverloadedError(error: Exception): Boolean {
    val message = error.message?.lowercase().orEmpty()
    return "overloaded" in message || "unavailable" in message || "503" in message
  }

  private fun isQuotaError(error: Exception): Boolean {
    if (error is QuotaExceededException) return true
    val message = error.message?.lowercase().orEmpty()
    return ("limit" in message) ||
      ("quota" in message) ||
      ("exhausted" in message) ||
      ("429" in message)
  }

  private companion object {
    val DEFAULT_MODELS = listOf(
      "gemini-2.5-flash",
      "gemini-3.5-flash-lite",
      "gemini-3.5-flash",
    )
    const val MAX_RETRIES_PER_MODEL = 1

    private val ai by lazy {
      Firebase.ai(backend = GenerativeBackend.googleAI())
    }
    private val models = mutableMapOf<String, GenerativeModel>()

    fun modelFor(modelName: String): GenerativeModel =
      synchronized(models) {
        models.getOrPut(modelName) {
          val config =
            generationConfig {
              thinkingConfig =
                thinkingConfig {
                  if (modelName.startsWith("gemini-2.5")) {
                    thinkingBudget = 0
                  } else {
                    thinkingLevel = ThinkingLevel.MINIMAL
                  }
                }
            }
          ai.generativeModel(modelName = modelName, generationConfig = config)
        }
      }
  }
}
