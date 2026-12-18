package io.github.cluno1.sonorus.util

import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

enum class EditorVoiceTag(
    val prefix: String,
    val speaker: SpeakerEntity,
) {
    VOICE1("男：", SpeakerEntity.Voice1),
    VOICE2("女：", SpeakerEntity.Voice2),
    CHORUS("合唱：", SpeakerEntity.Group),
    HARMONY("和声：", SpeakerEntity.VoiceBackground),
}

object LyricsEditorAssist {
    private val leadingTimestamps = Regex("""^(?:\[\d{1,3}:\d{2}(?:\.\d{1,3})?])+""")
    private val metaLine = Regex("""^\[[a-zA-Z]+:.*]$""")

    /**
     * Toggles or replaces a voice/chorus prefix on the line(s) covered by [value.selection].
     * Preserves leading LRC timestamps and skips metadata tag lines.
     */
    fun toggleVoicePrefix(value: TextFieldValue, tag: EditorVoiceTag): TextFieldValue {
        val text = value.text
        if (text.isEmpty()) {
            return TextFieldValue(tag.prefix, TextRange(tag.prefix.length))
        }
        val selStart = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
        val selEnd = maxOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
        val lines = text.split("\n")
        val lineStarts = IntArray(lines.size)
        var offset = 0
        for (i in lines.indices) {
            lineStarts[i] = offset
            offset += lines[i].length + 1
        }
        val firstLine = lineIndexAt(lineStarts, lines, selStart)
        val lastLine = lineIndexAt(lineStarts, lines, selEnd)
        val multiLine = firstLine != lastLine

        val updated = lines.toMutableList()
        for (idx in firstLine..lastLine) {
            val line = updated[idx]
            val trimmed = line.trim()
            if (multiLine && (trimmed.isEmpty() || metaLine.matches(trimmed))) continue
            if (!multiLine && trimmed.isNotEmpty() && metaLine.matches(trimmed)) continue

            val stampEnd = leadingTimestamps.find(line)?.range?.last?.plus(1) ?: 0
            val stamps = line.substring(0, stampEnd)
            val body = line.substring(stampEnd)
            val existing = readVoicePrefix(body, 0)
            updated[idx] = when {
                existing != null && existing.first == tag.speaker ->
                    stamps + body.substring(existing.second).trimStart()
                existing != null ->
                    stamps + tag.prefix + body.substring(existing.second).trimStart()
                else ->
                    stamps + tag.prefix + body.trimStart()
            }
        }

        val newText = updated.joinToString("\n")
        var newStart = 0
        for (i in 0 until firstLine) newStart += updated[i].length + 1
        var newEnd = newStart + updated[firstLine].length
        for (i in (firstLine + 1)..lastLine) newEnd += 1 + updated[i].length
        val newSelection = if (multiLine) TextRange(newStart, newEnd) else TextRange(newEnd)
        return TextFieldValue(newText, newSelection)
    }

    /**
     * Inserts a same-timestamp translation or romanization line right below the current line,
     * selecting the placeholder text so the user can type immediately.
     */
    fun insertCompanionLine(
        value: TextFieldValue,
        isReading: Boolean,
        timed: Boolean,
        placeholder: String,
    ): TextFieldValue {
        val text = value.text
        val cursor = value.selection.end.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', cursor).let { if (it < 0) text.length else it }
        val currentLine = text.substring(lineStart, lineEnd)
        val existingStamps = leadingTimestamps.find(currentLine)?.value.orEmpty()
        val stamps = when {
            existingStamps.isNotEmpty() -> existingStamps
            timed -> "[00:00.00]"
            else -> ""
        }
        val wrapped = if (isReading) "[$placeholder]" else "($placeholder)"
        val inserted = "$stamps$wrapped"
        val newText = buildString {
            append(text, 0, lineEnd)
            if (lineEnd > 0 || text.isNotEmpty()) append('\n')
            append(inserted)
            append(text, lineEnd, text.length)
        }
        val prefixOffset = if (lineEnd > 0 || text.isNotEmpty()) lineEnd + 1 else 0
        val innerStart = prefixOffset + stamps.length + 1
        val innerEnd = innerStart + placeholder.length
        return TextFieldValue(newText, TextRange(innerStart, innerEnd))
    }

    /**
     * Inserts a chorus or bilingual template. Replaces blank text, or appends after the current
     * line when editing existing lyrics.
     */
    fun insertTemplate(
        value: TextFieldValue,
        template: String,
    ): TextFieldValue {
        val text = value.text
        if (text.isBlank()) {
            return TextFieldValue(template, TextRange(0))
        }
        val cursor = value.selection.end.coerceIn(0, text.length)
        val lineEnd = text.indexOf('\n', cursor).let { if (it < 0) text.length else it }
        val newText = buildString {
            append(text, 0, lineEnd)
            append('\n')
            append(template)
            append(text, lineEnd, text.length)
        }
        val start = lineEnd + 1
        return TextFieldValue(newText, TextRange(start, start + template.length))
    }

    private fun lineIndexAt(lineStarts: IntArray, lines: List<String>, offset: Int): Int {
        for (i in lines.indices.reversed()) {
            if (offset >= lineStarts[i]) return i
        }
        return 0
    }

    /**
     * Dismisses the IME from the actual host [view] window (essential inside ModalBottomSheet
     * Dialog windows where Activity-scoped SoftwareKeyboardController may target the wrong token).
     */
    fun hideKeyboard(
        context: Context,
        view: View,
        focusManager: FocusManager,
        softwareKeyboardController: SoftwareKeyboardController?,
    ) {
        focusManager.clearFocus(force = true)
        softwareKeyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }
}
