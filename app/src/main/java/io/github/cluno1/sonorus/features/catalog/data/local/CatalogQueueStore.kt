package io.github.cluno1.sonorus.features.catalog.data.local

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import io.github.cluno1.sonorus.features.catalog.domain.RhythmNowPlayingItem
import io.github.cluno1.sonorus.features.catalog.domain.RhythmQueueEntry
import io.github.cluno1.sonorus.features.catalog.domain.toStableCatalogSongId
import io.github.cluno1.sonorus.features.local.data.model.UnifiedPlaylistPolicy
import io.github.cluno1.sonorus.features.streaming.domain.model.LanSubsonicPlaybackPolicy
import io.github.cluno1.sonorus.shared.data.model.Song
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

data class CatalogQueueRecord(
    @SerializedName("entries") val entries: List<CatalogQueueRecordEntry>,
    @SerializedName("currentIndex") val currentIndex: Int,
    @SerializedName("positionMs") val positionMs: Long,
)

data class CatalogQueueRecordEntry(
    @SerializedName("source") val source: String? = SOURCE_CATALOG,
    @SerializedName("deviceSongId") val deviceSongId: String? = null,
    @SerializedName("nowPlaying") val nowPlaying: RhythmNowPlayingItem? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("artist") val artist: String? = null,
    @SerializedName("arrangementName") val arrangementName: String? = null,
    @SerializedName("assetId") val assetId: String? = null,
    @SerializedName("cacheKey") val cacheKey: String? = null,
    @SerializedName("durationMs") val durationMs: Long = 0L,
    @SerializedName("albumId") val albumId: String = "",
    @SerializedName("artworkUrl") val artworkUrl: String? = null,
) {
    // Older mixed queues also tagged online IDs as device songs.
    fun onlineId(): String? = deviceSongId?.takeIf {
        (source == SOURCE_ONLINE || source == SOURCE_DEVICE) &&
            LanSubsonicPlaybackPolicy.trackIdFromMediaId(it) != null
    }

    fun isDevice(): Boolean = source == SOURCE_DEVICE && onlineId() == null

    fun onlineSong(enabled: Boolean, recent: Song?): Song? {
        if (!enabled) return null
        val id = onlineId() ?: return null
        val fallback = recent?.takeIf { it.id == id }
        return Song(
            id = id,
            title = title ?: fallback?.title ?: id.removePrefix(LanSubsonicPlaybackPolicy.MEDIA_ID_PREFIX),
            artist = artist ?: fallback?.artist.orEmpty(),
            album = arrangementName ?: fallback?.album.orEmpty(),
            albumId = albumId.ifEmpty { fallback?.albumId.orEmpty() },
            duration = durationMs.takeIf { it > 0 } ?: fallback?.duration ?: 0L,
            uri = Uri.parse(LanSubsonicPlaybackPolicy.playbackUri(id)),
            artworkUri = UnifiedPlaylistPolicy.canonicalArtworkUri(
                id, artworkUrl ?: fallback?.artworkUri?.toString(),
            )?.let(Uri::parse),
        )
    }

    companion object {
        const val SOURCE_CATALOG = "catalog"
        const val SOURCE_DEVICE = "device"
        const val SOURCE_ONLINE = "online"

        fun nonCatalog(song: Song): CatalogQueueRecordEntry {
            if (LanSubsonicPlaybackPolicy.trackIdFromMediaId(song.id) == null) {
                return CatalogQueueRecordEntry(source = SOURCE_DEVICE, deviceSongId = song.id)
            }
            // Only the stable ID and display data survive a restart. Rebuild the URI on load.
            return CatalogQueueRecordEntry(
                source = SOURCE_ONLINE,
                deviceSongId = song.id,
                title = song.title,
                artist = song.artist,
                arrangementName = song.album,
                albumId = song.albumId,
                durationMs = song.duration,
                artworkUrl = UnifiedPlaylistPolicy.canonicalArtworkUri(song.id, song.artworkUri?.toString()),
            )
        }
    }
}

class CatalogQueueStore(context: Context, private val gson: Gson = Gson()) {
    private val preferences = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun saveUnified(
        songs: List<Song>,
        catalogEntriesByMediaId: Map<String, RhythmQueueEntry>,
        currentIndex: Int,
        positionMs: Long,
    ) {
        if (songs.isEmpty()) {
            clear()
            return
        }
        val record = CatalogQueueRecord(
            entries = songs.map { song ->
                val catalog = catalogEntriesByMediaId[song.id.toStableCatalogSongId()]
                if (catalog == null) {
                    CatalogQueueRecordEntry.nonCatalog(song)
                } else {
                    CatalogQueueRecordEntry(
                        source = CatalogQueueRecordEntry.SOURCE_CATALOG,
                        nowPlaying = catalog.nowPlaying,
                        title = catalog.playback.title,
                        artist = catalog.playback.artist,
                        arrangementName = catalog.playback.arrangementName,
                        assetId = catalog.playback.assetId,
                        cacheKey = catalog.playback.cacheKey,
                        durationMs = catalog.playback.durationMs,
                        albumId = catalog.playback.albumId,
                        artworkUrl = catalog.playback.artworkUrl,
                    )
                }
            },
            currentIndex = currentIndex.coerceIn(songs.indices),
            positionMs = positionMs.coerceAtLeast(0),
        )
        preferences.edit { putString(KEY_QUEUE, gson.toJson(record)) }
    }

    fun load(): CatalogQueueRecord? = preferences.getString(KEY_QUEUE, null)?.let {
        runCatching {
            gson.fromJson(it, CatalogQueueRecord::class.java)
                ?.takeIf { record -> record.currentIndex in record.entries.indices }
        }.getOrNull()
    }

    fun clear() = preferences.edit { remove(KEY_QUEUE) }

    private companion object {
        const val NAME = "rhythm_catalog_queue_v1"
        const val KEY_QUEUE = "queue"
    }
}
