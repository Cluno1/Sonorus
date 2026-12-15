/* SPDX-License-Identifier: GPL-3.0-or-later */
package io.github.cluno1.sonorus.shared.presentation.components.lyrics

import io.github.cluno1.sonorus.util.WordByWordWord

internal data class LyricWordSpan(val leadingSpace: Boolean, val range: IntRange)

private fun Int.isCjk(): Boolean = when (Character.UnicodeScript.of(this)) {
    Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA,
    Character.UnicodeScript.KATAKANA, Character.UnicodeScript.BOPOMOFO -> true
    else -> false
}

// Use the same UTF-16 offsets for rendering and TextLayoutResult.getBoundingBox.
internal fun lyricWordSpans(words: List<WordByWordWord>): List<LyricWordSpan> {
    var offset = 0
    var previous = ""
    return words.map { word ->
        val text = word.text
        val space = previous.isNotEmpty() && text.isNotEmpty() && !word.isPart &&
            !previous.last().isWhitespace() && !text.first().isWhitespace() &&
            previous.last() !in "([{（「『【《" && text.first() !in ",.!?:;)]}’'”、。，．！？：；）」』】》…" &&
            !(text.codePointAt(0).isCjk() &&
                (previous.codePointBefore(previous.length).isCjk() || previous.last() in "、。，．！？：；）」』】》…"))
        if (space) offset++
        val start = offset
        offset += text.length
        if (text.isNotEmpty()) previous = text
        LyricWordSpan(space, start until offset)
    }
}

internal fun lyricWordProgress(word: WordByWordWord, timeMs: Long): Float {
    if (word.endtime <= word.timestamp) return 1f
    return ((timeMs - word.timestamp).toFloat() / (word.endtime - word.timestamp)).coerceIn(0f, 1f)
}
