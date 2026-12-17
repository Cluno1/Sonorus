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

    @Test
    fun skipLocalizedTitleAndKeepAdLibsWithoutBreakingLaterPairs() {
        val lrc = """
            [ti:Example]
            [00:00.00]Example (例子) - Singer
            [00:03.00]Lyrics by：Writer
            [00:04.00]Night falls
            [00:06.00]夜幕降临
            [00:06.00]Oh oh
            [00:07.00]Yeah
            [00:07.00]The river
            [00:09.00]小河
            [00:09.00]A light
            [00:09.00]灯火
            [00:09.00]One boat
            [00:11.00]一艘船
            [00:11.00]The end
            [00:15.00]结束
        """.trimIndent()
        val lines = LyricsParser.parseLyrics(lrc)
        assertEquals(listOf("夜幕降临", "小河", "灯火", "一艘船", "结束"), lines.mapNotNull { it.translation })
        assertEquals(listOf("Oh oh", "Yeah"), lines.filter { it.timestamp >= 4000 && it.translation == null }.map { it.text })
        assertEquals(11000L, lines.last().timestamp)
        assertEquals(lines.map { it.translation }, LyricsParser.parseEnhancedLRC(lrc).map { it.translation })
    }

    @Test
    fun chineseOriginalWithSameTimeEnglishIsNotShiftedByOne() {
        val rows = (1..7).flatMap { i ->
            listOf("[00:0$i.00]中文$i", "[00:0$i.00]Line $i")
        }
        val lines = LyricsParser.parseLyrics(rows.joinToString("\n"))
        assertEquals(7, lines.size)
        lines.forEachIndexed { index, line ->
            val number = index + 1
            assertEquals("中文$number", line.text)
            assertEquals("Line $number", line.translation)
        }
    }

    @Test
    fun shiftedJapaneseAndKoreanLyricsArePairedWithOriginalTimestamps() {
        val jaLrc = """
            [00:00.00]老人と海 - ヨルシカ (Yorushika)
            [00:02.00]词：n-buna
            [00:14.00]靴紐が解けてる
            [00:18.00]鞋带松了
            [00:18.00]木漏れ日は足を舐む
            [00:22.00]斑驳日光亲吻着脚面
            [00:22.00]息を吸う音だけ聞こえてる
            [00:29.00]耳边只有呼吸声浅浅
            [00:29.00]貴方は今立ち上がる
            [00:32.00]你站起身来
        """.trimIndent()
        val jaLines = LyricsParser.parseLyrics(jaLrc).filter { it.timestamp >= 14_000L }
        assertEquals(listOf(14_000L, 18_000L, 22_000L, 29_000L), jaLines.map { it.timestamp })
        assertEquals(listOf("鞋带松了", "斑驳日光亲吻着脚面", "耳边只有呼吸声浅浅", "你站起身来"), jaLines.map { it.translation })
        assertTrue(jaLines.all { it.romanization == null })

        val koLrc = """
            [00:10.00]오늘 밤
            [00:14.00]今夜
            [00:14.00]별빛 아래
            [00:18.00]星光之下
            [00:18.00]우리 둘이
            [00:22.00]我们两人
            [00:22.00]춤을 추네
            [00:26.00]翩翩起舞
        """.trimIndent()
        val koLines = LyricsParser.parseLyrics(koLrc)
        assertEquals(listOf(10_000L, 14_000L, 18_000L, 22_000L), koLines.map { it.timestamp })
        assertEquals(listOf("今夜", "星光之下", "我们两人", "翩翩起舞"), koLines.map { it.translation })
    }
}
