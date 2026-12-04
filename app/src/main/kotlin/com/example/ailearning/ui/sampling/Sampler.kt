package com.example.ailearning.ui.sampling

import kotlin.math.exp
import kotlin.random.Random

object Sampler {
  val scores: Map<String, Double> =
    linkedMapOf(
      "flexible" to 3.2,
      "open" to 2.5,
      "customizable" to 2.1,
      "powerful" to 1.6,
      "versatile" to 1.1,
      "fast" to 0.5,
    )

  fun probabilities(
    scores: Map<String, Double>,
    temperature: Double,
  ): Map<String, Double> {
    if (scores.isEmpty()) return emptyMap()
    val safeTemp = temperature.coerceAtLeast(1e-6)
    val sorted = scores.entries.sortedByDescending { it.value }
    val scaled = sorted.map { (word, score) -> word to (score / safeTemp) }
    val maxScaled = scaled.maxOf { it.second }
    val exps = scaled.map { (word, value) -> word to exp(value - maxScaled) }
    val total = exps.sumOf { it.second }
    return linkedMapOf<String, Double>().apply {
      for ((word, value) in exps) {
        put(word, value / total)
      }
    }
  }

  fun shortlist(
    words: Map<String, Double>,
    topK: Int,
    topP: Double,
  ): Map<String, Double> {
    if (words.isEmpty()) return emptyMap()
    val topKEntries = words.entries.sortedByDescending { it.value }.take(topK.coerceAtLeast(1))
    val kept = linkedMapOf<String, Double>()
    var cumulative = 0.0
    for ((word, probability) in topKEntries) {
      kept[word] = probability
      cumulative += probability
      if (cumulative >= topP) break
    }
    return kept
  }

  fun pick(
    words: Map<String, Double>,
    random: Random = Random.Default,
  ): String {
    require(words.isNotEmpty()) { "Cannot pick from an empty map of words." }
    val total = words.values.sum()
    var threshold = random.nextDouble() * total
    for ((word, weight) in words) {
      threshold -= weight
      if (threshold <= 0.0) return word
    }
    return words.keys.last()
  }
}
