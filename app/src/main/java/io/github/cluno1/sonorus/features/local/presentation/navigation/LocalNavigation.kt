/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.cluno1.sonorus.features.local.presentation.navigation

import io.github.cluno1.sonorus.shared.presentation.components.common.playlistBatchAddMessage
import io.github.cluno1.sonorus.features.local.presentation.viewmodel.queueWholeCollection
import io.github.cluno1.sonorus.features.local.presentation.viewmodel.QueueAppendItem
import androidx.compose.runtime.DisposableEffect
import io.github.cluno1.sonorus.shared.presentation.components.common.RhythmMessages
import io.github.cluno1.sonorus.features.streaming.domain.DiscoverPlaylistIds
import io.github.cluno1.sonorus.features.local.data.device.canSearchLyricsManually
import io.github.cluno1.sonorus.features.local.data.device.isPublicMusicSong
import io.github.cluno1.sonorus.features.local.data.model.UnifiedLibraryPolicy

import io.github.cluno1.sonorus.shared.presentation.components.icons.RhythmIcons
import io.github.cluno1.sonorus.shared.presentation.components.icons.MaterialSymbolIcon
import io.github.cluno1.sonorus.shared.presentation.components.icons.Icon

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.cluno1.sonorus.ui.theme.MusicDimensions
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import io.github.cluno1.sonorus.shared.presentation.components.bottomsheets.SongPickerBottomSheet
import io.github.cluno1.sonorus.shared.presentation.components.common.CollapsibleHeaderScreen
import io.github.cluno1.sonorus.shared.presentation.components.common.ExpressiveFilledIconButton
import io.github.cluno1.sonorus.shared.presentation.components.common.ExpressiveShapes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.cluno1.sonorus.ui.LocalMiniPlayerPadding
import io.github.cluno1.sonorus.ui.UiConstants
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.cluno1.sonorus.R
import io.github.cluno1.sonorus.util.DevicePosture
import io.github.cluno1.sonorus.util.rememberDevicePosture
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.cluno1.sonorus.shared.presentation.components.bottomsheets.AddToPlaylistBottomSheet

import io.github.cluno1.sonorus.shared.presentation.components.bottomsheets.SongInfoBottomSheet
import io.github.cluno1.sonorus.features.local.presentation.screens.AddToPlaylistScreen
import io.github.cluno1.sonorus.shared.presentation.components.dialogs.CreatePlaylistDialog
import io.github.cluno1.sonorus.shared.presentation.components.dialogs.QueueActionDialog
import io.github.cluno1.sonorus.shared.presentation.components.dialogs.QueueListActionDialog
import io.github.cluno1.sonorus.shared.presentation.components.player.MiniPlayer
import io.github.cluno1.sonorus.shared.presentation.components.player.RhythmPlayerSheet
import io.github.cluno1.sonorus.shared.presentation.components.player.SleepTimerBottomSheetNew
import io.github.cluno1.sonorus.features.local.presentation.screens.LibraryScreen
import io.github.cluno1.sonorus.features.local.presentation.screens.HomeScreen
import io.github.cluno1.sonorus.features.catalog.domain.CatalogPlaybackItem
import io.github.cluno1.sonorus.features.catalog.domain.CATALOG_SONG_ID_PREFIX
import io.github.cluno1.sonorus.features.catalog.domain.RhythmNowPlayingItem
import io.github.cluno1.sonorus.features.catalog.domain.RhythmQueueEntry
import io.github.cluno1.sonorus.features.catalog.domain.CatalogPlaybackPolicy
import io.github.cluno1.sonorus.features.catalog.domain.isCatalogLibrarySong
import io.github.cluno1.sonorus.features.catalog.domain.toStableCatalogSongId
import io.github.cluno1.sonorus.features.catalog.domain.toRhythmAlbum
import io.github.cluno1.sonorus.features.catalog.domain.toRhythmSong
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogServerSettingsScreen
import io.github.cluno1.sonorus.features.catalog.presentation.DeviceAdminScreen
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogRemoteScoreScreen
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogViewModel
import io.github.cluno1.sonorus.features.catalog.presentation.currentScoreOption
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogWorkLyricsScreen
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogExternalLyricsScreen
import io.github.cluno1.sonorus.features.catalog.domain.CatalogExternalLyricsItem
import io.github.cluno1.sonorus.features.catalog.domain.CatalogExternalLyricsSource
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogAnnouncementDetailScreen
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogAnnouncementsScreen
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogRoomDetailScreen
import io.github.cluno1.sonorus.features.catalog.presentation.CatalogRoomsScreen
import io.github.cluno1.sonorus.features.catalog.domain.CatalogLibraryTag
import io.github.cluno1.sonorus.shared.presentation.screens.CatalogTagWorksScreen
import io.github.cluno1.sonorus.features.catalog.presentation.decodeWorkLyricsSongs
import io.github.cluno1.sonorus.features.catalog.presentation.encodeWorkLyricsSongs
import io.github.cluno1.sonorus.features.catalog.domain.CatalogLibrarySearchSong
import io.github.cluno1.sonorus.core.ProductCapabilities
import io.github.cluno1.sonorus.core.ProductRoutePolicy
import io.github.cluno1.sonorus.shared.presentation.screens.RhythmStatsScreen
import io.github.cluno1.sonorus.shared.presentation.screens.UniversalSearchCatalogSource
import io.github.cluno1.sonorus.shared.presentation.screens.universalSearchQueueSongs
import io.github.cluno1.sonorus.features.local.presentation.screens.EqualizerScreen
import io.github.cluno1.sonorus.shared.presentation.screens.player.PlayerScreen

import io.github.cluno1.sonorus.features.local.presentation.screens.PlaylistDetailScreen
import io.github.cluno1.sonorus.features.local.presentation.screens.ArtistDetailScreen
import io.github.cluno1.sonorus.features.local.presentation.screens.AlbumDetailScreen
import io.github.cluno1.sonorus.shared.presentation.screens.settings.SettingsScreenWrapper
import io.github.cluno1.sonorus.shared.presentation.screens.settings.*
import io.github.cluno1.sonorus.features.streaming.presentation.screens.StreamingServiceSetupScreen
import io.github.cluno1.sonorus.features.streaming.presentation.screens.GoSettingsScreen
import io.github.cluno1.sonorus.features.streaming.presentation.screens.toLibraryAlbum
import io.github.cluno1.sonorus.features.streaming.presentation.screens.toLibraryArtist
import io.github.cluno1.sonorus.features.streaming.presentation.screens.toLibraryPlaylist
import io.github.cluno1.sonorus.features.streaming.presentation.screens.toLibrarySong
import io.github.cluno1.sonorus.features.streaming.presentation.model.StreamingServiceOptions
import io.github.cluno1.sonorus.features.streaming.presentation.viewmodel.StreamingMusicViewModel
import androidx.core.net.toUri
import io.github.cluno1.sonorus.features.streaming.domain.model.StreamingArtist
import io.github.cluno1.sonorus.features.streaming.domain.model.StreamingAlbum
import io.github.cluno1.sonorus.features.streaming.domain.model.LanSubsonicPlaybackPolicy
import io.github.cluno1.sonorus.features.streaming.domain.model.StreamingPlaylist
import io.github.cluno1.sonorus.features.streaming.domain.model.StreamingServiceId
import io.github.cluno1.sonorus.features.streaming.domain.model.StreamingSong
import io.github.cluno1.sonorus.shared.data.model.Album
import io.github.cluno1.sonorus.shared.data.model.Artist
import io.github.cluno1.sonorus.shared.data.model.Playlist
import io.github.cluno1.sonorus.shared.data.model.Song
import io.github.cluno1.sonorus.shared.data.model.PlaybackLocation
import io.github.cluno1.sonorus.shared.data.model.findAlbumForSong
import io.github.cluno1.sonorus.shared.presentation.components.MediaScanLoader // Add MediaScanLoader import
import io.github.cluno1.sonorus.util.ArtistSeparator
import io.github.cluno1.sonorus.util.HapticUtils
import io.github.cluno1.sonorus.util.HapticType
import io.github.cluno1.sonorus.features.local.presentation.viewmodel.MusicViewModel
import io.github.cluno1.sonorus.features.local.presentation.viewmodel.MusicViewModel.SortOrder
import io.github.cluno1.sonorus.shared.presentation.viewmodel.ThemeViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.EaseOutQuint
import androidx.compose.animation.core.EaseInOutQuart
import androidx.compose.animation.core.EaseInBack
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import io.github.cluno1.sonorus.features.local.presentation.screens.LibraryTab
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState // Redundant, but ensuring it's there
import androidx.compose.material3.OutlinedTextField // Redundant, but ensuring it's there
import androidx.compose.foundation.shape.CircleShape // Redundant, but ensuring it's there
import androidx.compose.ui.text.style.TextAlign // Redundant, but ensuring it's there
import androidx.compose.ui.res.stringResource

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Search : Screen("search")
    object Library : Screen("library?tab={tab}") {
        fun createRoute(tab: LibraryTab = LibraryTab.SONGS): String = "library?tab=${tab.name.lowercase()}"
    }
    object Player : Screen("player")
    object LanMusicUpload : Screen("lan_music_upload")
    object LanSongTags : Screen("lan_song_tags/{songId}") {
        fun createRoute(songId: String): String = "lan_song_tags/${Uri.encode(songId)}"
    }
    object Settings : Screen("settings")
    object CatalogSettings : Screen("catalog_settings")
    object DeviceAdmin : Screen("device_admin")
    object ClientImages : Screen("client_images")
    object DeviceManualMetadata : Screen(
        "device_manual_metadata/{songId}?kind={kind}&artistName={artistName}",
    ) {
        fun createRoute(
            songId: String,
            kind: io.github.cluno1.sonorus.features.local.data.device.DeviceManualMetadataKind,
            artistName: String? = null,
        ): String = "device_manual_metadata/${Uri.encode(songId)}?kind=${kind.name}" +
            "&artistName=${Uri.encode(artistName.orEmpty())}"
    }
    object CatalogScore : Screen("catalog_score/{workId}/{scoreId}/{revisionId}?title={title}&scoreLabel={scoreLabel}&parts={parts}") {
        fun createRoute(
            workId: String,
            scoreId: String,
            revisionId: String,
            title: String,
            scoreLabel: String,
            parts: Int,
        ) = "catalog_score/${Uri.encode(workId)}/${Uri.encode(scoreId)}/${Uri.encode(revisionId)}" +
            "?title=${Uri.encode(title)}&scoreLabel=${Uri.encode(scoreLabel)}&parts=$parts"
    }
    /** issue 107: lyrics of a catalog Work. `songs` absent = unknown, see encodeWorkLyricsSongs. */
    object CatalogWorkLyrics : Screen("catalog_work_lyrics/{workId}?title={title}&songs={songs}") {
        fun createRoute(
            workId: String,
            title: String,
            songs: List<CatalogLibrarySearchSong>?,
        ): String = "catalog_work_lyrics/${Uri.encode(workId)}?title=${Uri.encode(title)}" +
            (songs?.let { "&songs=${Uri.encode(encodeWorkLyricsSongs(it))}" } ?: "")
    }
    /** issue 127: read-only lyrics of a song on a public platform (universal search). */
    object ExternalLyrics : Screen("external_lyrics/{source}/{externalId}?title={title}&artist={artist}") {
        fun createRoute(item: CatalogExternalLyricsItem): String =
            "external_lyrics/${item.source.wireValue}/${Uri.encode(item.externalId)}" +
                "?title=${Uri.encode(item.title)}&artist=${Uri.encode(item.artists.joinToString("、"))}"
    }
    object CatalogTagWorks : Screen("catalog_tag_works?tagKey={tagKey}&label={label}") {
        fun createRoute(tag: CatalogLibraryTag): String =
            "catalog_tag_works?tagKey=${Uri.encode(tag.key)}&label=${Uri.encode(tag.label)}"
    }
    /** issue 124: rooms where several people pick and order a gathering's songs. */
    object Rooms : Screen("rooms")
    object RoomDetail : Screen("room/{roomId}?name={name}") {
        fun createRoute(roomId: String, name: String) = "room/${Uri.encode(roomId)}?name=${Uri.encode(name)}"
    }
    /** issue 154: announcements published by administrators; entered from the home header. */
    object Announcements : Screen("announcements")
    object AnnouncementDetail : Screen("announcement/{announcementId}") {
        fun createRoute(id: String) = "announcement/${Uri.encode(id)}"
    }
    object AddToPlaylist : Screen("add_to_playlist")
    object PlaylistDetail : Screen("playlist/{playlistId}") {
        fun createRoute(playlistId: String) = "playlist/$playlistId"
    }
    object ArtistDetail : Screen("artist/{artistName}") {
        fun createRoute(artistName: String) = "artist/${Uri.encode(artistName)}"
    }
    object AlbumDetail : Screen("album/{albumId}?albumName={albumName}") {
        fun createRoute(albumId: String, albumName: String) = "album/${Uri.encode(albumId)}?albumName=${Uri.encode(albumName)}"
    }
    
    // Tuner Settings Subroutes
    object TunerNotifications : Screen("tuner_notifications_settings")
    object TunerLabs : Screen("tuner_labs_settings")
    val TunerExperimentalFeatures = TunerLabs
    object TunerAbout : Screen("tuner_about_screen")
    object TunerUpdates : Screen("tuner_updates_screen")
    object TunerMediaScan : Screen("tuner_media_scan_settings")
    object TunerPlaylists : Screen("tuner_playlist_settings")
    object TunerApiManagement : Screen("tuner_api_management_settings")
    object TunerCacheManagement : Screen("tuner_cache_management_settings")
    object TunerBackupRestore : Screen("tuner_backup_restore_settings")
    object TunerLibraryTabOrder : Screen("tuner_library_tab_order_settings")
    object TunerThemeCustomization : Screen("tuner_theme_customization_settings")
    object TunerEqualizer : Screen("tuner_equalizer_settings")
    object TunerSleepTimer : Screen("tuner_sleep_timer_settings")
    object TunerCrashLogHistory : Screen("tuner_crash_log_history_settings")
    object TunerQueue : Screen("tuner_queue_settings")
    object TunerPlayback : Screen("tuner_playback_settings")
    object TunerHomeScreen : Screen("tuner_home_screen_settings")
    object TunerExpressiveShapes : Screen("tuner_expressive_shapes_settings")
    object TunerPlayerCustomization : Screen("tuner_player_customization_settings")
    object TunerMiniPlayerCustomization : Screen("tuner_miniplayer_customization_settings")
    object TunerBatterySaver : Screen("tuner_battery_saver_settings")
    object TunerLibrarySettings : Screen("tuner_library_settings")
    object TunerRhythmGuard : Screen("tuner_rhythm_guard_settings")
    object TunerLyrics : Screen("tuner_lyrics_settings")
    object TunerGestures : Screen("tuner_gestures_settings")
    object TunerWidget : Screen("tuner_widget_settings")
    object TunerArtistSeparators : Screen("tuner_artist_separators_settings")
    object TunerGoSettings : Screen("tuner_go_settings")
    object TunerReplayGain : Screen("tuner_replay_gain_settings")
    
    // Stats Screen
    object RhythmStats : Screen("rhythm_stats")
    object Equalizer : Screen("equalizer")
}

/** Opens one manual-metadata destination for a song, even if taps arrive repeatedly. */
fun NavController.navigateToDeviceManualMetadata(
    songId: String,
    kind: io.github.cluno1.sonorus.features.local.data.device.DeviceManualMetadataKind,
    artistName: String? = null,
) {
    val currentEntry = currentBackStackEntry
    val currentSongId = currentEntry?.arguments?.getString("songId")?.let(Uri::decode)
    val currentKind = currentEntry?.arguments?.getString("kind")
    val currentArtistName = currentEntry?.arguments?.getString("artistName")?.let(Uri::decode)
    if (isSameDeviceManualMetadataDestination(
            currentRoute = currentEntry?.destination?.route,
            routePattern = Screen.DeviceManualMetadata.route,
            currentSongId = currentSongId,
            currentKind = currentKind,
            currentArtistName = currentArtistName,
            targetSongId = songId,
            targetKind = kind,
            targetArtistName = artistName,
        )
    ) {
        return
    }
    navigate(Screen.DeviceManualMetadata.createRoute(songId, kind, artistName)) {
        launchSingleTop = true
    }
}

// Streaming detail/service routes hosted inside the unified navigation shell.
private object StreamingRoutes {
    const val ArtistDetail = "streaming_artist/{artistId}?artistName={artistName}"
    const val AlbumDetail = "streaming_album/{albumId}?albumName={albumName}"
    const val PlaylistDetail = "streaming_playlist/{playlistId}"
    const val ServiceSetup = "streaming_service_setup/{serviceId}"
    const val GoSettings = "streaming_go_settings"

    fun artist(artistId: String, artistName: String): String =
        "streaming_artist/${Uri.encode(artistId)}?artistName=${Uri.encode(artistName)}"
    fun album(albumId: String, albumName: String): String =
        "streaming_album/${Uri.encode(albumId)}?albumName=${Uri.encode(albumName)}"
    fun playlist(playlistId: String): String =
        "streaming_playlist/${Uri.encode(playlistId)}"
    fun serviceSetup(serviceId: String): String =
        "streaming_service_setup/${Uri.encode(serviceId)}"
}

private fun StreamingSong.toLocalSong(): Song? {
    val playbackUri = when {
        ProductCapabilities.lanSubsonicOnly ->
            runCatching { LanSubsonicPlaybackPolicy.playbackUri(id).toUri() }.getOrNull() ?: return null
        !streamingUrl.isNullOrBlank() -> (streamingUrl).toUri()
        !previewUrl.isNullOrBlank() -> (previewUrl).toUri()
        else -> ("streaming://track/$id").toUri()
    }

    return Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId.orEmpty(),
        duration = duration,
        uri = playbackUri,
        artworkUri = artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse),
        albumArtist = albumArtist,
        trackNumber = trackNumber ?: 0,
        discNumber = discNumber ?: 1,
        year = year ?: 0,
        genre = genre,
        bitrate = bitrate,
        sampleRate = sampleRate,
        channels = channels,
        codec = codec,
        lanUserTags = lanUserTags.orEmpty(),
    )
}

private fun StreamingSong.toDisplaySong(): Song {
    val playbackUri = when {
        ProductCapabilities.lanSubsonicOnly ->
            LanSubsonicPlaybackPolicy.playbackUri(id).toUri()
        !streamingUrl.isNullOrBlank() -> (streamingUrl).toUri()
        !previewUrl.isNullOrBlank() -> (previewUrl).toUri()
        else -> ("streaming://track/$id").toUri()
    }

    return Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId.orEmpty(),
        duration = duration,
        uri = playbackUri,
        artworkUri = artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse),
        albumArtist = albumArtist,
        trackNumber = trackNumber ?: 0,
        discNumber = discNumber ?: 1,
        year = year ?: 0,
        genre = genre,
        bitrate = bitrate,
        sampleRate = sampleRate,
        channels = channels,
        codec = codec,
        lanUserTags = lanUserTags.orEmpty(),
    )
}

private fun StreamingArtist.toDisplayArtist(
    fallbackName: String,
    songs: List<Song>,
    albums: List<Album>
): Artist {
    return Artist(
        id = id,
        name = name.ifBlank { fallbackName.ifBlank { "Artist" } },
        artworkUri = artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse),
        albums = albums,
        songs = songs,
        numberOfAlbums = if (albumCount > 0) albumCount else albums.size,
        numberOfTracks = if (songCount > 0) songCount else songs.size
    )
}

private fun StreamingPlaylist.toDisplayPlaylist(displaySongs: List<Song>): Playlist {
    return Playlist(
        id = id,
        name = name,
        songs = displaySongs,
        artworkUri = artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse)
    )
}

@Composable
private fun AnimateIn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 300, delayMillis = 50),
        label = "alpha"
    )

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    Box(
        modifier = modifier.graphicsLayer(
            alpha = alpha,
            scaleX = scale,
            scaleY = scale
        )
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun LocalNavigation(
    navController: NavHostController = rememberNavController(),
    viewModel: MusicViewModel = viewModel(),
    themeViewModel: ThemeViewModel = viewModel(),
    appSettings: io.github.cluno1.sonorus.shared.data.model.AppSettings // Add appSettings parameter
) {
    val miniPlayerThemeId by appSettings.miniPlayerThemeId.collectAsState()
    val respectAlbumOnPlay by appSettings.respectAlbumOnPlay.collectAsState()
    // Collect state from ViewModel
    val songs by viewModel.filteredSongs.collectAsState() // Use filtered songs to exclude blacklisted ones
    val allSongs by viewModel.songs.collectAsState() // Keep all songs for specific cases
    val albums by viewModel.filteredAlbums.collectAsState() // Use filtered albums to exclude albums with all songs blacklisted
    val artists by viewModel.filteredArtists.collectAsState() // Use filtered artists to exclude artists with all songs blacklisted
    val playlists by viewModel.playlists.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val showLyrics by viewModel.showLyrics.collectAsState()
    val showOnlineOnlyLyrics by viewModel.showOnlineOnlyLyrics.collectAsState()
    val lyrics by viewModel.currentLyrics.collectAsState()
    val isLoadingLyrics by viewModel.isLoadingLyrics.collectAsState()
    val useExperimentalPlayerUi by appSettings.useExperimentalPlayerUi.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val currentDevice by viewModel.currentDevice.collectAsState()
    val isMediaScanning by viewModel.isMediaScanning.collectAsState() // Add media scanning state

    // Theme state
    val useSystemTheme by themeViewModel.useSystemTheme.collectAsState()
    val darkMode by themeViewModel.darkMode.collectAsState()
    
    // Library tab order settings - used to determine first visible tab
    val libraryTabOrder by appSettings.libraryTabOrder.collectAsState()
    val hiddenLibraryTabs by appSettings.hiddenLibraryTabs.collectAsState()
    
    // Compute the first visible tab based on user's tab order (respecting hidden tabs)
    val firstVisibleLibraryTab = remember(libraryTabOrder, hiddenLibraryTabs) {
        val firstVisibleId = libraryTabOrder.firstOrNull { !hiddenLibraryTabs.contains(it) }
        when (firstVisibleId) {
            "SONGS" -> LibraryTab.SONGS
            "PLAYLISTS" -> LibraryTab.PLAYLISTS
            "ALBUMS" -> LibraryTab.ALBUMS
            "ARTISTS" -> LibraryTab.ARTISTS
            "SCORES" -> LibraryTab.SCORES
            "EXPLORER" -> LibraryTab.EXPLORER
            else -> LibraryTab.SONGS // Default fallback
        }
    }
    
    // Default landing screen
    val defaultScreen by appSettings.defaultScreen.collectAsState()
    val floatingNavigationBar by appSettings.floatingNavigationBar.collectAsState()
    val startDestination = when (defaultScreen) {
        "library" -> Screen.Library.createRoute(firstVisibleLibraryTab)
        else -> Screen.Home.route
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val windowSizeClass = calculateWindowSizeClass(context as android.app.Activity)
    val postureState by rememberDevicePosture()
    val isTablet = windowSizeClass.widthSizeClass >= WindowWidthSizeClass.Medium || postureState is DevicePosture.Book || postureState is DevicePosture.Separated

    val onPlayPause = { viewModel.togglePlayPause() }
    val onSkipNext = { viewModel.skipToNext() }
    val onSkipPrevious = { viewModel.skipToPrevious() }
    val onSeek = { value: Float -> viewModel.seekTo(value) }
    val onLyricsSeek: (Long) -> Unit = { timestampMs ->
        // Use the timestamp-based seekTo method directly for lyrics and auto-play if paused
        Log.d("RhythmNavigation", "Lyrics seek: timestampMs=$timestampMs")
        viewModel.seekTo(timestampMs, autoPlayIfPaused = true)
    }
    val onPlaySong = { song: io.github.cluno1.sonorus.shared.data.model.Song -> viewModel.playSong(song) }
    val onPlayAlbum = { album: io.github.cluno1.sonorus.shared.data.model.Album -> viewModel.playAlbum(album) }
    val onPlayAlbumShuffled = { album: io.github.cluno1.sonorus.shared.data.model.Album -> viewModel.playAlbumShuffled(album) }
    val onPlayArtist = { artist: io.github.cluno1.sonorus.shared.data.model.Artist -> viewModel.playArtist(artist) }
    val onPlayPlaylist =
        { playlist: io.github.cluno1.sonorus.shared.data.model.Playlist -> viewModel.playPlaylist(playlist) }
    val onPlayPlaylistShuffled = { playlist: io.github.cluno1.sonorus.shared.data.model.Playlist -> viewModel.playPlaylistShuffled(playlist) }
    val onToggleShuffle = { viewModel.toggleShuffle() }
    val onToggleRepeat = { viewModel.toggleRepeatMode() }
    val onToggleFavorite = { viewModel.toggleFavorite() }

    // Player click navigates to full player screen
    val onPlayerClick = {
        navController.navigate(Screen.Player.route) {
            launchSingleTop = true
        }
    }

    // Track current destination for hiding navigation bar on player screen
    var currentRoute by remember { mutableStateOf(Screen.Home.route) }

    // Update current route when destination changes
    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collect { backStackEntry ->
            currentRoute = backStackEntry.destination.route ?: Screen.Home.route
            val routeBase = currentRoute.substringBefore("?")
            // Update selectedTab based on current route
            when {
                currentRoute == Screen.Home.route -> selectedTab = 0
                routeBase == Screen.Library.route.substringBefore("?") -> selectedTab = 1
            }
        }
    }

    // Consume pending startup route from shared settings handoff and navigate if valid.
    LaunchedEffect(navController, appSettings) {
        val pendingRoute = appSettings.consumeInitialStreamingRoute()
        if (!pendingRoute.isNullOrBlank() &&
            ProductRoutePolicy.allowsInitialNavigationRoute(
                pendingRoute,
                ProductCapabilities.catalogOnly,
                ProductCapabilities.lanSubsonicOnly,
            )
        ) {
            val isValidLocalRoute = pendingRoute == Screen.Home.route ||
                pendingRoute == Screen.Search.route ||
                pendingRoute == Screen.Player.route ||
                pendingRoute == Screen.Settings.route ||
                pendingRoute == Screen.DeviceAdmin.route ||
                pendingRoute == Screen.RhythmStats.route ||
                pendingRoute.startsWith(Screen.Library.route.substringBefore("?")) ||
                pendingRoute.startsWith("playlist/") ||
                pendingRoute.startsWith("artist/") ||
                (!ProductCapabilities.catalogOnly && (
                    pendingRoute.startsWith("streaming_artist/") ||
                        pendingRoute.startsWith("streaming_album/") ||
                        pendingRoute.startsWith("streaming_playlist/") ||
                        pendingRoute.startsWith("streaming_service_setup/") ||
                        pendingRoute == StreamingRoutes.GoSettings
                    )) ||
                (ProductCapabilities.lanSubsonicOnly &&
                    pendingRoute == StreamingRoutes.serviceSetup(StreamingServiceId.SUBSONIC))

            if (isValidLocalRoute) {
                navController.navigate(pendingRoute) {
                    launchSingleTop = true
                }
            }
        }
    }

    val isLibraryRoute = remember(currentRoute) {
        currentRoute.substringBefore("?") == Screen.Library.route.substringBefore("?")
    }

    var isMiniPlayerDismissed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentSong?.id, isPlaying) {
        if (currentSong != null && isPlaying) {
            isMiniPlayerDismissed = false
        }
    }

    // Provide dynamic mini-player padding with comprehensive navigation handling
    val showMiniPlayer =
        currentSong != null &&
            !isMiniPlayerDismissed &&
            currentRoute != Screen.Player.route &&
            currentRoute != Screen.Search.route
    val showNavBar = remember(currentRoute) {
        currentRoute == Screen.Home.route ||
            isLibraryRoute ||
            currentRoute == Screen.Rooms.route ||
            currentRoute == Screen.Search.route ||
            currentRoute == Screen.Settings.route ||
            currentRoute == Screen.RhythmStats.route
    }
    val showBottomNav = remember(currentRoute, floatingNavigationBar) {
        if (floatingNavigationBar) {
            currentRoute == Screen.Home.route || isLibraryRoute || currentRoute == Screen.Rooms.route
        } else {
            currentRoute == Screen.Home.route ||
                isLibraryRoute ||
                currentRoute == Screen.Rooms.route ||
                currentRoute == Screen.Settings.route
        }
    }
    
    val systemNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val miniPlayerBottomPadding by animateDpAsState(
        targetValue = if (!isTablet) {
            val miniPlayerHeight = if (miniPlayerThemeId == "EXPRESSIVE") 84.dp else 96.dp
            val bottomNavigationHeight = if (floatingNavigationBar) MusicDimensions.bottomNavigationHeight else 80.dp
            val basePadding = when {
                showBottomNav && showMiniPlayer -> {
                    if (floatingNavigationBar) {
                        bottomNavigationHeight + 16.dp + miniPlayerHeight + 16.dp
                    } else {
                        bottomNavigationHeight + miniPlayerHeight + 16.dp
                    }
                }
                showBottomNav -> {
                    if (floatingNavigationBar) bottomNavigationHeight + 16.dp else bottomNavigationHeight
                }
                showMiniPlayer -> miniPlayerHeight + 16.dp
                else -> 0.dp
            }
            basePadding + systemNavBarPadding
        } else {
            if (showMiniPlayer) {
                val miniPlayerHeight = if (miniPlayerThemeId == "EXPRESSIVE") 84.dp else 96.dp
                miniPlayerHeight + 16.dp + systemNavBarPadding
            } else {
                0.dp
            }
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "local_miniplayer_bottom_padding"
    )
    val tabletContentStartPadding by animateDpAsState(
        targetValue = if (isTablet && showNavBar) {
            if (floatingNavigationBar) 96.dp else 84.dp
        } else {
            0.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "local_tablet_content_start_padding"
    )

    // issue 169: the app-wide host state; RhythmMessageHost at the Activity root renders it on every screen.
    val snackbarHostState = RhythmMessages.hostState
    val coroutineScope = rememberCoroutineScope()
    val miniPlayerPaddingValues = PaddingValues(bottom = miniPlayerBottomPadding.coerceAtLeast(0.dp))
    LaunchedEffect(miniPlayerBottomPadding) {
        RhythmMessages.setBottomInset("main", miniPlayerBottomPadding.coerceAtLeast(0.dp))
    }
    DisposableEffect(Unit) {
        onDispose { RhythmMessages.clearBottomInset("main") }
    }

    CompositionLocalProvider(LocalMiniPlayerPadding provides miniPlayerPaddingValues) {
        if (isTablet) {
            val showDockedRail = showNavBar && !floatingNavigationBar
            val tabletContainerColor = MaterialTheme.colorScheme.surfaceContainer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (showDockedRail) tabletContainerColor else Color.Transparent)
            ) {
                // Main content wrapped in Scaffold (without bottom nav)
                LocalNavigationContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = tabletContentStartPadding)
                        .then(
                            if (showDockedRail) {
                                Modifier.clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
                            } else Modifier
                        ),
                    navController = navController,
                    viewModel = viewModel,
                    themeViewModel = themeViewModel,
                    appSettings = appSettings,
                    snackbarHostState = snackbarHostState,
                    coroutineScope = coroutineScope,
                    currentSong = currentSong,
                    currentRoute = currentRoute,
                    isPlaying = isPlaying,
                    progress = { progress },
                    onPlayPause = onPlayPause,
                    onPlayerClick = onPlayerClick,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                    onMiniPlayerDismiss = {
                        isMiniPlayerDismissed = true
                        if (isPlaying) {
                            onPlayPause()
                        }
                        viewModel.clearQueue()
                    },
                    showMiniPlayer = showMiniPlayer,
                    showBottomNav = false,
                    isTablet = true,
                    startDestination = startDestination,
                    songs = songs,
                    allSongs = allSongs,
                    albums = albums,
                    artists = artists,
                    playlists = playlists,
                    isShuffleEnabled = isShuffleEnabled,
                    repeatMode = repeatMode,
                    isFavorite = isFavorite,
                    sortOrder = sortOrder,
                    showLyrics = showLyrics,
                    showOnlineOnlyLyrics = showOnlineOnlyLyrics,
                    lyrics = lyrics,
                    isLoadingLyrics = isLoadingLyrics,
                    recentlyPlayed = recentlyPlayed,
                    currentDevice = currentDevice,
                    isMediaScanning = isMediaScanning,
                    useSystemTheme = useSystemTheme,
                    darkMode = darkMode,
                    useExperimentalPlayerUi = useExperimentalPlayerUi,
                    libraryTabOrder = libraryTabOrder,
                    hiddenLibraryTabs = hiddenLibraryTabs,
                    firstVisibleLibraryTab = firstVisibleLibraryTab,
                    onPlaySong = onPlaySong,
                    onPlayAlbum = onPlayAlbum,
                    onPlayAlbumShuffled = onPlayAlbumShuffled,
                    onPlayArtist = onPlayArtist,
                    onPlayPlaylist = onPlayPlaylist,
                    onPlayPlaylistShuffled = onPlayPlaylistShuffled,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat,
                    onToggleFavorite = onToggleFavorite,
                    onSeek = onSeek,
                    onLyricsSeek = onLyricsSeek
                )

                AnimatedVisibility(
                    visible = showNavBar,
                    enter = slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ),
                    exit = slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeOut(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                ) {
                    LocalNavigationRail(
                        currentRoute = currentRoute,
                        navController = navController,
                        firstVisibleLibraryTab = firstVisibleLibraryTab,
                        context = context,
                        haptic = haptic,
                        isFloating = floatingNavigationBar
                    )
                }
            }
        } else {
            // Main content wrapped in Scaffold for phone
            LocalNavigationContent(
                modifier = Modifier.fillMaxSize(),
                navController = navController,
                viewModel = viewModel,
                themeViewModel = themeViewModel,
                appSettings = appSettings,
                snackbarHostState = snackbarHostState,
                coroutineScope = coroutineScope,
                currentSong = currentSong,
                currentRoute = currentRoute,
                isPlaying = isPlaying,
                progress = { progress },
                onPlayPause = onPlayPause,
                onPlayerClick = onPlayerClick,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onMiniPlayerDismiss = {
                    isMiniPlayerDismissed = true
                    if (isPlaying) {
                        onPlayPause()
                    }
                    viewModel.clearQueue()
                },
                showMiniPlayer = showMiniPlayer,
                showBottomNav = showBottomNav,
                isTablet = false,
                startDestination = startDestination,
                songs = songs,
                allSongs = allSongs,
                albums = albums,
                artists = artists,
                playlists = playlists,
                isShuffleEnabled = isShuffleEnabled,
                repeatMode = repeatMode,
                isFavorite = isFavorite,
                sortOrder = sortOrder,
                showLyrics = showLyrics,
                showOnlineOnlyLyrics = showOnlineOnlyLyrics,
                lyrics = lyrics,
                isLoadingLyrics = isLoadingLyrics,
                recentlyPlayed = recentlyPlayed,
                currentDevice = currentDevice,
                isMediaScanning = isMediaScanning,
                useSystemTheme = useSystemTheme,
                darkMode = darkMode,
                useExperimentalPlayerUi = useExperimentalPlayerUi,
                libraryTabOrder = libraryTabOrder,
                hiddenLibraryTabs = hiddenLibraryTabs,
                firstVisibleLibraryTab = firstVisibleLibraryTab,
                onPlaySong = onPlaySong,
                onPlayAlbum = onPlayAlbum,
                onPlayAlbumShuffled = onPlayAlbumShuffled,
                onPlayArtist = onPlayArtist,
                onPlayPlaylist = onPlayPlaylist,
                onPlayPlaylistShuffled = onPlayPlaylistShuffled,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                onToggleFavorite = onToggleFavorite,
                onSeek = onSeek,
                onLyricsSeek = onLyricsSeek
            )
        }
    }
    
}

@Composable
private fun LocalNavigationContent(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    viewModel: MusicViewModel,
    themeViewModel: ThemeViewModel,
    appSettings: io.github.cluno1.sonorus.shared.data.model.AppSettings,
    snackbarHostState: SnackbarHostState,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    currentSong: io.github.cluno1.sonorus.shared.data.model.Song?,
    currentRoute: String,
    isPlaying: Boolean,
    progress: () -> Float,
    onPlayPause: () -> Unit,
    onPlayerClick: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onMiniPlayerDismiss: () -> Unit,
    showMiniPlayer: Boolean,
    showBottomNav: Boolean,
    isTablet: Boolean,
    startDestination: String,
    songs: List<io.github.cluno1.sonorus.shared.data.model.Song>,
    allSongs: List<io.github.cluno1.sonorus.shared.data.model.Song>,
    albums: List<io.github.cluno1.sonorus.shared.data.model.Album>,
    artists: List<io.github.cluno1.sonorus.shared.data.model.Artist>,
    playlists: List<io.github.cluno1.sonorus.shared.data.model.Playlist>,
    isShuffleEnabled: Boolean,
    repeatMode: Int,
    isFavorite: Boolean,
    sortOrder: MusicViewModel.SortOrder,
    showLyrics: Boolean,
    showOnlineOnlyLyrics: Boolean,
    lyrics: io.github.cluno1.sonorus.shared.data.model.LyricsData?,
    isLoadingLyrics: Boolean,
    recentlyPlayed: List<io.github.cluno1.sonorus.shared.data.model.Song>,
    currentDevice: PlaybackLocation?,
    isMediaScanning: Boolean,
    useSystemTheme: Boolean,
    darkMode: Boolean,
    useExperimentalPlayerUi: Boolean,
    libraryTabOrder: List<String>,
    hiddenLibraryTabs: Set<String>,
    firstVisibleLibraryTab: LibraryTab,
    onPlaySong: (io.github.cluno1.sonorus.shared.data.model.Song) -> Unit,
    onPlayAlbum: (io.github.cluno1.sonorus.shared.data.model.Album) -> Unit,
    onPlayAlbumShuffled: (io.github.cluno1.sonorus.shared.data.model.Album) -> Unit,
    onPlayArtist: (io.github.cluno1.sonorus.shared.data.model.Artist) -> Unit,
    onPlayPlaylist: (io.github.cluno1.sonorus.shared.data.model.Playlist) -> Unit,
    onPlayPlaylistShuffled: (io.github.cluno1.sonorus.shared.data.model.Playlist) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSeek: (Float) -> Unit,
    onLyricsSeek: (Long) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val catalogViewModel: CatalogViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val catalogState by catalogViewModel.state.collectAsState()
    val localLibraryInitialized by viewModel.isInitialized.collectAsState()
    val activeCatalogItem by viewModel.catalogNowPlaying.collectAsState()
    LaunchedEffect(activeCatalogItem?.renditionId, catalogState.songs) {
        val active = activeCatalogItem ?: return@LaunchedEffect
        val refreshed = catalogState.songs.firstOrNull { it.renditionId == active.renditionId }
            ?: return@LaunchedEffect
        viewModel.refreshCatalogNowPlayingMetadata(
            RhythmNowPlayingItem(
                workId = refreshed.workId,
                arrangementId = refreshed.arrangementId,
                renditionId = refreshed.renditionId,
                renditionRevision = refreshed.renditionRevision,
                assetId = active.assetId,
                title = refreshed.title,
                subtitle = refreshed.artist ?: context.getString(R.string.unknown_artist),
                lyrics = refreshed.lyrics,
                lyricsLanguage = refreshed.lyricsLanguage,
                lyricsTranslations = refreshed.lyricsTranslations,
                lyricsFormats = refreshed.lyricsFormats,
                lyricsSourceImages = refreshed.lyricsSourceImages.orEmpty(),
            ),
        )
    }
    var activeCatalogScoreAvailable by remember(activeCatalogItem?.workId) {
        mutableStateOf(false)
    }
    LaunchedEffect(activeCatalogItem?.workId) {
        val item = activeCatalogItem ?: return@LaunchedEffect
        val bundle = catalogState.selectedBundle
            ?.takeIf { it.work.id == item.workId }
            ?: catalogViewModel.loadWork(item.workId).getOrNull()
        activeCatalogScoreAvailable = bundle?.arrangements
            ?.firstOrNull { it.id == item.arrangementId }
            ?.scores
            ?.any { (it.headRevisionId ?: it.publishedRevisionId) != null }
            ?: false
    }
    val catalogSongs = remember(catalogState.songs, catalogState.serverUrl) {
        catalogState.songs.map { it.toRhythmSong(catalogState.serverUrl) }
    }
    val catalogAlbums = remember(catalogState.albums, catalogState.serverUrl) {
        catalogState.albums.map { it.toRhythmAlbum(catalogState.serverUrl) }
    }
    val catalogSongByDisplayId = remember(catalogState.songs) {
        catalogState.songs.associateBy { "rhythm-catalog:rendition:${it.renditionId}" }
    }
    LaunchedEffect(catalogState.error) {
        catalogState.error?.let { message ->
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (catalogState.reenrollmentRequired) context.getString(R.string.msg_nav_reenroll) else null,
            )
            if (catalogState.reenrollmentRequired && result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                navController.navigate(Screen.CatalogSettings.route) { launchSingleTop = true }
            }
        }
    }

    val catalogQueueEntryForSong: (Song) -> RhythmQueueEntry? = { displaySong ->
        catalogSongByDisplayId[displaySong.id.toStableCatalogSongId()]?.let { song ->
            RhythmQueueEntry(
                nowPlaying = RhythmNowPlayingItem(
                    workId = song.workId,
                    arrangementId = song.arrangementId,
                    renditionId = song.renditionId,
                    renditionRevision = song.renditionRevision,
                    assetId = null,
                    title = song.title,
                    subtitle = song.artist ?: context.getString(R.string.unknown_artist),
                    lyrics = song.lyrics,
                    lyricsLanguage = song.lyricsLanguage,
                    lyricsTranslations = song.lyricsTranslations,
                    lyricsFormats = song.lyricsFormats,
                    lyricsSourceImages = song.lyricsSourceImages.orEmpty(),
                ),
                playback = CatalogPlaybackItem(
                    renditionId = song.renditionId,
                    assetId = null,
                    title = song.title,
                    artist = song.artist ?: context.getString(R.string.unknown_artist),
                    arrangementName = song.albumTitle,
                    playbackUrl = CatalogPlaybackPolicy.deferredUri(song.renditionId),
                    cacheKey = null,
                    mediaType = "audio/mpeg",
                    durationMs = song.durationMs ?: 0L,
                    albumId = song.albumId,
                    artworkUrl = CatalogPlaybackPolicy.resolveAutomaticArtworkUrl(
                        song.coverUrl,
                        catalogState.serverUrl,
                    ),
                ),
            )
        } ?: displaySong.takeIf(Song::isCatalogLibrarySong)?.let { recentSong ->
            val stableId = recentSong.id.toStableCatalogSongId()
            val renditionId = stableId.removePrefix(CATALOG_SONG_ID_PREFIX)
            RhythmQueueEntry(
                nowPlaying = RhythmNowPlayingItem(
                    workId = "",
                    arrangementId = recentSong.albumId,
                    renditionId = renditionId,
                    assetId = null,
                    title = recentSong.title,
                    subtitle = recentSong.artist,
                ),
                playback = CatalogPlaybackItem(
                    renditionId = renditionId,
                    assetId = null,
                    title = recentSong.title,
                    artist = recentSong.artist,
                    arrangementName = recentSong.album,
                    playbackUrl = CatalogPlaybackPolicy.deferredUri(renditionId),
                    cacheKey = null,
                    mediaType = recentSong.codec?.takeIf(CatalogPlaybackPolicy::isPlayableMediaType)
                        ?: "audio/mpeg",
                    durationMs = recentSong.duration,
                    albumId = recentSong.albumId,
                    artworkUrl = recentSong.artworkUri?.toString(),
                ),
            )
        }
    }
    val playCatalogQueue: (List<Song>, Int, Boolean) -> Unit = playQueue@{ requestedSongs, startIndex, shuffle ->
        if (requestedSongs.isEmpty()) {
            return@playQueue
        } else {
            val validStartIndex = startIndex.coerceIn(requestedSongs.indices)
            val orderedSongs = if (shuffle) requestedSongs.shuffled() else requestedSongs
            val effectiveStartIndex = if (shuffle) 0 else validStartIndex
            val missingCatalogIdentity = orderedSongs.any {
                it.isCatalogLibrarySong() && catalogQueueEntryForSong(it) == null
            }
            if (missingCatalogIdentity) {
                RhythmMessages.error(context, R.string.msg_nav_catalog_identity_expired)
            } else {
                val entries = orderedSongs.mapNotNull(catalogQueueEntryForSong)
                viewModel.playUnifiedQueue(
                    songs = orderedSongs,
                    catalogEntries = entries,
                    startIndex = effectiveStartIndex,
                    shuffle = false,
                )
                navController.navigate(Screen.Player.route) { launchSingleTop = true }
            }
        }
    }
    // issue 162: every single-song tap inserts the song after the playing one and plays it now;
    // only "play all" / "shuffle" on a collection go through playCatalogQueue and replace the queue.
    val playSongNowInPlace: (Song) -> Boolean = playNow@{ song ->
        if (song.isCatalogLibrarySong()) {
            val entry = catalogQueueEntryForSong(song)
            if (entry == null) {
                RhythmMessages.error(context, R.string.msg_nav_catalog_identity_expired)
                return@playNow false
            }
            viewModel.playSongNow(song, entry)
        } else {
            viewModel.playSongNow(song)
        }
        true
    }
    val playNativeSong: (Song) -> Unit = { song ->
        if (playSongNowInPlace(song)) {
            navController.navigate(Screen.Player.route) { launchSingleTop = true }
        }
    }
    // A fixed startup delay can expire before MediaController connects on a cold launch.
    val playerConnected by viewModel.serviceConnected.collectAsState()
    LaunchedEffect(playerConnected, catalogState.configured, localLibraryInitialized, songs) {
        if (!playerConnected || !appSettings.queuePersistenceEnabled.value ||
            appSettings.savedQueue.value.isNotEmpty()
        ) return@LaunchedEffect
        if (viewModel.currentSong.value != null &&
            (viewModel.catalogQueue.value.isNotEmpty() ||
                viewModel.currentQueue.value.songs.none { it.isCatalogLibrarySong() })
        ) return@LaunchedEffect
        catalogViewModel.restoreQueue(songs, localLibraryInitialized, appSettings.recentlyPlayedSongCache.value)
            .onFailure { Log.w("LocalNavigation", "Cannot restore saved playback queue", it) }
            .getOrNull()?.let { restored ->
                viewModel.restoreUnifiedQueue(
                    restored.songs,
                    restored.catalogEntries,
                    restored.currentIndex,
                    restored.positionMs,
                )
            }
    }

    val appMode by appSettings.appMode.collectAsState()
    val isStreamingMode = appMode == "STREAMING" && !ProductCapabilities.lanSubsonicOnly
    val floatingNavigationBar by appSettings.floatingNavigationBar.collectAsState()
    val streamingMusicViewModel: StreamingMusicViewModel = viewModel()
    val streamingSessions by streamingMusicViewModel.serviceSessions.collectAsState()
    val streamingLikedSongs by streamingMusicViewModel.likedSongs.collectAsState()
    val streamingSavedPlaylists by streamingMusicViewModel.savedPlaylists.collectAsState()
    val streamingSavedAlbums by streamingMusicViewModel.savedAlbums.collectAsState()
    val streamingNewReleases by streamingMusicViewModel.newReleases.collectAsState()
    val streamingRecommendations by streamingMusicViewModel.recommendations.collectAsState()
    val streamingSearchResults by streamingMusicViewModel.searchResults.collectAsState()
    val streamingDownloadedSongs by streamingMusicViewModel.downloadedSongs.collectAsState()
    val streamingFollowedArtists by streamingMusicViewModel.followedArtists.collectAsState()
    val streamingAllSongs by streamingMusicViewModel.allSongs.collectAsState()
    val streamingCurrentSong by streamingMusicViewModel.currentSong.collectAsState()
    val streamingLikedSongIds = remember(streamingLikedSongs) {
        streamingLikedSongs.map { it.id }.toSet()
    }
    val streamingAlbumCatalog = remember(streamingSavedAlbums, streamingNewReleases) {
        (streamingSavedAlbums + streamingNewReleases).distinctBy { it.id }
    }
    val playbackStatsSummary by viewModel.playbackStatsSummary.collectAsState()
    val listeningTime by viewModel.listeningTime.collectAsState()

    var showStreamingAddToPlaylist by remember { mutableStateOf(false) }
    var selectedStreamingSongForPlaylist by remember { mutableStateOf<StreamingSong?>(null) }
    val onStreamingAddSongToPlaylist: (StreamingSong) -> Unit = { song ->
        selectedStreamingSongForPlaylist = song
        showStreamingAddToPlaylist = true
    }

    val streamingIsLoading by streamingMusicViewModel.isLoading.collectAsState()
    val streamingError by streamingMusicViewModel.error.collectAsState()
    val selectedStreamingService by appSettings.streamingService.collectAsState()
    val streamingServiceId = remember(selectedStreamingService) {
        StreamingServiceOptions.defaults.firstOrNull { it.id == selectedStreamingService }?.id
            ?: selectedStreamingService
    }
    val streamingServiceName = remember(streamingServiceId) {
        StreamingServiceOptions.defaults.firstOrNull { it.id == streamingServiceId }
            ?.let { context.getString(it.nameRes) }
            ?: streamingServiceId
    }
    val streamingServiceConnected = remember(streamingSessions, streamingServiceId) {
        streamingSessions[streamingServiceId]?.isConnected == true
    }
    val streamingSongById = remember(
        streamingAllSongs,
        streamingRecommendations,
        streamingLikedSongs,
        streamingDownloadedSongs,
    ) {
        (streamingAllSongs + streamingRecommendations + streamingLikedSongs + streamingDownloadedSongs)
            .distinctBy { it.id }
            .associateBy { it.id }
    }
    val playStreamingMappedQueue: (List<io.github.cluno1.sonorus.shared.data.model.Song>, Int, Boolean) -> Unit =
        { mappedSongs, startIndex, shuffle ->
            val originals = mappedSongs.mapNotNull { streamingSongById[it.id] }
            if (originals.isNotEmpty()) {
                streamingMusicViewModel.playQueue(originals, startIndex, shuffle)
            }
        }
    // issue 162: public-music single-song tap, same rule as playNativeSong.
    val playStreamingSongNow: (StreamingSong) -> Unit = { streamingSong ->
        streamingMusicViewModel.playSongNow(streamingSong, viewModel)
        navController.navigate(Screen.Player.route) { launchSingleTop = true }
    }
    val streamingMappedSongs = remember(streamingAllSongs, streamingRecommendations, streamingLikedSongs) {
        val source = if (ProductCapabilities.lanSubsonicOnly) {
            streamingAllSongs
        } else {
            streamingRecommendations + streamingLikedSongs
        }
        source.distinctBy { it.id }.map { it.toLibrarySong() }
    }
    val streamingMappedAlbums = remember(streamingSavedAlbums, streamingNewReleases, streamingMappedSongs) {
        val source = if (ProductCapabilities.lanSubsonicOnly) {
            streamingSavedAlbums
        } else {
            streamingNewReleases
        }
        source.map { album ->
            album.toLibraryAlbum(streamingMappedSongs.filter { it.albumId == album.id })
        }
    }
    val streamingMappedArtists = remember(streamingFollowedArtists) {
        streamingFollowedArtists.map {
            it.toLibraryArtist(
                librarySongs = emptyList(),
                libraryAlbums = emptyList(),
                separatorEnabled = false,
                separatorDelimiters = ""
            )
        }
    }
    val streamingMappedPlaylists = remember(streamingSavedPlaylists) {
        streamingSavedPlaylists.map { it.toLibraryPlaylist(context) }
    }

    val nativeSongs = remember(songs, catalogSongs, streamingMappedSongs) {
        UnifiedLibraryPolicy.mergeById(
            songs, catalogSongs,
            if (ProductCapabilities.lanSubsonicOnly) streamingMappedSongs else emptyList(),
            id = Song::id,
        )
    }
    val nativeAlbums = remember(albums, catalogAlbums, streamingMappedAlbums) {
        UnifiedLibraryPolicy.mergeById(
            albums, catalogAlbums,
            if (ProductCapabilities.lanSubsonicOnly) streamingMappedAlbums else emptyList(),
            id = { it.id },
        )
    }
    // issue 158: the library shows only local and catalog albums; public ones stay in the carousel.
    val libraryAlbums = remember(albums, catalogAlbums) {
        UnifiedLibraryPolicy.mergeById(albums, catalogAlbums, id = { it.id })
    }
    val discoverPlaylists by streamingMusicViewModel.discoverPlaylists.collectAsState()
    val discoverSongs by streamingMusicViewModel.discoverSongs.collectAsState()
    val discoverLoadingIds by streamingMusicViewModel.discoverLoadingIds.collectAsState()
    val discoverLabel = context.getString(R.string.public_music_discover_label)
    val discoverLoadFailed = context.getString(R.string.public_music_discover_load_failed)
    val discoverAlbums = remember(discoverPlaylists, discoverSongs, discoverLabel) {
        discoverPlaylists.map { playlist ->
            val id = DiscoverPlaylistIds.encode(playlist.sourceId, playlist.externalId)
            val loaded = discoverSongs[id].orEmpty().map { it.toLibrarySong() }
            Album(
                id = id,
                title = playlist.name,
                artist = discoverLabel,
                artworkUri = playlist.artworkUrl?.let(Uri::parse),
                songs = loaded,
                numberOfSongs = if (loaded.isEmpty()) playlist.songCount else loaded.size,
            )
        }
    }
    // issue 167: playlists found by name in search; kept out of the home carousel.
    val foundPublicPlaylists by streamingMusicViewModel.foundPublicPlaylists.collectAsState()
    val foundPublicAlbums = remember(foundPublicPlaylists, discoverSongs, discoverLabel) {
        foundPublicPlaylists.map { (id, playlist) ->
            val loaded = discoverSongs[id].orEmpty().map { it.toLibrarySong() }
            Album(
                id = id,
                title = playlist.name,
                artist = discoverLabel,
                artworkUri = playlist.artworkUrl?.let(Uri::parse),
                songs = loaded,
                numberOfSongs = if (loaded.isEmpty()) playlist.songCount else loaded.size,
            )
        }
    }
    val carouselGroups = remember(libraryAlbums, discoverAlbums, streamingMappedAlbums) {
        listOf(libraryAlbums, discoverAlbums, streamingMappedAlbums)
    }
    val loadDiscoverAlbum: (String, (List<Song>) -> Unit) -> Unit = { id, onLoaded ->
        streamingMusicViewModel.loadDiscoverPlaylist(id) { songs ->
            if (songs.isEmpty()) {
                coroutineScope.launch { snackbarHostState.showSnackbar(discoverLoadFailed) }
            } else {
                onLoaded(songs.map { it.toLibrarySong() })
            }
        }
    }
    val openNativeAlbum: (Album) -> Unit = { album ->
        navController.navigate(Screen.AlbumDetail.createRoute(album.id, album.title)) {
            launchSingleTop = true
        }
    }
    // issue 107: entries from the lyrics / number search results and the work lyrics page.
    val openCatalogWorkLyrics: (String, String, List<CatalogLibrarySearchSong>?) -> Unit = { workId, title, workSongs ->
        navController.navigate(Screen.CatalogWorkLyrics.createRoute(workId, title, workSongs)) {
            launchSingleTop = true
        }
    }
    val openCatalogWorkSong: (CatalogLibrarySearchSong) -> Unit = { searchSong ->
        val nativeSong = nativeSongs.firstOrNull { it.id == "$CATALOG_SONG_ID_PREFIX${searchSong.renditionId}" }
        val nativeAlbum = nativeAlbums.firstOrNull { it.id == searchSong.albumId }
        when {
            nativeSong != null -> playNativeSong(nativeSong)
            nativeAlbum != null -> openNativeAlbum(nativeAlbum)
            else -> {
                if (catalogState.configured) catalogViewModel.refreshLibrary()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.work_lyrics_song_unavailable))
                }
            }
        }
    }
    val openCatalogWorkScore: (String) -> Unit = { workId ->
        val scoreWork = catalogState.scoreWorks.firstOrNull { it.workId == workId }
        val option = scoreWork?.currentScoreOption()
        if (scoreWork != null && option != null) {
            navController.navigate(
                Screen.CatalogScore.createRoute(
                    scoreWork.workId,
                    option.scoreId,
                    option.revisionId,
                    scoreWork.title,
                    option.scoreLabel,
                    option.partCount,
                )
            )
        } else {
            if (catalogState.configured) catalogViewModel.refreshLibrary()
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.work_lyrics_score_unavailable))
            }
        }
    }
    // issue 169: a whole collection in one batch, page order, one message. Catalog songs need their queue
    // entry; one whose identity expired is skipped and counted in the message instead of failing silently.
    val queueNativeSongs: (List<Song>, Boolean) -> Unit = { songs, playNext ->
        queueWholeCollection(songs, toItem = { song ->
            if (song.isCatalogLibrarySong()) {
                catalogQueueEntryForSong(song)?.let { QueueAppendItem<Song, RhythmQueueEntry>(song, it) }
            } else {
                QueueAppendItem<Song, RhythmQueueEntry>(song, null)
            }
        }) { items, skipped -> viewModel.appendToQueue(items, skipped, playNext) }
    }
    val queueNativeSong: (Song, Boolean) -> Unit = { song, playNext ->
        if (song.isCatalogLibrarySong()) {
            // issue 169 #21: Catalog songs used to be queued silently, and dropped silently when their identity expired.
            queueNativeSongs(listOf(song), playNext)
        } else if (playNext) viewModel.playNext(song)
        else viewModel.addSongToQueue(song)
    }
    val refreshNativeLibrary: () -> Unit = {
        viewModel.refreshLibrary(showMediaScanLoader = false)
        if (catalogState.configured) catalogViewModel.refreshLibrary()
        if (ProductCapabilities.lanSubsonicOnly && streamingServiceConnected) {
            streamingMusicViewModel.refreshHome()
        }
    }

    // Route streaming playback through the shared local player (streaming songs map to local songs).
    LaunchedEffect(streamingMusicViewModel, viewModel, navController) {
        streamingMusicViewModel.setPlaybackHandler { streamingQueue, startIndex ->
            val mappedQueue = streamingQueue.mapNotNull { it.toLocalSong() }
            if (mappedQueue.isEmpty()) {
                Log.w("LocalNavigation", "Streaming playback: none of ${streamingQueue.size} songs could be converted")
                streamingMusicViewModel.reportError(context.getString(R.string.msg_nav_playback_convert_failed))
                RhythmMessages.error(context, R.string.msg_nav_playback_convert_failed)
                return@setPlaybackHandler
            }
            if (streamingQueue.size != mappedQueue.size) {
                streamingMusicViewModel.reportWarning(context.getString(R.string.msg_nav_some_unplayable))
                RhythmMessages.info(context, R.string.msg_nav_some_unplayable)
            }
            val safeIndex = startIndex.coerceIn(0, mappedQueue.lastIndex)
            viewModel.playSongFromSearch(mappedQueue[safeIndex], mappedQueue)
            navController.navigate(Screen.Player.route) {
                launchSingleTop = true
            }
        }
        streamingMusicViewModel.setSeekHandlers(
            progressHandler = { progress -> viewModel.seekTo(progress) },
            positionHandler = { positionMs -> viewModel.seekTo(positionMs) }
        )
    }

    if (showStreamingAddToPlaylist && selectedStreamingSongForPlaylist != null) {
        val displaySong = remember(selectedStreamingSongForPlaylist) {
            selectedStreamingSongForPlaylist!!.toDisplaySong()
        }
        val displayPlaylists = remember(streamingSavedPlaylists) {
            streamingSavedPlaylists.map { it.toLibraryPlaylist(context) }
        }
        var showCreateStreamingPlaylistDialog by remember { mutableStateOf(false) }

        if (showCreateStreamingPlaylistDialog) {
            CreatePlaylistDialog(
                onDismiss = { showCreateStreamingPlaylistDialog = false },
                onConfirm = { name ->
                    streamingMusicViewModel.createPlaylist(name)
                    showCreateStreamingPlaylistDialog = false
                },
                song = selectedStreamingSongForPlaylist?.toLocalSong(),
                onConfirmWithSong = { name ->
                    selectedStreamingSongForPlaylist?.let { streamingSong ->
                        streamingMusicViewModel.createPlaylist(name, listOf(streamingSong))
                    } ?: run {
                        streamingMusicViewModel.createPlaylist(name)
                    }
                    showCreateStreamingPlaylistDialog = false
                }
            )
        }

        AddToPlaylistBottomSheet(
            song = displaySong,
            playlists = displayPlaylists,
            onDismissRequest = {
                showStreamingAddToPlaylist = false
                selectedStreamingSongForPlaylist = null
            },
            onAddToPlaylist = { playlist ->
                selectedStreamingSongForPlaylist?.let { song ->
                    streamingMusicViewModel.addSongToPlaylist(playlist.id, song)
                }
                showStreamingAddToPlaylist = false
                selectedStreamingSongForPlaylist = null
            },
            onCreateNewPlaylist = {
                showCreateStreamingPlaylistDialog = true
            }
        )
    }

    val showAddToPlaylistSheet = remember { mutableStateOf(false) }
    val showCreatePlaylistDialog = remember { mutableStateOf(false) }
    val songForCreatePlaylistDialog = remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }

    LaunchedEffect(viewModel.selectedSongForPlaylist.collectAsState().value) {
        if (viewModel.selectedSongForPlaylist.value != null) {
            showAddToPlaylistSheet.value = true
        }
    }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isLibraryRoute = remember(currentRoute) {
        currentRoute.substringBefore("?") == Screen.Library.route.substringBefore("?")
    }
    val isLibraryStartDestination = remember(startDestination) {
        startDestination.substringBefore("?") == Screen.Library.route.substringBefore("?")
    }

    BackHandler(enabled = isLibraryRoute && !isLibraryStartDestination) {
        navigateToTopLevel(Screen.Home.route)
    }

    val navigateBackOrToLanding: () -> Unit = {
        val popped = navController.popBackStack()
        if (!popped) {
            navController.navigate(startDestination) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val navigateToLanding: () -> Unit = {
        navController.navigate(startDestination) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
    val navigateBackOrToSettings: () -> Unit = {
        val popped = navController.popBackStack()
        if (!popped) {
            navigateToTopLevel(Screen.Settings.route)
        }
    }


    val miniPlayerThemeId by appSettings.miniPlayerThemeId.collectAsState()
    val respectAlbumOnPlay by appSettings.respectAlbumOnPlay.collectAsState()

    Scaffold(
        modifier = modifier,
        snackbarHost = {},
        bottomBar = {
            val bottomChromeVisible = showMiniPlayer || showBottomNav
            val bottomChromeAlpha by animateFloatAsState(
                targetValue = if (bottomChromeVisible) 1f else 0f,
                animationSpec = tween(durationMillis = 220),
                label = "local_bottom_chrome_alpha"
            )
            val systemNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val miniPlayerBottomOffset by animateDpAsState(
                targetValue = when {
                    showBottomNav -> MusicDimensions.bottomNavigationHeight + 12.dp + systemNavBarPadding
                    currentRoute == Screen.Search.route -> 88.dp + systemNavBarPadding
                    else -> 8.dp + systemNavBarPadding
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "local_miniplayer_bottom_offset"
            )

            val miniPlayerHeight = if (miniPlayerThemeId == "EXPRESSIVE") 84.dp else 110.dp
            val gradientHeight by animateDpAsState(
                targetValue = when {
                    showBottomNav && showMiniPlayer -> MusicDimensions.bottomNavigationHeight + 16.dp + miniPlayerHeight + 32.dp
                    showBottomNav -> MusicDimensions.bottomNavigationHeight + 32.dp
                    showMiniPlayer -> miniPlayerHeight + 32.dp
                    else -> 0.dp
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "local_navigation_gradient_height"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                if (gradientHeight > 0.dp && !isTablet) {
                    val systemNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(gradientHeight + systemNavBarPadding)
                            .align(Alignment.BottomCenter)
                            .graphicsLayer { alpha = bottomChromeAlpha }
                            .background(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Transparent,
                                        0.25f to MaterialTheme.colorScheme.background.copy(alpha = 0.28f),
                                        0.62f to MaterialTheme.colorScheme.background.copy(alpha = 0.76f),
                                        1f to MaterialTheme.colorScheme.background.copy(alpha = 1f)
                                    )
                                )
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {

                // Global RhythmPlayerSheet
                val showPlayerSheet = currentSong != null && (showMiniPlayer || currentRoute == Screen.Player.route)
                if (showPlayerSheet) {
                    val bottomBarHeightPx = with(LocalDensity.current) { MusicDimensions.bottomNavigationHeight.roundToPx() }
                    val currentIsLan = LanSubsonicPlaybackPolicy.isLanSong(
                        enabled = ProductCapabilities.lanSubsonicOnly,
                        mediaId = currentSong.id,
                        uri = currentSong.uri.toString(),
                    )
                    val playerUsesRemoteCuration = isStreamingMode
                    val playerIsFavorite = if (playerUsesRemoteCuration) {
                        streamingCurrentSong?.let { streamingLikedSongIds.contains(it.id) } ?: false
                    } else {
                        isFavorite
                    }
                    RhythmPlayerSheet(
                        isExpanded = currentRoute == Screen.Player.route,
                        onExpand = {
                            navController.navigate(Screen.Player.route) {
                                launchSingleTop = true
                            }
                        },
                        onCollapse = {
                            if (currentRoute == Screen.Player.route) {
                                navigateBackOrToLanding()
                            }
                        },
                        onMiniPlayerDismiss = {
                            onMiniPlayerDismiss()
                        },
                        song = currentSong,
                        isPlaying = isPlaying,
                        progress = progress,
                        location = currentDevice,
                        queuePosition = viewModel.currentQueue.collectAsState().value.currentIndex + 1,
                        queueTotal = viewModel.currentQueue.collectAsState().value.songs.size,
                        onPlayPause = onPlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        onSeek = { position ->
                            viewModel.seekTo(position)
                        },
                        onLyricsSeek = onLyricsSeek,
                        onLocationClick = {
                            viewModel.showOutputSwitcherDialog()
                        },
                        onQueueClick = {
                            // Handled internally by PlayerScreen
                        },
                        isShuffleEnabled = isShuffleEnabled,
                        repeatMode = repeatMode,
                        isFavorite = playerIsFavorite,
                        isCatalogItem = currentSong.id.startsWith("rhythm-catalog:"),
                        isCatalogScoreAvailable = activeCatalogScoreAvailable,
                        onCatalogOpenWork = {},
                        onCatalogOpenScore = {
                            activeCatalogItem?.let { item ->
                                coroutineScope.launch {
                                    val currentScoreWork = catalogState.scoreWorks
                                        .firstOrNull { it.workId == item.workId }
                                    val currentOption = currentScoreWork?.currentScoreOption()
                                    if (currentOption != null) {
                                        navController.navigate(
                                            Screen.CatalogScore.createRoute(
                                                item.workId,
                                                currentOption.scoreId,
                                                currentOption.revisionId,
                                                currentScoreWork.title,
                                                currentOption.scoreLabel,
                                                currentOption.partCount,
                                            )
                                        ) { launchSingleTop = true }
                                        return@launch
                                    }
                                    val bundle = catalogState.selectedBundle
                                        ?.takeIf { it.work.id == item.workId }
                                        ?: catalogViewModel.loadWork(item.workId).getOrElse { error ->
                                            RhythmMessages.failure(context, R.string.msg_nav_score_load_failed, error)
                                            return@launch
                                        }
                                    val arrangement = bundle.arrangements
                                        .firstOrNull { it.id == item.arrangementId }
                                    val selectedScore = arrangement?.preferredScoreId
                                        ?.let { preferred -> arrangement.scores.firstOrNull { it.id == preferred } }
                                        ?.takeIf { (it.headRevisionId ?: it.publishedRevisionId) != null }
                                        ?: arrangement?.scores?.firstOrNull {
                                            (it.headRevisionId ?: it.publishedRevisionId) != null
                                        }
                                    val scorePair = if (arrangement != null && selectedScore != null) {
                                        arrangement to selectedScore
                                    } else {
                                        null
                                    }
                                    if (scorePair == null) {
                                        RhythmMessages.info(context, R.string.msg_nav_score_none)
                                        return@launch
                                    }
                                    val (arr, score) = scorePair
                                    val revId = (score.headRevisionId ?: score.publishedRevisionId)!!
                                    navController.navigate(
                                        Screen.CatalogScore.createRoute(
                                            item.workId,
                                            score.id,
                                            revId,
                                            bundle.work.canonicalTitle,
                                            score.label,
                                            arr.parts.size,
                                        )
                                    ) { launchSingleTop = true }
                                }
                            }
                        },
                        onToggleFavorite = if (playerUsesRemoteCuration) {
                            {
                                val s = streamingCurrentSong
                                if (s != null && !ProductCapabilities.richStreamingFeatures) {
                                    // issue 169 #8: likeSong is a no-op in this build; never claim "已收藏".
                                    RhythmMessages.info(context, R.string.msg_nav_favorite_unsupported)
                                } else if (s != null) {
                                    val isLiked = streamingLikedSongIds.contains(s.id)
                                    if (isLiked) streamingMusicViewModel.unlikeSong(s)
                                    else streamingMusicViewModel.likeSong(s)
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = context.getString(
                                                if (isLiked) R.string.player_favorite_removed_message
                                                else R.string.player_favorite_added_message
                                            ),
                                            actionLabel = context.getString(R.string.action_undo),
                                            duration = androidx.compose.material3.SnackbarDuration.Short,
                                        )
                                        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                            if (isLiked) streamingMusicViewModel.likeSong(s)
                                            else streamingMusicViewModel.unlikeSong(s)
                                        }
                                    }
                                }
                            }
                        } else {
                            {
                                val targetSong = currentSong
                                // The prompt follows what really changed, not the tap.
                                val messageRes = viewModel.toggleFavorite(targetSong).messageRes
                                if (messageRes != null) coroutineScope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = context.getString(messageRes),
                                        actionLabel = context.getString(R.string.action_undo),
                                        duration = androidx.compose.material3.SnackbarDuration.Short,
                                    )
                                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                        viewModel.toggleFavorite(targetSong)
                                    }
                                }
                            }
                        },
                        onToggleShuffle = onToggleShuffle,
                        onToggleRepeat = onToggleRepeat,
                        onAddToPlaylist = {
                            showAddToPlaylistSheet.value = true
                        },
                        showLyrics = showLyrics,
                        onlineOnlyLyrics = showOnlineOnlyLyrics,
                        lyrics = lyrics,
                        isLoadingLyrics = isLoadingLyrics,
                        onRetryLyrics = viewModel::retryFetchLyrics,
                        volume = viewModel.volume.collectAsState().value,
                        isMuted = viewModel.isMuted.collectAsState().value,
                        onVolumeChange = { volume ->
                            viewModel.setVolume(volume)
                        },
                        onToggleMute = {
                            viewModel.toggleMute()
                        },
                        onRefreshDevices = {
                            viewModel.startDeviceMonitoringOnDemand()
                        },
                        onStopDeviceMonitoring = {
                            viewModel.stopDeviceMonitoringOnDemand()
                        },
                        locations = viewModel.locations.collectAsState().value,
                        onLocationSelect = { location ->
                            viewModel.setCurrentDevice(location)
                        },
                        onMaxVolume = {
                            viewModel.maxVolume()
                        },
                        playlists = playlists,
                        queue = viewModel.currentQueue.collectAsState().value.songs,
                        onSongClick = { song ->
                            viewModel.playSong(song)
                        },
                        onSongClickAtIndex = { index ->
                            viewModel.playSongAtIndex(index)
                        },
                        onRemoveFromQueueAtIndex = { index ->
                            viewModel.removeFromQueueAtIndex(index)
                        },
                        onMoveQueueItem = { fromIndex, toIndex ->
                            viewModel.moveQueueItem(fromIndex, toIndex)
                        },
                        onAddSongsToQueue = {
                            viewModel.addSongsToQueue()
                        },
                        onNavigateToLibrary = { tab ->
                            navController.navigate(Screen.Library.createRoute(tab)) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        showAddToPlaylistSheet = showAddToPlaylistSheet.value,
                        onAddToPlaylistSheetDismiss = {
                            showAddToPlaylistSheet.value = false
                            viewModel.clearSelectedSongForPlaylist()
                        },
                        onAddSongToPlaylist = { song, playlistId ->
                            viewModel.addSongToPlaylist(song, playlistId) { message ->
                                RhythmMessages.info(context, message)
                            }
                        },
                        onCreatePlaylist = { name ->
                            viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                        },
                        onShowCreatePlaylistDialog = { song ->
                            songForCreatePlaylistDialog.value = song
                            showCreatePlaylistDialog.value = true
                        },
                        onClearQueue = {
                            viewModel.clearQueue()
                        },
                        isMediaLoading = viewModel.isBuffering.collectAsState().value,
                        isSeeking = viewModel.isSeeking.collectAsState().value,
                        songs = if (currentIsLan) streamingMappedSongs else songs,
                        albums = if (currentIsLan) streamingMappedAlbums else albums,
                        artists = if (currentIsLan) streamingMappedArtists else artists,
                        onPlayAlbumSongs = { songs ->
                            if (currentIsLan) playStreamingMappedQueue(songs, 0, false)
                            else viewModel.playSongs(songs)
                        },
                        onShuffleAlbumSongs = { songs ->
                            if (currentIsLan) playStreamingMappedQueue(songs, 0, true)
                            else viewModel.playShuffled(songs)
                        },
                        onPlayArtistSongs = { songs -> viewModel.playSongs(songs) },
                        onShuffleArtistSongs = { songs -> viewModel.playShuffled(songs) },
                        isStreamingMode = currentIsLan,
                        appSettings = appSettings,
                        musicViewModel = viewModel,
                        navController = navController,
                        snackbarHostState = snackbarHostState,
                        miniPlayerBottomOffset = miniPlayerBottomOffset
                    )
                }

                // Navigation bar shown only on specific routes with spring animation
                AnimatedVisibility(
                    visible = showBottomNav,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(
                        initialOffsetY = { fullHeight -> fullHeight / 2 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ),
                    exit = slideOutVertically(
                        targetOffsetY = { fullHeight -> fullHeight / 2 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeOut(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                ) {
                    if (floatingNavigationBar) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(top = 8.dp, bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .align(Alignment.BottomCenter),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                // Expressive Navigation bar Surface with pill shape
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = ExpressiveShapes.Full, // Full pill shape for expressive design
                                    tonalElevation = 3.dp,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .height(MusicDimensions.bottomNavigationHeight)
                                        .weight(1f) // Make it take up available space
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Use first visible library tab based on user's tab order
                                        val libraryRoute =
                                            Screen.Library.createRoute(firstVisibleLibraryTab)
                                        val items = listOf(
                                             Triple(
                                                 Screen.Home.route, context.getString(R.string.common_home),
                                                 Pair(RhythmIcons.HomeFilled, RhythmIcons.Home)
                                             ),
                                             Triple(
                                                 libraryRoute, context.getString(R.string.common_library),
                                                 Pair(RhythmIcons.Navigation.Library, RhythmIcons.Navigation.LibraryOutlined)
                                             ),
                                             // issue 124
                                             Triple(
                                                 Screen.Rooms.route, context.getString(R.string.rooms_title),
                                                 Pair(MaterialSymbolIcon("meeting_room", filled = true), MaterialSymbolIcon("meeting_room"))
                                             )
                                         )

                                         items.forEachIndexed { index, (route, title, icons) ->
                                             val isSelected = when (route) {
                                                 Screen.Home.route -> currentRoute == Screen.Home.route
                                                 libraryRoute -> currentRoute.startsWith("library")
                                                 Screen.Rooms.route -> currentRoute == Screen.Rooms.route
                                                 else -> false
                                             }

                                            val (selectedIcon, unselectedIcon) = icons

                                            // Enhanced animation values with spring physics
                                            val animatedScale by animateFloatAsState(
                                                targetValue = if (isSelected) 1.05f else 1.0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                ),
                                                label = "scale_$title"
                                            )

                                            val animatedAlpha by animateFloatAsState(
                                                targetValue = if (isSelected) 1f else 0.7f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                ),
                                                label = "alpha_$title"
                                            )

                                            // issue 126: the selected item takes twice the width of the others so its
                                            // label fits (three equal slots left ~80dp, too narrow for icon + text);
                                            // the others shrink to icon-only slots.
                                            val itemWeight by animateFloatAsState(
                                                targetValue = if (isSelected) 2f else 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                ),
                                                label = "weight_$title"
                                            )

                                            // Background pill animation with spring
                                            val pillWidth by animateDpAsState(
                                                targetValue = if (isSelected) 96.dp else 0.dp,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                ),
                                                label = "pillWidth_$title"
                                            )

                                            // Icon color animation
                                            val iconColor by animateColorAsState(
                                                targetValue = if (isSelected)
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                else
                                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                                animationSpec = tween(300),
                                                label = "iconColor_$title"
                                            )

                                            val haptic = LocalHapticFeedback.current

                                            Box(
                                                modifier = Modifier
                                                    .weight(itemWeight)
                                                    .fillMaxHeight()
                                                    .clickable {
                                                        HapticUtils.performHapticFeedback(
                                                            context,
                                                            haptic,
                                                            HapticType.HEAVY
                                                        )
                                                        navController.navigate(route) {
                                                            popUpTo(navController.graph.findStartDestination().id) {
                                                                saveState = true
                                                            }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                // Horizontal layout for icon and text with animated pill background
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                    modifier = Modifier
                                                        .graphicsLayer {
                                                            scaleX = animatedScale
                                                            scaleY = animatedScale
                                                            alpha = animatedAlpha
                                                        }
                                                        .then(
                                                            if (isSelected) Modifier
                                                                .clip(ExpressiveShapes.Full) // Expressive pill shape
                                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                                .height(48.dp)
                                                                .widthIn(min = pillWidth) // Animated width
                                                                .padding(horizontal = 14.dp)
                                                            else Modifier.padding(horizontal = 8.dp)
                                                        )
                                                ) {
                                                    // Animated icon with crossfade
                                                    androidx.compose.animation.Crossfade(
                                                        targetState = isSelected,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessVeryLow
                                                        ),
                                                        label = "iconCrossfade_$title"
                                                    ) { selected ->
                                                        Icon(
                                                            imageVector = if (selected) selectedIcon else unselectedIcon,
                                                            contentDescription = title,
                                                            tint = iconColor,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }

                                                    AnimatedVisibility(
                                                        visible = isSelected,
                                                        enter = fadeIn(
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                stiffness = Spring.StiffnessMedium
                                                            )
                                                        ) + expandHorizontally(
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                stiffness = Spring.StiffnessLow
                                                            )
                                                        ),
                                                        exit = fadeOut(
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                                stiffness = Spring.StiffnessLow
                                                            )
                                                        ) + shrinkHorizontally(
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                                stiffness = Spring.StiffnessLow
                                                            )
                                                        )
                                                    ) {
                                                        Row {
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = title,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = iconColor,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp)) // Gap between nav bar and search icon

                                // Expressive Search Icon Button with bouncy animation
                                val searchInteractionSource = remember { MutableInteractionSource() }
                                val isSearchPressed by searchInteractionSource.collectIsPressedAsState()
                                val searchScale by animateFloatAsState(
                                    targetValue = if (isSearchPressed) 0.88f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "search_scale"
                                )
                                
                                FilledIconButton(
                                    onClick = {
                                        HapticUtils.performHapticFeedback(
                                            context,
                                            haptic,
                                            HapticType.HEAVY
                                        )
                                        navController.navigate(Screen.Search.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = ExpressiveShapes.Full,
                                    interactionSource = searchInteractionSource,
                                    modifier = Modifier
                                        .size(MusicDimensions.bottomNavigationHeight) // Match height of navigation bar
                                        .graphicsLayer {
                                            scaleX = searchScale
                                            scaleY = searchScale
                                        }
                                ) {
                                    Icon(
                                        imageVector = RhythmIcons.Search,
                                        contentDescription = stringResource(R.string.cd_search),
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Docked navigation bar
                        val libraryRoute = Screen.Library.createRoute(firstVisibleLibraryTab)
                        val dockedItems = listOf(
                            Triple(
                                Screen.Home.route,
                                context.getString(R.string.common_home),
                                Pair(RhythmIcons.HomeFilled, RhythmIcons.Home)
                            ),
                            Triple(
                                libraryRoute,
                                context.getString(R.string.common_library),
                                Pair(RhythmIcons.Navigation.Library, RhythmIcons.Navigation.LibraryOutlined)
                            ),
                            // issue 124
                            Triple(
                                Screen.Rooms.route,
                                context.getString(R.string.rooms_title),
                                Pair(MaterialSymbolIcon("meeting_room", filled = true), MaterialSymbolIcon("meeting_room"))
                            ),
                            Triple(
                                Screen.Search.route,
                                stringResource(R.string.cd_search),
                                Pair(RhythmIcons.SearchFilled, RhythmIcons.Search)
                            ),
                            Triple(
                                Screen.Settings.route,
                                context.getString(R.string.settings_title),
                                Pair(RhythmIcons.SettingsFilled, RhythmIcons.Settings)
                            )
                        )

                        val navContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        val cornerRadius = 24.dp

                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Left inverted corner fillet
                            Canvas(
                                modifier = Modifier
                                    .size(cornerRadius)
                                    .align(Alignment.TopStart)
                                    .offset(y = -cornerRadius)
                            ) {
                                val path = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(0f, size.height)
                                    lineTo(size.width, size.height)
                                    arcTo(
                                        rect = Rect(0f, -size.height, size.width * 2, size.height),
                                        startAngleDegrees = 90f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                    close()
                                }
                                drawPath(path, color = navContainerColor)
                            }

                            // Right inverted corner fillet
                            Canvas(
                                modifier = Modifier
                                    .size(cornerRadius)
                                    .align(Alignment.TopEnd)
                                    .offset(y = -cornerRadius)
                            ) {
                                val path = Path().apply {
                                    moveTo(size.width, 0f)
                                    lineTo(size.width, size.height)
                                    lineTo(0f, size.height)
                                    arcTo(
                                        rect = Rect(-size.width, -size.height, size.width, size.height),
                                        startAngleDegrees = 90f,
                                        sweepAngleDegrees = -90f,
                                        forceMoveTo = false
                                    )
                                    close()
                                }
                                drawPath(path, color = navContainerColor)
                            }

                            NavigationBar(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = navContainerColor,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                Spacer(Modifier.width(8.dp))
                                dockedItems.forEach { (route, title, icons) ->
                                    val isSelected = when (route) {
                                        Screen.Home.route -> currentRoute == Screen.Home.route
                                        libraryRoute -> currentRoute.startsWith("library")
                                        Screen.Rooms.route -> currentRoute == Screen.Rooms.route
                                        Screen.Search.route -> currentRoute == Screen.Search.route
                                        Screen.Settings.route -> currentRoute == Screen.Settings.route
                                        else -> false
                                    }
                                    val (selectedIcon, unselectedIcon) = icons

                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = {
                                            HapticUtils.performHapticFeedback(
                                                context,
                                                haptic,
                                                HapticType.HEAVY
                                            )
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) selectedIcon else unselectedIcon,
                                                contentDescription = title,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Main content
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier
                    .fillMaxSize()
            ) {
                composable(
                    route = Screen.Home.route,
                    enterTransition = {
                        when {
                            initialState.destination.route?.startsWith("library") == true -> {
                                // Horizontal slide animation when coming from Library
                                fadeIn(animationSpec = tween(300)) +
                                        slideInHorizontally(
                                            initialOffsetX = { -it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Default animation for other sources
                                fadeIn(animationSpec = tween(300))
                            }
                        }
                    },
                    exitTransition = {
                        when {
                            targetState.destination.route?.startsWith("library") == true -> {
                                // Horizontal slide animation when going to Library
                                fadeOut(animationSpec = tween(300)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { -it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Default animation for other destinations
                                fadeOut(animationSpec = tween(300))
                            }
                        }
                    },
                    popEnterTransition = {
                        when {
                            initialState.destination.route?.startsWith("library") == true -> {
                                // Restore horizontal slide animation when popping back from Library
                                fadeIn(animationSpec = tween(300)) +
                                        slideInHorizontally(
                                            initialOffsetX = { -it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Simple faster fade animation when popping back from other screens
                                fadeIn(animationSpec = tween(200))
                            }
                        }
                    },
                    popExitTransition = {
                        // Simple faster fade animation when being popped from
                        fadeOut(animationSpec = tween(200))
                    }
                ) {
                    HomeScreen(
                            musicViewModel = viewModel,
                            songs = nativeSongs,
                            albums = nativeAlbums,
                            carouselGroups = carouselGroups,
                            artists = artists,
                            recentlyPlayed = recentlyPlayed,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            onSongClick = playNativeSong,
                            onPlaySongs = { queue -> playCatalogQueue(queue, 0, false) },
                            onShuffleSongs = { queue -> playCatalogQueue(queue, 0, true) },
                            onRefreshLibrary = refreshNativeLibrary,
                            additionalRefreshInProgress = catalogState.refreshing || streamingIsLoading,
                            onAlbumClick = openNativeAlbum,
                            onPlayAlbum = { album ->
                                if (DiscoverPlaylistIds.isDiscover(album.id)) {
                                    loadDiscoverAlbum(album.id) { songs -> playCatalogQueue(songs, 0, false) }
                                } else {
                                    playCatalogQueue(album.songs, 0, false)
                                }
                            },
                            onArtistClick = onPlayArtist,
                            onPlayPause = onPlayPause,
                            onPlayerClick = {
                                navController.navigate(Screen.Player.route) {
                                    launchSingleTop = true
                                }
                            },
                            onViewAllSongs = {
                                // Navigate to songs screen
                                navController.navigate(Screen.Library.createRoute(LibraryTab.SONGS)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onViewAllAlbums = {
                                navController.navigate(Screen.Library.createRoute(LibraryTab.ALBUMS)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onViewAllArtists = {
                                navController.navigate(Screen.Library.createRoute(LibraryTab.ARTISTS)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            scoreWorks = catalogState.scoreWorks,
                            scoreArtworkServerUrl = catalogState.serverUrl,
                            onScoreWorkClick = { work ->
                                val option = work.currentScoreOption()
                                if (option != null) navController.navigate(
                                    Screen.CatalogScore.createRoute(
                                        work.workId,
                                        option.scoreId,
                                        option.revisionId,
                                        work.title,
                                        option.scoreLabel,
                                        option.partCount,
                                    )
                                )
                            },
                            onViewAllScores = {
                                navController.navigate(Screen.Library.createRoute(LibraryTab.SCORES))
                            },
                            onSkipNext = onSkipNext,
                            onOpenAnnouncements = { navController.navigate(Screen.Announcements.route) },
                            onOpenAnnouncement = { id ->
                                navController.navigate(Screen.AnnouncementDetail.createRoute(id))
                            },
                            onSearchClick = {
                                navigateToTopLevel(Screen.Search.route)
                            },
                            onSettingsClick = {
                                // Navigate to the settings screen
                                navigateToTopLevel(Screen.Settings.route)
                            },
                            onNavigateToLibrary = {
                                // Navigate to library with playlists tab selected
                                navController.navigate(Screen.Library.createRoute(LibraryTab.PLAYLISTS)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onNavigateToPlaylist = { playlistId ->
                                // Navigate to the specified playlist
                                // For "favorites", we'll use the ID "1" which is the favorites playlist
                                val id = if (playlistId == "favorites") "1" else playlistId
                                navController.navigate(Screen.PlaylistDetail.createRoute(id))
                            },
                            onAddToQueue = { song -> queueNativeSong(song, false) },
                            onAddSongToPlaylist = { song, playlistId ->
                                viewModel.addSongToPlaylist(song, playlistId) { message ->
                                    RhythmMessages.info(context, message)
                                }
                            },
                            onNavigateToStats = {
                                navigateToTopLevel(Screen.RhythmStats.route)
                            },
                            onNavigateToRhythmGuard = {
                                navController.navigate(Screen.TunerRhythmGuard.route)
                            },
                            onNavigateToArtist = { artist ->
                                navController.navigate(Screen.ArtistDetail.createRoute(artist.name))
                            },
                            onOpenManualMetadata = { song ->
                                navController.navigateToDeviceManualMetadata(
                                    song.id,
                                    io.github.cluno1.sonorus.features.local.data.device
                                        .DeviceManualMetadataKind.LYRICS,
                                )
                            },
                            isStreamingMode = isStreamingMode,
                            streamingViewModel = streamingMusicViewModel,
                            streamingSongs = streamingMappedSongs,
                            streamingAlbums = streamingMappedAlbums,
                            streamingArtists = streamingMappedArtists,
                            streamingPlaylists = streamingMappedPlaylists,
                            streamingServiceName = streamingServiceName,
                            streamingServiceConnected = streamingServiceConnected,
                            streamingIsLoading = streamingIsLoading,
                            streamingError = streamingError,
                            onConfigureService = { serviceId ->
                                val target = StreamingServiceOptions.defaults
                                    .firstOrNull { it.id.equals(serviceId, ignoreCase = true) }
                                    ?.id
                                    ?: streamingServiceId
                                navController.navigate(StreamingRoutes.serviceSetup(target)) {
                                    launchSingleTop = true
                                }
                            },
                            onSwitchToLocalMode = {
                                appSettings.setAppMode("LOCAL")
                                viewModel.restartApp()
                            },
                            onStreamingNavigateToArtist = { artist ->
                                navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingNavigateToAlbum = { album ->
                                navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingNavigateToPlaylist = { playlist ->
                                navController.navigate(StreamingRoutes.playlist(playlist.id)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingPlayQueue = { queue, startIndex, shuffle ->
                                streamingMusicViewModel.playQueue(queue, startIndex, shuffle)
                            },
                            onStreamingShuffleQueue = { queue ->
                                streamingMusicViewModel.playQueue(queue, 0, true)
                            }
                        )
                }

                composable(Screen.CatalogSettings.route) {
                    CatalogServerSettingsScreen(
                        state = catalogState,
                        onEnroll = catalogViewModel::enrollDevice,
                        onEnrollSmartText = catalogViewModel::enrollDeviceFromSmartText,
                        onIssueInvite = catalogViewModel::issueInvite,
                        onClear = catalogViewModel::clearConnection,
                        onClearInviteUiState = catalogViewModel::clearInviteUiState,
                        onBack = {
                            if (!navController.popBackStack()) navigateToTopLevel(Screen.Home.route)
                        },
                    )
                }

                composable(Screen.DeviceAdmin.route) {
                    DeviceAdminScreen(
                        state = catalogState,
                        viewModel = catalogViewModel,
                        onOpenDeviceRegistration = {
                            navController.navigate(Screen.CatalogSettings.route) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Screen.ClientImages.route) {
                    io.github.cluno1.sonorus.features.clientimages.presentation.ClientImageLabsScreen(
                        onBackClick = { navController.popBackStack() },
                    )
                }

                composable(
                    route = Screen.DeviceManualMetadata.route,
                    arguments = listOf(
                        navArgument("songId") { type = NavType.StringType },
                        navArgument("kind") {
                            type = NavType.StringType
                            defaultValue = io.github.cluno1.sonorus.features.local.data.device
                                .DeviceManualMetadataKind.LYRICS.name
                        },
                        navArgument("artistName") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
                ) { backStackEntry ->
                    val songId = backStackEntry.arguments?.getString("songId")?.let(Uri::decode).orEmpty()
                    val initialKind = runCatching {
                        enumValueOf<io.github.cluno1.sonorus.features.local.data.device.DeviceManualMetadataKind>(
                            backStackEntry.arguments?.getString("kind").orEmpty(),
                        )
                    }.getOrDefault(
                        io.github.cluno1.sonorus.features.local.data.device.DeviceManualMetadataKind.LYRICS,
                    )
                    val initialArtistName = backStackEntry.arguments?.getString("artistName")
                        ?.let(Uri::decode)
                        ?.takeIf(String::isNotBlank)
                    val manualState by viewModel.deviceManualMetadataState.collectAsState()
                    val targetSong = remember(songId, songs, currentSong) {
                        songs.firstOrNull { it.id == songId } ?: currentSong?.takeIf { it.id == songId }
                    }
                    io.github.cluno1.sonorus.features.local.presentation.screens.DeviceManualMetadataScreen(
                        song = targetSong,
                        initialKind = initialKind,
                        initialArtistName = initialArtistName,
                        state = manualState,
                        appSettings = appSettings,
                        onStart = viewModel::startDeviceManualMetadata,
                        onSearch = viewModel::searchDeviceManualMetadata,
                        onApplyLyrics = viewModel::applyDeviceManualLyrics,
                        onSaveLyricsLocally = viewModel::saveDeviceManualLyricsLocally,
                        onDismissLyricsSaveFailure = viewModel::dismissPublicLyricsSaveFailure,
                        onApplyArtwork = viewModel::applyDeviceManualArtwork,
                        onApplyArtistArtwork = viewModel::applyDeviceManualArtistArtwork,
                        onApplyDetails = viewModel::applyDeviceManualDetails,
                        onClear = viewModel::clearDeviceManualMetadata,
                        onBack = {
                            if (!navController.popBackStack()) navigateToTopLevel(Screen.Library.route)
                        },
                        lyricsOnly = targetSong?.isPublicMusicSong() == true,
                    )
                }

                composable(
                    route = Screen.LanSongTags.route,
                    arguments = listOf(navArgument("songId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val songId = backStackEntry.arguments?.getString("songId").orEmpty()
                    val targetSong = remember(songId) {
                        nativeSongs.firstOrNull { it.id == songId }
                            ?: currentSong?.takeIf { it.id == songId }
                            ?: viewModel.currentQueue.value.songs.firstOrNull { it.id == songId }
                    }
                    if (io.github.cluno1.sonorus.core.ProductCapabilities.lanSubsonicOnly) {
                        io.github.cluno1.sonorus.features.streaming.presentation.screens.PublicMusicMetadataScreen(
                            song = targetSong,
                            onSaved = { metadata ->
                                viewModel.applyLanSongMetadata(metadata)
                                streamingMusicViewModel.applyLanMetadata(metadata)
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() },
                        )
                    } else {
                        val tagsViewModel: io.github.cluno1.sonorus.features.streaming.presentation.viewmodel.LanSongTagsViewModel =
                            androidx.lifecycle.viewmodel.compose.viewModel()
                        io.github.cluno1.sonorus.features.streaming.presentation.screens.LanSongTagsScreen(
                            song = targetSong, viewModel = tagsViewModel, appSettings = appSettings,
                            onSaved = { metadata ->
                                viewModel.applyLanSongMetadata(metadata)
                                streamingMusicViewModel.applyLanMetadata(metadata)
                                RhythmMessages.success(context, R.string.lan_tags_saved)
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }

                composable(
                    route = Screen.CatalogScore.route,
                    arguments = listOf(
                        navArgument("workId") { type = NavType.StringType },
                        navArgument("scoreId") { type = NavType.StringType },
                        navArgument("revisionId") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType; defaultValue = context.getString(R.string.msg_nav_remote_score_title) },
                        navArgument("scoreLabel") { type = NavType.StringType; defaultValue = "" },
                        navArgument("parts") { type = NavType.IntType; defaultValue = 0 },
                    ),
                ) { backStackEntry ->
                    CatalogRemoteScoreScreen(
                        workId = backStackEntry.arguments?.getString("workId")?.let(Uri::decode).orEmpty(),
                        revisionId = backStackEntry.arguments?.getString("revisionId")?.let(Uri::decode).orEmpty(),
                        title = backStackEntry.arguments?.getString("title")?.let(Uri::decode) ?: context.getString(R.string.msg_nav_remote_score_title),
                        scoreLabel = backStackEntry.arguments?.getString("scoreLabel")?.let(Uri::decode).orEmpty(),
                        expectedPartCount = backStackEntry.arguments?.getInt("parts") ?: 0,
                        scoreWork = catalogState.scoreWorks.firstOrNull {
                            it.workId == backStackEntry.arguments?.getString("workId")?.let(Uri::decode)
                        },
                        initialScoreId = backStackEntry.arguments?.getString("scoreId")?.let(Uri::decode),
                        viewModel = catalogViewModel,
                        onBack = {
                            if (!navController.popBackStack()) navigateToTopLevel(Screen.Home.route)
                        },
                        // issue 112: score settings panel entries jumping to this Work's lyrics
                        // page / song playback. Reuse the same lookups as openCatalogWorkScore
                        // and the CatalogWorkLyrics route's own playableSongs fallback.
                        onOpenWorkLyrics = {
                            val targetWorkId = backStackEntry.arguments?.getString("workId")?.let(Uri::decode).orEmpty()
                            val lyricsTitle = catalogState.scoreWorks
                                .firstOrNull { it.workId == targetWorkId }?.title.orEmpty()
                            openCatalogWorkLyrics(targetWorkId, lyricsTitle, null)
                        },
                        onOpenWorkSong = run {
                            val targetWorkId = backStackEntry.arguments?.getString("workId")?.let(Uri::decode).orEmpty()
                            catalogState.songs.firstOrNull { it.workId == targetWorkId }?.let { song ->
                                {
                                    openCatalogWorkSong(
                                        CatalogLibrarySearchSong(
                                            song.renditionId,
                                            song.albumId,
                                            song.title,
                                            song.trackNo,
                                        ),
                                    )
                                }
                            }
                        },
                    )
                }

                composable(
                    route = Screen.CatalogWorkLyrics.route,
                    arguments = listOf(
                        navArgument("workId") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType; defaultValue = "" },
                        navArgument("songs") { type = NavType.StringType; nullable = true; defaultValue = null },
                    ),
                ) { backStackEntry ->
                    val lyricsWorkId = backStackEntry.arguments?.getString("workId")?.let(Uri::decode).orEmpty()
                    val lyricsTitle = backStackEntry.arguments?.getString("title")?.let(Uri::decode).orEmpty()
                    val songsArgument = backStackEntry.arguments?.getString("songs")?.let(Uri::decode)
                    val playableSongs = remember(lyricsWorkId, lyricsTitle, songsArgument, catalogState.songs) {
                        if (songsArgument != null) {
                            decodeWorkLyricsSongs(songsArgument, lyricsTitle)
                        } else {
                            // Opened without search data: a song is playable when the Work has a
                            // release item in the synced library (same rule as /library/songs).
                            catalogState.songs
                                .filter { it.workId == lyricsWorkId }
                                .map { CatalogLibrarySearchSong(it.renditionId, it.albumId, it.title, it.trackNo) }
                        }
                    }
                    CatalogWorkLyricsScreen(
                        workId = lyricsWorkId,
                        initialTitle = lyricsTitle,
                        playableSongs = playableSongs,
                        viewModel = catalogViewModel,
                        onBack = {
                            if (!navController.popBackStack()) navigateToTopLevel(Screen.Home.route)
                        },
                        onPlaySong = openCatalogWorkSong,
                        // issue 112: same "no fake entry" availability check as openCatalogWorkScore.
                        onOpenScore = catalogState.scoreWorks
                            .firstOrNull { it.workId == lyricsWorkId }
                            ?.currentScoreOption()
                            ?.let { { openCatalogWorkScore(lyricsWorkId) } },
                    )
                }

                composable(
                    route = Screen.ExternalLyrics.route,
                    arguments = listOf(
                        navArgument("source") { type = NavType.StringType },
                        navArgument("externalId") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType; defaultValue = "" },
                        navArgument("artist") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { backStackEntry ->
                    val leave: () -> Unit = { if (!navController.popBackStack()) navigateToTopLevel(Screen.Home.route) }
                    val source = CatalogExternalLyricsSource.fromWire(backStackEntry.arguments?.getString("source"))
                    if (source == null) {
                        LaunchedEffect(Unit) { leave() }
                    } else {
                        CatalogExternalLyricsScreen(
                            source = source,
                            externalId = backStackEntry.arguments?.getString("externalId")?.let(Uri::decode).orEmpty(),
                            title = backStackEntry.arguments?.getString("title")?.let(Uri::decode).orEmpty(),
                            artist = backStackEntry.arguments?.getString("artist")?.let(Uri::decode).orEmpty(),
                            viewModel = catalogViewModel,
                            onBack = { leave() },
                        )
                    }
                }

                composable(
                    route = Screen.CatalogTagWorks.route,
                    arguments = listOf(
                        navArgument("tagKey") { type = NavType.StringType },
                        navArgument("label") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { backStackEntry ->
                    CatalogTagWorksScreen(
                        tagKey = backStackEntry.arguments?.getString("tagKey")?.let(Uri::decode).orEmpty(),
                        initialLabel = backStackEntry.arguments?.getString("label")?.let(Uri::decode).orEmpty(),
                        viewModel = catalogViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenLyrics = { item -> openCatalogWorkLyrics(item.workId, item.title, item.songs) },
                        onOpenScore = { item -> openCatalogWorkScore(item.workId) },
                        onOpenSong = openCatalogWorkSong,
                    )
                }

                // issue 124
                composable(Screen.Announcements.route) {
                    CatalogAnnouncementsScreen(
                        onBack = { navController.popBackStack() },
                        onOpen = { id -> navController.navigate(Screen.AnnouncementDetail.createRoute(id)) },
                    )
                }

                composable(
                    route = Screen.AnnouncementDetail.route,
                    arguments = listOf(navArgument("announcementId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    CatalogAnnouncementDetailScreen(
                        id = backStackEntry.arguments?.getString("announcementId")?.let(Uri::decode).orEmpty(),
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Screen.Rooms.route) {
                    CatalogRoomsScreen(
                        onOpenRoom = { roomId, name ->
                            navController.navigate(Screen.RoomDetail.createRoute(roomId, name))
                        },
                    )
                }

                composable(
                    route = Screen.RoomDetail.route,
                    arguments = listOf(
                        navArgument("roomId") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { backStackEntry ->
                    CatalogRoomDetailScreen(
                        roomId = backStackEntry.arguments?.getString("roomId")?.let(Uri::decode).orEmpty(),
                        initialName = backStackEntry.arguments?.getString("name")?.let(Uri::decode).orEmpty(),
                        onBack = { navController.popBackStack() },
                        onOpenLyrics = { item -> openCatalogWorkLyrics(item.workId, item.title, item.songs) },
                        onOpenScore = { item -> openCatalogWorkScore(item.workId) },
                        onOpenSong = openCatalogWorkSong,
                    )
                }

                composable(
                    Screen.Search.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    // Search must use the same playback ViewModel that owns the registered
                    // playback handler; a destination-scoped instance has no player callback.
                    val streamingViewModel = streamingMusicViewModel

                    SlideUpCornerWrapper {
                        io.github.cluno1.sonorus.shared.presentation.screens.UniversalSearchScreen(
                            localViewModel = viewModel,
                            streamingViewModel = streamingViewModel,
                            catalogSource = UniversalSearchCatalogSource(
                                songs = nativeSongs,
                                albums = nativeAlbums,
                                scoreWorks = catalogState.scoreWorks,
                                serverUrl = catalogState.serverUrl,
                                isLoading = catalogState.loading || streamingIsLoading,
                                searchLibrary = catalogViewModel::searchLibrary,
                                searchExternalLyrics = catalogViewModel::searchExternalLyrics,
                            ),
                            onCatalogWorkLyricsClick = { item ->
                                openCatalogWorkLyrics(item.workId, item.title, item.songs)
                            },
                            onExternalLyricsClick = { item ->
                                navController.navigate(Screen.ExternalLyrics.createRoute(item)) {
                                    launchSingleTop = true
                                }
                            },
                            onCatalogWorkScoreClick = { item -> openCatalogWorkScore(item.workId) },
                            onCatalogWorkSongClick = { _, song -> openCatalogWorkSong(song) },
                            onCatalogTagClick = { tag ->
                                navController.navigate(Screen.CatalogTagWorks.createRoute(tag)) {
                                    launchSingleTop = true
                                }
                            },
                            onLocalSongClick = { song, _ -> playNativeSong(song) },
                            onLocalAlbumClick = openNativeAlbum,
                            onCatalogScoreWorkClick = { work ->
                                val option = work.currentScoreOption()
                                if (option != null) navController.navigate(
                                    Screen.CatalogScore.createRoute(
                                        work.workId,
                                        option.scoreId,
                                        option.revisionId,
                                        work.title,
                                        option.scoreLabel,
                                        option.partCount,
                                    )
                                )
                            },
                            onLocalArtistClick = { artist -> navController.navigate(Screen.ArtistDetail.createRoute(artist.name)) },
                            onLocalPlaylistClick = { playlist -> navController.navigate(Screen.PlaylistDetail.createRoute(playlist.id)) },
                            onStreamingSongClick = playStreamingSongNow,
                            onPlayAllSongs = { localResults, streamingResults, shuffle ->
                                if (localResults.isEmpty()) {
                                    streamingMusicViewModel.playQueue(streamingResults, 0, shuffle)
                                } else {
                                    playCatalogQueue(
                                        universalSearchQueueSongs(localResults, streamingResults) { it.toLocalSong() },
                                        0,
                                        shuffle,
                                    )
                                }
                            },
                            // issue 168: append every result, in page order, like album detail "add to queue".
                            onAddAllSongsToQueue = { localResults, streamingResults ->
                                queueNativeSongs(
                                    universalSearchQueueSongs(localResults, streamingResults) { it.toLocalSong() },
                                    false,
                                )
                            },
                            onStreamingAlbumClick = { streamingAlbum ->
                                navController.navigate(StreamingRoutes.album(streamingAlbum.id, streamingAlbum.title)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingArtistClick = { artist ->
                                navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingPlaylistClick = { playlist ->
                                navController.navigate(StreamingRoutes.playlist(playlist.id)) {
                                    launchSingleTop = true
                                }
                            },
                            onPublicPlaylistClick = { playlist ->
                                val id = DiscoverPlaylistIds.encode(playlist.sourceId, playlist.externalId)
                                navController.navigate(Screen.AlbumDetail.createRoute(id, playlist.name)) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenManualMetadata = { song ->
                                navController.navigateToDeviceManualMetadata(
                                    song.id,
                                    io.github.cluno1.sonorus.features.local.data.device
                                        .DeviceManualMetadataKind.LYRICS,
                                )
                            },
                            onBack = { navigateToLanding() }
                        )
                    }
                }


                composable(
                    Screen.Settings.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        // Use the settings screen (now the default)
                        SettingsScreenWrapper(
                            onBack = {
                                navigateBackOrToLanding()
                            },
                            appSettings = appSettings,
                            navController = navController,
                            musicViewModel = viewModel
                        )
                    }
                }
                // Tuner Settings Subroutes
                composable(Screen.TunerNotifications.route) {
                    NotificationsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerLabs.route) {
                    io.github.cluno1.sonorus.shared.presentation.screens.settings.LabsSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateTo = { route ->
                            if (route == SettingsRoutes.DEVICE_ADMIN) {
                                navController.navigate(Screen.DeviceAdmin.route) { launchSingleTop = true }
                            } else if (route == SettingsRoutes.CLIENT_IMAGES) {
                                navController.navigate(Screen.ClientImages.route) { launchSingleTop = true }
                            }
                        },
                    )
                }

                composable(Screen.TunerAbout.route) {
                    io.github.cluno1.sonorus.shared.presentation.screens.settings.AboutScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateToUpdates = {
                            navController.navigate(Screen.TunerUpdates.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.TunerUpdates.route) {
                    UpdatesSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerMediaScan.route) {
                    MediaScanSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerPlaylists.route) {
                    PlaylistsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerApiManagement.route) {
                    ApiManagementSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerCacheManagement.route) {
                    CacheManagementSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerBackupRestore.route) {
                    BackupRestoreSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerLibraryTabOrder.route) {
                    LibraryTabOrderSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerThemeCustomization.route) {
                    ThemeCustomizationSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(
                    route = Screen.Equalizer.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        EqualizerScreen(navController = navController, viewModel = viewModel)
                    }
                }

                composable(Screen.TunerSleepTimer.route) {
                    // Show sleep timer bottom sheet directly instead of placeholder screen
                    var showBottomSheet by remember { mutableStateOf(true) }
                    
                    if (showBottomSheet) {
                        SleepTimerBottomSheetNew(
                            onDismiss = {
                                showBottomSheet = false
                                navigateBackOrToSettings()
                            },
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            musicViewModel = viewModel
                        )
                    } else {
                        // Navigate back if bottom sheet is dismissed without opening
                        LaunchedEffect(Unit) {
                            navigateBackOrToSettings()
                        }
                    }
                }

                composable(Screen.TunerCrashLogHistory.route) {
                    CrashLogHistorySettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        appSettings = appSettings
                    )
                }

                composable(Screen.TunerQueue.route) {
                    QueueSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerPlayback.route) {
                    PlaybackSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateTo = { route ->
                            if (route == SettingsRoutes.REPLAY_GAIN) {
                                navController.navigate(Screen.TunerReplayGain.route)
                            }
                        }
                    )
                }

                composable(Screen.TunerReplayGain.route) {
                    ReplayGainSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerHomeScreen.route) {
                    HomeScreenCustomizationSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerExpressiveShapes.route) {
                    ExpressiveShapesSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerPlayerCustomization.route) {
                    PlayerCustomizationSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerMiniPlayerCustomization.route) {
                    MiniPlayerCustomizationSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerBatterySaver.route) {
                    PerformanceSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerLibrarySettings.route) {
                    LibrarySettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerRhythmGuard.route) {
                    RhythmGuardSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerLyrics.route) {
                    LyricsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerGestures.route) {
                    GesturesSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerWidget.route) {
                    WidgetSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerArtistSeparators.route) {
                    ArtistSeparatorsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerGoSettings.route) {
                    io.github.cluno1.sonorus.features.streaming.presentation.screens.GoSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onConfigureCurrentProvider = { serviceId ->
                            appSettings.setInitialStreamingRoute("streaming_service_setup/$serviceId")
                            appSettings.setAppMode("STREAMING")
                            if (!navController.popBackStack()) {
                                navController.navigate("main") { launchSingleTop = true }
                            }
                        }
                    )
                }

                composable(
                    route = Screen.RhythmStats.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        RhythmStatsScreen(navController = navController, viewModel = viewModel)
                    }
                }

                composable(
                    route = Screen.Equalizer.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        EqualizerScreen(navController = navController, viewModel = viewModel)
                    }
                }

                composable(
                    route = StreamingRoutes.AlbumDetail,
                    arguments = listOf(
                        navArgument("albumId") { type = NavType.StringType },
                        navArgument("albumName") { type = NavType.StringType }
                    ),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                            slideOutVertically(
                                targetOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    }
                ) { backStackEntry ->
                    val albumId = backStackEntry.arguments?.getString("albumId")?.let(Uri::decode).orEmpty()
                    val albumName = backStackEntry.arguments?.getString("albumName")?.let(Uri::decode).orEmpty()

                    var isAlbumLoading by remember(albumId) { mutableStateOf(true) }
                    var albumSongs by remember(albumId) { mutableStateOf<List<StreamingSong>>(emptyList()) }
                    var streamingAlbum by remember(albumId) { mutableStateOf<StreamingAlbum?>(null) }

                    val searchResults by streamingMusicViewModel.searchResults.collectAsState()
                    val currentService by streamingMusicViewModel.currentService.collectAsState()

                    val matchedAlbum = remember(albumId, searchResults, currentService) {
                        searchResults.albums.firstOrNull { it.id == albumId }
                            ?: StreamingAlbum(
                                id = albumId,
                                title = albumName,
                                artist = "",
                                artworkUri = null,
                                songCount = 0,
                                year = 0,
                                sourceType = currentService
                            )
                    }

                    LaunchedEffect(albumId) {
                        if (albumId.isBlank()) {
                            isAlbumLoading = false
                            return@LaunchedEffect
                        }
                        isAlbumLoading = true

                        val albumDetail = streamingMusicViewModel.repository.getAlbumById(albumId)
                        if (albumDetail != null && albumDetail is StreamingAlbum) {
                            streamingAlbum = albumDetail
                        }

                        val targetAlbum = (albumDetail as? StreamingAlbum) ?: matchedAlbum
                        var songs = streamingMusicViewModel.getAlbumSongs(targetAlbum)

                        if (songs.isEmpty() && albumName.isNotBlank()) {
                            val queueSongs = streamingMusicViewModel.queue.value
                            val queueMatches = queueSongs.filter {
                                it.album.equals(albumName, ignoreCase = true)
                            }
                            if (queueMatches.isNotEmpty()) {
                                songs = queueMatches
                                if (streamingAlbum == null) {
                                    val first = queueMatches.first()
                                    streamingAlbum = StreamingAlbum(
                                        id = albumId,
                                        title = albumName,
                                        artist = first.albumArtist ?: first.artist,
                                        artworkUri = first.artworkUri,
                                        songCount = queueMatches.size,
                                        year = first.year,
                                        sourceType = currentService
                                    )
                                }
                            }
                        }

                        albumSongs = songs
                        isAlbumLoading = false
                    }

                    val localAlbumSongs = remember(albumSongs) {
                        albumSongs.map { it.toDisplaySong() }
                    }

                    val localAlbum = remember(matchedAlbum, streamingAlbum, localAlbumSongs) {
                        val active = streamingAlbum ?: matchedAlbum
                        active.toLibraryAlbum(localAlbumSongs)
                    }

                    val albumSongsById = remember(albumSongs) { albumSongs.associateBy { it.id } }
                    var showSongInfoSheet by remember { mutableStateOf(false) }
                    var selectedSongForInfo by remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }

                    AlbumDetailScreen(
                        albumId = albumId,
                        albumName = localAlbum.title,
                        onBack = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        },
                        onSongClick = { localSong ->
                            albumSongsById[localSong.id]?.let(playStreamingSongNow)
                        },
                        onPlayAll = { songs ->
                            if (albumSongs.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = albumSongs,
                                    startIndex = 0,
                                    shuffle = false
                                )
                            }
                        },
                        onShufflePlay = {
                            if (albumSongs.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = albumSongs,
                                    startIndex = 0,
                                    shuffle = true
                                )
                            }
                        },
                        onAddToQueue = { localSong ->
                            albumSongsById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.addSongToQueue(streamingSong, viewModel)
                            }
                        },
                        onAddToQueueAll = { localSongs ->
                            streamingMusicViewModel.addSongsToQueue(localSongs.mapNotNull { albumSongsById[it.id] }, viewModel)
                        },
                        onAddSongToPlaylist = { localSong ->
                            albumSongsById[localSong.id]?.let { onStreamingAddSongToPlaylist(it) }
                        },
                        onGoToArtist = { song ->
                            val artistName = song.artist.trim()
                            if (artistName.isNotBlank()) {
                                val streamingSong = albumSongsById[song.id]
                                val artistId = streamingSong?.artist?.trim() ?: artistName
                                navController.navigate(StreamingRoutes.artist(artistId, artistName)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onPlayerClick = {
                            navController.navigate(Screen.Player.route) {
                                launchSingleTop = true
                            }
                        },
                        onPlayNext = { localSong ->
                            albumSongsById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.playNext(streamingSong, viewModel)
                            }
                        },
                        onToggleFavorite = { localSong ->
                            albumSongsById[localSong.id]?.let { streamingSong ->
                                if (!ProductCapabilities.richStreamingFeatures) {
                                    // issue 169 #8: public favorites are not supported in this build; say so instead of nothing.
                                    RhythmMessages.info(context, R.string.msg_nav_favorite_unsupported)
                                    return@let
                                }
                                val isLiked = streamingLikedSongIds.contains(streamingSong.id)
                                if (isLiked) streamingMusicViewModel.unlikeSong(streamingSong)
                                else streamingMusicViewModel.likeSong(streamingSong)
                            }
                        },
                        isStreamingMode = true,
                        allowSongOptions = !ProductCapabilities.lanSubsonicOnly,
                        favoriteSongs = streamingLikedSongIds,
                        onShowSongInfo = { song ->
                            selectedSongForInfo = song
                            showSongInfoSheet = true
                        },
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        albumOverride = localAlbum,
                        songsOverride = localAlbumSongs,
                        isContentLoadingOverride = isAlbumLoading,
                        viewModel = viewModel
                    )

                    if (showSongInfoSheet && selectedSongForInfo != null) {
                        SongInfoBottomSheet(
                            song = selectedSongForInfo,
                            onDismiss = {
                                showSongInfoSheet = false
                                selectedSongForInfo = null
                            },
                            appSettings = appSettings,
                            isStreamingMode = true
                        )
                    }
                }

                composable(
                    route = StreamingRoutes.ArtistDetail,
                    arguments = listOf(
                        navArgument("artistId") { type = NavType.StringType },
                        navArgument("artistName") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = ""
                        }
                    ),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                            slideOutVertically(
                                targetOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    }
                ) { backStackEntry ->
                    val artistId = backStackEntry.arguments?.getString("artistId")?.let(Uri::decode).orEmpty()
                    val routeArtistName = backStackEntry.arguments?.getString("artistName")?.let(Uri::decode).orEmpty()

                    val followedArtists by streamingMusicViewModel.followedArtists.collectAsState()
                    val searchResults by streamingMusicViewModel.searchResults.collectAsState()
                    val currentService by streamingMusicViewModel.currentService.collectAsState()

                    val resolvedArtistName = remember(artistId, routeArtistName) {
                        routeArtistName.ifBlank { artistId }
                    }

                    val selectedArtist = remember(
                        artistId,
                        resolvedArtistName,
                        followedArtists,
                        searchResults,
                        currentService
                    ) {
                        (followedArtists + searchResults.artists)
                            .distinctBy { it.id }
                            .firstOrNull { it.id == artistId }
                            ?: StreamingArtist(
                                id = artistId,
                                name = resolvedArtistName.ifBlank {
                                    context.getString(R.string.artists_title)
                                },
                                artworkUri = null,
                                songCount = 0,
                                albumCount = 0,
                                sourceType = currentService
                            )
                    }

                    var artistSongs by remember(artistId) {
                        mutableStateOf(selectedArtist.getTopTracks())
                    }
                    var artistAlbums by remember(artistId) { mutableStateOf<List<StreamingAlbum>>(emptyList()) }
                    var isArtistLoading by remember(artistId) { mutableStateOf(true) }
                    var fetchedArtist by remember(artistId) { mutableStateOf<StreamingArtist?>(null) }

                    LaunchedEffect(artistId, selectedArtist.name) {
                        if (artistId.isBlank()) {
                            artistSongs = emptyList()
                            isArtistLoading = false
                            return@LaunchedEffect
                        }

                        isArtistLoading = true
                        if (selectedArtist.artworkUri == null) {
                            fetchedArtist = streamingMusicViewModel.getArtistInfo(
                                artistId = artistId,
                                artistNameHint = selectedArtist.name
                            )
                        }
                        artistSongs = streamingMusicViewModel.getArtistTopSongs(
                            artistId = artistId,
                            artistNameHint = selectedArtist.name,
                            limit = 80
                        )
                        artistAlbums = streamingMusicViewModel.getArtistAlbums(
                            artistId = artistId,
                            artistNameHint = selectedArtist.name
                        )
                        isArtistLoading = false
                    }

                    val localArtistSongs = remember(artistSongs) {
                        artistSongs.map { it.toDisplaySong() }
                    }
                    val localArtistAlbums = remember(artistAlbums) {
                        artistAlbums.map { it.toLibraryAlbum(emptyList()) }
                    }
                    val effectiveArtist = remember(selectedArtist, fetchedArtist) {
                        when {
                            selectedArtist.artworkUri != null -> selectedArtist
                            fetchedArtist != null -> fetchedArtist!!
                            else -> selectedArtist
                        }
                    }
                    val localArtist = remember(
                        effectiveArtist,
                        resolvedArtistName,
                        localArtistSongs,
                        localArtistAlbums
                    ) {
                        effectiveArtist.toDisplayArtist(
                            fallbackName = resolvedArtistName,
                            songs = localArtistSongs,
                            albums = localArtistAlbums
                        )
                    }
                    val artistSongsById = remember(artistSongs) { artistSongs.associateBy { it.id } }
                    var showSongInfoSheet by remember { mutableStateOf(false) }
                    var selectedSongForInfo by remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }

                    ArtistDetailScreen(
                        viewModel = viewModel,
                        artistName = localArtist.name,
                        onBack = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        },
                        onSongClick = { localSong ->
                            artistSongsById[localSong.id]?.let(playStreamingSongNow)
                        },
                        onAlbumClick = { album ->
                            navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                launchSingleTop = true
                            }
                        },
                        onPlayAll = { songs ->
                            if (artistSongs.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = artistSongs,
                                    startIndex = 0,
                                    shuffle = false
                                )
                            } else {
                                val fallbackQueue = songs.mapNotNull { artistSongsById[it.id] }
                                if (fallbackQueue.isNotEmpty()) {
                                    streamingMusicViewModel.playQueue(
                                        queue = fallbackQueue,
                                        startIndex = 0,
                                        shuffle = false
                                    )
                                }
                            }
                        },
                        onShufflePlay = {
                            if (artistSongs.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = artistSongs,
                                    startIndex = 0,
                                    shuffle = true
                                )
                            }
                        },
                        onAddToQueue = { localSong ->
                            artistSongsById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.addSongToQueue(streamingSong, viewModel)
                            }
                        },
                        onAddToQueueAll = { localSongs ->
                            streamingMusicViewModel.addSongsToQueue(localSongs.mapNotNull { artistSongsById[it.id] }, viewModel)
                        },
                        onAddSongToPlaylist = { localSong ->
                            artistSongsById[localSong.id]?.let { onStreamingAddSongToPlaylist(it) }
                        },
                        onPlayerClick = {
                            navController.navigate(Screen.Player.route) {
                                launchSingleTop = true
                            }
                        },
                        onPlayNext = { localSong ->
                            artistSongsById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.playNext(streamingSong, viewModel)
                            }
                        },
                        onToggleFavorite = { localSong ->
                            artistSongsById[localSong.id]?.let { streamingSong ->
                                if (!ProductCapabilities.richStreamingFeatures) {
                                    // issue 169 #8: public favorites are not supported in this build; say so instead of nothing.
                                    RhythmMessages.info(context, R.string.msg_nav_favorite_unsupported)
                                    return@let
                                }
                                val isLiked = streamingLikedSongIds.contains(streamingSong.id)
                                if (isLiked) streamingMusicViewModel.unlikeSong(streamingSong)
                                else streamingMusicViewModel.likeSong(streamingSong)
                            }
                        },
                        favoriteSongs = streamingLikedSongIds,
                        onShowSongInfo = { song ->
                            selectedSongForInfo = song
                            showSongInfoSheet = true
                        },
                        showPlayNextAction = false,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        artistOverride = localArtist,
                        songsOverride = localArtistSongs,
                        albumsOverride = localArtistAlbums,
                        isContentLoadingOverride = isArtistLoading
                    )

                    if (showSongInfoSheet && selectedSongForInfo != null) {
                        SongInfoBottomSheet(
                            song = selectedSongForInfo,
                            onDismiss = {
                                showSongInfoSheet = false
                                selectedSongForInfo = null
                            },
                            appSettings = appSettings,
                            isStreamingMode = true
                        )
                    }
                }

                composable(
                    route = StreamingRoutes.PlaylistDetail,
                    arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
                    enterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                            scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(400, easing = EaseOutQuint)
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(350)) +
                            scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(300, easing = EaseInOutQuart)
                            )
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                            scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(400, easing = EaseOutQuint)
                            )
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(350)) +
                            scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(300, easing = EaseInOutQuart)
                            )
                    }
                ) { backStackEntry ->
                    val playlistId = backStackEntry.arguments?.getString("playlistId")?.let(Uri::decode).orEmpty()

                    val savedPlaylists by streamingMusicViewModel.savedPlaylists.collectAsState()
                    val featuredPlaylists by streamingMusicViewModel.featuredPlaylists.collectAsState()
                    val searchResults by streamingMusicViewModel.searchResults.collectAsState()

                    val selectedPlaylist = remember(
                        playlistId,
                        savedPlaylists,
                        featuredPlaylists,
                        searchResults
                    ) {
                        (savedPlaylists + featuredPlaylists + searchResults.playlists)
                            .distinctBy { it.id }
                            .firstOrNull { it.id == playlistId }
                    }

                    val playlistTracks = remember(selectedPlaylist) {
                        selectedPlaylist?.getTracks().orEmpty()
                    }
                    val playlistTracksById = remember(playlistTracks) {
                        playlistTracks.associateBy { it.id }
                    }
                    val localPlaylistSongs = remember(playlistTracks) {
                        playlistTracks.map { it.toDisplaySong() }
                    }
                    val localPlaylist = remember(selectedPlaylist, localPlaylistSongs, playlistId) {
                        selectedPlaylist?.toDisplayPlaylist(localPlaylistSongs)
                            ?: Playlist(
                                id = playlistId,
                                name = context.getString(R.string.library_tab_playlists),
                                songs = localPlaylistSongs
                            )
                    }
                    val scope = rememberCoroutineScope()

                    PlaylistDetailScreen(
                        musicViewModel = viewModel,
                        playlist = localPlaylist,
                        isStreamingPlaylist = true,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        onPlayPause = { viewModel.togglePlayPause() },
                        onPlayerClick = {
                            navController.navigate(Screen.Player.route) {
                                launchSingleTop = true
                            }
                        },
                        onPlayAll = {
                            if (playlistTracks.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = playlistTracks,
                                    startIndex = 0,
                                    shuffle = false
                                )
                            }
                        },
                        onShufflePlay = {
                            if (playlistTracks.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = playlistTracks,
                                    startIndex = 0,
                                    shuffle = true
                                )
                            }
                        },
                        onSongClick = { localSong ->
                            playlistTracksById[localSong.id]?.let(playStreamingSongNow)
                        },
                        onPlaySongFromPlaylist = { localSong, _ ->
                            playlistTracksById[localSong.id]?.let(playStreamingSongNow)
                        },
                        onBack = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        },
                        onRemoveSong = { localSong, _ ->
                            playlistTracksById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.removeSongFromPlaylist(playlistId, streamingSong.id)
                            }
                        },
                        onRenamePlaylist = { newName ->
                            selectedPlaylist?.let { playlist ->
                                streamingMusicViewModel.renamePlaylist(playlist, newName)
                            }
                        },
                        onDeletePlaylist = {
                            selectedPlaylist?.let { playlist ->
                                streamingMusicViewModel.deletePlaylist(playlist) { success ->
                                    if (success) {
                                        val popped = navController.popBackStack()
                                        if (!popped) {
                                            // Entry already popped
                                        }
                                    }
                                }
                            }
                        },
                        onSkipNext = { streamingMusicViewModel.skipToNext() },
                        onSearchClick = { navigateToTopLevel(Screen.Search.route) },
                        onPlayNext = { localSong ->
                            playlistTracksById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.playNext(streamingSong, viewModel)
                            }
                        },
                        onAddToQueue = { localSong ->
                            playlistTracksById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.addSongToQueue(streamingSong, viewModel)
                            }
                        },
                        onToggleFavorite = { localSong ->
                            playlistTracksById[localSong.id]?.let { streamingSong ->
                                if (!ProductCapabilities.richStreamingFeatures) {
                                    RhythmMessages.info(context, R.string.msg_nav_favorite_unsupported)
                                    return@let
                                }
                                val isLiked = streamingLikedSongs.any { it.id == streamingSong.id }
                                if (isLiked) streamingMusicViewModel.unlikeSong(streamingSong)
                                else streamingMusicViewModel.likeSong(streamingSong)
                            }
                        },
                        onAddToPlaylist = { localSong ->
                            playlistTracksById[localSong.id]?.let { onStreamingAddSongToPlaylist(it) }
                        },
                        onGoToAlbum = { song ->
                            val baseAlbumId = song.albumId.takeIf { it.isNotBlank() }
                            val albumArtist = song.albumArtist?.takeIf { it.isNotBlank() } ?: song.artist
                            val matchingAlbum = streamingAlbumCatalog.firstOrNull { album ->
                                val albumMatchesByTrack = album.tracks.any { it.id == song.id }
                                val albumMatchesById = baseAlbumId?.let { album.id == it } == true
                                val albumMatchesByMetadata = album.title.equals(song.album, ignoreCase = true) &&
                                    album.artist.equals(albumArtist, ignoreCase = true)
                                albumMatchesByTrack || albumMatchesById || albumMatchesByMetadata
                            } ?: streamingAlbumCatalog.firstOrNull { album ->
                                album.title.equals(song.album, ignoreCase = true)
                            }

                            val resolvedAlbumId = matchingAlbum?.id ?: baseAlbumId ?: "streaming-playlist:${song.id}:${song.album.lowercase()}"
                            val resolvedAlbumTitle = matchingAlbum?.title ?: song.album

                            navController.navigate(
                                StreamingRoutes.album(resolvedAlbumId, resolvedAlbumTitle)
                            ) {
                                launchSingleTop = true
                            }
                        },
                        onGoToArtist = { song ->
                            val artistName = song.artist.trim()
                            if (artistName.isNotBlank()) {
                                val streamingSong = playlistTracksById[song.id]
                                val artistId = streamingSong?.artist?.trim()?.let { name ->
                                    name
                                } ?: artistName
                                navController.navigate(
                                    StreamingRoutes.artist(artistId, artistName)
                                ) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onShare = { song ->
                            try {
                                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "audio/*"
                                    putExtra(android.content.Intent.EXTRA_STREAM, song.uri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share ${song.title}"))
                            } catch (e: Exception) {
                                RhythmMessages.error(context, R.string.materialplayerscreen_unable_to_share_file)
                            }
                        }
                    )
                }

                composable(
                    route = StreamingRoutes.ServiceSetup,
                    arguments = listOf(navArgument("serviceId") { type = NavType.StringType }),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300))
                    }
                ) { backStackEntry ->
                    val serviceId = backStackEntry.arguments?.getString("serviceId")?.let(Uri::decode).orEmpty()
                    StreamingServiceSetupScreen(
                        serviceId = serviceId,
                        viewModel = streamingMusicViewModel,
                        onBackClick = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        }
                    )
                }

                composable(
                    route = StreamingRoutes.GoSettings,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300))
                    }
                ) {
                    GoSettingsScreen(
                        onBackClick = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        },
                        onConfigureCurrentProvider = { serviceId ->
                            navController.navigate(StreamingRoutes.serviceSetup(serviceId)) {
                                launchSingleTop = true
                            }
                        },
                        viewModel = streamingMusicViewModel
                    )
                }

                composable(
                    route = Screen.Library.route,
                    arguments = listOf(
                        navArgument("tab") {
                            type = NavType.StringType
                            defaultValue = "songs"
                        }
                    ),
                    enterTransition = {
                        when (initialState.destination.route) {
                            Screen.Home.route -> {
                                // Horizontal slide animation when coming from Home
                                fadeIn(animationSpec = tween(300)) +
                                        slideInHorizontally(
                                            initialOffsetX = { it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Default animation for other sources
                                fadeIn(animationSpec = tween(300))
                            }
                        }
                    },
                    exitTransition = {
                        when (targetState.destination.route) {
                            Screen.Home.route -> {
                                // Horizontal slide animation when going to Home
                                fadeOut(animationSpec = tween(300)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Default animation for other destinations
                                fadeOut(animationSpec = tween(300))
                            }
                        }
                    },
                    popEnterTransition = {
                        when (initialState.destination.route) {
                            Screen.Home.route -> {
                                // Restore horizontal slide animation when popping back from Home
                                fadeIn(animationSpec = tween(300)) +
                                        slideInHorizontally(
                                            initialOffsetX = { it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Simple faster fade animation when popping back from other screens
                                fadeIn(animationSpec = tween(200))
                            }
                        }
                    },
                    popExitTransition = {
                        when (targetState.destination.route) {
                            Screen.Home.route -> {
                                // Restore horizontal slide animation when popping back to Home
                                fadeOut(animationSpec = tween(300)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Simple faster fade animation when being popped from for other destinations
                                fadeOut(animationSpec = tween(200))
                            }
                        }
                    }
                ) {
                    val tabArg = it.arguments?.getString("tab") ?: "songs"
                    val initialTab = when (tabArg) {
                        "playlists" -> LibraryTab.PLAYLISTS
                        "albums" -> LibraryTab.ALBUMS
                        "artists" -> LibraryTab.ARTISTS
                        "scores" -> LibraryTab.SCORES
                        "explorer" -> LibraryTab.EXPLORER
                        else -> LibraryTab.SONGS
                    }

                    LibraryScreen(
                        songs = if (isStreamingMode) streamingMappedSongs else nativeSongs,
                        albums = if (isStreamingMode) streamingMappedAlbums else libraryAlbums,
                        playlists = if (isStreamingMode) streamingMappedPlaylists else playlists,
                        artists = if (isStreamingMode) streamingMappedArtists else artists,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        onSongClick = { song ->
                            if (isStreamingMode) {
                                if (respectAlbumOnPlay) {
                                    val index = streamingMappedSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                    playStreamingMappedQueue(streamingMappedSongs, index, false)
                                } else {
                                    playStreamingMappedQueue(listOf(song), 0, false)
                                }
                            } else {
                                playNativeSong(song)
                            }
                        },
                        onPlayPause = onPlayPause,
                        onPlayerClick = {
                            navController.navigate(Screen.Player.route) {
                                launchSingleTop = true
                            }
                        },
                        onPlaylistClick = { playlist ->
                            if (isStreamingMode) {
                                navController.navigate(StreamingRoutes.playlist(playlist.id)) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Screen.PlaylistDetail.createRoute(playlist.id))
                            }
                        },
                        onAddPlaylist = {
                            // This is now handled internally with the dialog
                        },
                        onAlbumClick = { album ->
                            if (isStreamingMode) {
                                navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                    launchSingleTop = true
                                }
                            } else {
                                openNativeAlbum(album)
                            }
                        },
                        onArtistClick = { artist ->
                            if (isStreamingMode) {
                                navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Screen.ArtistDetail.createRoute(artist.name))
                            }
                        },
                        onAlbumShufflePlay = { album ->
                            if (isStreamingMode) {
                                playStreamingMappedQueue(album.songs, 0, true)
                            } else {
                                playCatalogQueue(album.songs, 0, true)
                            }
                        },
                        onPlayQueue = { queue ->
                            if (isStreamingMode) {
                                playStreamingMappedQueue(queue, 0, false)
                            } else {
                                playCatalogQueue(queue, 0, false)
                            }
                        },
                        onPlayQueueFromIndex = { queue, startIndex ->
                            if (isStreamingMode) {
                                playStreamingMappedQueue(queue, startIndex, false)
                            } else {
                                playCatalogQueue(queue, startIndex, false)
                            }
                        },
                        onShuffleQueue = { queue ->
                            if (isStreamingMode) {
                                playStreamingMappedQueue(queue, 0, true)
                            } else {
                                playCatalogQueue(queue, 0, true)
                            }
                        },
                        onAlbumBottomSheetClick = { album ->
                            if (isStreamingMode) {
                                navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                    launchSingleTop = true
                                }
                            } else {
                                openNativeAlbum(album)
                            }
                        },
                        onSort = {
                            // Implement sort functionality
                            viewModel.sortLibrary()
                        },
                        onAddSongToPlaylist = { song, playlistId ->
                            if (isStreamingMode) {
                                streamingSongById[song.id]?.let { onStreamingAddSongToPlaylist(it) }
                            } else {
                                viewModel.addSongToPlaylist(song, playlistId) { message ->
                                    RhythmMessages.info(context, message)
                                }
                            }
                        },
                        onCreatePlaylist = { name ->
                            if (isStreamingMode) {
                                streamingMusicViewModel.createPlaylist(name)
                            } else {
                                viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                            }
                        },
                        onRefreshClick = {
                            if (isStreamingMode) {
                                streamingMusicViewModel.refreshHome()
                            } else {
                                refreshNativeLibrary()
                            }
                        }, // Added onRefreshClick
                        additionalRefreshInProgress = catalogState.refreshing || streamingIsLoading,
                        sortOrder = sortOrder,
                        onSkipNext = onSkipNext,
                        onAddToQueue = { song ->
                            queueNativeSong(song, false)
                        },
                        onPlayNext = { song -> queueNativeSong(song, true) },
                        onAddSongsToQueue = { songs, playNext ->
                            if (isStreamingMode) {
                                streamingMusicViewModel.addSongsToQueue(
                                    songs.mapNotNull { song -> streamingSongById[song.id] },
                                    viewModel,
                                    playNext,
                                )
                            } else {
                                queueNativeSongs(songs, playNext)
                            }
                        },
                        initialTab = initialTab,
                        musicViewModel = viewModel, // Pass musicViewModel
                        onExportAllPlaylists = if (isStreamingMode) null else { format, includeDefault, userDirectoryUri, resultCallback ->
                            // Export all playlists with optional user-selected directory
                            viewModel.exportAllPlaylists(
                                format,
                                includeDefault,
                                userDirectoryUri
                            ) { result ->
                                result.fold(
                                    onSuccess = { message ->
                                        RhythmMessages.info(context, message)
                                    },
                                    onFailure = { error ->
                                        RhythmMessages.failure(context, R.string.msg_backup_export_failed, error)
                                    }
                                )
                                resultCallback(result)
                            }
                        },
                        onImportPlaylist = if (isStreamingMode) null else { uri, resultCallback, onRestartRequired ->
                            // Import playlist from URI with restart functionality
                            viewModel.importPlaylist(uri, { result ->
                                result.fold(
                                    onSuccess = { message ->
                                        RhythmMessages.info(context, message)
                                    },
                                    onFailure = { error ->
                                        RhythmMessages.failure(context, R.string.msg_backup_import_failed, error)
                                    }
                                )
                                resultCallback(result)
                            }, onRestartRequired = {
                                // Trigger restart dialog or function
                                onRestartRequired?.invoke()
                            })
                        },
                        onRestartApp = {
                            viewModel.restartApp()
                        },
                            onNavigateToArtist = { artist ->
                                if (isStreamingMode) {
                                    navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(Screen.ArtistDetail.createRoute(artist.name))
                                }
                            },
                        onOpenManualMetadata = { song ->
                            navController.navigateToDeviceManualMetadata(
                                song.id,
                                io.github.cluno1.sonorus.features.local.data.device
                                    .DeviceManualMetadataKind.LYRICS,
                            )
                        },
                        isStreamingMode = isStreamingMode,
                        streamingServiceName = streamingServiceName,
                        streamingServiceConnected = streamingServiceConnected,
                        streamingIsLoading = streamingIsLoading,
                        streamingError = streamingError,
                        onConfigureService = { serviceId ->
                            val target = StreamingServiceOptions.defaults
                                .firstOrNull { it.id.equals(serviceId, ignoreCase = true) }
                                ?.id
                                ?: streamingServiceId
                            navController.navigate(StreamingRoutes.serviceSetup(target)) {
                                launchSingleTop = true
                            }
                        },
                        onStreamingPlayNext = { song ->
                            streamingSongById[song.id]?.let { original ->
                                streamingMusicViewModel.playNext(original, viewModel)
                            }
                        },
                        onStreamingAddToQueue = { song ->
                            streamingSongById[song.id]?.let { original ->
                                streamingMusicViewModel.addSongToQueue(original, viewModel)
                            }
                        },
                        onStreamingToggleFavorite = if (isStreamingMode && ProductCapabilities.richStreamingFeatures) ({ song ->
                            streamingSongById[song.id]?.let { original ->
                                val isLiked = streamingLikedSongIds.contains(original.id)
                                if (isLiked) streamingMusicViewModel.unlikeSong(original)
                                else streamingMusicViewModel.likeSong(original)
                            }
                        }) else null,
                        onStreamingSetFavorite = if (isStreamingMode && ProductCapabilities.richStreamingFeatures) ({ song, shouldLike ->
                            streamingSongById[song.id]?.let { original ->
                                if (shouldLike) streamingMusicViewModel.likeSong(original)
                                else streamingMusicViewModel.unlikeSong(original)
                            }
                        }) else null,
                        streamingFavoriteSongIds = streamingLikedSongIds,
                        scoreWorks = if (isStreamingMode) emptyList() else catalogState.scoreWorks,
                        scoreArtworkServerUrl = catalogState.serverUrl,
                        onScoreWorkClick = { work, _ ->
                            val option = work.currentScoreOption()
                            if (option != null) {
                                navController.navigate(
                                    Screen.CatalogScore.createRoute(
                                        work.workId,
                                        option.scoreId,
                                        option.revisionId,
                                        work.title,
                                        option.scoreLabel,
                                        option.partCount,
                                    )
                                ) { launchSingleTop = true }
                            }
                        },
                        )
                }

                composable(
                    route = Screen.Player.route,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None }
                ) {
                    Box(modifier = Modifier.fillMaxSize())
                }

                // Add playlist detail screen
                @OptIn(ExperimentalMaterial3Api::class)
                composable(
                    route = Screen.PlaylistDetail.route,
                    arguments = listOf(
                        navArgument("playlistId") {
                            type = NavType.StringType
                        }
                    ),
                    // Enhanced transitions to match AboutScreen pattern
                    enterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                                scaleIn(
                                    initialScale = 0.85f,
                                    animationSpec = tween(400, easing = EaseOutQuint)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(350)) +
                                scaleOut(
                                    targetScale = 0.85f,
                                    animationSpec = tween(300, easing = EaseInOutQuart)
                                )
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                                scaleIn(
                                    initialScale = 0.85f,
                                    animationSpec = tween(400, easing = EaseOutQuint)
                                )
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(350)) +
                                scaleOut(
                                    targetScale = 0.85f,
                                    animationSpec = tween(300, easing = EaseInOutQuart)
                                )
                    }
                ) { backStackEntry ->
                    val playlistId = backStackEntry.arguments?.getString("playlistId") ?: ""
                    val playlist = playlists.find { it.id == playlistId }
                    val favoriteSongs by viewModel.favoriteSongs.collectAsState()

                    // Album/Artist data for bottom sheets
                    val allAlbums by viewModel.albums.collectAsState()
                    val playlistHaptics = LocalHapticFeedback.current

                    // Write permission launcher for Android 11+ metadata editing
                    val writePermissionLauncher = rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
                    ) { result: androidx.activity.result.ActivityResult ->
                        if (result.resultCode == android.app.Activity.RESULT_OK) {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.completeBatchMetadataWriteAfterPermission(
                                    onSuccess = {
                                        RhythmMessages.success(context, R.string.localnavigation_metadata_saved_successfully)
                                    },
                                    onError = { errorMessage ->
                                        RhythmMessages.error(context, errorMessage, long = true)
                                    }
                                )
                            } else {
                                viewModel.completeMetadataWriteAfterPermission(
                                    onSuccess = {
                                        RhythmMessages.success(context, R.string.localnavigation_metadata_saved_successfully)
                                    },
                                    onError = { errorMessage ->
                                        RhythmMessages.error(context, errorMessage, long = true)
                                    }
                                )
                            }
                        } else {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.cancelPendingBatchMetadataWrite()
                            } else {
                                viewModel.cancelPendingMetadataWrite()
                            }
                            RhythmMessages.error(context, context.getString(R.string.localnavigation_permission_denied_changes_saved), long = true)
                        }
                    }

                    if (playlist != null) {
                        PlaylistDetailScreen(
                            musicViewModel = viewModel,
                            playlist = playlist,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            onPlayPause = onPlayPause,
                            onPlayerClick = {
                                navController.navigate(Screen.Player.route) {
                                    launchSingleTop = true
                                }
                            },
                            onPlayAll = {
                                playCatalogQueue(playlist.songs, 0, false)
                            },
                            onShufflePlay = {
                                playCatalogQueue(playlist.songs, 0, true)
                            },
                            onSongClick = playNativeSong,
                            onPlaySongFromPlaylist = { song, _ -> playNativeSong(song) },
                            onBack = {
                                navigateBackOrToLanding()
                            },
                            onRemoveSong = { song, message ->
                                viewModel.removeSongFromPlaylist(
                                    song,
                                    playlistId
                                ) { snackbarMessage ->
                                    RhythmMessages.info(context, snackbarMessage)
                                }
                            },
                            onRenamePlaylist = { newName ->
                                viewModel.renamePlaylist(playlistId, newName)
                            },
                            onDeletePlaylist = {
                                viewModel.deletePlaylist(playlistId)
                                navigateBackOrToLanding()
                            },
                            onAddSongsToPlaylist = {},
                            onSkipNext = onSkipNext,
                            onReorderSongs = { fromIndex, toIndex ->
                                viewModel.reorderPlaylistSongs(playlistId, fromIndex, toIndex)
                            },
                            onUpdatePlaylistSongs = { newSongList ->
                                viewModel.updatePlaylistSongs(playlistId, newSongList)
                            },
                            onPlayNext = { song -> queueNativeSong(song, true) },
                            onAddToQueue = { song -> queueNativeSong(song, false) },
                            onGoToAlbum = { song ->
                                val album = allAlbums.findAlbumForSong(song)
                                if (album != null) {
                                    navController.navigate(Screen.AlbumDetail.createRoute(album.id, album.title))
                                }
                            },
                            onGoToArtist = { song ->
                                val separatorEnabled = appSettings.artistSeparatorEnabled.value
                                val delimiters = appSettings.artistSeparatorDelimiters.value.ifBlank { io.github.cluno1.sonorus.shared.data.model.AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }
                                val candidates = ArtistSeparator.splitArtistNames(
                                    song.artist,
                                    delimiters = delimiters,
                                    enabled = separatorEnabled
                                )
                                val artistRouteName = candidates.firstOrNull { candidate ->
                                    artists.any { it.name.equals(candidate, ignoreCase = true) }
                                } ?: candidates.firstOrNull()?.trim().orEmpty().ifBlank {
                                    song.artist.trim()
                                }

                                if (artistRouteName.isNotBlank()) {
                                    navController.navigate(Screen.ArtistDetail.createRoute(artistRouteName))
                                }
                            },
                            onShare = { song ->
                                try {
                                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "audio/*"
                                        putExtra(android.content.Intent.EXTRA_STREAM, song.uri)
                                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Share ${song.title}"))
                                } catch (e: Exception) {
                                    RhythmMessages.error(context, R.string.materialplayerscreen_unable_to_share_file)
                                }
                            },
                            onOpenManualMetadata = { song ->
                                navController.navigateToDeviceManualMetadata(
                                    song.id,
                                    io.github.cluno1.sonorus.features.local.data.device
                                        .DeviceManualMetadataKind.LYRICS,
                                )
                            },
                        )
                    }
                }

                // Artist Detail Screen
                composable(
                    route = Screen.ArtistDetail.route,
                    arguments = listOf(
                        navArgument("artistName") {
                            type = NavType.StringType
                        }
                    ),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) { backStackEntry ->
                    val artistName = backStackEntry.arguments?.getString("artistName")?.let { Uri.decode(it) } ?: ""
                    val favoriteSongs by viewModel.favoriteSongs.collectAsState()
                    var pendingMetadataEditCompleteCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
                    
                    // Write permission launcher for Android 11+ metadata editing
                    val writePermissionLauncher = rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
                    ) { result: ActivityResult ->
                        if (result.resultCode == android.app.Activity.RESULT_OK) {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.completeBatchMetadataWriteAfterPermission(
                                    onSuccess = {
                                        RhythmMessages.success(context, R.string.localnavigation_metadata_saved_successfully)
                                    },
                                    onError = { errorMessage ->
                                        RhythmMessages.error(context, errorMessage, long = true)
                                    }
                                )
                            } else {
                                viewModel.completeMetadataWriteAfterPermission(
                                    onSuccess = {
                                        RhythmMessages.success(context, R.string.localnavigation_metadata_saved_successfully)
                                        pendingMetadataEditCompleteCallback?.invoke(true)
                                        pendingMetadataEditCompleteCallback = null
                                    },
                                    onError = { errorMessage ->
                                        RhythmMessages.error(context, errorMessage, long = true)
                                        pendingMetadataEditCompleteCallback?.invoke(false)
                                        pendingMetadataEditCompleteCallback = null
                                    }
                                )
                            }
                        } else {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.cancelPendingBatchMetadataWrite()
                            } else {
                                viewModel.cancelPendingMetadataWrite()
                                pendingMetadataEditCompleteCallback?.invoke(false)
                                pendingMetadataEditCompleteCallback = null
                            }
                            RhythmMessages.error(context, context.getString(R.string.localnavigation_permission_denied_changes_saved), long = true)
                        }
                    }
                    
                    // State for bottom sheets
                    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
                    var selectedSongForPlaylist by remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }
                    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
                    var songForCreatePlaylistDialog by remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }
                    var showSongInfoSheet by remember { mutableStateOf(false) }
                    var selectedSongForInfo by remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }
                    
                    ArtistDetailScreen(
                        viewModel = viewModel,
                        artistName = artistName,
                        onBack = {
                            navigateBackOrToLanding()
                        },
                        onSongClick = { song -> playSongNowInPlace(song) },
                        onSongClickInContext = { song, _ -> playSongNowInPlace(song) },
                        onAlbumClick = { album ->
                            navController.navigate(Screen.AlbumDetail.createRoute(album.id, album.title))
                        },
                        onPlayAll = { songs ->
                            if (songs.isNotEmpty()) {
                                viewModel.playSongs(songs)
                            }
                        },
                        onShufflePlay = { songs ->
                            if (songs.isNotEmpty()) {
                                viewModel.playShuffled(songs)
                            }
                        },
                        onAddToQueue = { song ->
                            viewModel.addSongToQueue(song)
                        },
                        onAddToQueueAll = { songs -> queueNativeSongs(songs, false) },
                        onAddSongToPlaylist = { song ->
                            selectedSongForPlaylist = song
                            showAddToPlaylistSheet = true
                        },
                        onPlayerClick = {
                            navController.navigate(Screen.Player.route) {
                                launchSingleTop = true
                            }
                        },
                        onPlayNext = { song ->
                            viewModel.playNext(song)
                        },
                        onToggleFavorite = { song ->
                            viewModel.toggleFavorite(song)
                        },
                        favoriteSongs = favoriteSongs,
                        onShowSongInfo = { song ->
                            selectedSongForInfo = song
                            showSongInfoSheet = true
                        },
                        onOpenManualArtistArtwork = { song, targetArtistName ->
                            navController.navigateToDeviceManualMetadata(
                                song.id,
                                io.github.cluno1.sonorus.features.local.data.device
                                    .DeviceManualMetadataKind.ARTIST_ARTWORK,
                                targetArtistName,
                            )
                        },
                        currentSong = currentSong,
                        isPlaying = isPlaying
                    )
                    
                    // Add to playlist bottom sheet
                    if (showAddToPlaylistSheet && selectedSongForPlaylist != null) {
                        AddToPlaylistBottomSheet(
                            song = selectedSongForPlaylist!!,
                            playlists = playlists,
                            onDismissRequest = { 
                                showAddToPlaylistSheet = false
                                selectedSongForPlaylist = null
                            },
                            onAddToPlaylist = { playlist ->
                                viewModel.addSongToPlaylist(selectedSongForPlaylist!!, playlist.id) { message ->
                                    RhythmMessages.info(context, message)
                                }
                                showAddToPlaylistSheet = false
                                selectedSongForPlaylist = null
                            },
                            onCreateNewPlaylist = {
                                songForCreatePlaylistDialog = selectedSongForPlaylist
                                showCreatePlaylistDialog = true
                                showAddToPlaylistSheet = false
                            }
                        )
                    }

                    if (showCreatePlaylistDialog) {
                        CreatePlaylistDialog(
                            onDismiss = {
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            },
                            onConfirm = { name ->
                                viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            },
                            song = songForCreatePlaylistDialog,
                            onConfirmWithSong = { name ->
                                if (songForCreatePlaylistDialog != null) {
                                    viewModel.createPlaylist(name, listOf(songForCreatePlaylistDialog!!)) { message ->
                                        RhythmMessages.info(context, message)
                                    }
                                } else {
                                    viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                                }
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            }
                        )
                    }
                    
                    // Song info bottom sheet
                    if (showSongInfoSheet && selectedSongForInfo != null) {
                        val infoSong = selectedSongForInfo!!
                        SongInfoBottomSheet(
                            song = infoSong,
                            onDismiss = { 
                                showSongInfoSheet = false
                                selectedSongForInfo = null
                            },
                            appSettings = appSettings,
                            onEditSong = { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                                pendingMetadataEditCompleteCallback = onComplete
                                viewModel.saveMetadataChanges(
                                    song = infoSong,
                                    title = title,
                                    artist = artist,
                                    album = album,
                                    genre = genre,
                                    year = year,
                                    trackNumber = trackNumber,
                                    artworkUri = artworkUri,
                                    removeArtwork = removeArtwork,
                                    albumArtist = albumArtist,
                                    composer = composer,
                                    discNumber = discNumber,
                                    onSuccess = { fileWriteSucceeded ->
                                        if (fileWriteSucceeded) {
                                            RhythmMessages.success(context, R.string.localnavigation_metadata_saved_successfully_to)
                                        }
                                        pendingMetadataEditCompleteCallback?.invoke(true)
                                        pendingMetadataEditCompleteCallback = null
                                    },
                                    onError = { errorMessage ->
                                        RhythmMessages.error(context, errorMessage, long = true)
                                        pendingMetadataEditCompleteCallback?.invoke(false)
                                        pendingMetadataEditCompleteCallback = null
                                    },
                                    onPermissionRequired = { pendingRequest ->
                                        try {
                                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                                pendingRequest.intentSender
                                            ).build()
                                            writePermissionLauncher.launch(intentSenderRequest)
                                        } catch (e: Exception) {
                                            RhythmMessages.error(context, R.string.localnavigation_permission_required_to_modify)
                                            pendingMetadataEditCompleteCallback?.invoke(false)
                                            pendingMetadataEditCompleteCallback = null
                                        }
                                    }
                                )
                            },
                            onOpenManualMetadata = if (
                                infoSong.canSearchLyricsManually()
                            ) {
                                {
                                    navController.navigateToDeviceManualMetadata(
                                        infoSong.id,
                                        io.github.cluno1.sonorus.features.local.data.device
                                            .DeviceManualMetadataKind.LYRICS,
                                    )
                                }
                            } else null,
                        )
                    }

                }

                // Album Detail Screen
                composable(
                    route = Screen.AlbumDetail.route,
                    arguments = listOf(
                        navArgument("albumId") { type = NavType.StringType },
                        navArgument("albumName") { type = NavType.StringType }
                    ),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) { backStackEntry ->
                    val albumId = backStackEntry.arguments?.getString("albumId")?.let { Uri.decode(it) } ?: ""
                    val albumName = backStackEntry.arguments?.getString("albumName")?.let { Uri.decode(it) } ?: ""
                    val favoriteSongs by viewModel.favoriteSongs.collectAsState()
                    val remoteAlbum = catalogAlbums.firstOrNull { it.id == albumId }
                        ?: streamingMappedAlbums.firstOrNull {
                            ProductCapabilities.lanSubsonicOnly && it.id == albumId
                        }
                        ?: discoverAlbums.firstOrNull { it.id == albumId }
                        ?: foundPublicAlbums.firstOrNull { it.id == albumId }
                    LaunchedEffect(albumId) {
                        if (DiscoverPlaylistIds.isDiscover(albumId)) loadDiscoverAlbum(albumId) {}
                    }

                    // Write permission launcher for Android 11+ metadata editing
                    val writePermissionLauncher = rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
                    ) { result: androidx.activity.result.ActivityResult ->
                        if (result.resultCode == android.app.Activity.RESULT_OK) {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.completeBatchMetadataWriteAfterPermission(
                                    onSuccess = {
                                        RhythmMessages.success(context, R.string.localnavigation_metadata_saved_successfully)
                                    },
                                    onError = { errorMessage ->
                                        RhythmMessages.error(context, errorMessage, long = true)
                                    }
                                )
                            }
                        } else {
                            viewModel.cancelPendingBatchMetadataWrite()
                            RhythmMessages.error(context, context.getString(R.string.localnavigation_permission_denied_changes_saved), long = true)
                        }
                    }

                    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
                    var selectedSongForPlaylist by remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }
                    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
                    var songForCreatePlaylistDialog by remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }
                    var showSongInfoSheet by remember { mutableStateOf(false) }
                    var selectedSongForInfo by remember { mutableStateOf<io.github.cluno1.sonorus.shared.data.model.Song?>(null) }

                    AlbumDetailScreen(
                        albumId = albumId,
                        albumName = albumName,
                        onBack = {
                            navigateBackOrToLanding()
                        },
                        onSongClick = playNativeSong,
                        onSongClickInContext = { song, _ ->
                            if (remoteAlbum != null) playNativeSong(song) else playSongNowInPlace(song)
                        },
                        onPlayAll = { songs ->
                            if (songs.isNotEmpty()) {
                                if (remoteAlbum != null) playCatalogQueue(songs, 0, false)
                                else viewModel.playSongs(songs)
                            }
                        },
                        onShufflePlay = { songs ->
                            if (songs.isNotEmpty()) {
                                if (remoteAlbum != null) playCatalogQueue(songs, 0, true)
                                else viewModel.playShuffled(songs)
                            }
                        },
                        onAddToQueue = { song -> queueNativeSong(song, false) },
                        onAddToQueueAll = { songs -> queueNativeSongs(songs, false) },
                        onAddSongToPlaylist = { song ->
                            selectedSongForPlaylist = song
                            showAddToPlaylistSheet = true
                        },
                        onPlayerClick = {
                            navController.navigate(Screen.Player.route) {
                                launchSingleTop = true
                            }
                        },
                        onPlayNext = { song -> queueNativeSong(song, true) },
                        onToggleFavorite = { song ->
                            viewModel.toggleFavorite(song)
                        },
                        favoriteSongs = favoriteSongs,
                        onShowSongInfo = { song ->
                            selectedSongForInfo = song
                            showSongInfoSheet = true
                        },
                        onAddToBlacklist = { song ->
                            if (UnifiedLibraryPolicy.isDevice(song.id)) appSettings.addToBlacklist(song.id)
                        },
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        albumOverride = remoteAlbum,
                        songsOverride = remoteAlbum?.songs,
                        isContentLoadingOverride = remoteAlbum?.let { album ->
                            if (DiscoverPlaylistIds.isDiscover(album.id)) album.id in discoverLoadingIds
                            else if (UnifiedLibraryPolicy.isLan(album.id)) streamingIsLoading
                            else catalogState.loading
                        },
                        isStreamingMode = remoteAlbum != null,
                        allowSongOptions = true,
                        onEditAlbum = if (remoteAlbum != null) null else { title, artist, artworkUri, removeArtwork, onProgress, onComplete ->
                            val allAlbumsList = viewModel.albums.value
                            val activeAlbum = allAlbumsList.find { it.id == albumId }
                            if (activeAlbum != null) {
                                viewModel.batchEditMetadata(
                                    songs = activeAlbum.songs,
                                    artist = artist,
                                    album = title,
                                    genre = null,
                                    year = null,
                                    artworkUri = artworkUri,
                                    removeArtwork = removeArtwork,
                                    onProgress = onProgress,
                                    onComplete = { successCount, failCount ->
                                        onComplete(successCount, failCount)
                                    },
                                    onPermissionRequired = { pendingRequest ->
                                        try {
                                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                                pendingRequest.intentSender
                                            ).build()
                                            writePermissionLauncher.launch(intentSenderRequest)
                                        } catch (e: Exception) {
                                            RhythmMessages.failure(context, R.string.msg_permission_request_failed, e, long = true)
                                            viewModel.cancelPendingBatchMetadataWrite()
                                        }
                                    }
                                )
                            }
                        },
                        onGoToArtist = { song ->
                            if (remoteAlbum != null) return@AlbumDetailScreen
                            val separatorEnabled = appSettings.artistSeparatorEnabled.value
                            val delimiters = appSettings.artistSeparatorDelimiters.value.ifBlank { io.github.cluno1.sonorus.shared.data.model.AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }
                            val candidates = io.github.cluno1.sonorus.util.ArtistSeparator.splitArtistNames(
                                song.artist,
                                delimiters = delimiters,
                                enabled = separatorEnabled
                            )
                            val artistRouteName = candidates.firstOrNull { candidate ->
                                artists.any { it.name.equals(candidate, ignoreCase = true) }
                            } ?: candidates.firstOrNull()?.trim().orEmpty().ifBlank {
                                song.artist.trim()
                            }
                            if (artistRouteName.isNotBlank()) {
                                navController.navigate(Screen.ArtistDetail.createRoute(artistRouteName))
                            }
                        },
                        onShare = { song ->
                            if (remoteAlbum != null) return@AlbumDetailScreen
                            try {
                                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "audio/*"
                                    putExtra(android.content.Intent.EXTRA_STREAM, song.uri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share ${song.title}"))
                            } catch (e: Exception) {
                                RhythmMessages.error(context, R.string.materialplayerscreen_unable_to_share_file)
                            }
                        },
                        viewModel = viewModel
                    )

                    // Bottom sheets & Dialogs helpers
                    if (showAddToPlaylistSheet && selectedSongForPlaylist != null) {
                        AddToPlaylistBottomSheet(
                            song = selectedSongForPlaylist!!,
                            playlists = playlists,
                            onDismissRequest = { 
                                showAddToPlaylistSheet = false
                                selectedSongForPlaylist = null
                            },
                            onAddToPlaylist = { playlist ->
                                viewModel.addSongToPlaylist(selectedSongForPlaylist!!, playlist.id) { message ->
                                    RhythmMessages.info(context, message)
                                }
                                showAddToPlaylistSheet = false
                                selectedSongForPlaylist = null
                            },
                            onCreateNewPlaylist = {
                                songForCreatePlaylistDialog = selectedSongForPlaylist
                                showCreatePlaylistDialog = true
                                showAddToPlaylistSheet = false
                            }
                        )
                    }

                    if (showCreatePlaylistDialog) {
                        CreatePlaylistDialog(
                            onDismiss = {
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            },
                            onConfirm = { name ->
                                viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            },
                            song = songForCreatePlaylistDialog,
                            onConfirmWithSong = { name ->
                                if (songForCreatePlaylistDialog != null) {
                                    viewModel.createPlaylist(name, listOf(songForCreatePlaylistDialog!!)) { message ->
                                        RhythmMessages.info(context, message)
                                    }
                                } else {
                                    viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                                }
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            }
                        )
                    }

                    if (showSongInfoSheet && selectedSongForInfo != null) {
                        val infoSong = selectedSongForInfo!!
                        val infoSongIsRemote = !UnifiedLibraryPolicy.isDevice(infoSong.id)
                        SongInfoBottomSheet(
                            song = infoSong,
                            onDismiss = { 
                                showSongInfoSheet = false
                                selectedSongForInfo = null
                            },
                            appSettings = appSettings,
                            isStreamingMode = infoSongIsRemote,
                            onEditSong = if (infoSongIsRemote) null else { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                                viewModel.saveMetadataChanges(
                                    song = infoSong,
                                    title = title,
                                    artist = artist,
                                    album = album,
                                    genre = genre,
                                    year = year,
                                    trackNumber = trackNumber,
                                    artworkUri = artworkUri,
                                    removeArtwork = removeArtwork,
                                    albumArtist = albumArtist,
                                    composer = composer,
                                    discNumber = discNumber,
                                    onSuccess = { fileWriteSucceeded ->
                                        if (fileWriteSucceeded) {
                                            RhythmMessages.success(context, R.string.localnavigation_metadata_saved_successfully_to)
                                        }
                                        onComplete(true)
                                    },
                                    onError = { errorMessage ->
                                        RhythmMessages.error(context, errorMessage, long = true)
                                        onComplete(false)
                                    },
                                    onPermissionRequired = { pendingRequest ->
                                        try {
                                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                                pendingRequest.intentSender
                                            ).build()
                                            writePermissionLauncher.launch(intentSenderRequest)
                                        } catch (e: Exception) {
                                            RhythmMessages.error(context, R.string.localnavigation_permission_required_to_modify)
                                            onComplete(false)
                                        }
                                    }
                                )
                            },
                            onOpenManualMetadata = if (
                                !infoSongIsRemote &&
                                io.github.cluno1.sonorus.features.local.data.device.DeviceMetadataPolicy
                                    .isEligible(infoSong.id, infoSong.uri.scheme)
                            ) {
                                {
                                    navController.navigateToDeviceManualMetadata(
                                        infoSong.id,
                                        io.github.cluno1.sonorus.features.local.data.device
                                            .DeviceManualMetadataKind.LYRICS,
                                    )
                                }
                            } else null,
                        )
                    }
                }

                // Add to playlist screen
                @OptIn(ExperimentalMaterial3Api::class)
                composable(
                    Screen.AddToPlaylist.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(300))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    val songToAdd = viewModel.selectedSongForPlaylist.collectAsState().value
                    val targetPlaylistId = viewModel.targetPlaylistId.collectAsState().value

                    var searchQuery by remember { mutableStateOf("") }

                    // If we have a target playlist ID, we're adding songs to that playlist
                    if (targetPlaylistId != null) {
                        val targetPlaylist = playlists.find { it.id == targetPlaylistId }

                        if (targetPlaylist != null) {
                            // Filter available songs
                             val availableSongs =
                                remember(songs, targetPlaylist.songs, searchQuery) {
                                    songs.filter { song ->
                                        // Filter out songs that are already in the playlist
                                        !targetPlaylist.songs.any { it.id == song.id }
                                    }
                                }

                            if (availableSongs.isEmpty() && searchQuery.isBlank()) {
                                // No songs to add and no search query
                                AlertDialog(
                                    onDismissRequest = {
                                        viewModel.clearTargetPlaylistForAddingSongs()
                                        navigateBackOrToLanding()
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = RhythmIcons.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    },
                                    title = { Text(stringResource(R.string.playlist_no_songs_available)) },
                                    text = { Text(stringResource(R.string.playlist_all_in_playlist)) },
                                    confirmButton = {
                                        Button(onClick = {
                                            viewModel.clearTargetPlaylistForAddingSongs()
                                            navigateBackOrToLanding()
                                        }) {
                                            Icon(
                                                imageVector = RhythmIcons.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.ui_ok))
                                        }
                                    },
                                    shape = RoundedCornerShape(24.dp)
                                )
                            } else {
                                AddToPlaylistScreen(
                                    targetPlaylist = targetPlaylist,
                                    availableSongs = availableSongs,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    onBackClick = {
                                        viewModel.clearTargetPlaylistForAddingSongs()
                                        navigateBackOrToLanding()
                                    },
                                    onAddSongsToPlaylist = { songs ->
                                        if (songs.size == 1) {
                                            viewModel.addSongToPlaylist(
                                                songs[0],
                                                targetPlaylistId
                                            ) { message ->
                                                RhythmMessages.info(context, message)
                                            }
                                        } else {
                                            val (successCount, playlistName) = viewModel.addSongsToPlaylist(
                                                songs,
                                                targetPlaylistId
                                            )
                                            RhythmMessages.success(
                                                context,
                                                playlistBatchAddMessage(context, successCount, songs.size, targetPlaylistId, playlistName),
                                            )
                                        }
                                    }
                                )
                            }
                        } else {
                            // Playlist not found, go back
                            LaunchedEffect(Unit) {
                                viewModel.clearTargetPlaylistForAddingSongs()
                                navigateBackOrToLanding()
                            }
                        }
                    }
                    // If we have a song to add (from Player or Search), we're adding it to a playlist
                    else if (songToAdd != null) {
                        // Use a simpler approach without the bottom sheet state
                        var showCreatePlaylistDialog by remember { mutableStateOf(false) }

                        if (showCreatePlaylistDialog) {
                            CreatePlaylistDialog(
                                onDismiss = {
                                    showCreatePlaylistDialog = false
                                },
                                onConfirm = { name ->
                                    viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                                    showCreatePlaylistDialog = false
                                },
                                song = songToAdd,
                                onConfirmWithSong = { name ->
                                    viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                                    // The new playlist will be at the end of the list
                                    val newPlaylist = viewModel.playlists.value.last()
                                    viewModel.addSongToPlaylist(
                                        songToAdd,
                                        newPlaylist.id
                                    ) { message ->
                                        RhythmMessages.info(context, message)
                                    }
                                    viewModel.clearSelectedSongForPlaylist()
                                    navigateBackOrToLanding()
                                }
                            )
                        } else {
                            // Navigate back to the player screen and show the bottom sheet there
                            LaunchedEffect(Unit) {
                                navigateBackOrToLanding()
                            }
                        }
                    } else {
                        // No song selected and no target playlist, go back
                        LaunchedEffect(Unit) {
                            viewModel.clearSelectedSongForPlaylist()
                            viewModel.clearTargetPlaylistForAddingSongs()
                            navigateBackOrToLanding()
                        }
                    }
                }
            }
        }
    }

    // Queue action dialog - show at top level
    val queueActionRequest by viewModel.queueActionRequest.collectAsState()
    val queueListActionRequest by viewModel.queueListActionRequest.collectAsState()
    val currentQueueForDialog by viewModel.currentQueue.collectAsState()

    queueActionRequest?.let { request ->
        QueueActionDialog(
            song = request.song,
            queueSize = currentQueueForDialog.songs.size,
            onDismiss = { viewModel.dismissQueueActionDialog() },
            onClearAndPlay = {
                viewModel.handleQueueActionChoice(request.song, clearQueue = true)
            },
            onAddToQueue = {
                viewModel.handleQueueActionChoice(request.song, clearQueue = false)
            }
        )
    }

    queueListActionRequest?.let { request ->
        QueueListActionDialog(
            queueSize = currentQueueForDialog.songs.size,
            incomingCount = request.songs.size,
            sourceLabel = request.sourceLabel,
            onDismiss = { viewModel.dismissQueueListActionDialog() },
            onReplaceQueue = {
                viewModel.handleQueueListActionChoice("replace")
            },
            onPlayNext = {
                viewModel.handleQueueListActionChoice("play_next")
            },
            onAddToEnd = {
                viewModel.handleQueueListActionChoice("add_to_end")
            }
        )
    }

    // Media scan loader overlay for refresh operations
    AnimatedVisibility(
        visible = isMediaScanning,
        enter = fadeIn(
            animationSpec = tween(
                800,
                easing = androidx.compose.animation.core.EaseOutCubic
            )
        ),
        exit = fadeOut(
            animationSpec = tween(
                800,
                easing = androidx.compose.animation.core.EaseInCubic
            )
        )
    ) {
        MediaScanLoader(
            musicViewModel = viewModel,
            onScanComplete = {
                // Media scan loader will hide automatically when isMediaScanning becomes false
            }
        )
    }

    if (showCreatePlaylistDialog.value) {
        val songForDialog = songForCreatePlaylistDialog.value
        CreatePlaylistDialog(
            onDismiss = {
                showCreatePlaylistDialog.value = false
                songForCreatePlaylistDialog.value = null
            },
            onConfirm = { name ->
                viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                showCreatePlaylistDialog.value = false
                songForCreatePlaylistDialog.value = null
            },
            song = songForDialog,
            onConfirmWithSong = { name ->
                if (songForDialog != null) {
                    viewModel.createPlaylist(name, listOf(songForDialog)) { message ->
                        RhythmMessages.info(context, message)
                    }
                } else {
                    viewModel.createPlaylist(name) { message -> RhythmMessages.success(context, message) }
                }
                showCreatePlaylistDialog.value = false
                songForCreatePlaylistDialog.value = null
            }
        )
    }
}

/**
 * Navigation rail for tablets with Material 3 Expressive design - Local Navigation
 */
@Composable
private fun LocalNavigationRail(
    currentRoute: String,
    navController: NavHostController,
    firstVisibleLibraryTab: LibraryTab,
    context: android.content.Context,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    isFloating: Boolean = true
) {
    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val libraryRoute = Screen.Library.createRoute(firstVisibleLibraryTab)
    val coreItems = listOf(
        LocalNavRailItem(
            route = Screen.Home.route,
            title = stringResource(R.string.home),
            selectedIcon = RhythmIcons.HomeFilled,
            unselectedIcon = RhythmIcons.Home,
            onClick = {
                navigateToTopLevel(Screen.Home.route)
            }
        ),
        LocalNavRailItem(
            route = libraryRoute,
            title = stringResource(R.string.library),
            selectedIcon = RhythmIcons.Navigation.Library,
            unselectedIcon = RhythmIcons.Navigation.LibraryOutlined,
            onClick = {
                navigateToTopLevel(libraryRoute)
            }
        ),
        LocalNavRailItem(
            route = Screen.Rooms.route,
            title = stringResource(R.string.rooms_title),
            selectedIcon = MaterialSymbolIcon("meeting_room", filled = true),
            unselectedIcon = MaterialSymbolIcon("meeting_room"),
            onClick = {
                navigateToTopLevel(Screen.Rooms.route)
            }
        ),
        LocalNavRailItem(
            route = Screen.RhythmStats.route,
            title = stringResource(R.string.localnavigation_stats),
            selectedIcon = MaterialSymbolIcon("auto_graph", filled = true),
            unselectedIcon = MaterialSymbolIcon("auto_graph"),
            onClick = {
                navigateToTopLevel(Screen.RhythmStats.route)
            }
        ),
        LocalNavRailItem(
            route = Screen.Search.route,
            title = stringResource(R.string.search),
            selectedIcon = RhythmIcons.SearchFilled,
            unselectedIcon = RhythmIcons.Search,
            onClick = {
                navigateToTopLevel(Screen.Search.route)
            }
        )
    )

    val settingsItem = LocalNavRailItem(
        route = Screen.Settings.route,
        title = stringResource(R.string.settings_backup_settings),
        selectedIcon = RhythmIcons.SettingsFilled,
        unselectedIcon = RhythmIcons.Settings,
        onClick = {
            navigateToTopLevel(Screen.Settings.route)
        }
    )

    if (isFloating) {
        val floatingItems = coreItems + settingsItem
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                .padding(start = 12.dp, top = 16.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp,
                shadowElevation = 4.dp,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .wrapContentHeight()
                    .width(80.dp)
            ) {
                Column(
                    modifier = Modifier
                        .wrapContentHeight()
                        .padding(vertical = 16.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    floatingItems.forEach { item ->
                        val isSelected = when {
                            item.route == Screen.Home.route -> currentRoute == Screen.Home.route
                            item.route.substringBefore("?") == Screen.Library.route.substringBefore("?") -> currentRoute.startsWith("library")
                            item.route == Screen.Rooms.route -> currentRoute == Screen.Rooms.route
                            item.route == Screen.Search.route -> currentRoute == Screen.Search.route
                            item.route == Screen.RhythmStats.route -> currentRoute == Screen.RhythmStats.route
                            item.route == Screen.Settings.route -> currentRoute == Screen.Settings.route
                            else -> false
                        }
                        LocalNavigationRailItemWithAnimation(
                            item = item,
                            isSelected = isSelected,
                            haptic = haptic,
                            context = context
                        )
                    }
                }
            }
        }
    } else {
        val railContainerColor = MaterialTheme.colorScheme.surfaceContainer
        val railWidth = 84.dp

        Surface(
            color = railContainerColor,
            tonalElevation = 1.dp,
            shadowElevation = 0.dp,
            shape = RectangleShape,
            modifier = Modifier
                .fillMaxHeight()
                .width(railWidth)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp, horizontal = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .wrapContentHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    coreItems.forEach { item ->
                        val isSelected = when {
                            item.route == Screen.Home.route -> currentRoute == Screen.Home.route
                            item.route.substringBefore("?") == Screen.Library.route.substringBefore("?") -> currentRoute.startsWith("library")
                            item.route == Screen.Rooms.route -> currentRoute == Screen.Rooms.route
                            item.route == Screen.Search.route -> currentRoute == Screen.Search.route
                            item.route == Screen.RhythmStats.route -> currentRoute == Screen.RhythmStats.route
                            else -> false
                        }
                        LocalNavigationRailItemWithAnimation(
                            item = item,
                            isSelected = isSelected,
                            haptic = haptic,
                            context = context
                        )
                    }
                }

                Box(
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    LocalNavigationRailItemWithAnimation(
                        item = settingsItem,
                        isSelected = currentRoute == Screen.Settings.route,
                        haptic = haptic,
                        context = context
                    )
                }
            }
        }
    }
}

/**
 * Data class for local navigation rail items
 */
private data class LocalNavRailItem(
    val route: String,
    val title: String,
    val selectedIcon: MaterialSymbolIcon,
    val unselectedIcon: MaterialSymbolIcon,
    val onClick: () -> Unit
)

/**
 * Local navigation rail item with animated selection indicator and spring physics
 */
@Composable
private fun LocalNavigationRailItemWithAnimation(
    item: LocalNavRailItem,
    isSelected: Boolean,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    context: android.content.Context
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.90f
            isSelected -> 1.02f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scale_${item.title}"
    )

    val iconColor by animateColorAsState(
        targetValue = if (isSelected)
            MaterialTheme.colorScheme.onPrimaryContainer
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "iconColor_${item.title}"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected)
            MaterialTheme.colorScheme.onSurface
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "textColor_${item.title}"
    )

    val pillWidth by animateDpAsState(
        targetValue = if (isSelected) 56.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "pillWidth_${item.title}"
    )

    Column(
        modifier = Modifier
            .width(76.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                item.onClick()
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .width(56.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .width(pillWidth)
                        .height(32.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        )
                )
            }

            Icon(
                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.title,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = item.title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
fun androidx.compose.animation.AnimatedVisibilityScope.SlideUpCornerWrapper(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cornerRadius by transition.animateDp(
        label = "slideUpCornerRadius",
        transitionSpec = { androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMedium) }
    ) { state ->
        if (state == androidx.compose.animation.EnterExitState.Visible) 0.dp else 28.dp
    }
    
    androidx.compose.material3.Surface(
        modifier = modifier
            .fillMaxSize()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)),
        color = androidx.compose.ui.graphics.Color.Transparent
    ) {
        content()
    }
}
