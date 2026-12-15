package io.github.cluno1.sonorus.util

internal val SpeakerEntity?.voiceTag: String?
    get() = when (this) {
        SpeakerEntity.Voice1, SpeakerEntity.Voice1Background -> "v1"
        SpeakerEntity.Voice2, SpeakerEntity.Voice2Background -> "v2"
        SpeakerEntity.Group, SpeakerEntity.GroupBackground -> "v3"
        else -> null
    }

private val voicePrefix = Regex(
    """[ \t]*(?:(?:\[(v(?:oice)?[123])\]|<(v(?:oice)?[123])>|\((v(?:oice)?[123])\))[：:]?|(v(?:oice)?[123]|男|女|合唱?|和声)[：:])[ \t]*""",
    RegexOption.IGNORE_CASE
)

internal fun readVoicePrefix(text: String, start: Int = 0): Pair<SpeakerEntity, Int>? {
    val match = voicePrefix.matchAt(text, start) ?: return null
    val speaker = when (match.groupValues.drop(1).first { it.isNotEmpty() }.last()) {
        '1', '男' -> SpeakerEntity.Voice1
        '2', '女' -> SpeakerEntity.Voice2
        '声' -> SpeakerEntity.VoiceBackground
        else -> SpeakerEntity.Group
    }
    return speaker to match.value.length
}

// Keep the original timing object (including word ranges) until the display lines are known.
internal data class VocalRow<T>(
    val source: T,
    val start: Long,
    val text: String,
    val voice: String?,
    val background: Boolean,
    val translation: String? = null,
    val romanization: String? = null
) {
    val unmarked get() = voice == null && !background && translation == null && romanization == null
}

private fun String.hasHan() = any { it in '\u3400'..'\u9fff' }
private fun String.hasKana() = any { it in '\u3040'..'\u30ff' }
private val syllable = Regex("""[a-zāēīōū]+""", RegexOption.IGNORE_CASE)

internal fun looksLikeReading(original: String, candidate: String): Boolean {
    if (!LyricsParser.isLatinBased(candidate)) return false
    if (original.hasHan() && candidate.any { it in "ǎěǐǒǔǖǘǚǜ" }) return true
    if (!original.hasKana()) return false
    val parts = syllable.findAll(candidate.lowercase()).map { it.value }.toList()
    return parts.size >= 3 && parts.all { it == "n" || it.last() in "aeiouāēīōū" }
}

// Some LRC exports interleave English and Chinese but stamp the Chinese at the NEXT
// English start. Require the pattern over the entire lyric body, including its tail.
// A fixed time offset would fail for short lines and shared timestamps.
private fun <T> pairShiftedLyrics(rows: List<VocalRow<T>>): List<VocalRow<T>> {
    val first = rows.indexOfFirst { it.text.hasHan() } - 1
    val size = rows.size - first
    if (first < 0 || size < 8 || size % 2 != 0) return rows
    var shifted = 0
    for (i in first until rows.size step 2) {
        val original = rows[i]
        val chinese = rows[i + 1]
        if (!original.unmarked || !chinese.unmarked ||
            !LyricsParser.isLatinBased(original.text) || !chinese.text.hasHan() ||
            chinese.text.hasKana() || chinese.start < original.start ||
            chinese.text.startsWith('(') || chinese.text.startsWith('[') ||
            (i + 2 < rows.size && chinese.start != rows[i + 2].start)
        ) return rows
        if (chinese.start > original.start) shifted++
    }
    if (shifted < 3 || shifted * 4 < size) return rows
    return rows.take(first) + (first until rows.size step 2).map { i ->
        rows[i].copy(translation = rows[i + 1].text)
    }
}

internal fun <T> arrangeLyrics(input: List<VocalRow<T>>): List<VocalRow<T>> {
    val result = mutableListOf<VocalRow<T>>()
    // Stable sort keeps adjacent parts of a duet in their source order.
    for (row in pairShiftedLyrics(input).sortedBy { it.start }) {
        val text = row.text
        val previous = result.lastOrNull()
        if (previous == null || previous.start != row.start || !row.unmarked ||
            previous.text.isBlank() || text.isBlank()
        ) {
            result += row
            continue
        }

        val reading = text.startsWith('[') && text.endsWith(']')
        val translated = text.startsWith('(') && text.endsWith(')')
        val content = if (reading || translated) text.drop(1).dropLast(1).trim() else text
        val main = previous.text
        when {
            content.isBlank() -> result += row
            reading || (!translated && looksLikeReading(main, text)) ->
                if (previous.romanization == null) {
                    result[result.lastIndex] = previous.copy(romanization = content)
                } else result += row
            previous.translation == null && (translated ||
                (LyricsParser.isLatinBased(main) && LyricsParser.hasNonLatinScript(text)) ||
                (LyricsParser.hasNonLatinScript(main) && LyricsParser.isLatinBased(text)) ||
                (main.hasKana() && text.hasHan() && !text.hasKana())) ->
                result[result.lastIndex] = previous.copy(translation = content)
            else -> result += row
        }
    }
    return result
}

internal fun SemanticLyrics.SyncedLyrics.arrangedLines() = arrangeLyrics(text.map {
    VocalRow(it, it.start.toLong(), it.text.trim(), it.speaker.voiceTag, it.speaker?.isBackground == true)
})
