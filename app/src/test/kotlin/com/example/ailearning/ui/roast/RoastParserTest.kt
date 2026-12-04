package com.example.ailearning.ui.roast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RoastParserTest {

  @Test
  fun parse_singleLineFields_returnsParsedRoast() {
    val reply =
      """
      Roast: Three !! in one line. That's not null safety, that's a trust exercise.
      Fix: val name = user?.profile?.name ?: "Guest"
      Score: 2/10
      """.trimIndent()

    val parsed = RoastParser.parse(reply)

    assertNotNull(parsed)
    assertEquals(
      "Three !! in one line. That's not null safety, that's a trust exercise.",
      parsed!!.roast,
    )
    assertEquals("""val name = user?.profile?.name ?: "Guest"""", parsed.fix)
    assertEquals(2, parsed.score)
  }

  @Test
  fun parse_multiLineFixWithCodeFences_preservesLinesAndStripsFences() {
    val reply =
      """
      Roast: Blocking the main thread like it's 2012.
      Fix:
      ```kotlin
      viewModelScope.launch(Dispatchers.IO) {
          val users = api.fetchUsers()
          _state.value = users
      }
      ```
      Score: 6/10
      """.trimIndent()

    val parsed = RoastParser.parse(reply)

    assertNotNull(parsed)
    assertEquals("Blocking the main thread like it's 2012.", parsed!!.roast)
    assertEquals(
      """
      viewModelScope.launch(Dispatchers.IO) {
          val users = api.fetchUsers()
          _state.value = users
      }
      """.trimIndent(),
      parsed.fix,
    )
    assertEquals(6, parsed.score)
  }

  @Test
  fun parse_missingLabel_returnsNullInsteadOfCrashing() {
    val missingScore =
      """
      Roast: Looks fine, I guess.
      Fix: val x = 1
      """.trimIndent()
    val plainProse = "This code checks if the list is empty before iterating."

    assertNull(RoastParser.parse(missingScore))
    assertNull(RoastParser.parse(plainProse))
  }
}
