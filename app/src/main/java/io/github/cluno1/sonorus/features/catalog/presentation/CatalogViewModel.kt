package io.github.cluno1.sonorus.features.catalog.presentation

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.cluno1.sonorus.R
import io.github.cluno1.sonorus.core.ProductCapabilities
import io.github.cluno1.sonorus.features.catalog.di.CatalogModule
import io.github.cluno1.sonorus.features.catalog.data.local.CatalogQueueStore
import io.github.cluno1.sonorus.features.catalog.domain.CatalogPlaybackItem
import io.github.cluno1.sonorus.features.catalog.domain.CatalogPlaybackPolicy
import io.github.cluno1.sonorus.features.catalog.domain.CatalogFailure
import io.github.cluno1.sonorus.features.catalog.domain.PlaybackDescriptor
import io.github.cluno1.sonorus.features.catalog.domain.ScoreRevision
import io.github.cluno1.sonorus.features.catalog.domain.WorkBundle
import io.github.cluno1.sonorus.features.catalog.domain.WorkSummary
import io.github.cluno1.sonorus.features.catalog.domain.RhythmQueueEntry
import io.github.cluno1.sonorus.features.catalog.domain.CatalogLibraryAlbum
import io.github.cluno1.sonorus.features.catalog.domain.CatalogLibrarySong
import io.github.cluno1.sonorus.features.catalog.domain.CatalogLibraryScoreWork
import io.github.cluno1.sonorus.features.catalog.domain.CatalogLibrarySearchResult
import io.github.cluno1.sonorus.features.catalog.domain.CatalogExternalLyrics
import io.github.cluno1.sonorus.features.catalog.domain.CatalogExternalLyricsSearchResult
import io.github.cluno1.sonorus.features.catalog.domain.CatalogExternalLyricsSource
import io.github.cluno1.sonorus.features.catalog.domain.CatalogLibrarySearchType
import io.github.cluno1.sonorus.features.catalog.domain.CatalogTagWorksPage
import io.github.cluno1.sonorus.features.catalog.domain.CatalogIssuedInvite
import io.github.cluno1.sonorus.features.catalog.domain.CatalogAdminDashboard
import io.github.cluno1.sonorus.features.catalog.domain.CatalogAdminDevice
import io.github.cluno1.sonorus.features.catalog.domain.CatalogSmartEnrollmentError
import io.github.cluno1.sonorus.shared.presentation.components.common.RhythmMessages
import io.github.cluno1.sonorus.features.catalog.domain.CatalogSmartEnrollmentException
import io.github.cluno1.sonorus.features.catalog.domain.CatalogSmartEnrollmentText
import io.github.cluno1.sonorus.features.catalog.data.remote.CatalogEndpoint
import io.github.cluno1.sonorus.shared.data.model.Song
import io.github.cluno1.sonorus.shared.presentation.components.common.RhythmMessages
import android.net.Uri
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CatalogUiState(
    val configured: Boolean = false,
    val deviceRegistered: Boolean = false,
    val reenrollmentRequired: Boolean = false,
    val serverUrl: String = "",
    val works: List<WorkSummary> = emptyList(),
    val songs: List<CatalogLibrarySong> = emptyList(),
    val albums: List<CatalogLibraryAlbum> = emptyList(),
    val scoreWorks: List<CatalogLibraryScoreWork> = emptyList(),
    val selectedBundle: WorkBundle? = null,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val offlineSnapshot: Boolean = false,
    val issuedInvite: CatalogIssuedInvite? = null,
    val currentDeviceId: String? = null,
    val administratorDevices: List<CatalogAdminDevice> = emptyList(),
    val administratorDashboard: CatalogAdminDashboard? = null,
    val administratorLoginRequired: Boolean = false,
    val administratorSessionActive: Boolean = false,
    val administratorLoading: Boolean = false,
    val error: String? = null,
    val adminError: String? = null,
)

data class RestoredUnifiedQueue(
    val songs: List<Song>,
    val catalogEntries: List<RhythmQueueEntry>,
    val currentIndex: Int,
    val positionMs: Long,
)

private data class RestoredQueueItem(
    val sourceIndex: Int,
    val song: Song,
    val catalogEntry: RhythmQueueEntry?,
)

class CatalogViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CatalogModule.repository(application)
    private val queueStore = CatalogQueueStore(application)
    private val _state = MutableStateFlow(
        repository.connection().let {
            CatalogUiState(
                configured = it.configured,
                deviceRegistered = it.deviceRegistered,
                reenrollmentRequired = it.reenrollmentRequired,
                serverUrl = it.serverUrl,
                currentDeviceId = it.deviceId,
                works = repository.cachedWorks(),
                songs = repository.cachedLibrary()?.songs.orEmpty(),
                albums = repository.cachedLibrary()?.albums.orEmpty(),
                scoreWorks = repository.cachedLibrary()?.scoreWorks.orEmpty(),
                error = if (it.reenrollmentRequired) {
                    application.getString(R.string.msg_catalog_registration_expired)
                } else {
                    null
                },
            )
        },
    )
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()
    private var searchJob: Job? = null
    private var libraryRefreshJob: Job? = null

    init {
        if (_state.value.configured) refreshLibrary()
    }

    fun enrollDevice(serverUrl: String, inviteCode: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            repository.enrollDevice(serverUrl, inviteCode).fold(
                onSuccess = {
                    val connection = repository.connection()
                    _state.value = _state.value.copy(
                        configured = true,
                        deviceRegistered = connection.deviceRegistered,
                        reenrollmentRequired = connection.reenrollmentRequired,
                        serverUrl = connection.serverUrl,
                        currentDeviceId = connection.deviceId,
                        loading = false,
                    )
                    RhythmMessages.success(getApplication<Application>(), R.string.catalog_device_registered)
                    refreshLibrary()
                },
                onFailure = { _state.value = _state.value.copy(loading = false, error = message(it)) },
            )
        }
    }

    fun enrollDeviceFromSmartText(text: String) {
        val payload = try {
            CatalogSmartEnrollmentText.decodeFromText(text).let { decoded ->
                decoded.copy(serverUrl = CatalogEndpoint.normalize(decoded.serverUrl))
            }
        } catch (error: CatalogSmartEnrollmentException) {
            _state.value = _state.value.copy(error = smartEnrollmentMessage(error.reason))
            return
        } catch (_: IllegalArgumentException) {
            _state.value = _state.value.copy(
                error = getApplication<Application>().getString(R.string.catalog_smart_enrollment_invalid),
            )
            return
        }
        enrollDevice(payload.serverUrl, payload.inviteCode)
    }

    fun issueInvite(
        serverUrl: String,
        username: String,
        password: String,
        userId: String,
        displayName: String,
        replaceExistingDevice: Boolean,
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, issuedInvite = null, adminError = null)
            repository.issueInvite(
                serverUrl,
                username,
                password,
                userId,
                displayName,
                replaceExistingDevice,
            ).fold(
                onSuccess = { invite ->
                    _state.value = _state.value.copy(
                        loading = false,
                        issuedInvite = invite,
                        adminError = null,
                    )
                },
                onFailure = {
                    _state.value = _state.value.copy(
                        loading = false,
                        adminError = message(it),
                    )
                },
            )
        }
    }

    fun clearConnection() {
        repository.clearConnection()
        queueStore.clear()
        _state.value = CatalogUiState()
        Log.i(TAG, "catalog connection cleared")
        RhythmMessages.success(getApplication<Application>(), R.string.msg_catalog_registration_removed)
    }

    fun clearInviteUiState() {
        _state.value = _state.value.copy(issuedInvite = null, adminError = null)
    }

    fun refreshAdministrator() {
        viewModelScope.launch {
            _state.value = _state.value.copy(administratorLoading = true, adminError = null)
            repository.getAdminDashboard().fold(
                onSuccess = { dashboard ->
                    _state.value = _state.value.copy(
                        administratorDashboard = dashboard,
                        administratorDevices = dashboard.devices,
                        administratorLoginRequired = false,
                        administratorLoading = false,
                        adminError = null,
                    )
                },
                onFailure = { error ->
                    if (error is CatalogFailure.Forbidden) {
                        _state.value = _state.value.copy(
                            administratorDashboard = null,
                            administratorLoginRequired = true,
                            administratorLoading = false,
                            adminError = null,
                        )
                    } else {
                        _state.value = _state.value.copy(
                            administratorDashboard = null,
                            administratorLoading = false,
                            adminError = message(error),
                        )
                    }
                },
            )
        }
    }

    fun authenticateAdministrator(username: String, password: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(administratorLoading = true, adminError = null)
            repository.authenticateAdministrator(username, password).fold(
                onSuccess = { devices ->
                    _state.value = _state.value.copy(
                        administratorDevices = devices,
                        administratorSessionActive = true,
                        administratorLoginRequired = true,
                        administratorLoading = false,
                        adminError = null,
                    )
                },
                onFailure = {
                    _state.value = _state.value.copy(
                        administratorSessionActive = false,
                        administratorLoading = false,
                        adminError = message(it),
                    )
                },
            )
        }
    }

    fun setDeviceAdministrator(deviceId: String, enabled: Boolean) {
        viewModelScope.launch {
            _state.value = _state.value.copy(administratorLoading = true, adminError = null)
            repository.setDeviceAdministrator(deviceId, enabled).fold(
                onSuccess = { devices ->
                    _state.value = _state.value.copy(
                        administratorDevices = devices,
                        administratorLoading = false,
                    )
                    Log.i(TAG, "device administrator changed (enabled=$enabled)")
                    RhythmMessages.success(
                        getApplication<Application>(),
                        if (enabled) R.string.msg_catalog_admin_granted else R.string.msg_catalog_admin_revoked,
                    )
                    if (deviceId == _state.value.currentDeviceId) refreshAdministrator()
                },
                onFailure = {
                    _state.value = _state.value.copy(
                        administratorLoading = false,
                        adminError = message(it),
                    )
                },
            )
        }
    }

    fun issueInviteAsAdministrator(
        userId: String,
        displayName: String,
        replaceExistingDevice: Boolean,
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                administratorLoading = true,
                issuedInvite = null,
                adminError = null,
            )
            repository.issueInviteAsAdministrator(
                userId,
                displayName,
                replaceExistingDevice,
            ).fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        issuedInvite = it,
                        administratorLoading = false,
                    )
                },
                onFailure = {
                    _state.value = _state.value.copy(
                        administratorLoading = false,
                        adminError = message(it),
                    )
                },
            )
        }
    }

    fun refreshWorks(query: String? = null) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (!query.isNullOrBlank()) delay(300)
            val hadItems = _state.value.works.isNotEmpty()
            _state.value = _state.value.copy(
                loading = !hadItems,
                refreshing = hadItems,
                error = null,
            )
            repository.listWorks(query).fold(
                onSuccess = { page ->
                    _state.value = _state.value.copy(
                        works = page.items,
                        loading = false,
                        refreshing = false,
                        offlineSnapshot = page.fromCache,
                    )
                    if (!page.fromCache && query.isNullOrBlank()) repository.syncChanges()
                },
                onFailure = { error ->
                    val reenrollmentRequired = error is CatalogFailure.InvalidCredentials
                    _state.value = _state.value.copy(
                        loading = false,
                        refreshing = false,
                        offlineSnapshot = hadItems && error is CatalogFailure.Unreachable,
                        reenrollmentRequired = reenrollmentRequired || _state.value.reenrollmentRequired,
                        deviceRegistered = if (reenrollmentRequired) false else _state.value.deviceRegistered,
                        error = message(error),
                    )
                },
            )
        }
    }

    fun openWork(workId: String) {
        viewModelScope.launch {
            val cached = repository.cachedBundle(workId)
            _state.value = _state.value.copy(selectedBundle = cached, loading = cached == null, error = null)
            repository.getWorkBundle(workId).fold(
                onSuccess = { _state.value = _state.value.copy(selectedBundle = it, loading = false) },
                onFailure = { _state.value = _state.value.copy(loading = false, error = message(it)) },
            )
        }
    }

    suspend fun loadWork(workId: String): Result<WorkBundle> {
        val cached = repository.cachedBundle(workId)
        if (cached != null) _state.value = _state.value.copy(selectedBundle = cached)
        return repository.getWorkBundle(workId).onSuccess {
            _state.value = _state.value.copy(selectedBundle = it, error = null)
        }
    }

    fun refreshLibrary() {
        libraryRefreshJob?.cancel()
        libraryRefreshJob = viewModelScope.launch {
            val hadItems = _state.value.songs.isNotEmpty() || _state.value.albums.isNotEmpty() ||
                _state.value.scoreWorks.isNotEmpty()
            _state.value = _state.value.copy(
                loading = !hadItems,
                refreshing = hadItems,
                error = null,
            )
            repository.getLibrary(forceRefresh = true).fold(
                onSuccess = { snapshot ->
                    _state.value = _state.value.copy(
                        songs = snapshot.songs,
                        albums = snapshot.albums,
                        scoreWorks = snapshot.scoreWorks,
                        loading = false,
                        refreshing = false,
                        offlineSnapshot = snapshot.fromCache,
                    )
                },
                onFailure = { error ->
                    val reenrollmentRequired = error is CatalogFailure.InvalidCredentials
                    _state.value = _state.value.copy(
                        loading = false,
                        refreshing = false,
                        offlineSnapshot = hadItems && error is CatalogFailure.Unreachable,
                        reenrollmentRequired = reenrollmentRequired || _state.value.reenrollmentRequired,
                        deviceRegistered = if (reenrollmentRequired) false else _state.value.deviceRegistered,
                        error = message(error),
                    )
                },
            )
        }
    }

    /** Refresh the catalog when online score search finds works missing from the local snapshot. */
    suspend fun searchLibrary(
        query: String,
        type: CatalogLibrarySearchType,
    ): Result<CatalogLibrarySearchResult> {
        val result = repository.searchLibrary(query, type)
        val search = result.getOrNull() ?: return result
        if (type != CatalogLibrarySearchType.SCORES) return result

        val cachedIds = _state.value.scoreWorks.mapTo(mutableSetOf()) { it.workId }
        if (search.items.none { it.workId !in cachedIds }) return result

        // Score search returns IDs; the cards and navigation need their full score options.
        // Wait for the refresh so the result is not silently filtered by a stale snapshot.
        return repository.getLibrary(forceRefresh = true).fold(
            onSuccess = { snapshot ->
                _state.value = _state.value.copy(
                    songs = snapshot.songs,
                    albums = snapshot.albums,
                    scoreWorks = snapshot.scoreWorks,
                    offlineSnapshot = snapshot.fromCache,
                )
                val refreshedIds = snapshot.scoreWorks.mapTo(mutableSetOf()) { it.workId }
                if (search.items.any { it.workId !in refreshedIds }) {
                    Result.failure(IllegalStateException(
                        getApplication<Application>().getString(R.string.search_lyrics_number_failed),
                    ))
                } else {
                    result
                }
            },
            onFailure = { Result.failure(it) },
        )
    }

    /** issue 127: public-platform Chinese lyrics shown under the lyrics search category. */
    suspend fun searchExternalLyrics(query: String): Result<CatalogExternalLyricsSearchResult> =
        repository.searchExternalLyrics(query)

    suspend fun getExternalLyrics(
        source: CatalogExternalLyricsSource,
        externalId: String,
        title: String?,
    ): Result<CatalogExternalLyrics> = repository.getExternalLyrics(source, externalId, title)

    suspend fun listTagWorks(tagKey: String, cursor: String? = null): Result<CatalogTagWorksPage> =
        repository.listTagWorks(tagKey, cursor)

    fun cachedWorkBundle(workId: String): WorkBundle? = repository.cachedBundle(workId)

    /**
     * Bypasses the ETag so bundles cached before work lyrics/number_meta existed are replaced;
     * the repository still falls back to the cached bundle when the server is unreachable.
     */
    suspend fun loadWorkLyrics(workId: String): Result<WorkBundle> =
        repository.getWorkBundle(workId, forceRefresh = true)

    fun errorMessage(error: Throwable): String = message(error)

    fun closeWork() {
        _state.value = _state.value.copy(selectedBundle = null, error = null)
    }

    suspend fun playback(renditionId: String): Result<PlaybackDescriptor> = repository.getPlayback(renditionId)

    suspend fun scoreRevision(revisionId: String): Result<ScoreRevision> = repository.getScoreRevision(revisionId)

    suspend fun scoreHistory(headRevisionId: String): Result<List<ScoreRevision>> = runCatching {
        val revisions = mutableListOf<ScoreRevision>()
        val seen = mutableSetOf<String>()
        var next: String? = headRevisionId
        while (next != null) {
            check(seen.add(next)) { "谱面修订链出现循环" }
            val revision = repository.getScoreRevision(next).getOrElse { error ->
                if (revisions.isNotEmpty()) return@runCatching revisions
                throw error
            }
            revisions += revision
            next = revision.basedOnRevisionId
        }
        revisions
    }

    suspend fun scoreBytes(revision: ScoreRevision): Result<ByteArray> {
        val asset = revision.primaryMusicXml
            ?: return Result.failure(CatalogFailure.InvalidData("谱面修订没有 primary_musicxml"))
        return repository.downloadAsset(asset.assetId, asset.sha256, asset.byteSize)
    }

    fun restoreQueue(
        deviceSongs: List<Song>,
        libraryReady: Boolean,
        recentSongs: Map<String, Song>,
    ): Result<RestoredUnifiedQueue?> {
        val record = queueStore.load() ?: return Result.success(null)
        val connection = repository.connection()
        if (!connection.configured && record.entries.any { it.nowPlaying != null }) return Result.success(null)
        return runCatching {
            val needsDevice = record.entries.any { it.isDevice() }
            val deviceSongsById = if (needsDevice) deviceSongs.associateBy(Song::id) else emptyMap()
            if (needsDevice && (!libraryReady || deviceSongsById.isEmpty())) {
                // Most commonly the runtime audio permission has not been granted yet. Keep the
                // complete record intact and retry after MediaStore initialization.
                return@runCatching null
            }
            val restored = record.entries.mapIndexedNotNull { sourceIndex, saved ->
                val onlineId = saved.onlineId()
                if (onlineId != null) {
                    saved.onlineSong(ProductCapabilities.lanSubsonicOnly, recentSongs[onlineId])?.let {
                        RestoredQueueItem(sourceIndex, it, null)
                    }
                } else if (saved.isDevice()) {
                    saved.deviceSongId?.let(deviceSongsById::get)?.let {
                        RestoredQueueItem(sourceIndex, it, null)
                    }
                } else {
                    val nowPlaying = saved.nowPlaying ?: return@mapIndexedNotNull null
                    val playback = CatalogPlaybackItem(
                        renditionId = nowPlaying.renditionId,
                        assetId = null,
                        title = saved.title ?: nowPlaying.title,
                        artist = saved.artist ?: nowPlaying.subtitle,
                        arrangementName = saved.arrangementName.orEmpty(),
                        playbackUrl = CatalogPlaybackPolicy.deferredUri(nowPlaying.renditionId),
                        cacheKey = null,
                        mediaType = "audio/mpeg",
                        durationMs = saved.durationMs,
                        albumId = saved.albumId,
                        artworkUrl = CatalogPlaybackPolicy.resolveAutomaticArtworkUrl(
                            saved.artworkUrl,
                            connection.serverUrl,
                        ),
                    )
                    val entry = RhythmQueueEntry(
                        nowPlaying = nowPlaying.copy(assetId = null),
                        playback = playback,
                    )
                    val song = Song(
                        id = playback.toMediaItem().mediaId,
                        title = nowPlaying.title,
                        artist = nowPlaying.subtitle,
                        album = playback.arrangementName,
                        albumId = playback.albumId.ifBlank { nowPlaying.arrangementId },
                        duration = playback.durationMs,
                        uri = Uri.parse(playback.playbackUrl),
                        artworkUri = playback.artworkUrl?.let(Uri::parse),
                        codec = playback.mediaType,
                    )
                    RestoredQueueItem(sourceIndex, song, entry)
                }
            }
            if (restored.isEmpty()) return@runCatching null
            val currentIndex = restored.indexOfFirst { it.sourceIndex == record.currentIndex }
                .takeIf { it >= 0 }
                ?: restored.indexOfLast { it.sourceIndex < record.currentIndex }.coerceAtLeast(0)
            RestoredUnifiedQueue(
                songs = restored.map { it.song },
                catalogEntries = restored.mapNotNull { it.catalogEntry },
                currentIndex = currentIndex,
                positionMs = if (restored[currentIndex].sourceIndex == record.currentIndex) record.positionMs else 0L,
            )
        }
    }

    private fun message(error: Throwable): String = catalogFailureMessage(getApplication<Application>(), error)

    private fun smartEnrollmentMessage(reason: CatalogSmartEnrollmentError): String =
        getApplication<Application>().getString(
            when (reason) {
                CatalogSmartEnrollmentError.INPUT_TOO_LONG -> R.string.catalog_smart_enrollment_input_too_long
                CatalogSmartEnrollmentError.MULTIPLE_TOKENS -> R.string.catalog_smart_enrollment_multiple
                CatalogSmartEnrollmentError.TOKEN_TOO_LONG -> R.string.catalog_smart_enrollment_token_too_long
                CatalogSmartEnrollmentError.TOKEN_MISSING,
                CatalogSmartEnrollmentError.INVALID_TOKEN,
                CatalogSmartEnrollmentError.UNSUPPORTED_ADDRESS,
                -> R.string.catalog_smart_enrollment_invalid
            },
        )
}

private const val TAG = "CatalogViewModel"

/**
 * issue 169: fixed, localized text for a failed catalog call. The exception message (which may carry
 * parser output built from a server response) never reaches the screen; only its type and HTTP status
 * go to the log.
 */
internal fun catalogFailureMessage(context: Context, error: Throwable): String {
    val status = when (error) {
        is CatalogFailure.Server -> error.statusCode
        is CatalogFailure.InvalidData -> error.statusCode
        else -> null
    }
    if (error is CatalogFailure) {
        Log.w(TAG, "catalog call failed (${error.javaClass.simpleName}, status=$status)")
    } else {
        Log.w(TAG, "catalog call failed (${error.javaClass.simpleName})", error)
    }
    val res = when (error) {
        is CatalogFailure.NotConfigured -> R.string.msg_catalog_not_configured
        is CatalogFailure.InvalidCredentials -> R.string.msg_catalog_registration_expired
        is CatalogFailure.AdminInvalidCredentials -> R.string.catalog_admin_invalid_credentials
        is CatalogFailure.Forbidden -> R.string.msg_catalog_forbidden
        is CatalogFailure.StaleRevision -> R.string.msg_catalog_stale
        is CatalogFailure.Unreachable -> R.string.msg_catalog_unreachable
        is CatalogFailure.Server -> return context.getString(R.string.msg_catalog_server_unavailable, error.statusCode)
        is CatalogFailure.InvalidData -> when (error.statusCode) {
            409 -> R.string.msg_catalog_device_conflict
            422 -> R.string.msg_catalog_protocol_incompatible
            429 -> R.string.msg_catalog_rate_limited
            else -> R.string.msg_catalog_invalid_data
        }
        is CatalogFailure.AnnouncementUnavailable -> R.string.msg_catalog_announcement_unavailable
        is CatalogFailure.RoomUnavailable -> R.string.rooms_room_gone
        is CatalogFailure.RoomSongAlreadyAdded -> R.string.msg_catalog_room_song_already_added
        else -> R.string.msg_catalog_unknown_error
    }
    return context.getString(res)
}
