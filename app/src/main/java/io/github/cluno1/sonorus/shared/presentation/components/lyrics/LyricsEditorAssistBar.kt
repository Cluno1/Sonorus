package io.github.cluno1.sonorus.shared.presentation.components.lyrics

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.cluno1.sonorus.R
import io.github.cluno1.sonorus.util.EditorVoiceTag
import io.github.cluno1.sonorus.util.LyricsEditorAssist

/**
 * Compact horizontal toolbar shared by both timed and plain-text lyric editors for
 * toggling chorus/voice prefixes, inserting companion translation/reading lines, or
 * inserting starter templates.
 */
@Composable
internal fun LyricsEditorAssistBar(
    value: TextFieldValue,
    timed: Boolean,
    enabled: Boolean = true,
    onHideKeyboard: (() -> Unit)? = null,
    onRequestIme: (() -> Unit)? = null,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    var templateMenuExpanded by remember { mutableStateOf(false) }
    val translationPlaceholder = stringResource(R.string.lyrics_assist_placeholder_translation)
    val readingPlaceholder = stringResource(R.string.lyrics_assist_placeholder_reading)
    val chorusTemplate = stringResource(
        if (timed) R.string.lyrics_assist_template_chorus_timed else R.string.lyrics_assist_template_chorus_plain,
    )
    val bilingualTemplate = stringResource(
        if (timed) R.string.lyrics_assist_template_bilingual_timed else R.string.lyrics_assist_template_bilingual_plain,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (onHideKeyboard != null) {
            AssistChip(
                onClick = onHideKeyboard,
                enabled = enabled,
                label = { Text(stringResource(R.string.lyrics_assist_hide_keyboard), style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.height(28.dp),
            )
        }
        val voiceChips = listOf(
            EditorVoiceTag.VOICE1 to R.string.lyrics_assist_voice1,
            EditorVoiceTag.VOICE2 to R.string.lyrics_assist_voice2,
            EditorVoiceTag.CHORUS to R.string.lyrics_assist_chorus,
            EditorVoiceTag.HARMONY to R.string.lyrics_assist_harmony,
        )
        voiceChips.forEach { (tag, labelRes) ->
            AssistChip(
                onClick = { onValueChange(LyricsEditorAssist.toggleVoicePrefix(value, tag)) },
                enabled = enabled,
                label = { Text(stringResource(labelRes), style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.height(28.dp),
            )
        }
        AssistChip(
            onClick = {
                onValueChange(
                    LyricsEditorAssist.insertCompanionLine(
                        value = value,
                        isReading = false,
                        timed = timed,
                        placeholder = translationPlaceholder,
                    ),
                )
                onRequestIme?.invoke()
            },
            enabled = enabled,
            label = { Text(stringResource(R.string.lyrics_assist_add_translation), style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.height(28.dp),
        )
        AssistChip(
            onClick = {
                onValueChange(
                    LyricsEditorAssist.insertCompanionLine(
                        value = value,
                        isReading = true,
                        timed = timed,
                        placeholder = readingPlaceholder,
                    ),
                )
                onRequestIme?.invoke()
            },
            enabled = enabled,
            label = { Text(stringResource(R.string.lyrics_assist_add_reading), style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.height(28.dp),
        )
        Box {
            AssistChip(
                onClick = { templateMenuExpanded = true },
                enabled = enabled,
                label = { Text(stringResource(R.string.lyrics_assist_template_button), style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.height(28.dp),
            )
            DropdownMenu(
                expanded = templateMenuExpanded,
                onDismissRequest = { templateMenuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.lyrics_assist_template_chorus)) },
                    onClick = {
                        templateMenuExpanded = false
                        onValueChange(LyricsEditorAssist.insertTemplate(value, chorusTemplate))
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.lyrics_assist_template_bilingual)) },
                    onClick = {
                        templateMenuExpanded = false
                        onValueChange(LyricsEditorAssist.insertTemplate(value, bilingualTemplate))
                    },
                )
            }
        }
    }
}
