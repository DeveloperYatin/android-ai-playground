package com.example.ailearning.ui.roast

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ailearning.ui.theme.AILearningTheme
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RoastScreen(
  onBackClick: () -> Unit = {},
  modifier: Modifier = Modifier,
  viewModel: RoastViewModel = viewModel { RoastViewModel() },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val cardGraphicsLayer = rememberGraphicsLayer()
  var isSharing by remember { mutableStateOf(false) }

  RoastScreenContent(
    uiState = uiState,
    cardGraphicsLayer = cardGraphicsLayer,
    isSharing = isSharing,
    onCodeChange = viewModel::onCodeChange,
    onStyleSelected = viewModel::onStyleSelected,
    onRoastClick = viewModel::roastCode,
    onShareClick = {
      if (!isSharing) {
        coroutineScope.launch {
          isSharing = true
          try {
            shareRoastCard(context, cardGraphicsLayer)
          } catch (e: Exception) {
            viewModel.onShareError(e.localizedMessage ?: "Failed to share roast card.")
          } finally {
            isSharing = false
          }
        }
      }
    },
    onBackClick = onBackClick,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RoastScreenContent(
  uiState: RoastUiState,
  cardGraphicsLayer: GraphicsLayer,
  isSharing: Boolean,
  onCodeChange: (String) -> Unit,
  onStyleSelected: (Style) -> Unit,
  onRoastClick: () -> Unit,
  onShareClick: () -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier,
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text("Roast My Code") },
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
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      OutlinedTextField(
        value = uiState.code,
        onValueChange = onCodeChange,
        label = { Text("Kotlin code") },
        placeholder = { Text("val name = user!!.profile!!.name!!") },
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        enabled = !uiState.isLoading,
        minLines = 5,
        maxLines = 10,
        modifier = Modifier.fillMaxWidth(),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StyleFilterChip(
          label = "Plain",
          selected = uiState.selectedStyle == Style.PLAIN,
          enabled = !uiState.isLoading,
          onClick = { onStyleSelected(Style.PLAIN) },
        )
        StyleFilterChip(
          label = "Persona",
          selected = uiState.selectedStyle == Style.PERSONA,
          enabled = !uiState.isLoading,
          onClick = { onStyleSelected(Style.PERSONA) },
        )
        StyleFilterChip(
          label = "Persona + examples",
          selected = uiState.selectedStyle == Style.EXAMPLES,
          enabled = !uiState.isLoading,
          onClick = { onStyleSelected(Style.EXAMPLES) },
        )
      }

      Button(
        onClick = onRoastClick,
        enabled = uiState.code.isNotBlank() && !uiState.isLoading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
      ) {
        if (uiState.isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Text(
            text = "Roast me",
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }

      if (uiState.errorMessage != null) {
        Text(
          text = uiState.errorMessage,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium,
        )
      }

      if (uiState.isLoading && uiState.reply == null) {
        Box(
          modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Reviewing your pull request...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val reply = uiState.reply
      if (reply != null) {
        RoastCard(
          code = uiState.roastedCode.ifBlank { uiState.code },
          reply = reply,
          parsedRoast = uiState.parsedRoast,
          modifier =
            Modifier.fillMaxWidth().drawWithContent {
              cardGraphicsLayer.record { this@drawWithContent.drawContent() }
              drawLayer(cardGraphicsLayer)
            },
        )

        if (!uiState.isLoading && reply.isNotBlank()) {
          OutlinedButton(
            onClick = onShareClick,
            enabled = !isSharing,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
          ) {
            Text(if (isSharing) "Preparing image..." else "Share")
          }
        }
      }
    }
  }
}

@Composable
private fun StyleFilterChip(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    enabled = enabled,
    label = { Text(label) },
  )
}

@Composable
internal fun RoastCard(
  code: String,
  reply: String,
  parsedRoast: ParsedRoast?,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = RoastCardBackground,
    border = BorderStroke(1.dp, RoastCardBorder),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = RoastCodeSurface,
        border = BorderStroke(1.dp, RoastCardBorder),
      ) {
        Text(
          text = code,
          style =
            MaterialTheme.typography.bodySmall.copy(
              fontFamily = FontFamily.Monospace,
              lineHeight = 18.sp,
            ),
          color = RoastCodeText,
          maxLines = 6,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(12.dp),
        )
      }

      if (parsedRoast != null) {
        Text(
          text = parsedRoast.roast,
          style =
            MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.Bold,
              lineHeight = 28.sp,
            ),
          color = RoastPrimaryText,
        )

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          color = RoastFixSurface,
          border = BorderStroke(1.dp, RoastCardBorder),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "FIX",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = RoastMutedText,
            )
            Text(
              text = parsedRoast.fix,
              style =
                MaterialTheme.typography.bodySmall.copy(
                  fontFamily = FontFamily.Monospace,
                  lineHeight = 18.sp,
                ),
              color = RoastFixText,
            )
          }
        }

        AnimatedRoastScore(score = parsedRoast.score)
      } else {
        Text(
          text = reply,
          style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
          color = RoastPrimaryText,
        )
      }

      HorizontalDivider(color = RoastCardBorder)

      Text(
        text = "Roasted by my own AI app · #31DaysOfAndroidAI",
        style = MaterialTheme.typography.labelSmall,
        color = RoastMutedText,
      )
    }
  }
}

@Composable
private fun AnimatedRoastScore(
  score: Int,
  modifier: Modifier = Modifier,
) {
  val isInspectionMode = LocalInspectionMode.current
  var displayedScore by remember(score) { mutableIntStateOf(if (isInspectionMode) score else 0) }

  LaunchedEffect(score) {
    if (!isInspectionMode) {
      val animatable = Animatable(0f)
      animatable.animateTo(
        targetValue = score.toFloat(),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
      ) {
        displayedScore = value.roundToInt().coerceIn(0, 10)
      }
    }
  }

  val scoreColor = scoreColorFor(score)

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.Bottom,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = displayedScore.toString(),
      fontSize = 56.sp,
      lineHeight = 56.sp,
      fontWeight = FontWeight.ExtraBold,
      color = scoreColor,
    )
    Text(
      text = "/10",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
      color = RoastMutedText,
      modifier = Modifier.padding(bottom = 8.dp),
    )
  }
}

internal fun scoreColorFor(score: Int): Color =
  when {
    score <= 4 -> RoastScoreRed
    score <= 7 -> RoastScoreAmber
    else -> RoastScoreGreen
  }

private suspend fun shareRoastCard(
  context: Context,
  graphicsLayer: GraphicsLayer,
) {
  val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
  val imageUri =
    withContext(Dispatchers.IO) {
      val cacheFolder = File(context.cacheDir, "roasts").apply { mkdirs() }
      val imageFile = File(cacheFolder, "roast_card_${System.currentTimeMillis()}.png")
      FileOutputStream(imageFile).use { output ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
      }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
    }

  val shareIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, imageUri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  context.startActivity(Intent.createChooser(shareIntent, "Share Roast Card"))
}

private val RoastCardBackground = Color(0xFF111520)
private val RoastCardBorder = Color(0xFF262D3F)
private val RoastCodeSurface = Color(0xFF1A2030)
private val RoastFixSurface = Color(0xFF0A0D14)
private val RoastPrimaryText = Color(0xFFF8FAFC)
private val RoastCodeText = Color(0xFFCBD5E1)
private val RoastFixText = Color(0xFF7DD3FC)
private val RoastMutedText = Color(0xFF94A3B8)
private val RoastScoreRed = Color(0xFFEF5350)
private val RoastScoreAmber = Color(0xFFFFB300)
private val RoastScoreGreen = Color(0xFF66BB6A)

@Preview(
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RoastScreenPreview() {
  AILearningTheme {
    RoastScreenContent(
      uiState =
        RoastUiState(
          code = "val name = user!!.profile!!.name!!",
          roastedCode = "val name = user!!.profile!!.name!!",
          selectedStyle = Style.EXAMPLES,
          reply =
            """
            Roast: Three !! in one line. That's not null safety, that's a trust exercise.
            Fix: val name = user?.profile?.name ?: "Guest"
            Score: 2/10
            """.trimIndent(),
          parsedRoast =
            ParsedRoast(
              roast = "Three !! in one line. That's not null safety, that's a trust exercise.",
              fix = """val name = user?.profile?.name ?: "Guest"""",
              score = 2,
            ),
        ),
      cardGraphicsLayer = rememberGraphicsLayer(),
      isSharing = false,
      onCodeChange = {},
      onStyleSelected = {},
      onRoastClick = {},
      onShareClick = {},
      onBackClick = {},
    )
  }
}

@Preview(
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RoastScreenPlainReplyPreview() {
  AILearningTheme {
    RoastScreenContent(
      uiState =
        RoastUiState(
          code = "GlobalScope.launch { loadUsers() }",
          roastedCode = "GlobalScope.launch { loadUsers() }",
          selectedStyle = Style.PLAIN,
          reply = "Using GlobalScope can leak coroutines because it isn't tied to any lifecycle.",
          parsedRoast = null,
        ),
      cardGraphicsLayer = rememberGraphicsLayer(),
      isSharing = false,
      onCodeChange = {},
      onStyleSelected = {},
      onRoastClick = {},
      onShareClick = {},
      onBackClick = {},
    )
  }
}
