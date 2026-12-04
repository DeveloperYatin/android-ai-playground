package com.example.ailearning.ui.sampling

data class SamplingUiState(
  val temperature: Double = 1.0,
  val topK: Int = 3,
  val topP: Double = 0.9,
  val probabilities: Map<String, Double> = emptyMap(),
  val shortlistedWords: Set<String> = emptySet(),
  val pickCounts: Map<String, Int> = emptyMap(),
)
