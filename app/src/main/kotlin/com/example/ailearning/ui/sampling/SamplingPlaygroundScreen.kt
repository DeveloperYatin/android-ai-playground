package com.example.ailearning.ui.sampling

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ailearning.ui.theme.AILearningTheme
import java.util.Locale

@Composable
fun SamplingPlaygroundScreen(
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SamplingViewModel = viewModel { SamplingViewModel() },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  SamplingPlaygroundContent(
    uiState = uiState,
    onTemperatureChange = viewModel::onTemperatureChange,
    onTopKChange = viewModel::onTopKChange,
    onTopPChange = viewModel::onTopPChange,
    onPickTwentyClick = viewModel::pickTwentyWords,
    onBackClick = onBackClick,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SamplingPlaygroundContent(
  uiState: SamplingUiState,
  onTemperatureChange: (Float) -> Unit,
  onTopKChange: (Float) -> Unit,
  onTopPChange: (Float) -> Unit,
  onPickTwentyClick: () -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier,
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text("Sampling playground") },
        navigationIcon = {
          TextButton(onClick = onBackClick) {
            Text(
              text = "Back",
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
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Next-word prompt",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "The best thing about Android is that it's ___",
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }

      ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SliderControl(
            label = "Temperature",
            valueText = String.format(Locale.US, "%.1f", uiState.temperature),
            value = uiState.temperature.toFloat(),
            valueRange = 0.1f..2.0f,
            steps = 18,
            onValueChange = onTemperatureChange,
          )
          SliderControl(
            label = "Top-K",
            valueText = uiState.topK.toString(),
            value = uiState.topK.toFloat(),
            valueRange = 1f..6f,
            steps = 4,
            onValueChange = onTopKChange,
          )
          SliderControl(
            label = "Top-P",
            valueText = String.format(Locale.US, "%.1f", uiState.topP),
            value = uiState.topP.toFloat(),
            valueRange = 0.1f..1.0f,
            steps = 8,
            onValueChange = onTopPChange,
          )
        }
      }

      ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Word probabilities",
            style = MaterialTheme.typography.titleMedium,
          )
          uiState.probabilities.forEach { (word, probability) ->
            val isKept = word in uiState.shortlistedWords
            WordProbabilityRow(
              word = word,
              probability = probability,
              isKept = isKept,
            )
          }
        }
      }

      Button(
        onClick = onPickTwentyClick,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Pick 20 words")
      }

      if (uiState.pickCounts.isNotEmpty()) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Picked in 20 runs",
              style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              uiState.probabilities.keys.forEach { word ->
                val count = uiState.pickCounts[word]
                if (count != null && count > 0) {
                  Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  ) {
                    Text(
                      text = "$word: $count",
                      style = MaterialTheme.typography.labelLarge,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SliderControl(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  steps: Int,
  onValueChange: (Float) -> Unit,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      steps = steps,
    )
  }
}

@Composable
private fun WordProbabilityRow(
  word: String,
  probability: Double,
  isKept: Boolean,
) {
  val textColor =
    if (isKept) {
      MaterialTheme.colorScheme.onSurface
    } else {
      MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
  val barColor =
    if (isKept) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    }
  val trackColor =
    if (isKept) {
      MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
      MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
    }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = word,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (isKept) FontWeight.SemiBold else FontWeight.Normal,
      color = textColor,
      modifier = Modifier.width(104.dp),
    )
    Box(
      modifier =
        Modifier.weight(1f)
          .height(14.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(trackColor),
    ) {
      Box(
        modifier =
          Modifier.fillMaxHeight()
            .fillMaxWidth(fraction = probability.toFloat().coerceIn(0f, 1f))
            .clip(RoundedCornerShape(7.dp))
            .background(barColor),
      )
    }
    Text(
      text = String.format(Locale.US, "%.1f%%", probability * 100.0),
      style = MaterialTheme.typography.labelMedium,
      color = textColor,
      textAlign = TextAlign.End,
      modifier = Modifier.width(52.dp),
    )
  }
}

@Preview(
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SamplingPlaygroundPreview() {
  val probabilities = Sampler.probabilities(Sampler.scores, temperature = 1.0)
  val shortlisted = Sampler.shortlist(probabilities, topK = 3, topP = 0.9).keys
  AILearningTheme {
    SamplingPlaygroundContent(
      uiState =
        SamplingUiState(
          temperature = 1.0,
          topK = 3,
          topP = 0.9,
          probabilities = probabilities,
          shortlistedWords = shortlisted,
          pickCounts = mapOf("flexible" to 11, "open" to 6, "customizable" to 3),
        ),
      onTemperatureChange = {},
      onTopKChange = {},
      onTopPChange = {},
      onPickTwentyClick = {},
      onBackClick = {},
    )
  }
}
