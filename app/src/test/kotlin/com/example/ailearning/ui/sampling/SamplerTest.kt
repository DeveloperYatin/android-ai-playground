package com.example.ailearning.ui.sampling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SamplerTest {

  @Test
  fun probabilities_addUpToOne_acrossTemperatures() {
    val temperatures = listOf(0.1, 0.5, 1.0, 1.5, 2.0)

    temperatures.forEach { temperature ->
      val probabilities = Sampler.probabilities(Sampler.scores, temperature)
      assertEquals(Sampler.scores.size, probabilities.size)
      assertTrue(probabilities.values.all { it > 0.0 && it <= 1.0 })
      assertEquals(1.0, probabilities.values.sum(), 1e-6)
    }
  }

  @Test
  fun topKOne_alwaysPicksFlexible() {
    val temperatures = listOf(0.1, 1.0, 2.0)
    val topPValues = listOf(0.1, 0.5, 1.0)

    for (temperature in temperatures) {
      val probabilities = Sampler.probabilities(Sampler.scores, temperature)
      for (topP in topPValues) {
        val shortlisted = Sampler.shortlist(probabilities, topK = 1, topP = topP)
        assertEquals(setOf("flexible"), shortlisted.keys)

        repeat(20) {
          assertEquals("flexible", Sampler.pick(shortlisted))
        }
      }
    }
  }
}
