package com.ramitsuri.notificationjournal.core.spellcheck

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange

internal data class MisspelledWordMatch(
    val word: String,
    val range: IntRange,
)

internal fun buildMisspelledWordsRegex(incorrectWords: Set<String>): Regex? {
    if (incorrectWords.isEmpty()) {
        return null
    }
    val pattern =
        incorrectWords
            .sortedByDescending { it.length }
            .joinToString(separator = "|", prefix = "(?<!\\w)(", postfix = ")(?!\\w)") {
                Regex.escape(it)
            }
    return Regex(pattern)
}

internal fun findMisspelledWordMatches(
    text: CharSequence,
    regex: Regex?,
): List<MisspelledWordMatch> {
    if (text.isEmpty() || regex == null) {
        return emptyList()
    }
    return regex
        .findAll(text)
        .map { MisspelledWordMatch(word = it.value, range = it.range) }
        .toList()
}

internal fun findMisspelledWordMatches(
    text: CharSequence,
    incorrectWords: Set<String>,
): List<MisspelledWordMatch> = findMisspelledWordMatches(text, buildMisspelledWordsRegex(incorrectWords))

internal fun findActiveMisspelledWord(
    matches: List<MisspelledWordMatch>,
    selection: TextRange,
): MisspelledWordMatch? =
    matches.firstOrNull { match ->
        selection.min >= match.range.first && selection.max <= match.range.last + 1
    }

internal fun findTappedMisspelledWord(
    textLayoutResult: TextLayoutResult,
    matches: List<MisspelledWordMatch>,
    position: Offset,
    horizontalSlopPx: Float,
): MisspelledWordMatch? {
    if (matches.isEmpty() || textLayoutResult.lineCount == 0) {
        return null
    }
    val line = textLayoutResult.getLineForVerticalPosition(position.y)
    if (position.y < textLayoutResult.getLineTop(line) ||
        position.y > textLayoutResult.getLineBottom(line)
    ) {
        return null
    }
    if (position.x < textLayoutResult.getLineLeft(line) - horizontalSlopPx ||
        position.x > textLayoutResult.getLineRight(line) + horizontalSlopPx
    ) {
        return null
    }
    val offset = textLayoutResult.getOffsetForPosition(position)
    return findActiveMisspelledWord(matches, TextRange(offset))
}

internal fun TextFieldState.replaceMisspelledWord(
    word: String,
    correction: String,
) {
    val regex = Regex("(?<!\\w)${Regex.escape(word)}(?!\\w)")
    var startIndex = 0
    while (startIndex <= text.length) {
        val match = regex.find(text, startIndex) ?: break
        edit {
            replace(match.range.first, match.range.last + 1, correction)
        }
        startIndex = match.range.first + correction.length
    }
}
