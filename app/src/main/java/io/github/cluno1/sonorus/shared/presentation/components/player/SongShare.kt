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
import java.util.UUID

internal fun shareSongText(context: Context, song: Song) {
    val share = SongShareText.create(song.id, song.title, song.artist, song.duration)
    if (share == null) {
        RhythmMessages.error(context, R.string.song_share_unavailable)
        return
    }
    val reference = UUID.randomUUID().toString().replace("-", "").take(16)
    val text = share.encode() + "\n" + context.getString(R.string.song_share_hint) + " #S$reference"
    rememberOutgoingShare(context, text)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.materialplayerscreen_share_song_cd)))
    }.onFailure { RhythmMessages.error(context, R.string.materialplayerscreen_unable_to_share_file) }
}

private fun Context.sharePreferences() = getSharedPreferences("song_shares", Context.MODE_PRIVATE)

/** Record locally before opening the system chooser or changing the primary clip. */
internal fun rememberOutgoingShare(context: Context, text: String) {
    val share = ClipboardShare.parse(text) ?: return
    val prefs = context.sharePreferences()
    val own = ClipboardShare.rememberOwn(prefs.getString("outgoing", null).orEmpty(), share.fingerprint)
    prefs.edit { putString("outgoing", own) }
}

private class CopiedShare(val share: ClipboardShare, val timestamp: Long) {
    val event = share.eventKey(timestamp)
}

private fun readShare(context: Context, handledAt: Long): CopiedShare? {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return null
    val description = clipboard.primaryClipDescription ?: return null
    if (description.timestamp > 0 && description.timestamp == handledAt) return null
    if (!description.hasMimeType("text/*") || description.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true) return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount != 1) return null
    val text = clip.getItemAt(0).text?.takeIf { it.length <= 4096 } ?: return null
    val share = ClipboardShare.parse(text.toString()) ?: return null
    return CopiedShare(share, clip.description.timestamp)
}

@Composable
internal fun ClipboardShareDialog(
    enrollmentBusy: Boolean,
    alreadyConfigured: Boolean,
    onEnroll: (String, String) -> Unit,
    playerReady: Boolean,
    libraryReady: Boolean,
    deviceSongs: List<Song>,
    catalogSongs: List<Song>,
    onPlayNow: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
) {
    val context = LocalContext.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val prefs = remember(context) { context.sharePreferences() }
    var pending by remember { mutableStateOf<CopiedShare?>(null) }

    fun markHandled(copy: CopiedShare) {
        prefs.edit {
            putString("handled", copy.event)
            putLong("handled_at", copy.timestamp)
        }
    }

    LaunchedEffect(focused) {
        if (!focused || pending != null) return@LaunchedEffect
        val copy = runCatching { readShare(context, prefs.getLong("handled_at", 0L)) }
            .getOrNull() ?: return@LaunchedEffect
        if (prefs.getString("handled", null) == copy.event) return@LaunchedEffect
        if (copy.share.isOutgoing(prefs.getString("outgoing", null).orEmpty())) {
            markHandled(copy)
            return@LaunchedEffect
        }
        pending = copy
    }

    val copy = pending ?: return

    fun consume(): Boolean {
        if (pending !== copy) return false
        pending = null
        markHandled(copy)
        return true
    }

    val content = copy.share
    if (content is ClipboardShare.Invitation) {
        AlertDialog(
            onDismissRequest = { consume() },
            title = { Text(stringResource(R.string.catalog_clipboard_invite_title)) },
            text = {
                Text(stringResource(
                    if (alreadyConfigured) R.string.catalog_clipboard_invite_replace
                    else R.string.catalog_clipboard_invite_message,
                    content.server,
                ))
            },
            confirmButton = {
                Button(enabled = !enrollmentBusy, onClick = {
                    if (consume()) onEnroll(content.server, content.code)
                }) {
                    Text(stringResource(R.string.catalog_enroll_this_device))
                }
            },
            dismissButton = {
                TextButton(onClick = { consume() }) { Text(stringResource(R.string.song_share_ignore)) }
            },
        )
        return
    }

    if (!playerReady) return
    val share = (content as ClipboardShare.Song).share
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
        if (!consume()) return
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
