/* SPDX-License-Identifier: GPL-3.0-or-later */
package io.github.cluno1.sonorus.shared.presentation.components.lyrics

import io.github.cluno1.sonorus.util.WordByWordWord
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricDisplayTest {
    private fun word(text: String, part: Boolean = false) = WordByWordWord(text, part, 1000, 1400)

    private fun render(vararg words: WordByWordWord): String = buildString {
        lyricWordSpans(words.toList()).forEachIndexed { i, span ->
            if (span.leadingSpace) append(' ')
            append(words[i].text)
            assertEquals(words[i].text, toString().substring(span.range))
        }
    }

    @Test fun chineseWordsAndPunctuationUseContiguousSpans() {
        assertEquals("你好，世界！", render(word("你"), word("好"), word("，"), word("世"), word("界"), word("！")))
        assertEquals("《你好》", render(word("《"), word("你"), word("好"), word("》")))
    }

    @Test fun preserveEnglishSyllablesWhitespaceAndUtf16Offsets() {
        assertEquals("Hello world!", render(word("Hel"), word("lo", true), word("world"), word("!")))
        assertEquals("A  B 🎵", render(word("A  "), word("B"), word("🎵")))
        assertEquals("Hello 世界", render(word("Hello"), word("世"), word(""), word("界")))
    }

    @Test fun sweepFollowsPlaybackIncludingPausesAndBackwardSeeks() {
        val w = word("音")
        assertEquals(0f, lyricWordProgress(w, 900), 0f)
        assertEquals(0.75f, lyricWordProgress(w, 1300), 0f)
        assertEquals(0.75f, lyricWordProgress(w, 1300), 0f)
        assertEquals(0.25f, lyricWordProgress(w, 1100), 0f)
        assertEquals(1f, lyricWordProgress(w, 1500), 0f)
        assertEquals(1f, lyricWordProgress(w.copy(endtime = 1000), 1000), 0f)
    }
}
