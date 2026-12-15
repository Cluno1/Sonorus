package io.github.cluno1.sonorus.shared.presentation.components.player

import io.github.cluno1.sonorus.features.catalog.domain.CATALOG_SONG_ID_PREFIX
import io.github.cluno1.sonorus.features.catalog.domain.CatalogPlaybackPolicy
import io.github.cluno1.sonorus.features.catalog.domain.toStableCatalogSongId
import io.github.cluno1.sonorus.features.local.data.device.DeviceDocumentPolicy
import io.github.cluno1.sonorus.features.streaming.domain.model.LanSubsonicPlaybackPolicy
import java.security.MessageDigest

/** A public song identity, never a playback URL. Local IDs only make sense on the sender's phone. */
internal data class SongShareText(val id: String, val title: String, val artist: String) {
    fun encode(): String = "《$title》 · $artist\n[Sonorous:1:$id]"

    fun matchesLocal(name: String, performer: String, duration: Long): Boolean =
        id == "local:$duration" && title == clean(name) && artist == clean(performer)

    fun eventKey(timestamp: Long): String =
        MessageDigest.getInstance("SHA-256").digest("$timestamp\n$LINK_PREFIX$id\n$title\n$artist".toByteArray())
            .joinToString("") { "%02x".format(it) }

    companion object {
        private const val LINK_PREFIX = "[Sonorous:1:"
        private val publicId = Regex("SUBSONIC::[a-z][a-z0-9_-]{1,39}:[A-Za-z0-9_-]{1,80}")
        private val localId = Regex("local:[0-9]{1,12}")
        private val controls = Regex("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}]")
        private fun clean(value: String) = value.replace(controls, " ").trim().take(200)

        private fun validId(id: String): Boolean = when {
            id.startsWith(CATALOG_SONG_ID_PREFIX) ->
                runCatching { CatalogPlaybackPolicy.deferredUri(id.removePrefix(CATALOG_SONG_ID_PREFIX)) }.isSuccess
            publicId.matches(id) -> LanSubsonicPlaybackPolicy.trackIdFromMediaId(id) != null
            else -> localId.matches(id)
        }

        fun create(mediaId: String, title: String, artist: String, duration: Long): SongShareText? {
            val id = if (mediaId.toLongOrNull() != null || mediaId.startsWith(DeviceDocumentPolicy.MEDIA_ID_PREFIX)) {
                "local:$duration"
            } else mediaId.toStableCatalogSongId()
            val name = clean(title)
            val performer = clean(artist)
            if (!validId(id) || name.isBlank() || "》 · " in name || LINK_PREFIX in name || LINK_PREFIX in performer) return null
            return SongShareText(id, name, performer)
        }

        fun parse(text: String): SongShareText? {
            if (text.length !in 1..4096 || LINK_PREFIX !in text) return null
            val lines = text.lines()
            val index = lines.indexOfFirst { it.startsWith(LINK_PREFIX) }
            if (index < 1 || text.indexOf(LINK_PREFIX) != text.lastIndexOf(LINK_PREFIX)) return null
            val marker = lines[index].trimEnd()
            if (!marker.endsWith(']')) return null
            val id = marker.removePrefix(LINK_PREFIX).dropLast(1)
            val label = lines[index - 1]
            if (!validId(id) || !label.startsWith("《") || "》 · " !in label) return null
            val title = clean(label.drop(1).substringBefore("》 · "))
            if (title.isBlank()) return null
            return SongShareText(id, title, clean(label.substringAfter("》 · ")))
        }
    }
}
