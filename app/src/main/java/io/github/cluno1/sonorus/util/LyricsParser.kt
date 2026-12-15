/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.cluno1.sonorus.util

import android.util.Log
import com.google.gson.annotations.SerializedName
import java.util.regex.Pattern
import java.util.Locale
import io.github.cluno1.sonorus.shared.data.model.AppSettings

object LyricsParser {

    private const val MAX_PARSE_INPUT_CHARS = 250_000
    private const val MAX_PARSE_LINES = 6_000
    private const val MAX_LINE_LENGTH = 4_000
    private const val MAX_TIMESTAMPS_PER_LINE = 80
    private const val MAX_PARSED_LYRIC_LINES = 12_000

    // Enhanced regex pattern to support various LRC timestamp formats
    // Supports: [mm:ss.xx], [mm:ss:xx], [mm:ss.xxx], [mm:ss], and even [hh:mm:ss.xxx]
    private val timestampPattern = Pattern.compile("\\[\\s*(\\d{1,3})\\s*:\\s*(\\d{2})(?:\\s*[.:]?\\s*(\\d{0,3}))?\\s*\\]")
    
    // Metadata pattern includes:
    // - Standard LRC metadata: ar (artist), ti (title), al (album), by (creator), offset, re (editor), ve (version), length
    // - Voice/part tags: v1, v2, v3, etc. (used in duets/multi-voice songs to indicate different singers)
    // - Tool tags: editor, tool, version (lyrics editor/tool information)
    // Voice tags (v1:, v2:, etc.) are commonly used to label different singers in duets or harmonies
    private val metadataPattern = Pattern.compile("\\[(ar|ti|al|by|offset|re|ve|length|v\\d+|version|editor|tool):[^\\]]*\\]", Pattern.CASE_INSENSITIVE)
    
    // Enhanced LRC word-level timestamp pattern: <mm:ss.xx> or <mm:ss.xxx>
    private val wordTimestampPattern = Pattern.compile("<(\\d{1,3}):(\\d{2})(?:\\.(\\d{2,3}))?>")
    
    private val splitWordStopWords = setOf(
        "a", "an", "and", "as", "at", "be", "but", "by", "can", "could", "did",
        "do", "does", "for", "from", "had", "has", "have", "he", "her", "him",
        "i", "if", "in", "is", "it", "me", "my", "no", "not", "of", "on", "or",
        "our", "out", "she", "so", "the", "to", "up", "we", "with", "you", "your",
        "will", "would", "am", "are", "was", "were", "been", "being", "there", "here"
    )
    
    /**
     * Check if lyrics contain word-level timestamps (Enhanced LRC format)
     */
    fun hasWordTimestamps(lrcContent: String): Boolean {
        return wordTimestampPattern.matcher(lrcContent).find()
    }
    
    /**
     * Normalizes lyric text that has been split into fragments like "some thing" or "catch ing".
     * This keeps plain synced LRC lines readable when the source exported word fragments.
     */
    fun normalizeWordFlowText(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return trimmed

        val contractionNormalized = trimmed
            .replace(Regex("\\b([A-Za-z]+)\\s+(n['’]?t)\\b"), "$1$2")
            .replace(Regex("\\b([A-Za-z]+)\\s+(['’](?:re|ve|ll|d|m|s|t))\\b"), "$1$2")

        val tokens = contractionNormalized.split(Regex("\\s+"))
        if (tokens.size < 2) return contractionNormalized

        val normalizedTokens = mutableListOf<String>()
        var fragmentRun = mutableListOf<String>()

        fun flushFragmentRun() {
            if (fragmentRun.isEmpty()) return

            val cleanedRun = fragmentRun.map { it.trim() }.filter { it.isNotEmpty() }
            val shouldCollapse = shouldCollapseFragmentRun(cleanedRun, tokens.size)

            if (shouldCollapse) {
                normalizedTokens += cleanedRun.joinToString(separator = "")
            } else {
                normalizedTokens += cleanedRun
            }

            fragmentRun = mutableListOf()
        }

        tokens.forEach { token ->
            val trimmedToken = token.trim()
            if (trimmedToken.matches(Regex("[A-Za-z']+"))) {
                fragmentRun.add(trimmedToken)
            } else {
                flushFragmentRun()
                normalizedTokens.add(trimmedToken)
            }
        }

        flushFragmentRun()

        return normalizedTokens.joinToString(separator = " ")
            .replace(Regex("\\s+([,.;:!?])"), "$1")
            .replace(Regex("([,.;:!?])(\\S)"), "$1 $2")
    }

    private fun shouldCollapseFragmentRun(run: List<String>, totalTokenCount: Int): Boolean {
        if (run.size < 2) return false

        val normalizedRun = run.map { it.lowercase().trim('\'', '’') }.filter { it.isNotEmpty() }
        if (normalizedRun.size < 2) return false
        if (normalizedRun.any { it in splitWordStopWords }) return false

        val hasUppercase = run.any { token -> token.any { it.isUpperCase() } && token != "I" }
        if (hasUppercase) return false

        val hasShortToken = normalizedRun.any { it.length <= 4 }
        val totalLength = normalizedRun.sumOf { it.length }

        return (hasShortToken && totalTokenCount >= 6 && totalLength <= 18) ||
            (run.size >= 3 && totalLength <= 16)
    }
    
    fun hasNonLatinScript(text: String): Boolean {
        return text.any { c ->
            if (!c.isLetter()) return@any false
            val script = Character.UnicodeScript.of(c.code)
            script != Character.UnicodeScript.LATIN && script != Character.UnicodeScript.COMMON && script != Character.UnicodeScript.INHERITED
        }
    }

    fun isLatinBased(text: String): Boolean {
        val letters = text.filter { it.isLetter() }
        if (letters.isEmpty()) return false
        return letters.all { c ->
            val script = Character.UnicodeScript.of(c.code)
            script == Character.UnicodeScript.LATIN
        }
    }
    
    /** One line per vocal part, with its own optional translation and reading. */
    fun parseLyrics(lrcContent: String): List<LyricLine> {
        if (lrcContent.isBlank()) return emptyList()
        val trim = runCatching { AppSettings.getInstance(io.github.cluno1.sonorus.RhythmApplication.instance).trimLyrics.value }.getOrDefault(true)
        val autoWordSync = runCatching { AppSettings.getInstance(io.github.cluno1.sonorus.RhythmApplication.instance).translationAutoWord.value }.getOrDefault(false)
        val options = LrcUtils.LrcParserOptions(trim = trim, multiLine = true, errorText = null, autoWordSync = autoWordSync)
        val parsed = LrcUtils.parseLyrics(lrcContent, audioMimeType = null, parserOptions = options, format = LrcUtils.LyricFormat.LRC)
        
        if (parsed is SemanticLyrics.SyncedLyrics) {
            return parsed.arrangedLines().map { row ->
                val main = row.source
                LyricLine(
                    timestamp = row.start,
                    text = row.text,
                    voiceTag = row.voice,
                    translation = row.translation,
                    romanization = row.romanization,
                    endTime = main.end.takeIf { it > 0uL && !main.endIsImplicit }?.toLong(),
                    background = row.background
                )
            }
        }
        return emptyList()
    }
    
    /**
     * Validates if the provided content contains valid LRC format timestamps
     */
    fun isValidLrcFormat(content: String): Boolean {
        if (content.isBlank()) return false
        
        val lines = content.trim().split("\n")
        var timestampCount = 0
        
        for (line in lines) {
            if (timestampPattern.matcher(line.trim()).find()) {
                timestampCount++
                if (timestampCount >= 2) return true // At least 2 timestamped lines
            }
        }
        
        return false
    }
    
    /**
     * Parses Enhanced LRC format with word-level timestamps into structured format
     * Enhanced LRC format example: [00:12.00]Hello <00:12.50>world <00:13.00>of <00:13.50>lyrics
     * 
     * @param lrcContent Enhanced LRC content with word-level timestamps
     * @return List of lines with word-level timing, or empty if parsing fails
     */
    fun parseEnhancedLRC(lrcContent: String): List<EnhancedLyricLine> {
        if (lrcContent.isBlank()) return emptyList()
        val trim = runCatching { AppSettings.getInstance(io.github.cluno1.sonorus.RhythmApplication.instance).trimLyrics.value }.getOrDefault(true)
        val autoWordSync = runCatching { AppSettings.getInstance(io.github.cluno1.sonorus.RhythmApplication.instance).translationAutoWord.value }.getOrDefault(false)
        val options = LrcUtils.LrcParserOptions(trim = trim, multiLine = true, errorText = null, autoWordSync = autoWordSync)
        val parsed = LrcUtils.parseLyrics(lrcContent, audioMimeType = null, parserOptions = options, format = LrcUtils.LyricFormat.LRC)
        
        if (parsed is SemanticLyrics.SyncedLyrics) {
            return parsed.arrangedLines().map { row ->
                val mainLine = row.source
                val mlWords = mainLine.words
                val enhancedWords = mlWords?.mapIndexed { idx, word ->
                    val rawText = mainLine.text.substring(word.charRange)
                    val trimmedText = rawText.trim()
                    
                    val leadingSpaces = rawText.takeWhile { it.isWhitespace() }.length
                    val trailingSpaces = rawText.takeLastWhile { it.isWhitespace() }.length
                    val trimmedStart = word.charRange.first + leadingSpaces
                    val trimmedEnd = word.charRange.last - trailingSpaces

                    val isPart = if (idx > 0 && trimmedText.isNotEmpty()) {
                        val prevWord = mlWords[idx - 1]
                        val prevRawText = mainLine.text.substring(prevWord.charRange)
                        val prevTrimmedText = prevRawText.trim()
                        if (prevTrimmedText.isNotEmpty()) {
                            val prevTrailingSpaces = prevRawText.takeLastWhile { it.isWhitespace() }.length
                            val prevTrimmedEnd = prevWord.charRange.last - prevTrailingSpaces
                            
                            val gap = mainLine.text.substring(prevTrimmedEnd + 1, trimmedStart)
                            gap.isEmpty()
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                    EnhancedWord(
                        text = trimmedText,
                        timestamp = word.begin.toLong(),
                        endtime = (word.endInclusive ?: word.begin).toLong(),
                        isPart = isPart
                    )
                } ?: listOf(
                    EnhancedWord(
                        text = mainLine.text,
                        timestamp = mainLine.start.toLong(),
                        endtime = mainLine.end.toLong(),
                        isPart = false
                    )
                )
                EnhancedLyricLine(
                    words = enhancedWords,
                    lineTimestamp = mainLine.start.toLong(),
                    lineEndtime = mainLine.end.toLong(),
                    translation = row.translation,
                    romanization = row.romanization,
                    voiceTag = row.voice,
                    background = row.background,
                    endIsImplicit = mainLine.endIsImplicit
                )
            }.sortedBy { it.lineTimestamp }
        }
        return emptyList()
    }
    
    // TODO: Implement syllable-level timestamp parsing
    // Enhanced LRC can support syllable breakdowns using hyphenated words with individual timestamps
    // Example: [00:12.00]Hel<00:12.20>lo <00:12.50>wo<00:12.70>rld
    // This would require parsing word parts separated by syllable boundaries
    /**
     * Parse syllable-level timestamps (future enhancement)
     * @param lrcContent Enhanced LRC with syllable-level timing
     * @return List of lines with syllable-level timing
     */
    fun parseSyllableLRC(lrcContent: String): List<EnhancedLyricLine> {
        // TODO: Implement syllable parsing
        // For now, fall back to word-level parsing
        return parseEnhancedLRC(lrcContent)
    }
    
    // TODO: Implement Enhanced LRC export
    /**
     * Convert word-by-word lyrics back to Enhanced LRC format (future enhancement)
     * @param lines List of enhanced lyric lines
     * @return Enhanced LRC formatted string
     */
    fun toEnhancedLRC(lines: List<EnhancedLyricLine>): String {
        // TODO: Implement export to Enhanced LRC format
        return lines.joinToString("\n") { line ->
            val timestamp = formatLRCTimestamp(line.lineTimestamp)
            val words = line.words.joinToString("") { word ->
                val wordTimestamp = formatLRCTimestamp(word.timestamp)
                " <$wordTimestamp>${word.text}"
            }.trimStart()
            "[$timestamp]$words"
        }
    }
    
    private fun formatLRCTimestamp(milliseconds: Long): String {
        val totalSeconds = milliseconds / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val millis = (milliseconds % 1000) / 10
        return String.format(Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, millis)
    }
}

data class LyricLine(
    @SerializedName("timestamp") val timestamp: Long,
    @SerializedName("text") val text: String,
    @SerializedName("voiceTag") val voiceTag: String? = null, // Voice tag (v1, v2, v3, etc.) for multi-voice lyrics
    @SerializedName("translation") val translation: String? = null, // Translation text (if present)
    @SerializedName("romanization") val romanization: String? = null, // Romanization text (if present)
    @SerializedName("endTime") val endTime: Long? = null,
    @SerializedName("background") val background: Boolean = false
)

/**
 * Represents a lyric line with word-level timing (Enhanced LRC format)
 */
data class EnhancedLyricLine(
    @SerializedName("words") val words: List<EnhancedWord>,
    @SerializedName("lineTimestamp") val lineTimestamp: Long,
    @SerializedName("lineEndtime") val lineEndtime: Long,
    @SerializedName("translation") val translation: String? = null,
    @SerializedName("romanization") val romanization: String? = null,
    @SerializedName("voiceTag") val voiceTag: String? = null,
    @SerializedName("background") val background: Boolean = false,
    @SerializedName("endIsImplicit") val endIsImplicit: Boolean = false
)

/**
 * Represents a word with timing in Enhanced LRC format
 * TODO: Add syllable support - break words into syllable parts with individual timing
 */
data class EnhancedWord(
    @SerializedName("text") val text: String,
    @SerializedName("timestamp") val timestamp: Long, // start time in milliseconds
    @SerializedName("endtime") val endtime: Long, // end time in milliseconds
    @SerializedName("isPart") val isPart: Boolean = false,
    @SerializedName("syllables") val syllables: List<Syllable>? = null // TODO: Future syllable-level timing
)

/**
 * Represents a syllable within a word (future enhancement)
 * TODO: Implement syllable parsing and display
 */
data class Syllable(
    @SerializedName("text") val text: String,
    @SerializedName("timestamp") val timestamp: Long,
    @SerializedName("endtime") val endtime: Long
)
