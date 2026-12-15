package io.github.cluno1.sonorus.shared.presentation.components.player

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.edit
import androidx.core.net.toUri
import io.github.cluno1.sonorus.R
import io.github.cluno1.sonorus.core.ProductCapabilities
import io.github.cluno1.sonorus.features.catalog.domain.CATALOG_SONG_ID_PREFIX
import io.github.cluno1.sonorus.features.streaming.domain.model.LanSubsonicPlaybackPolicy
import io.github.cluno1.sonorus.shared.data.model.Song
import io.github.cluno1.sonorus.shared.presentation.components.common.RhythmMessages

internal fun shareSongText(context: Context, song: Song) {
    val share = SongShareText.create(song.id, song.title, song.artist, song.duration)
    if (share == null) {
        RhythmMessages.error(context, R.string.song_share_unavailable)
        return
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, share.encode() + "\n" + context.getString(R.string.song_share_hint))
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.materialplayerscreen_share_song_cd)))
    }.onFailure { RhythmMessages.error(context, R.string.materialplayerscreen_unable_to_share_file) }
}

private data class CopiedSong(val share: SongShareText, val event: String, val timestamp: Long)

private fun readSong(context: Context, handledAt: Long): CopiedSong? {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return null
    val description = clipboard.primaryClipDescription ?: return null
    if (description.timestamp > 0 && description.timestamp == handledAt) return null
    if (!description.hasMimeType("text/*") || description.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true) return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount != 1) return null
    val text = clip.getItemAt(0).text?.takeIf { it.length <= 4096 } ?: return null
    val share = SongShareText.parse(text.toString()) ?: return null
    return CopiedSong(share, share.eventKey(clip.description.timestamp), clip.description.timestamp)
}

@Composable
internal fun SongShareDialog(
    playerReady: Boolean,
    libraryReady: Boolean,
    deviceSongs: List<Song>,
    catalogSongs: List<Song>,
    onPlayNow: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
) {
    val context = LocalContext.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val prefs = remember(context) { context.getSharedPreferences("song_shares", Context.MODE_PRIVATE) }
    var pending by remember { mutableStateOf<CopiedSong?>(null) }

    LaunchedEffect(focused, playerReady) {
        if (!focused || !playerReady || pending != null) return@LaunchedEffect
        val copy = runCatching { readSong(context, prefs.getLong("handled_at", 0L)) }.getOrNull() ?: return@LaunchedEffect
        if (prefs.getString("handled", null) != copy.event) pending = copy
    }

    val copy = pending ?: return
    val share = copy.share
    if (share.id.startsWith("local:") && !libraryReady) return
    val song = remember(share, deviceSongs, catalogSongs) {
        when {
            share.id.startsWith(CATALOG_SONG_ID_PREFIX) -> catalogSongs.firstOrNull { it.id == share.id }
            share.id.startsWith("local:") -> deviceSongs.singleOrNull {
                share.matchesLocal(it.title, it.artist, it.duration)
            }
            ProductCapabilities.lanSubsonicOnly -> Song(
                id = share.id,
                title = share.title,
                artist = share.artist,
                album = "",
                duration = 0L,
                uri = LanSubsonicPlaybackPolicy.playbackUri(share.id).toUri(),
            )
            else -> null
        }
    }

    fun finish(action: ((Song) -> Unit)? = null) {
        if (pending != copy) return
        pending = null
        prefs.edit {
            putString("handled", copy.event)
            putLong("handled_at", copy.timestamp)
        }
        if (action != null) {
            if (song == null) RhythmMessages.error(context, R.string.song_share_unavailable)
            else action(song)
        }
    }

    AlertDialog(
        onDismissRequest = { finish() },
        title = { Text(song?.title ?: share.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Text(song?.artist ?: share.artist, maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        confirmButton = {
            Button(enabled = playerReady, onClick = { finish(onPlayNow) }) {
                Text(stringResource(R.string.song_share_now))
            }
        },
        dismissButton = {
            TextButton(onClick = { finish() }) { Text(stringResource(R.string.song_share_ignore)) }
            TextButton(enabled = playerReady, onClick = { finish(onPlayNext) }) {
                Text(stringResource(R.string.song_share_next))
            }
        },
    )
}
