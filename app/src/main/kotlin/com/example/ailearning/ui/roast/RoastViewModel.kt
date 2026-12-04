package com.example.ailearning.ui.roast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RoastViewModel internal constructor(
  private val streamRoast: ((Style, String) -> Flow<String?>)? = null,
) : ViewModel() {

  constructor() : this(streamRoast = null)

  private val _uiState = MutableStateFlow(RoastUiState())
  val uiState: StateFlow<RoastUiState> = _uiState.asStateFlow()

  private val ai by lazy {
    Firebase.ai(backend = GenerativeBackend.googleAI())
  }
  private val models = mutableMapOf<Style, GenerativeModel>()
  private var roastJob: Job? = null

  fun modelFor(style: Style): GenerativeModel =
    synchronized(models) {
      models.getOrPut(style) {
        val systemInstruction =
          when (style) {
            Style.PLAIN -> null
            Style.PERSONA -> content { text(Prompts.persona) }
            Style.EXAMPLES -> content { text("${Prompts.persona}\n\n${Prompts.examples}") }
          }
        val config =
          generationConfig {
            thinkingConfig =
              thinkingConfig {
                thinkingLevel = ThinkingLevel.MINIMAL
              }
          }
        ai.generativeModel(
          modelName = MODEL_NAME,
          generationConfig = config,
          systemInstruction = systemInstruction,
        )
      }
    }

  fun onCodeChange(newCode: String) {
    _uiState.update { it.copy(code = newCode, errorMessage = null) }
  }

  fun onStyleSelected(style: Style) {
    _uiState.update { it.copy(selectedStyle = style) }
  }

  fun roastCode() {
    val trimmedCode = _uiState.value.code.trim()
    if (trimmedCode.isEmpty() || _uiState.value.isLoading) return

    val style = _uiState.value.selectedStyle
    roastJob?.cancel()
    roastJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            roastedCode = trimmedCode,
            isLoading = true,
            reply = null,
            parsedRoast = null,
            errorMessage = null,
          )
        }

        try {
          val flow =
            streamRoast?.invoke(style, trimmedCode)
              ?: modelFor(style).generateContentStream(trimmedCode).map { it.text }

          val buffer = StringBuilder()
          flow.collect { chunk ->
            if (!chunk.isNullOrEmpty()) {
              buffer.append(chunk)
              _uiState.update { it.copy(reply = buffer.toString()) }
            }
          }

          val finalReply = buffer.toString()
          if (finalReply.isBlank()) {
            _uiState.update {
              it.copy(
                isLoading = false,
                errorMessage = "Gemini returned an empty reply.",
              )
            }
          } else {
            _uiState.update {
              it.copy(
                isLoading = false,
                reply = finalReply,
                parsedRoast = RoastParser.parse(finalReply),
                errorMessage = null,
              )
            }
          }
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
          roastJob = null
        }
      }
  }

  fun onShareError(message: String) {
    _uiState.update { it.copy(errorMessage = message) }
  }

  private companion object {
    const val MODEL_NAME = "gemini-3.5-flash-lite"
  }
}
