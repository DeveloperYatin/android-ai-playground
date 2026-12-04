package com.example.ailearning.ui.sampling

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

class SamplingViewModel : ViewModel() {

  private val _uiState =
    MutableStateFlow(computeState(temperature = 1.0, topK = 3, topP = 0.9))
  val uiState: StateFlow<SamplingUiState> = _uiState.asStateFlow()

  fun onTemperatureChange(value: Float) {
    val rounded = ((value * 10.0).roundToInt() / 10.0).coerceIn(0.1, 2.0)
    _uiState.update { current ->
      computeState(
        temperature = rounded,
        topK = current.topK,
        topP = current.topP,
        pickCounts = current.pickCounts,
      )
    }
  }

  fun onTopKChange(value: Float) {
    val topK = value.roundToInt().coerceIn(1, 6)
    _uiState.update { current ->
      computeState(
        temperature = current.temperature,
        topK = topK,
        topP = current.topP,
        pickCounts = current.pickCounts,
      )
    }
  }

  fun onTopPChange(value: Float) {
    val rounded = ((value * 10.0).roundToInt() / 10.0).coerceIn(0.1, 1.0)
    _uiState.update { current ->
      computeState(
        temperature = current.temperature,
        topK = current.topK,
        topP = rounded,
        pickCounts = current.pickCounts,
      )
    }
  }

  fun pickTwentyWords() {
    val state = _uiState.value
    val activeWords = Sampler.shortlist(state.probabilities, state.topK, state.topP)
    val counts = linkedMapOf<String, Int>()
    repeat(20) {
      val chosen = Sampler.pick(activeWords)
      counts[chosen] = (counts[chosen] ?: 0) + 1
    }
    _uiState.update { it.copy(pickCounts = counts) }
  }

  private fun computeState(
    temperature: Double,
    topK: Int,
    topP: Double,
    pickCounts: Map<String, Int> = emptyMap(),
  ): SamplingUiState {
    val probabilities = Sampler.probabilities(Sampler.scores, temperature)
    val shortlisted = Sampler.shortlist(probabilities, topK, topP).keys
    return SamplingUiState(
      temperature = temperature,
      topK = topK,
      topP = topP,
      probabilities = probabilities,
      shortlistedWords = shortlisted,
      pickCounts = pickCounts,
    )
  }
}
