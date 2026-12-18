package io.github.cluno1.sonorus.features.catalog.presentation

import io.github.cluno1.sonorus.shared.presentation.components.common.RhythmMessages
import android.util.Log
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import io.github.cluno1.sonorus.R
import io.github.cluno1.sonorus.shared.presentation.components.lyrics.LyricsEditorAssistBar
import io.github.cluno1.sonorus.util.LrcTimingEditor
import io.github.cluno1.sonorus.util.LyricsEditorAssist
import io.github.cluno1.sonorus.util.LyricsEditorDraftStore
import io.github.cluno1.sonorus.features.catalog.di.CatalogModule
import io.github.cluno1.sonorus.features.catalog.domain.CatalogFailure
import io.github.cluno1.sonorus.features.catalog.domain.CatalogLyricsVariant
import io.github.cluno1.sonorus.features.catalog.domain.CatalogRoomWriteGate
import io.github.cluno1.sonorus.features.catalog.domain.WorkSummary
import io.github.cluno1.sonorus.features.catalog.domain.normalizeCatalogLyricsLanguageTag
import kotlinx.coroutines.launch

private const val LYRICS_EDIT_TAG = "CatalogLyricsEdit"

/** What the editor opens on: the language being saved and its current text. */
internal data class WorkLyricsEditTarget(val language: String, val text: String)

/**
 * issue 125: the edited version is the one on screen. A Work without lyrics starts empty in its
 * own language, else the device language; "und" is never offered as a language to write.
 */
internal fun workLyricsEditTarget(
    work: WorkSummary,
    shown: CatalogLyricsVariant?,
    deviceLanguage: String,
): WorkLyricsEditTarget {
    if (shown != null) {
        val text = if (shown.format == "plain") shown.lyrics.trim() else workLyricsDisplayText(shown.lyrics)
        return WorkLyricsEditTarget(normalizeCatalogLyricsLanguageTag(shown.language), text)
    }
    val language = listOfNotNull(work.lyricsLanguage, work.language, deviceLanguage)
        .map(String::trim)
        .firstOrNull { it.isNotEmpty() && !it.equals("und", ignoreCase = true) }
        ?: "zh-Hans"
    return WorkLyricsEditTarget(normalizeCatalogLyricsLanguageTag(language), "")
}

/**
 * issue 125: plain-text editor for a Work's lyrics of one language, opened from the bottom-right
 * column of the Work lyrics page. One save per tap ([CatalogRoomWriteGate]); a stale revision
 * (someone saved first) closes the sheet and reloads the page instead of overwriting them.
 * Time-synced lyrics stay with the songs (player lyrics editor).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
internal fun CatalogWorkLyricsEditSheet(
    work: WorkSummary,
    target: WorkLyricsEditTarget,
    onDismiss: () -> Unit,
    onSaved: (WorkSummary) -> Unit,
    onStale: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = remember { CatalogRoomWriteGate() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val focusManager = LocalFocusManager.current
    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val hostView = LocalView.current
    val editorInteractionSource = remember { MutableInteractionSource() }
    val editorFocusRequester = remember { FocusRequester() }
    val draftKey = "work:${work.id}:${target.language}"
    var editorHasFocus by remember(target) { mutableStateOf(false) }
    var imeUnlocked by remember(target) { mutableStateOf(false) }
    var wasImeVisible by remember(target) { mutableStateOf(false) }
    var lastTappedLineIndex by remember(target) { mutableStateOf<Int?>(null) }
    var savedDraft by remember(draftKey) {
        mutableStateOf(LyricsEditorDraftStore.load(context, draftKey))
    }
    var showDraftSavedDialog by remember { mutableStateOf(false) }
    var textValue by remember(target) {
        mutableStateOf(TextFieldValue(target.text, TextRange(target.text.length)))
    }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val changed = textValue.text.trim() != target.text.trim()

    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            imeUnlocked = false
            lastTappedLineIndex = null
            focusManager.clearFocus()
        }
        wasImeVisible = isImeVisible
    }

    LaunchedEffect(editorInteractionSource) {
        editorInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release && !imeUnlocked) {
                val tappedLine = LrcTimingEditor.lineIndexAtOffset(textValue.text, textValue.selection.end)
                if (textValue.text.isBlank() || (editorHasFocus && lastTappedLineIndex == tappedLine)) {
                    imeUnlocked = true
                } else {
                    lastTappedLineIndex = tappedLine
                }
            }
        }
    }

    fun save() {
        if (!gate.tryStart()) return
        saving = true
        error = null
        scope.launch {
            try {
                CatalogModule.repository(context)
                    .replaceWorkLyrics(work.id, target.language, textValue.text, work.revision)
                    .fold(
                        onSuccess = { updated ->
                            LyricsEditorDraftStore.clear(context, draftKey)
                            savedDraft = null
                            RhythmMessages.success(context, context.getString(R.string.work_lyrics_edit_saved))
                            onSaved(updated)
                        },
                        onFailure = { failure ->
                            if (failure is CatalogFailure.StaleRevision) {
                                RhythmMessages.info(context, context.getString(R.string.work_lyrics_edit_stale), long = true)
                                onStale()
                            } else {
                                // issue 169: fixed localized text; the exception message is never shown.
                                error = if (failure is CatalogFailure) {
                                    catalogFailureMessage(context, failure)
                                } else {
                                    Log.w(LYRICS_EDIT_TAG, "lyrics save failed (${failure.javaClass.simpleName})", failure)
                                    context.getString(R.string.work_lyrics_edit_failed)
                                }
                            }
                        },
                    )
            } finally {
                saving = false
                gate.finish()
            }
        }
    }

    ModalBottomSheet(onDismissRequest = { if (!saving) onDismiss() }, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!isImeVisible) {
                Text(
                    text = stringResource(R.string.work_lyrics_edit_title, target.language),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.work_lyrics_edit_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LyricsEditorAssistBar(
                value = textValue,
                timed = false,
                enabled = !saving,
                onHideKeyboard = if (isImeVisible) {
                    {
                        imeUnlocked = false
                        lastTappedLineIndex = null
                        LyricsEditorAssist.hideKeyboard(
                            context = context,
                            view = hostView,
                            focusManager = focusManager,
                            softwareKeyboardController = softwareKeyboardController,
                        )
                    }
                } else {
                    null
                },
                onRequestIme = {
                    imeUnlocked = true
                    editorFocusRequester.requestFocus()
                    softwareKeyboardController?.show()
                },
                onValueChange = { textValue = it },
            )
            InterceptPlatformTextInput(
                interceptor = { request, nextHandler ->
                    if (!imeUnlocked) {
                        snapshotFlow { imeUnlocked }.first { it }
                    }
                    softwareKeyboardController?.show()
                    nextHandler.startInputMethod(request)
                },
            ) {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    enabled = !saving,
                    interactionSource = editorInteractionSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 460.dp)
                        .focusRequester(editorFocusRequester)
                        .onFocusChanged { state ->
                            editorHasFocus = state.isFocused
                            if (!state.isFocused) {
                                imeUnlocked = false
                                lastTappedLineIndex = null
                            }
                        },
                )
            }
            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (!isImeVisible) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(androidx.compose.ui.Alignment.End),
                ) {
                    if (savedDraft != null && savedDraft != textValue.text) {
                        TextButton(
                            enabled = !saving,
                            onClick = {
                                val restored = savedDraft ?: return@TextButton
                                textValue = TextFieldValue(restored, TextRange(0))
                                RhythmMessages.info(context, context.getString(R.string.lyrics_draft_restored))
                            },
                            modifier = Modifier.height(34.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Text(stringResource(R.string.lyrics_draft_restore), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        enabled = !saving && textValue.text.isNotBlank(),
                        onClick = {
                            LyricsEditorDraftStore.save(context, draftKey, textValue.text)
                            savedDraft = textValue.text
                            showDraftSavedDialog = true
                        },
                        modifier = Modifier.height(34.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Text(stringResource(R.string.lyrics_draft_save), style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        enabled = !saving,
                        onClick = onDismiss,
                        modifier = Modifier.height(34.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text(stringResource(R.string.rooms_cancel), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        enabled = !saving && changed && textValue.text.isNotBlank(),
                        onClick = ::save,
                        modifier = Modifier.height(34.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        if (saving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.work_lyrics_edit_save), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    if (showDraftSavedDialog) {
        AlertDialog(
            onDismissRequest = { showDraftSavedDialog = false },
            title = { Text(stringResource(R.string.lyrics_draft_saved)) },
            text = { Text(stringResource(R.string.lyrics_draft_saved_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { showDraftSavedDialog = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}
