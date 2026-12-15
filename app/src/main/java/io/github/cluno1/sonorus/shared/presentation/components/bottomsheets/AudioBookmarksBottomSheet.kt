/* SPDX-License-Identifier: GPL-3.0-or-later */
package io.github.cluno1.sonorus.shared.presentation.components.bottomsheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.cluno1.sonorus.R
import io.github.cluno1.sonorus.features.catalog.domain.toStableCatalogSongId
import io.github.cluno1.sonorus.features.local.presentation.viewmodel.MusicViewModel
import io.github.cluno1.sonorus.shared.data.model.Song
import io.github.cluno1.sonorus.shared.presentation.components.common.RhythmMessages
import io.github.cluno1.sonorus.shared.presentation.components.icons.Icon
import io.github.cluno1.sonorus.shared.presentation.components.icons.RhythmIcons
import io.github.cluno1.sonorus.shared.presentation.components.player.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioBookmarksBottomSheet(song: Song, player: MusicViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val songId = song.id.toStableCatalogSongId()
    val target by player.seekableBookmarkSong.collectAsState()
    val canSeek = target == songId
    val bookmarks by remember(songId, player) { player.bookmarksFor(songId) }.collectAsState(initial = emptyList())
    var label by rememberSaveable(songId) { mutableStateOf("") }
    val list = rememberLazyListState()

    RhythmAdaptiveModalSheet(
        onDismissRequest = onDismiss,
        adaptiveType = SheetAdaptiveType.COMPACT_DIALOG,
        lazyListState = list,
    ) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).imePadding(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(stringResource(R.string.audio_bookmarks_title), style = MaterialTheme.typography.titleLarge)
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            }
            item {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(80) },
                    label = { Text(stringResource(R.string.audio_bookmark_note)) },
                    enabled = canSeek,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Button(
                    onClick = {
                        if (player.addBookmark(song, label)) label = ""
                        else RhythmMessages.error(context, R.string.audio_bookmark_unavailable)
                    },
                    enabled = canSeek,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(if (canSeek) R.string.audio_bookmark_add else R.string.audio_bookmark_unavailable))
                }
            }
            items(bookmarks, key = { it.id }) { bookmark ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = canSeek) {
                        if (player.seekToBookmark(bookmark)) onDismiss()
                        else RhythmMessages.error(context, R.string.audio_bookmark_unavailable)
                    },
                ) {
                    Text(formatDuration(bookmark.positionMs, true), color = MaterialTheme.colorScheme.primary)
                    Text(bookmark.label, Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { player.deleteBookmark(bookmark) }) {
                        Icon(imageVector = RhythmIcons.Delete, contentDescription = stringResource(R.string.audio_bookmark_delete))
                    }
                }
            }
        }
    }
}
