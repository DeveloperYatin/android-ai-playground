package com.example.ailearning

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.ailearning.ui.prompt.PromptScreen
import com.example.ailearning.ui.roast.RoastScreen
import com.example.ailearning.ui.sampling.SamplingPlaygroundScreen

@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(Main)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<Main> {
          PromptScreen(
            onOpenSamplingPlayground = {
              if (backStack.lastOrNull() != SamplingPlayground) {
                backStack.add(SamplingPlayground)
              }
            },
            onOpenRoast = {
              if (backStack.lastOrNull() != Roast) {
                backStack.add(Roast)
              }
            },
          )
        }
        entry<SamplingPlayground> {
          SamplingPlaygroundScreen(onBackClick = { backStack.removeLastOrNull() })
        }
        entry<Roast> {
          RoastScreen(onBackClick = { backStack.removeLastOrNull() })
        }
      },
  )
}
