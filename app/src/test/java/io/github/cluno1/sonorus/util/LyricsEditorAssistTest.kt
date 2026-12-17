package io.github.cluno1.sonorus.util

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsEditorAssistTest {
    @Test
    fun toggleVoicePrefixHandlesBlankExistingTimedAndMetadataLines() {
        val blank = LyricsEditorAssist.toggleVoicePrefix(TextFieldValue(""), EditorVoiceTag.VOICE1)
        assertEquals("男：", blank.text)

        val timed = TextFieldValue("[00:12.00]Hello world", TextRange(15))
        val added = LyricsEditorAssist.toggleVoicePrefix(timed, EditorVoiceTag.VOICE1)
        assertEquals("[00:12.00]男：Hello world", added.text)

        val replaced = LyricsEditorAssist.toggleVoicePrefix(added, EditorVoiceTag.CHORUS)
        assertEquals("[00:12.00]合唱：Hello world", replaced.text)

        val toggledOff = LyricsEditorAssist.toggleVoicePrefix(replaced, EditorVoiceTag.CHORUS)
        assertEquals("[00:12.00]Hello world", toggledOff.text)

        val multi = TextFieldValue("[ti:Title]\n[00:10.00]Line 1\n[00:12.00]Line 2", TextRange(0, 38))
        val batch = LyricsEditorAssist.toggleVoicePrefix(multi, EditorVoiceTag.VOICE2)
        assertEquals("[ti:Title]\n[00:10.00]女：Line 1\n[00:12.00]女：Line 2", batch.text)
    }

    @Test
    fun insertCompanionLineReusesTimestampAndSelectsPlaceholder() {
        val timed = TextFieldValue("[00:14.00]靴紐が解けてる", TextRange(12))
        val withTrans = LyricsEditorAssist.insertCompanionLine(timed, isReading = false, timed = true, placeholder = "译文")
        assertEquals("[00:14.00]靴紐が解けてる\n[00:14.00](译文)", withTrans.text)
        assertEquals("译文", withTrans.text.substring(withTrans.selection.start, withTrans.selection.end))

        val plain = TextFieldValue("First line", TextRange(5))
        val withRead = LyricsEditorAssist.insertCompanionLine(plain, isReading = true, timed = false, placeholder = "读音")
        assertEquals("First line\n[读音]", withRead.text)
        assertEquals("读音", withRead.text.substring(withRead.selection.start, withRead.selection.end))
    }

    @Test
    fun insertTemplateReplacesBlankOrInsertsAfterCurrentLine() {
        val blank = LyricsEditorAssist.insertTemplate(TextFieldValue("   "), "男：A\n女：B")
        assertEquals("男：A\n女：B", blank.text)

        val existing = TextFieldValue("Line 1\nLine 2", TextRange(2))
        val inserted = LyricsEditorAssist.insertTemplate(existing, "合唱：C")
        assertEquals("Line 1\n合唱：C\nLine 2", inserted.text)
    }
}
