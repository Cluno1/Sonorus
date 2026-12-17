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
private fun String.hasHangul() = any { it in '\uac00'..'\ud7af' || it in '\u1100'..'\u11ff' || it in '\u3130'..'\u318f' }
private val syllable = Regex("""[a-zāēīōū]+""", RegexOption.IGNORE_CASE)

internal fun looksLikeReading(original: String, candidate: String): Boolean {
    if (!LyricsParser.isLatinBased(candidate)) return false
    if (original.hasHan() && candidate.any { it in "ǎěǐǒǔǖǘǚǜ" }) return true
    if (!original.hasKana()) return false
    val parts = syllable.findAll(candidate.lowercase()).map { it.value }.toList()
    return parts.size >= 3 && parts.all { it == "n" || it.last() in "aeiouāēīōū" }
}

// Credits can contain Han characters even for English songs. Never use them as
// evidence of either language, and keep them visible in the original order.
private val credit = Regex(
    """^(?:(?:lyrics|words|music|written|composed|produced|arranged|translated)(?:\s+by)?|作词|作曲|编曲|制作人|翻译)\s*[:：]""",
    RegexOption.IGNORE_CASE
)

private enum class Script { FOREIGN, HAN, OTHER }

private fun <T> VocalRow<T>.script(): Script = when {
    !unmarked || text.isBlank() || text.startsWith('(') || text.startsWith('[') ||
        credit.containsMatchIn(text) || (start == 0L && " - " in text) -> Script.OTHER
    text.hasKana() || text.hasHangul() -> Script.FOREIGN
    text.hasHan() -> Script.HAN
    LyricsParser.isLatinBased(text) || text.any { it.isLetter() } -> Script.FOREIGN
    else -> Script.OTHER
}

// Match adjacent source rows before grouping by time. A standalone foreign ad-lib
// stays on its own. Require repeated next-start evidence inside each plain section.
private fun <T> pairShiftedLyrics(rows: List<VocalRow<T>>): List<VocalRow<T>> {
    val scripts = rows.map { it.script() }
    val output = ArrayList<VocalRow<T>>(rows.size)
    var i = 0
    while (i < rows.size) {
        if (scripts[i] != Script.FOREIGN) {
            output += rows[i++]
            continue
        }
        val start = i
        var pairs = 0
        var delayed = 0
        while (i < rows.size && scripts[i] == Script.FOREIGN) {
            if (scripts.getOrNull(i + 1) != Script.HAN) {
                i++
                continue
            }
            val original = rows[i]
            val translation = rows[i + 1]
            val next = rows.getOrNull(i + 2)
            if (translation.start < original.start ||
                (translation.start > original.start && next != null &&
                    scripts[i + 2] == Script.FOREIGN && translation.start != next.start)
            ) {
                i++
                break
            }
            pairs++
            if (translation.start > original.start) delayed++
            i += 2
        }
        // Chinese-first translations at equal timestamps look shifted if the
        // first Chinese row is skipped. Protect both boundaries.
        val reversed = (start > 0 && scripts[start - 1] == Script.HAN &&
            rows[start - 1].start == rows[start].start) ||
            (i > start + 1 && scripts[i - 1] == Script.FOREIGN &&
                scripts[i - 2] == Script.HAN && rows[i - 2].start == rows[i - 1].start)
        if (reversed || pairs < 4 || delayed < 3 || delayed * 2 < pairs) {
            output.addAll(rows.subList(start, i))
            continue
        }
        var j = start
        while (j < i) {
            val original = rows[j++]
            output += if (j < i && scripts[j] == Script.HAN) {
                original.copy(translation = rows[j++].text)
            } else original
        }
    }
    return output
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
                ((main.hasKana() || main.hasHangul() || (!main.hasHan() && main.any { it.isLetter() })) &&
                    text.hasHan() && !text.hasKana() && !text.hasHangul())) ->
                result[result.lastIndex] = previous.copy(translation = content)
            else -> result += row
        }
    }
    return result
}

internal fun SemanticLyrics.SyncedLyrics.arrangedLines() = arrangeLyrics(text.map {
    VocalRow(it, it.start.toLong(), it.text.trim(), it.speaker.voiceTag, it.speaker?.isBackground == true)
})
