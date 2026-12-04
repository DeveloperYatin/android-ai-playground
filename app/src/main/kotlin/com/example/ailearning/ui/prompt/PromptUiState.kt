package com.example.ailearning.ui.prompt

data class PromptUiState(
  val prompt: String = "",
  val isLoading: Boolean = false,
  val reply: String? = null,
  val tokenCount: Int? = null,
  val ttftMs: Long? = null,
  val totalTimeSeconds: Double? = null,
  val errorMessage: String? = null,
)
