package com.example.ailearning.ui.prompt

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ailearning.R
import com.example.ailearning.ui.theme.AILearningTheme
import java.util.Locale

@Composable
fun PromptScreen(
  modifier: Modifier = Modifier,
  onOpenSamplingPlayground: () -> Unit = {},
  onOpenRoast: () -> Unit = {},
  viewModel: PromptViewModel = viewModel { PromptViewModel() },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  PromptScreenContent(
    uiState = uiState,
    onPromptChange = viewModel::onPromptChange,
    onSendClick = viewModel::sendPrompt,
    onCancelClick = viewModel::cancelStreaming,
    onOpenSamplingPlayground = onOpenSamplingPlayground,
    onOpenRoast = onOpenRoast,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PromptScreenContent(
  uiState: PromptUiState,
  onPromptChange: (String) -> Unit,
  onSendClick: () -> Unit,
  onCancelClick: () -> Unit,
  onOpenSamplingPlayground: () -> Unit = {},
  onOpenRoast: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier,
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        actions = {
          TextButton(onClick = onOpenRoast) {
            Text(
              text = "Roast",
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          TextButton(onClick = onOpenSamplingPlayground) {
            Text(
              text = "Sampling",
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .imePadding()
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      OutlinedTextField(
        value = uiState.prompt,
        onValueChange = onPromptChange,
        label = { Text("Prompt") },
        placeholder = { Text("Ask Gemini anything...") },
        enabled = !uiState.isLoading,
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (uiState.isLoading) {
          OutlinedButton(onClick = onCancelClick) {
            Text("Cancel")
          }
        }
        Button(
          onClick = onSendClick,
          enabled = uiState.prompt.isNotBlank() && !uiState.isLoading,
        ) {
          Text("Send")
        }
      }

      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
      ) {
        when {
          uiState.isLoading && uiState.reply == null -> {
            Column(
              modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator()
              Text(
                text = "Counting tokens and waiting for Gemini...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          uiState.reply != null -> {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "Gemini's Reply",
                        style = MaterialTheme.typography.titleMedium,
                      )
                      if (uiState.isLoading) {
                        CircularProgressIndicator(
                          modifier = Modifier.size(16.dp),
                          strokeWidth = 2.dp,
                        )
                      }
                    }
                    if (uiState.tokenCount != null) {
                      Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                      ) {
                        Text(
                          text = "${uiState.tokenCount} tokens",
                          style = MaterialTheme.typography.labelMedium,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                      }
                    }
                  }
                  HorizontalDivider()
                  SelectionContainer {
                    Text(
                      text = uiState.reply,
                      style = MaterialTheme.typography.bodyLarge,
                    )
                  }
                  if (uiState.ttftMs != null || uiState.totalTimeSeconds != null) {
                    HorizontalDivider()
                    val ttftText = uiState.ttftMs?.let { "$it ms" } ?: "—"
                    val totalText =
                      uiState.totalTimeSeconds?.let {
                        String.format(Locale.US, "%.2f s", it)
                      } ?: "…"
                    Text(
                      text = "TTFT: $ttftText · Total: $totalText",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              if (uiState.errorMessage != null) {
                ErrorCard(errorMessage = uiState.errorMessage)
              }
            }
          }

          uiState.errorMessage != null -> {
            ErrorCard(errorMessage = uiState.errorMessage)
          }

          else -> {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Type a prompt and tap Send to see the token count and Gemini's reply.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ErrorCard(
  errorMessage: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
      ),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Error",
        style = MaterialTheme.typography.titleMedium,
      )
      SelectionContainer {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
    }
  }
}

@Preview(
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PromptScreenSuccessPreview() {
  AILearningTheme {
    PromptScreenContent(
      uiState =
        PromptUiState(
          prompt = "Explain Jetpack Compose in one sentence.",
          reply =
            "Jetpack Compose is Android's modern declarative UI toolkit that lets you build native interfaces with concise Kotlin functions.",
          tokenCount = 8,
          ttftMs = 342L,
          totalTimeSeconds = 1.28,
        ),
      onPromptChange = {},
      onSendClick = {},
      onCancelClick = {},
    )
  }
}

@Preview(
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PromptScreenLoadingPreview() {
  AILearningTheme {
    PromptScreenContent(
      uiState = PromptUiState(prompt = "Tell me a fun fact", isLoading = true),
      onPromptChange = {},
      onSendClick = {},
      onCancelClick = {},
    )
  }
}

@Preview(
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PromptScreenErrorPreview() {
  AILearningTheme {
    PromptScreenContent(
      uiState =
        PromptUiState(
          prompt = "Hello",
          errorMessage = "Default FirebaseApp is not initialized in this process.",
        ),
      onPromptChange = {},
      onSendClick = {},
      onCancelClick = {},
    )
  }
}
