package io.github.cluno1.sonorus.util

import androidx.compose.ui.text.style.TextAlign
import io.github.cluno1.sonorus.shared.presentation.components.lyrics.VocalPart
import io.github.cluno1.sonorus.shared.presentation.components.lyrics.VocalTimeline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricArrangementTest {
    @Test
    fun shiftedTranslationsUseSourceOrderEvenWithCreditsAndShortLines() {
        val lyrics = """
            [ti:Example]
            [00:00.00]Example
            [00:00.00]Lyrics by: Writer
            [00:00.00]First night
            [00:05.00]第一夜
            [00:05.00]Second night
            [00:08.00]第二夜
            [00:08.00]Third night
            [00:08.00]第三夜
            [00:08.00]Fourth night
            [00:12.00]第四夜
            [00:12.00]Last night
            [00:19.00]最后一夜
        """.trimIndent()
        val lines = LyricsParser.parseLyrics(lyrics).filter { it.translation != null }
        assertEquals(listOf(0L, 5000L, 8000L, 8000L, 12000L), lines.map { it.timestamp })
        assertEquals("First night", lines.first().text)
        assertEquals(listOf("第一夜", "第二夜", "第三夜", "第四夜", "最后一夜"), lines.map { it.translation })
        assertTrue(lines.all { it.romanization == null })
        assertEquals(lines.map { it.translation },
            LyricsParser.parseEnhancedLRC(lyrics).mapNotNull { it.translation })
    }

    @Test
    fun keepChineseFirstAndDoNotShiftIsolatedBilingualLines() {
        val lines = LyricsParser.parseLyrics("""
            [00:01.00]晚安
            [00:01.00]Good night
            [00:03.00]One
            [00:05.00]二
            [00:07.00]Three
        """.trimIndent())
        assertEquals(4, lines.size)
        assertEquals("晚安", lines.first().text)
        assertEquals("Good night", lines.first().translation)
        assertNull(lines.first().romanization)
        assertNull(lines[1].translation)
    }

    @Test
    fun twoVoicesCanSingTheSameWordsWithSeparateTranslations() {
        val lyrics = """
            [00:01.00][v1]Stay
            [00:01.00](留下)
            [00:01.00]<v2>Stay
            [00:01.00]别走
            [00:02.00]和声：Echo
            [00:04.00]合唱：Together
            [00:04.00](一起)
        """.trimIndent()
        val lines = LyricsParser.parseLyrics(lyrics)
        assertEquals(listOf("v1", "v2", null, "v3"), lines.map { it.voiceTag })
        assertEquals(listOf("留下", "别走", null, "一起"), lines.map { it.translation })
        assertTrue(lines[2].background)
        assertEquals("Echo", lines[2].text)
        val words = RhythmLyricsParser.parseEnhancedLRCtoWordByWord(lyrics)
        val json = RhythmLyricsParser.toWordByWordJson(words)
        val parsed = RhythmLyricsParser.parseWordByWordLyrics(json)
        assertEquals(lines.map { it.voiceTag }, parsed.map { it.voiceTag })
        assertEquals(lines.map { it.translation }, parsed.map { it.translation })
        assertTrue(parsed[2].background)
    }

    @Test
    fun wordTimingAndReadingStayOnTheirOwnVoice() {
        val lrc = """
            [00:02.00]男：<00:02.00>Hello <00:02.50>there
            [00:02.00](你好)
            [00:02.00]女：<00:02.00>晚<00:02.30>安
            [00:02.00][wǎn ān]
            [00:02.00](Good night)
        """.trimIndent()
        val lines = RhythmLyricsParser.parseEnhancedLRCtoWordByWord(lrc)
        assertEquals(listOf("v1", "v2"), lines.map { it.voiceTag })
        assertEquals(2500L, lines[0].words.last().timestamp)
        assertEquals("wǎn ān", lines[1].romanization)
        assertEquals("Good night", lines[1].translation)
    }

    @Test
    fun simultaneousVoicesAndDelayedHarmonyShareOneScrollTarget() {
        val timeline = VocalTimeline(listOf(
            VocalPart(1000, 3000, "v1", false),
            VocalPart(1000, 2500, "v2", false),
            VocalPart(1800, 4500, null, true),
            VocalPart(4000, 6000, "v3", false)
        ))
        assertEquals(0, timeline.current(2000))
        assertTrue(timeline.active(0, 0, 2000))
        assertTrue(timeline.active(1, 0, 2000))
        assertFalse(timeline.active(2, 0, 1600))
        assertFalse(timeline.active(1, 0, 2800))
        assertEquals(3, timeline.current(4100))
        assertTrue(timeline.active(2, 3, 4100))
        assertEquals(TextAlign.Start, timeline.alignment(0, true, TextAlign.Center))
        assertEquals(TextAlign.End, timeline.alignment(2, true, TextAlign.Center))
        assertEquals(TextAlign.Center, timeline.alignment(3, true, TextAlign.End))
        assertEquals(TextAlign.Center, timeline.alignment(1, false, TextAlign.Center))
    }
}
