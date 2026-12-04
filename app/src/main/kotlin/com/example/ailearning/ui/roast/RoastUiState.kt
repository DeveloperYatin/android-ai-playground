package com.example.ailearning.ui.roast

data class RoastUiState(
  val code: String = "",
  val roastedCode: String = "",
  val selectedStyle: Style = Style.EXAMPLES,
  val isLoading: Boolean = false,
  val reply: String? = null,
  val parsedRoast: ParsedRoast? = null,
  val errorMessage: String? = null,
)
