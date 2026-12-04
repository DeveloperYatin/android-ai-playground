package com.example.ailearning.ui.roast

data class ParsedRoast(
  val roast: String,
  val fix: String,
  val score: Int,
)

object RoastParser {

  private enum class Section {
    NONE,
    ROAST,
    FIX,
    SCORE,
  }

  private val scoreRegex = Regex("""(\d+)""")

  fun parse(reply: String): ParsedRoast? {
    var section = Section.NONE
    val roastLines = mutableListOf<String>()
    val fixLines = mutableListOf<String>()
    val scoreLines = mutableListOf<String>()

    for (line in reply.lines()) {
      val trimmed = line.trim()
      when {
        trimmed.startsWith("Roast:", ignoreCase = true) -> {
          section = Section.ROAST
          val content = trimmed.substringAfter(":").trim()
          if (content.isNotEmpty()) roastLines.add(content)
        }
        trimmed.startsWith("Fix:", ignoreCase = true) -> {
          section = Section.FIX
          val colonIndex = line.indexOf(':')
          val afterColon = line.substring(colonIndex + 1).removePrefix(" ")
          if (afterColon.isNotBlank()) fixLines.add(afterColon)
        }
        trimmed.startsWith("Score:", ignoreCase = true) -> {
          section = Section.SCORE
          val content = trimmed.substringAfter(":").trim()
          if (content.isNotEmpty()) scoreLines.add(content)
        }
        else -> {
          when (section) {
            Section.ROAST -> if (trimmed.isNotEmpty()) roastLines.add(trimmed)
            Section.FIX -> fixLines.add(line)
            Section.SCORE -> if (trimmed.isNotEmpty()) scoreLines.add(trimmed)
            Section.NONE -> Unit
          }
        }
      }
    }

    val roast = roastLines.joinToString(" ").trim()
    val fix = cleanCodeBlock(fixLines)
    val score =
      scoreRegex.find(scoreLines.joinToString(" "))
        ?.value
        ?.toIntOrNull()
        ?.coerceIn(0, 10)

    if (roast.isBlank() || fix.isBlank() || score == null) {
      return null
    }

    return ParsedRoast(
      roast = roast,
      fix = fix,
      score = score,
    )
  }

  private fun cleanCodeBlock(lines: List<String>): String {
    var start = 0
    var end = lines.size
    while (start < end && lines[start].isBlank()) start++
    while (end > start && lines[end - 1].isBlank()) end--

    val trimmedLines = lines.subList(start, end).toMutableList()
    if (trimmedLines.size >= 2 &&
      trimmedLines.first().trim().startsWith("```") &&
      trimmedLines.last().trim() == "```"
    ) {
      trimmedLines.removeAt(trimmedLines.lastIndex)
      trimmedLines.removeAt(0)
    }

    return trimmedLines.joinToString("\n").trimEnd()
  }
}
