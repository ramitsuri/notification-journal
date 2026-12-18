package com.ramitsuri.notificationjournal.core.spellcheck

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpellCheckMatchesTest {
    @Test
    fun `findMisspelledWordMatches ignores substrings inside valid words`() {
        val matches =
            findMisspelledWordMatches(
                text = "A simple simpl test, and simpl!",
                incorrectWords = setOf("simpl"),
            )

        assertEquals(
            listOf(
                MisspelledWordMatch(word = "simpl", range = 9..13),
                MisspelledWordMatch(word = "simpl", range = 25..29),
            ),
            matches,
        )
    }

    @Test
    fun `findMisspelledWordMatches handles apostrophes and newlines`() {
        val matches =
            findMisspelledWordMatches(
                text = "I dontt\nknwo why",
                incorrectWords = setOf("dontt", "knwo"),
            )

        assertEquals(
            listOf(
                MisspelledWordMatch(word = "dontt", range = 2..6),
                MisspelledWordMatch(word = "knwo", range = 8..11),
            ),
            matches,
        )
    }

    @Test
    fun `findActiveMisspelledWord matches cursor inside or at boundaries of word`() {
        val matches =
            findMisspelledWordMatches(
                text = "Hello wrold test",
                incorrectWords = setOf("wrold"),
            )

        assertNull(findActiveMisspelledWord(matches, TextRange(5)))
        assertEquals("wrold", findActiveMisspelledWord(matches, TextRange(6))?.word)
        assertEquals("wrold", findActiveMisspelledWord(matches, TextRange(8))?.word)
        assertEquals("wrold", findActiveMisspelledWord(matches, TextRange(11))?.word)
        assertNull(findActiveMisspelledWord(matches, TextRange(12)))
    }

    @Test
    fun `findActiveMisspelledWord matches single-word selection and ignores multi-word selection`() {
        val matches =
            findMisspelledWordMatches(
                text = "Hello wrold test",
                incorrectWords = setOf("wrold"),
            )

        assertEquals("wrold", findActiveMisspelledWord(matches, TextRange(6, 11))?.word)
        assertEquals("wrold", findActiveMisspelledWord(matches, TextRange(11, 6))?.word)
        assertNull(findActiveMisspelledWord(matches, TextRange(6, 12)))
    }

    @Test
    fun `replaceMisspelledWord replaces whole words without corrupting substrings or looping`() {
        val state = TextFieldState("time is im and im")
        state.replaceMisspelledWord(word = "im", correction = "in")
        assertEquals("time is in and in", state.text.toString())

        val loopSafeState = TextFieldState("teh cat")
        loopSafeState.replaceMisspelledWord(word = "teh", correction = "tehteh")
        assertEquals("tehteh cat", loopSafeState.text.toString())
    }
}
