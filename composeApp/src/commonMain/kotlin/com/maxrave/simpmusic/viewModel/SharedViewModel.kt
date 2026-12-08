package com.maxrave.simpmusic.viewModel

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.viewModelScope
import com.maxrave.common.AppIdentity
import com.maxrave.common.Config
import com.maxrave.common.Config.ALBUM_CLICK
import com.maxrave.common.Config.DOWNLOAD_CACHE
import com.maxrave.common.Config.PLAYLIST_CLICK
import com.maxrave.common.Config.RECOVER_TRACK_QUEUE
import com.maxrave.common.Config.SHARE
import com.maxrave.common.Config.SONG_CLICK
import com.maxrave.common.Config.VIDEO_CLICK
import com.maxrave.common.LibraryChipType
import com.maxrave.common.SELECTED_LANGUAGE
import com.maxrave.common.STATUS_DONE
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.LyricsEntity
import com.maxrave.domain.data.entities.NewFormatEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.entities.SongInfoEntity
import com.maxrave.domain.data.entities.TranslatedLyricsEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.canvas.CanvasResult
import com.maxrave.domain.data.model.download.DownloadProgress
import com.maxrave.domain.data.model.intent.GenericIntent
import com.maxrave.domain.data.model.metadata.Lyrics
import com.maxrave.domain.data.model.promo.Promo
import com.maxrave.domain.data.model.streams.TimeLine
import com.maxrave.domain.data.model.update.UpdateData
import com.maxrave.domain.data.player.GenericCastState
import com.maxrave.domain.data.player.LiveStreamRegistry
import com.maxrave.domain.data.player.EnhancedMediaBridge
import com.maxrave.domain.extension.decodeHtmlEntities
import com.maxrave.domain.extension.isSong
import com.maxrave.domain.extension.isVideo
import com.maxrave.domain.extension.toGenericMediaItem
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.data.model.lyrics.RomanizationLanguage
import com.maxrave.domain.manager.DataStoreManager.Values.FALSE
import com.maxrave.domain.manager.DataStoreManager.Values.TRUE
import com.maxrave.domain.mediaservice.handler.ControlState
import com.maxrave.domain.mediaservice.handler.DownloadHandler
import com.maxrave.domain.mediaservice.handler.NowPlayingTrackState
import com.maxrave.domain.mediaservice.handler.PlayerEvent
import com.maxrave.domain.mediaservice.handler.PlaylistType
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.mediaservice.handler.replaceUpcomingKeepingCurrent
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.domain.mediaservice.handler.SelectedRadioRequest
import com.maxrave.domain.mediaservice.handler.SimpleMediaState
import com.maxrave.domain.mediaservice.handler.SleepTimerState
import com.maxrave.domain.mediaservice.handler.addToQueueBlock
import com.maxrave.domain.repository.AlbumRepository
import com.maxrave.domain.repository.CacheRepository
import com.maxrave.domain.repository.DiscordRepository
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.LyricsCanvasRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.repository.SearchRepository
import com.maxrave.domain.repository.StreamRepository
import com.maxrave.domain.repository.UpdateRepository
import com.maxrave.domain.utils.Resource
import com.maxrave.domain.utils.YouTubeLikeStatus
import com.maxrave.domain.utils.isEndlessQueueId
import com.maxrave.domain.utils.toListName
import com.maxrave.domain.utils.toLyrics
import com.maxrave.domain.utils.toLyricsEntity
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toSyncedLyrics
import com.maxrave.domain.utils.toTrack
import com.maxrave.logger.LogLevel
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.BuildKonfig
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.getDownloadFolderPath
import com.maxrave.simpmusic.expect.isOnUnmeteredNetwork
import com.maxrave.simpmusic.expect.ui.toByteArray
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.utils.LyricsPromo
import com.maxrave.simpmusic.utils.VersionManager
import com.maxrave.simpmusic.utils.EnhancedBuildIdentity
import com.maxrave.simpmusic.utils.EnhancedForkUpdateClient
import com.maxrave.simpmusic.utils.isEnhancedStablePackage
import com.maxrave.simpmusic.utils.isSharedEnhancedLab
import com.maxrave.simpmusic.utils.enhancedUserNotes
import com.maxrave.simpmusic.utils.decodeLyricsPromos
import com.maxrave.simpmusic.utils.decodePromos
import com.maxrave.simpmusic.utils.shownPromoIds
import com.maxrave.simpmusic.utils.withShownPromo
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString
import org.koin.core.component.inject
import org.simpmusic.lastfm.completeLogin
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.added_local_playlist
import simpmusic.composeapp.generated.resources.added_to_queue
import simpmusic.composeapp.generated.resources.added_to_youtube_liked
import simpmusic.composeapp.generated.resources.disliked
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.discord_login_failed
import simpmusic.composeapp.generated.resources.lastfm_login_failed
import simpmusic.composeapp.generated.resources.login_success
import simpmusic.composeapp.generated.resources.play_next
import simpmusic.composeapp.generated.resources.removed_from_youtube_liked
import simpmusic.composeapp.generated.resources.shared
import simpmusic.composeapp.generated.resources.updated
import simpmusic.composeapp.generated.resources.vote_submitted
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.reflect.KClass
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

// DataStore key for the kotlin-footguns star prompt. Cleared on every version bump,
// so the ask comes back after an update - same policy as OPEN_APP_TIME.
const val FOOTGUNS_STAR_KEY = "footguns_starred"

// Process-local diagnostic: detect accidental multiple owners, even if one
// has been discarded from Koin. No persistence or periodic sampling.
private val enhancedOwnersCreated = AtomicInteger(0)

@OptIn(ExperimentalCoroutinesApi::class)
class SharedViewModel(
    private val dataStoreManager: DataStoreManager,
    private val streamRepository: StreamRepository,
    private val updateRepository: UpdateRepository,
    private val songRepository: SongRepository,
    private val albumRepository: AlbumRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val playlistRepository: PlaylistRepository,
    private val lyricsCanvasRepository: LyricsCanvasRepository,
    private val cacheRepository: CacheRepository,
    private val discordRepository: DiscordRepository,
) : BaseViewModel() {
    var isFirstLiked: Boolean = false
    var isFirstMiniplayer: Boolean = false
    var isFirstSuggestions: Boolean = false
    var showedUpdateDialog: Boolean = false

    private val appIdentity: AppIdentity by inject()
    private val enhancedFullTrackSearchRepository: SearchRepository by inject()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate

    // Only the isolated Update Lab exposes a read-only diagnostic. It never
    // offers a Stable APK to install (the Lab has a different package ID).
    private val _enhancedReleaseDiagnostic = MutableStateFlow("Tap to check our GitHub release")
    val enhancedReleaseDiagnostic: StateFlow<String> = _enhancedReleaseDiagnostic

    private var _liked: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val liked: SharedFlow<Boolean> = _liked.asSharedFlow()

    var isServiceRunning: Boolean = false

    private var _sleepTimerState = MutableStateFlow(SleepTimerState(false, 0))
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState

    private var regionCode: String? = null
    private var language: String? = null

    private var _format: MutableStateFlow<NewFormatEntity?> = MutableStateFlow(null)
    val format: SharedFlow<NewFormatEntity?> = _format.asSharedFlow()

    /**
     * Which extractor and cipher decoder produced the current track's URLs, shown in the info sheet.
     *
     * Read alongside the format rather than stored with it: the format row is cached and reused,
     * while this describes the extraction that happened in this run of the app.
     */
    private val _extractSource: MutableStateFlow<String?> = MutableStateFlow(null)
    val extractSource: StateFlow<String?> = _extractSource.asStateFlow()

    private var _canvas: MutableStateFlow<CanvasResult?> = MutableStateFlow(null)
    val canvas: StateFlow<CanvasResult?> = _canvas

    private var canvasJob: Job? = null

    private val _intent: MutableStateFlow<GenericIntent?> = MutableStateFlow(null)
    val intent: StateFlow<GenericIntent?> = _intent

    private val _showNotificationPermissionDialog = MutableStateFlow(false)
    val showNotificationPermissionDialog: StateFlow<Boolean> = _showNotificationPermissionDialog

    private val _isOfficialBuild = MutableStateFlow(true)
    val isOfficialBuild: StateFlow<Boolean> = _isOfficialBuild

    // One-shot: the Desktop capsule asks the Now Playing panel, which hosts the page, to open
    // full-screen lyrics. The panel consumes it once shown.
    private val _fullscreenLyricsRequest = MutableStateFlow(false)
    val fullscreenLyricsRequest: StateFlow<Boolean> = _fullscreenLyricsRequest

    fun requestFullscreenLyrics() {
        _fullscreenLyricsRequest.value = true
    }

    fun consumeFullscreenLyricsRequest() {
        _fullscreenLyricsRequest.value = false
    }

    private var getFormatFlowJob: Job? = null

    var playlistId: MutableStateFlow<String?> = MutableStateFlow(null)

    var isFullScreen: Boolean = false

    private var _nowPlayingState = MutableStateFlow<NowPlayingTrackState?>(null)
    val nowPlayingState: StateFlow<NowPlayingTrackState?> = _nowPlayingState


    // One source of truth for the playlist button and every Now Playing style.
    private val _smartShuffleMode = MutableStateFlow(SmartShuffleMode.OFF)
    val smartShuffleMode: StateFlow<SmartShuffleMode> = _smartShuffleMode.asStateFlow()
    private val _smartShuffleSource = MutableStateFlow<String?>(null)
    val smartShuffleSource: StateFlow<String?> = _smartShuffleSource.asStateFlow()
    private val _recommendedTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val recommendedTrackIds: StateFlow<Set<String>> = _recommendedTrackIds.asStateFlow()
    private val _enhancedRadioDiagnostics = MutableStateFlow<Map<String, EnhancedRadioDiagnostic>>(emptyMap())
    val enhancedRadioDiagnostics: StateFlow<Map<String, EnhancedRadioDiagnostic>> = _enhancedRadioDiagnostics.asStateFlow()

    // Share exact recommendation membership with the Android Media3 notification.
    // Update synchronously BEFORE the new batch becomes a media timeline item,
    // avoiding a race between StateFlow collection and media item creation.
    private fun setRecommendedTrackIds(ids: Set<String>) {
        _recommendedTrackIds.value = ids
        _enhancedRadioDiagnostics.value = _enhancedRadioDiagnostics.value.filterKeys { it in ids }
        EnhancedMediaBridge.recommendedTrackIds.value = ids
    }

    private var shuffleSourceLoadJob: Job? = null
    private var shuffleSourceLoadRevision = 0L
    private var likedSourceTracks: List<Track> = emptyList()
    private var likedSourceName: String? = null
    private var playingSmartQueueName: String? = null
    private var smartShuffleJob: Job? = null
    private var enhancedPrefetchJob: Job? = null
    private val enhancedBatchGate = EnhancedBatchGate()
    private var switchingSmartQueue = false

    // Enhanced uses the entire shuffled liked list as its source, but only adds
    // 14 liked tracks plus their pair-specific recommendations to the player at a time.
    private var enhancedLikedOrder: List<Track> = emptyList()
    private var nextEnhancedLikedIndex = 0
    private var enhancedSession = 0L
    private var enhancedOwnedIds: Set<String> = emptySet()
    private var enhancedOwnedSongKeys: Set<String> = emptySet()
    private val enhancedUsedSongKeys = mutableSetOf<String>()
    private val enhancedUsedRecommendations = mutableSetOf<String>()

    // Local persistence has a separate lifetime from Media3's saved track queue.
    // The revision + mutex prevent an old in-flight write from resurrecting an
    // Enhanced session after an explicit mode/source switch.
    private val enhancedOwnerId = enhancedOwnersCreated.incrementAndGet()
    private val enhancedPerformance = EnhancedPerformanceDiagnostics()
    private val enhancedRadioCache = EnhancedRadioCache<Track>()
    private val enhancedRadioStatistics = EnhancedRadioRequestStatistics(
        read = { dataStoreManager.getString(ENHANCED_RADIO_STATISTICS_KEY).first() },
        write = { dataStoreManager.putString(ENHANCED_RADIO_STATISTICS_KEY, it); enhancedPerformance.statsWrite() },
        nowMs = { Clock.System.now().toEpochMilliseconds() },
    )

    private fun recordEnhancedRadioPage(videoId: String, continuation: Boolean, success: Boolean) {
        val completedAt = Clock.System.now().toEpochMilliseconds()
        // Independent of the queue job: no disk I/O on the radio/selection critical path.
        viewModelScope.launch {
            enhancedRadioStatistics.record(videoId, continuation, success, completedAt)
        }
    }

    private fun recordEnhancedFullTrack(diagnostic: FullTrackDiagnostic) {
        val completedAt = Clock.System.now().toEpochMilliseconds()
        viewModelScope.launch { enhancedRadioStatistics.recordFullTrack(diagnostic, completedAt) }
    }

    private fun recordEnhancedPair(missingReason: String?, fallback: EnhancedFallbackEvent?) {
        val completedAt = Clock.System.now().toEpochMilliseconds()
        viewModelScope.launch { enhancedRadioStatistics.recordPair(missingReason, completedAt, fallback) }
    }

    // Independent of a cancelled queue job, just like completed request events.
    // No timer or NonCancellable work that could delay the playback switch.
    private fun flushEnhancedStatistics() {
        viewModelScope.launch { enhancedRadioStatistics.flush() }
    }

    suspend fun enhancedStatisticsReport(): String {
        val radio = enhancedRadioStatistics.report()
        val cache = enhancedRadioCache.report()
        enhancedPerformance.sample(includePss = true)
        val owner = "Enhanced owner: #$enhancedOwnerId; created in this process: ${enhancedOwnersCreated.get()}"
        return EnhancedBuildIdentity.reportCaption + "\n\n" + owner + "\n\n" + radio + "\n\n" + cache + "\n\n" + enhancedPerformance.report()
    }
    suspend fun resetEnhancedStatistics(): Boolean {
        val reset = enhancedRadioStatistics.reset()
        if (reset) {
            enhancedRadioCache.resetCounters()
            enhancedPerformance.reset()
        }
        return reset
    }

    private val enhancedSessionWriteMutex = Mutex()
    private var enhancedSessionWriteRevision = 0L
    private var abandonStartupEnhancedRestore = false

    private fun persistEnhancedSnapshot(snapshot: EnhancedQueueSession?) {
        val revision = ++enhancedSessionWriteRevision
        viewModelScope.launch {
            val encodingStart = kotlin.time.TimeSource.Monotonic.markNow()
            val encoded = snapshot?.let(EnhancedQueueSessionCodec::encode).orEmpty()
            val encodingMs = encodingStart.elapsedNow().inWholeMilliseconds
            enhancedSessionWriteMutex.withLock {
                if (revision == enhancedSessionWriteRevision) {
                    dataStoreManager.putString(ENHANCED_QUEUE_SESSION_KEY, encoded)
                    enhancedPerformance.sessionWrite(encoded.length, encodingMs)
                    if (snapshot != null) {
                        // Media3 saves its playable queue at pauses/transitions,
                        // independently of Enhanced metadata. A sudden reboot
                        // after a newly built 2+1 batch otherwise restores an
                        // OLD queue under a NEW Enhanced snapshot. Persist the
                        // same live queue at each committed Enhanced checkpoint.
                        // The core method is synchronous only on a background
                        // dispatcher: never block the UI/main player thread.
                        withContext(Dispatchers.IO) {
                            mediaPlayerHandler.mayBeSaveRecentSong(runBlocking = true)
                        }
                        enhancedPerformance.queueSave()
                    }
                }
            }
        }
    }

    private fun saveActiveEnhancedSession() {
        if (_smartShuffleMode.value != SmartShuffleMode.ENHANCED || playingSmartQueueName == null) return
        if (likedSourceTracks.isEmpty() || enhancedLikedOrder.isEmpty()) return
        val queue = mediaPlayerHandler.queueData.value?.data ?: return
        if (queue.playlistName != playingSmartQueueName || queue.listTracks.isEmpty()) return

        persistEnhancedSnapshot(
            EnhancedQueueSession(
                sourceId = _smartShuffleSource.value ?: return,
                sourceName = likedSourceName ?: return,
                sourceTracks = likedSourceTracks,
                shuffledUpcoming = enhancedLikedOrder,
                queueVideoIds = queue.listTracks.map { it.videoId },
                nextSourceIndex = nextEnhancedLikedIndex,
                recommendedVideoIds = _recommendedTrackIds.value,
                usedRecommendationIds = enhancedUsedRecommendations.toSet(),
                usedRecommendationSongKeys = enhancedUsedSongKeys.toSet(),
            ),
        )
    }

    /**
     * Queue restore happens asynchronously inside the Media3 service and may
     * complete after SharedViewModel initialization. Wait until both the actual
     * queue and current media item are ready; do NOT trust a stale title alone.
     *
     * No player reset/seek/play is needed: only recover Enhanced controls,
     * source order and star membership, then let normal prefetch continue.
     */
    private fun restoreEnhancedSessionIfSaved() {
        viewModelScope.launch {
            val snapshot = EnhancedQueueSessionCodec.decode(
                dataStoreManager.getString(ENHANCED_QUEUE_SESSION_KEY).first(),
            ) ?: return@launch
            // The Android media service restores its queue asynchronously,
            // independently of the Enhanced snapshot. A first INITIALIZED
            // emission can still be an intermediate/reordered queue. Retry
            // against the live queue instead of permanently erasing a good
            // session on the first mismatch after process death or reboot.
            var restored: EnhancedRestorationPlan? = null
            for (attempt in 0 until 8) {
                val (queue, currentMediaId) = combine(
                    mediaPlayerHandler.queueData,
                    mediaPlayerHandler.nowPlaying,
                ) { restoredQueue, playingItem ->
                    restoredQueue to playingItem?.mediaId
                }.first { (restoredQueue, playingId) ->
                    restoredQueue != null &&
                        restoredQueue.queueState == QueueData.StateSource.STATE_INITIALIZED &&
                        restoredQueue.data.listTracks.isNotEmpty() &&
                        !playingId.isNullOrBlank()
                }

                // An explicit user choice always wins over startup recovery.
                if (abandonStartupEnhancedRestore ||
                    _smartShuffleMode.value != SmartShuffleMode.OFF
                ) return@launch

                restored = planEnhancedRestoration(
                    session = snapshot,
                    playlistName = queue?.data?.playlistName,
                    actualQueueVideoIds = queue?.data?.listTracks.orEmpty().map { it.videoId },
                    currentVideoId = currentMediaId,
                )
                if (restored != null) break
                Logger.w(
                    "EnhancedRestore",
                    "Retry ${attempt + 1}: saved=${snapshot.queueVideoIds.size}, " +
                        "player=${queue?.data?.listTracks?.size ?: 0}, " +
                        "nameMatches=${queue?.data?.playlistName == snapshot.playlistLabel}, " +
                        "headMatches=${snapshot.queueVideoIds.take(3) == queue?.data?.listTracks.orEmpty().take(3).map { it.videoId }}, " +
                        "currentInQueue=${queue?.data?.listTracks.orEmpty().any { it.videoId == currentMediaId || currentMediaId == "Video${it.videoId}" }}",
                )
                if (attempt < 7) delay(1000)
            }
            val plan = restored ?: run {
                Logger.w("EnhancedRestore", "Saved Enhanced session did not match the final player queue")
                // Leave the snapshot intact until an explicit source/mode
                // change. A mismatch during transient Media3 reconstruction
                // must not destroy otherwise valid session data.
                return@launch
            }

            likedSourceTracks = snapshot.sourceTracks
            likedSourceName = snapshot.sourceName
            playingSmartQueueName = snapshot.playlistLabel
            enhancedLikedOrder = snapshot.shuffledUpcoming
            nextEnhancedLikedIndex = plan.nextSourceIndex
            enhancedOwnedIds = snapshot.sourceTracks.mapTo(hashSetOf()) { it.videoId }
            enhancedUsedRecommendations.clear()
            enhancedUsedRecommendations.addAll(plan.usedRecommendationIds)
            enhancedOwnedSongKeys = snapshot.sourceTracks.mapNotNull(::enhancedSongKey).toSet()
            enhancedUsedSongKeys.clear()
            enhancedUsedSongKeys.addAll(snapshot.usedRecommendationSongKeys)
            enhancedUsedSongKeys.addAll(mediaPlayerHandler.queueData.value?.data?.listTracks.orEmpty()
                .filter { it.videoId in plan.usedRecommendationIds }.mapNotNull(::enhancedSongKey))
            setRecommendedTrackIds(plan.recommendedIds)
            _smartShuffleSource.value = snapshot.sourceId
            _smartShuffleMode.value = SmartShuffleMode.ENHANCED
            // Store the validated actual queue and recovered cursor. Media3 may
            // have persisted a shorter prefix than the last progressive batch.
            saveActiveEnhancedSession()
            maybePrefetchEnhanced()
        }
    }

    private fun forgetSmartShuffle() {
        cancelShuffleSourceLoad()
        abandonStartupEnhancedRestore = true
        persistEnhancedSnapshot(null)
        enhancedSession++
        smartShuffleJob?.cancel()
        enhancedPrefetchJob?.cancel()
        _smartShuffleMode.value = SmartShuffleMode.OFF
        setRecommendedTrackIds(emptySet())
        _smartShuffleSource.value = null
        likedSourceTracks = emptyList()
        likedSourceName = null
        playingSmartQueueName = null
        enhancedLikedOrder = emptyList()
        nextEnhancedLikedIndex = 0
        enhancedOwnedIds = emptySet()
        enhancedOwnedSongKeys = emptySet()
        enhancedUsedSongKeys.clear()
        enhancedUsedRecommendations.clear()
    }

    /**
     * Replace ONLY the remaining queue when a track is already playing.
     * MediaPlayerHandler.removeMediaItem() removes tail items without seeking.
     * loadMoreCatalog() appends the new tail without clearing the player.
     *
     * If there is no playing media item, begin a normal new queue instead.
     */
    private suspend fun applySmartQueueKeepingCurrent(
        ordered: List<Track>,
        sourceTracks: List<Track>,
        requestedMode: SmartShuffleMode,
        label: String,
        recommendationIds: Set<String>,
        forceNewQueue: Boolean = false,
    ): Boolean {
        val currentItem = mediaPlayerHandler.getCurrentMediaItem()
        if (currentItem == null || currentItem.mediaId.isBlank() || forceNewQueue) {
            // Nothing to preserve: first playback of a fresh queue.
            mediaPlayerHandler.reset()
            mediaPlayerHandler.setQueueData(
                QueueData.Data(
                    listTracks = ordered,
                    firstPlayedTrack = ordered.first(),
                    playlistId = null,
                    playlistName = label,
                    playlistType = PlaylistType.RADIO,
                    continuation = null,
                ),
            )
            setRecommendedTrackIds(recommendationIds)
            mediaPlayerHandler.loadMediaItem(ordered.first(), Config.PLAYLIST_CLICK, 0)
            return true
        }

        val oldTracks = mediaPlayerHandler.queueData.value?.data?.listTracks.orEmpty()
        fun matchesCurrent(track: Track) =
            currentItem.mediaId == track.videoId || currentItem.mediaId.endsWith(track.videoId)
        val activeIndex = mediaPlayerHandler.currentOrderIndex()
            .takeIf { it in oldTracks.indices && matchesCurrent(oldTracks[it]) }
            ?: oldTracks.indexOfLast { matchesCurrent(it) }
        if (activeIndex < 0) {
            // Never reset somebody's current song just because metadata was unavailable.
            makeToast("Could not safely change shuffle while playing; try again")
            return false
        }

        val playedIds = oldTracks.take(activeIndex + 1).mapTo(hashSetOf()) { it.videoId }
        val candidates = if (requestedMode == SmartShuffleMode.OFF) {
            UpcomingQueuePlanner.originalOrderAfterCurrent(
                liked = sourceTracks,
                currentId = oldTracks[activeIndex].videoId,
                playedIds = playedIds,
                id = { it.videoId },
            )
        } else ordered
        val plan = UpcomingQueuePlanner.preserveCurrent(
            existingQueue = oldTracks,
            currentIndex = activeIndex,
            proposedUpcoming = candidates,
            id = { it.videoId },
        ) ?: return false

        return mediaPlayerHandler.replaceUpcomingKeepingCurrent(
            expectedMediaId = currentItem.mediaId,
            expectedTracks = oldTracks,
            activeIndex = activeIndex,
            preservedQueue = QueueData.Data(
                listTracks = plan.preserved,
                firstPlayedTrack = plan.preserved.firstOrNull(),
                playlistId = null,
                playlistName = label,
                playlistType = PlaylistType.RADIO,
                continuation = null,
            ),
            upcoming = plan.upcoming,
            beforeAppend = {
                setRecommendedTrackIds(recommendationIds.intersect(
                    plan.upcoming.mapTo(hashSetOf()) { it.videoId },
                ))
            },
        )
    }

    /**
     * Three-state shuffle for a collection of source tracks, not just Liked.
     * Each block is 14 source songs plus up to 7 recommendations.
     * Preserve current playback when changing modes within the same collection.
     * If another collection's header is pressed, start playback from that source.
     */
    fun cycleSourceShuffle(
        liked: List<Track>,
        name: String,
        sourceId: String,
    ) {
        if (liked.isEmpty()) return
        EnhancedMediaBridge.queueIntentRevision.value += 1
        cancelShuffleSourceLoad()
        abandonStartupEnhancedRestore = true
        persistEnhancedSnapshot(null)
        val oldQueue = mediaPlayerHandler.queueData.value?.data
        val sameActiveSource =
            _smartShuffleSource.value == sourceId &&
                (oldQueue?.playlistName == playingSmartQueueName || smartShuffleJob?.isActive == true)
        val originalQueueIsSource = smartShuffleMatchesOriginalQueue(sourceId, oldQueue?.playlistId)
        val switchingCollection =
            (sourceId.startsWith("playlist:") ||
                sourceId.startsWith("album:") ||
                sourceId.startsWith("local:") ||
                sourceId.startsWith("dynamic:")) &&
                !sameActiveSource && !originalQueueIsSource
        val modeBefore =
            if (sameActiveSource) _smartShuffleMode.value
            else if (sourceId == "LM" && oldQueue?.playlistId == "LM" &&
                mediaPlayerHandler.controlState.value.isShuffle) SmartShuffleMode.SHUFFLE
            else SmartShuffleMode.OFF
        val requestedMode = modeBefore.next()
        val sourceTracks = liked.distinctBy { it.videoId }

        enhancedSession++
        val thisSession = enhancedSession
        smartShuffleJob?.cancel()
        enhancedPrefetchJob?.cancel()
        enhancedLikedOrder = emptyList()
        nextEnhancedLikedIndex = 0
        enhancedOwnedIds = sourceTracks.mapTo(hashSetOf()) { it.videoId }
        enhancedOwnedSongKeys = sourceTracks.mapNotNull(::enhancedSongKey).toSet()
        enhancedUsedSongKeys.clear()
        enhancedUsedRecommendations.clear()
        likedSourceTracks = sourceTracks
        likedSourceName = name
        _smartShuffleSource.value = sourceId
        setRecommendedTrackIds(emptySet())
        _smartShuffleMode.value = requestedMode

        switchingSmartQueue = true
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                enhancedBatchGate.runIfCurrent({ thisSession == enhancedSession }) {
                    // Native shuffle would scramble the precisely interleaved 2+1 order.
                    if (mediaPlayerHandler.controlState.value.isShuffle) {
                        mediaPlayerHandler.onPlayerEvent(PlayerEvent.Shuffle)
                    }
                    val activeMediaId = mediaPlayerHandler.getCurrentMediaItem()?.mediaId
                    val oldData = mediaPlayerHandler.queueData.value?.data?.listTracks.orEmpty()
                    val activeIndex = mediaPlayerHandler.currentOrderIndex()
                        .takeIf { it in oldData.indices && (
                            activeMediaId == oldData[it].videoId ||
                                activeMediaId?.endsWith(oldData[it].videoId) == true
                            )
                        } ?: oldData.indexOfLast { it.videoId == activeMediaId || activeMediaId?.endsWith(it.videoId) == true }
                    val alreadyHeard = if (!switchingCollection && activeIndex in oldData.indices)
                        oldData.take(activeIndex + 1).mapTo(hashSetOf()) { it.videoId }
                    else emptySet<String>()
                    val notYetPlayedLiked = sourceTracks.filterNot { it.videoId in alreadyHeard }

                    // Enhanced is a bounded stream of ordered 2+1 chunks. Start
                    // playback after radio(A,B), not after all fourteen seed radios.
                    // Remaining radio pairs are already fetching concurrently.
                    if (requestedMode == SmartShuffleMode.ENHANCED) {
                        val shuffled = notYetPlayedLiked.shuffled()
                        val currentLiked = if (switchingCollection) null else sourceTracks.firstOrNull {
                            activeMediaId == it.videoId || activeMediaId?.endsWith(it.videoId) == true
                        }
                        val opening = EnhancedShufflePlanner.firstBlock(
                            currentLiked = currentLiked,
                            shuffledUpcoming = shuffled,
                            batchSize = ENHANCED_LIKED_BATCH_SIZE,
                            id = { it.videoId },
                        )
                        if (opening.radioSeeds.isEmpty()) {
                            _smartShuffleMode.value = SmartShuffleMode.OFF
                            return@runIfCurrent
                        }
                        enhancedLikedOrder = shuffled
                        nextEnhancedLikedIndex = opening.upcomingLikedCount
                        val label = "$name · Enhanced 2+1"
                        var started = false

                        buildEnhancedBatchProgressively(
                            likedBatch = opening.radioSeeds,
                            songRepository = songRepository,
                            excludedIds = enhancedOwnedIds,
                            excludedSongKeys = enhancedOwnedSongKeys,
                            onRadioPageCompleted = ::recordEnhancedRadioPage,
                            searchRepository = enhancedFullTrackSearchRepository,
                            onFullTrackCompleted = ::recordEnhancedFullTrack,
                            radioCache = enhancedRadioCache,
                            performance = enhancedPerformance,
                            onPairDecided = ::recordEnhancedPair,
                        ) { chunk ->
                            // Every callback runs in the original cancelable session.
                            // Switching source/mode cancels all pending radio lookups.
                            if (thisSession != enhancedSession ||
                                _smartShuffleMode.value != SmartShuffleMode.ENHANCED
                            ) throw kotlinx.coroutines.CancellationException("Stale Enhanced queue")

                            if (!started) {
                                val openingTracks = if (opening.hasCurrentSeed) chunk.tracks.drop(1) else chunk.tracks
                                if (openingTracks.isEmpty() && mediaPlayerHandler.getCurrentMediaItem() == null) {
                                    _smartShuffleMode.value = SmartShuffleMode.OFF
                                    throw kotlinx.coroutines.CancellationException("No Enhanced source tracks")
                                }
                                if (!applySmartQueueKeepingCurrent(
                                        ordered = openingTracks,
                                        sourceTracks = sourceTracks,
                                        requestedMode = requestedMode,
                                        label = label,
                                        recommendationIds = chunk.recommendedIds,
                                        forceNewQueue = switchingCollection,
                                    )
                                ) {
                                    _smartShuffleMode.value = modeBefore
                                    throw kotlinx.coroutines.CancellationException("Could not preserve current playback")
                                }
                                started = true
                                playingSmartQueueName = label
                            } else {
                                if (mediaPlayerHandler.queueData.value?.data?.playlistName != label ||
                                    playingSmartQueueName != label
                                ) throw kotlinx.coroutines.CancellationException("Enhanced source changed")

                                // Notification badge state must precede Media3 queue insertion.
                                setRecommendedTrackIds(_recommendedTrackIds.value + chunk.recommendedIds)
                                mediaPlayerHandler.loadMoreCatalog(
                                    chunk.tracks.toCollection(arrayListOf<Track>()),
                                    isAddToQueue = false,
                                )
                            }
                            _enhancedRadioDiagnostics.value = _enhancedRadioDiagnostics.value + chunk.diagnostics.filterKeys { it in _recommendedTrackIds.value }
                            enhancedPerformance.committed(chunk.recommendedIds.size)
                            enhancedUsedRecommendations.addAll(chunk.recommendedIds)
                            enhancedUsedSongKeys.addAll(chunk.tracks.filter { it.videoId in chunk.recommendedIds }.mapNotNull(::enhancedSongKey))
                            saveActiveEnhancedSession()
                        }

                        if (started && enhancedUsedRecommendations.isEmpty()) {
                            makeToast("No radio suggestions in this block; continuing with liked songs")
                        }
                        return@runIfCurrent
                    }

                    val ordered: List<Track>
                    val initialRecommendations: Set<String>
                    when (requestedMode) {
                        SmartShuffleMode.OFF -> {
                            ordered = notYetPlayedLiked
                            initialRecommendations = emptySet()
                        }
                        SmartShuffleMode.SHUFFLE -> {
                            ordered = notYetPlayedLiked.shuffled()
                            initialRecommendations = emptySet()
                        }
                        SmartShuffleMode.ENHANCED -> return@runIfCurrent
                    }
                    if (thisSession != enhancedSession) return@runIfCurrent

                    val label = when (requestedMode) {
                        SmartShuffleMode.OFF -> name
                        SmartShuffleMode.SHUFFLE -> "$name · Shuffle"
                        SmartShuffleMode.ENHANCED -> "$name · Enhanced 2+1"
                    }
                    // Protect a currently playing item; a fresh queue still starts normally.
                    if (ordered.isNotEmpty() || mediaPlayerHandler.getCurrentMediaItem() != null) {
                        if (applySmartQueueKeepingCurrent(
                                ordered = ordered,
                                sourceTracks = sourceTracks,
                                requestedMode = requestedMode,
                                label = label,
                                recommendationIds = initialRecommendations,
                                forceNewQueue = switchingCollection,
                            )
                        ) {
                            playingSmartQueueName = label
                        } else {
                            _smartShuffleMode.value = modeBefore
                        }
                    } else {
                        // No playing item and no remaining liked music.
                        _smartShuffleMode.value = SmartShuffleMode.OFF
                    }
                }
            } finally {
                if (requestedMode == SmartShuffleMode.ENHANCED) flushEnhancedStatistics()
                if (thisSession == enhancedSession) switchingSmartQueue = false
            }
        }
        // Publish the job before its first instruction can emit player events.
        smartShuffleJob = job
        job.start()
    }

    /** Original Liked Songs UI still calls this stable entrypoint. */
    fun cycleLikedShuffle(liked: List<Track>, name: String, sourceId: String) =
        cycleSourceShuffle(liked, name, sourceId)

    /** Called on track transitions and queue growth; never resets ongoing playback. */
    private fun maybePrefetchEnhanced() {
        if (_smartShuffleMode.value != SmartShuffleMode.ENHANCED) return
        if (switchingSmartQueue || enhancedPrefetchJob?.isActive == true || smartShuffleJob?.isActive == true) return
        if (nextEnhancedLikedIndex >= enhancedLikedOrder.size) return
        val queue = mediaPlayerHandler.queueData.value ?: return
        if (queue.data.playlistName != playingSmartQueueName) return
        if (queue.queueState == QueueData.StateSource.STATE_INITIALIZING) return
        val position = mediaPlayerHandler.currentOrderIndex()
        if (position < 0) return
        val remaining = queue.data.listTracks.size - position - 1
        if (!shouldPrefetchEnhanced(remaining)) return

        val start = nextEnhancedLikedIndex
        val nextLiked = enhancedLikedOrder.drop(start).take(ENHANCED_LIKED_BATCH_SIZE)
        if (nextLiked.isEmpty()) return
        val session = enhancedSession
        val excluded = enhancedOwnedIds + enhancedUsedRecommendations
        val excludedKeys = enhancedOwnedSongKeys + enhancedUsedSongKeys
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                enhancedBatchGate.runIfCurrent({
                    session == enhancedSession &&
                        start == nextEnhancedLikedIndex &&
                        _smartShuffleMode.value == SmartShuffleMode.ENHANCED &&
                        mediaPlayerHandler.queueData.value?.data?.playlistName == playingSmartQueueName
                }) {
                    val nextBatch = buildEnhancedBatch(
                        likedBatch = nextLiked,
                        songRepository = songRepository,
                        excludedIds = excluded,
                        excludedSongKeys = excludedKeys,
                        onRadioPageCompleted = ::recordEnhancedRadioPage,
                        searchRepository = enhancedFullTrackSearchRepository,
                        onFullTrackCompleted = ::recordEnhancedFullTrack,
                            radioCache = enhancedRadioCache,
                            performance = enhancedPerformance,
                            onPairDecided = ::recordEnhancedPair,
                    )
                    if (session != enhancedSession || start != nextEnhancedLikedIndex ||
                        _smartShuffleMode.value != SmartShuffleMode.ENHANCED ||
                        mediaPlayerHandler.queueData.value?.data?.playlistName != playingSmartQueueName
                    ) return@runIfCurrent
                    if (nextBatch.tracks.isEmpty()) return@runIfCurrent

                    // The Android Media3 conversion reads membership at insertion time,
                    // so publish it BEFORE appending the recommendation media items.
                    setRecommendedTrackIds(_recommendedTrackIds.value + nextBatch.recommendedIds)
                    // Core MediaPlayerHandler.loadMoreCatalog appends to player and queueData.
                    // No setQueueData, reset, seek or replay is used during prefetch.
                    mediaPlayerHandler.loadMoreCatalog(
                        nextBatch.tracks.toCollection(arrayListOf<Track>()),
                        isAddToQueue = false,
                    )
                    if (session != enhancedSession || start != nextEnhancedLikedIndex) return@runIfCurrent
                    nextEnhancedLikedIndex = start + nextLiked.size
                    _enhancedRadioDiagnostics.value = _enhancedRadioDiagnostics.value + nextBatch.diagnostics.filterKeys { it in _recommendedTrackIds.value }
                    enhancedPerformance.committed(nextBatch.recommendedIds.size)
                    enhancedUsedRecommendations.addAll(nextBatch.recommendedIds)
                    enhancedUsedSongKeys.addAll(nextBatch.tracks.filter { it.videoId in nextBatch.recommendedIds }.mapNotNull(::enhancedSongKey))
                    saveActiveEnhancedSession()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                log("Enhanced prefetch failed: ${e.message}", LogLevel.WARN)
            } finally {
                flushEnhancedStatistics()
            }
        }
        // Main.immediate can start launch inline. Assign before any queue
        // callbacks can reenter maybePrefetchEnhanced for the same cursor.
        enhancedPrefetchJob = job
        job.start()
    }

    private fun cancelShuffleSourceLoad() {
        shuffleSourceLoadRevision++
        shuffleSourceLoadJob?.cancel()
        shuffleSourceLoadJob = null
    }

    private fun cycleRemoteShuffleFromPlayer(queue: QueueData.Data, name: String, sourceId: String) {
        val playlistId = queue.playlistId ?: return
        if (queue.continuation.isNullOrBlank()) {
            cycleSourceShuffle(queue.listTracks, name, sourceId)
            return
        }
        // Ignore repeat taps while the original request is outstanding.
        if (shuffleSourceLoadJob?.isActive == true) return
        val initial = queue.listTracks.toList()
        val token = queue.continuation
        val firstId = queue.firstPlayedTrack?.videoId
        val revision = ++shuffleSourceLoadRevision
        fun stillCurrent(): Boolean {
            val active = mediaPlayerHandler.queueData.value?.data ?: return false
            return revision == shuffleSourceLoadRevision &&
                active.playlistId == playlistId &&
                active.playlistName == queue.playlistName &&
                active.playlistType == queue.playlistType &&
                active.firstPlayedTrack?.videoId == firstId &&
                shuffleSourceStillMatches(initial, active.listTracks) { it.videoId }
        }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                makeToast("Loading full playlist…")
                val all = withTimeoutOrNull(45_000L) {
                    completeShuffleSource(initial, token, { it.videoId }) { continuation ->
                        if (!stillCurrent()) throw kotlinx.coroutines.CancellationException("Playlist changed")
                        songRepository.getContinueTrack(playlistId, continuation, fromPlaylist = true).firstOrNull()
                    }
                }
                if (!stillCurrent()) return@launch
                if (all == null) {
                    makeToast("Could not load full playlist; try shuffle again")
                    return@launch
                }
                log("Shuffle source: ${initial.size} loaded, ${all.size} complete", LogLevel.WARN)
                // Detach before cycleSourceShuffle cancels stale source loads.
                shuffleSourceLoadJob = null
                cycleSourceShuffle(all, name, sourceId)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (stillCurrent()) makeToast("Could not load full playlist; try shuffle again")
                log("Shuffle source loading failed: ${e.message}", LogLevel.WARN)
            } finally {
                if (revision == shuffleSourceLoadRevision) shuffleSourceLoadJob = null
            }
        }
        shuffleSourceLoadJob = job
        job.start()
    }

    private fun cycleShuffleFromPlayer() {
        EnhancedMediaBridge.queueIntentRevision.value += 1
        val queue = mediaPlayerHandler.queueData.value?.data
        if (playingSmartQueueName != null && queue?.playlistName == playingSmartQueueName &&
            likedSourceTracks.isNotEmpty() && likedSourceName != null && _smartShuffleSource.value != null
        ) {
            cycleSourceShuffle(likedSourceTracks, likedSourceName!!, _smartShuffleSource.value!!)
        } else if (queue != null && queue.listTracks.size >= 2 && queue.playlistId == "LM") {
            cycleRemoteShuffleFromPlayer(queue, "Liked Music", "LM")
        } else if (queue != null && queue.listTracks.size >= 2 &&
            queue.playlistId != null &&
            queue.playlistType in listOf(PlaylistType.PLAYLIST, PlaylistType.ALBUM, PlaylistType.LOCAL_PLAYLIST)
        ) {
            // Enabling from notification on a normal playlist/album must enter
            // the same 3-state mode as the header button.
            val sourceId = when (queue.playlistType) {
                PlaylistType.ALBUM -> "album:${queue.playlistId}"
                PlaylistType.LOCAL_PLAYLIST -> "local:${queue.playlistId}"
                else -> "playlist:${queue.playlistId}"
            }
            if (queue.playlistType == PlaylistType.PLAYLIST) {
                cycleRemoteShuffleFromPlayer(queue, queue.playlistName ?: "Playlist", sourceId)
            } else {
                cycleSourceShuffle(queue.listTracks, queue.playlistName ?: "Playlist", sourceId)
            }
        } else {
            forgetSmartShuffle()
            viewModelScope.launch { mediaPlayerHandler.onPlayerEvent(PlayerEvent.Shuffle) }
        }
    }

    fun getQueueDataState() = mediaPlayerHandler.queueData

    val castState: StateFlow<GenericCastState> get() = mediaPlayerHandler.castState

    private var _controllerState =
        MutableStateFlow<ControlState>(
            ControlState(
                isPlaying = false,
                isShuffle = false,
                repeatState = RepeatState.None,
                isLiked = false,
                isNextAvailable = false,
                isPreviousAvailable = false,
                isCrossfading = false,
                volume = 1f,
            ),
        )
    val controllerState: StateFlow<ControlState> = _controllerState
    private val _getVideo: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val getVideo: StateFlow<Boolean> = _getVideo

    private var _timeline =
        MutableStateFlow<TimeLine>(
            TimeLine(
                current = -1L,
                total = -1L,
                bufferedPercent = 0,
                loading = true,
            ),
        )
    val timeline: StateFlow<TimeLine> = _timeline

    private var _nowPlayingScreenData =
        MutableStateFlow<NowPlayingScreenData>(
            NowPlayingScreenData.initial(),
        )
    val nowPlayingScreenData: StateFlow<NowPlayingScreenData> = _nowPlayingScreenData

    private var _likeStatus = MutableStateFlow(YouTubeLikeStatus.INDIFFERENT)
    val likeStatus: StateFlow<YouTubeLikeStatus> = _likeStatus
    private var likeStatusJob: Job? = null

    // The track whose dislike request is still waiting for YouTube. An id rather than a flag, so the
    // pending state belongs to that track only and the next one starts out dislikeable.
    private val _dislikingVideoId = MutableStateFlow<String?>(null)
    val isDislikePending: StateFlow<Boolean> =
        combine(_dislikingVideoId, mediaPlayerHandler.nowPlaying) { pending, now ->
            pending != null && pending == now?.mediaId
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /**
     * Which body of the Apple Music player was open last — held by ENUM NAME so this class stays
     * ignorant of the UI enum, which is internal to the player package.
     *
     * It cannot live in the composable: that player is inside a ModalBottomSheet, so dismissing
     * the sheet disposes the whole tree and takes any rememberSaveable with it — the tab snapped
     * back to the artwork every single time it was reopened. This class is a Koin `single`, so it
     * outlives the sheet while still resetting on app restart, which is the right lifetime for
     * "where I was a moment ago".
     */
    private val _lastPlayerViewTab = MutableStateFlow<String?>(null)
    val lastPlayerViewTab: StateFlow<String?> = _lastPlayerViewTab

    fun setLastPlayerViewTab(tabName: String) {
        _lastPlayerViewTab.value = tabName
    }

    val openAppTime: StateFlow<Int> = dataStoreManager.openAppTime.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)
    private val _shareSavedLyrics: MutableStateFlow<Boolean> = MutableStateFlow(true)
    val shareSavedLyrics: StateFlow<Boolean> get() = _shareSavedLyrics

    init {
        Logger.d("EnhancedOwner", "Created owner #$enhancedOwnerId")
        restoreEnhancedSessionIfSaved()
        // Same shuffle action for media notification and all in-app controls.
        EnhancedMediaBridge.onShuffleClick = { cycleShuffleFromPlayer() }
        EnhancedMediaBridge.onRadioQueueCommitted = {
            if (_smartShuffleMode.value != SmartShuffleMode.OFF || switchingSmartQueue ||
                playingSmartQueueName != null || shuffleSourceLoadJob?.isActive == true
            ) {
                forgetSmartShuffle()
                switchingSmartQueue = false
            }
        }
        viewModelScope.launch {
            _smartShuffleMode.collectLatest { state ->
                EnhancedMediaBridge.shuffleMode.value = when (state) {
                    SmartShuffleMode.OFF -> 0
                    SmartShuffleMode.SHUFFLE -> 1
                    SmartShuffleMode.ENHANCED -> 2
                }
            }
        }
        viewModelScope.launch {
            EnhancedMediaBridge.youtubeLiked.collectLatest { liked ->
                if (liked != null) {
                    _likeStatus.value = if (liked) YouTubeLikeStatus.LIKE else YouTubeLikeStatus.INDIFFERENT
                }
            }
        }
        viewModelScope.launch {
            log("SharedViewModel init")
            if (dataStoreManager.appVersion.first() != VersionManager.getVersionName()) {
                dataStoreManager.resetOpenAppTime()
                dataStoreManager.putString(FOOTGUNS_STAR_KEY, "false")
                dataStoreManager.setAppVersion(
                    VersionManager.getVersionName(),
                )
            }
            dataStoreManager.openApp()
            val timeLineJob =
                launch {
                    nowPlayingState
                        .filterNotNull()
                        .flatMapLatest { nowPlayingState ->
                            timeline.map { timeLine ->
                                Pair(timeLine, nowPlayingState)
                            }
                        }.distinctUntilChanged { old, new ->
                            // A live stream's "total" is the seek window mpv reports, and it grows with
                            // every new segment — not a new length, so it must not re-run what a new
                            // length triggers (this fired every few seconds for as long as one played).
                            val sameLiveStream = old.first.isLive && new.first.isLive
                            (old.first.total.toString() + old.second.songEntity?.videoId).hashCode() ==
                                (new.first.total.toString() + new.second.songEntity?.videoId).hashCode() ||
                                (sameLiveStream && old.second.songEntity?.videoId == new.second.songEntity?.videoId)
                        }.collectLatest {
                            val nowPlaying = it.second
                            val timeline = it.first
                            // Lyrics and canvas both key off the track's length, which a live stream has none of.
                            if (timeline.isLive) return@collectLatest
                            log("Timeline job ${(it.first.total.toString() + it.second.songEntity?.videoId).hashCode()}")
                            if (timeline.total > 0 && nowPlaying.songEntity != null) {
                                if (nowPlaying.mediaItem.isSong() && nowPlayingScreenData.value.canvasData == null) {
                                    Logger.w(tag, "Duration is ${timeline.total}")
                                    Logger.w(tag, "MediaId is ${nowPlaying.mediaItem.mediaId}")
                                    getCanvas(nowPlaying.mediaItem.mediaId, (timeline.total / 1000).toInt())
                                }
                                nowPlaying.songEntity?.let { song ->
                                    if (nowPlayingScreenData.value.lyricsData == null) {
                                        Logger.w(tag, "Get lyrics from format")
                                        getLyricsFromFormat(nowPlaying.mediaItem.isVideo(), song, (timeline.total / 1000).toInt())
                                    }
                                }
                            }
                        }
                }
            val checkGetVideoJob =
                launch {
                    dataStoreManager.watchVideoInsteadOfPlayingAudio.collectLatest {
                        _getVideo.value = it == TRUE
                    }
                }
            val lyricsProviderJob =
                launch {
                    dataStoreManager.lyricsProvider.distinctUntilChanged().collectLatest {
                        setLyricsProvider()
                    }
                }
            val shareSavedLyricsJob =
                launch {
                    dataStoreManager.helpBuildLyricsDatabase.distinctUntilChanged().collectLatest {
                        _shareSavedLyrics.value = it == TRUE
                    }
                }
//            val controllerStateJob =
//                launch {
//                    controllerState.map { it.isLiked }.distinctUntilChanged().collectLatest {
//                        if (dataStoreManager.combineLocalAndYouTubeLiked.first() == TRUE) {
//                            nowPlayingState.value?.mediaItem?.mediaId?.let {
//                                getLikeStatus(it)
//                            }
//                        }
//                    }
//                }
            timeLineJob.join()
            checkGetVideoJob.join()
            lyricsProviderJob.join()
            shareSavedLyricsJob.join()
//            controllerStateJob.join()
        }

        runBlocking {
            dataStoreManager.getString("miniplayer_guide").first().let {
                isFirstMiniplayer = it != STATUS_DONE
            }
            dataStoreManager.getString("suggest_guide").first().let {
                isFirstSuggestions = it != STATUS_DONE
            }
            dataStoreManager.getString("liked_guide").first().let {
                isFirstLiked = it != STATUS_DONE
            }
        }
        viewModelScope.launch {
            mediaPlayerHandler.nowPlayingState
                .distinctUntilChangedBy {
                    it.songEntity?.videoId
                }.collectLatest { state ->
                    canvasJob?.cancel()
                    _nowPlayingState.value = state

                    // Seed the timeline from METADATA as soon as the track is known, instead of
                    // waiting for the player. SimpleMediaState.Ready carries a duration and only
                    // fires once the container is parsed; after a queue restore nothing plays, the
                    // position poll never starts (it runs only while isPlaying), and so nothing
                    // ever reports a length — which is why a restored queue showed no times at all.
                    // SongEntity has known the length since the song was first seen.
                    //
                    // Written on EVERY track change, not just when missing: leaving the old value
                    // in place would show the previous track's length over the new one.
                    // Order matters: metadata first because it is available immediately, then the
                    // player's own duration, and only -1 ("not known yet") when neither has one.
                    //
                    // Writing -1 whenever metadata is missing — which this did at first — makes
                    // every radio track and every first-time track flash NA:NA on the clock until
                    // the container is parsed, because those rows have no durationSeconds stored.
                    // Asking the player before giving up covers exactly that case: on a normal
                    // track change it usually already knows.
                    val metadataDurationMs = (state.songEntity?.durationSeconds ?: 0).toLong() * 1000L
                    val seededTotal =
                        metadataDurationMs.takeIf { it > 0L }
                            ?: mediaPlayerHandler.getPlayerDuration().takeIf { it > 0L }
                            ?: -1L
                    _timeline.update { it.copy(total = seededTotal) }
                    state.songEntity?.let { track ->
                        _nowPlayingScreenData.value =
                            NowPlayingScreenData(
                                nowPlayingTitle = track.title,
                                artistName =
                                    track
                                        .artistName
                                        ?.joinToString(", ") ?: "",
                                isVideo = false,
                                thumbnailURL = null,
                                canvasData = null,
                                lyricsData = null,
                                songInfoData = null,
                                playlistName =
                                    mediaPlayerHandler.queueData.value
                                        ?.data
                                        ?.playlistName ?: "",
                                isRadioQueue =
                                    mediaPlayerHandler.queueData.value
                                        ?.data
                                        ?.playlistId
                                        ?.isEndlessQueueId() == true,
                            )
                    }
                    state.mediaItem.let { now ->
                        _canvas.value = null
                        getLikeStatus(now.mediaId)
                        getSongInfo(now.mediaId)
                        getFormat(now.mediaId)
                        _nowPlayingScreenData.update {
                            it.copy(
                                thumbnailURL = now.metadata.artworkUri,
                                isVideo = now.isVideo(),
                            )
                        }
                    }
                    state.songEntity?.let { song ->
                        _liked.value = song.liked == true
                        _nowPlayingScreenData.update {
                            it.copy(
                                isExplicit = song.isExplicit,
                            )
                        }
                    }
                }
        }
        viewModelScope.launch {
            val job1 =
                launch {
                    mediaPlayerHandler.simpleMediaState.collect { mediaState ->
                        when (mediaState) {
                            is SimpleMediaState.Buffering -> {
                                _timeline.update {
                                    it.copy(
                                        loading = true,
                                    )
                                }
                            }

                            SimpleMediaState.Initial -> {
                                _timeline.update { it.copy(loading = true) }
                            }

                            SimpleMediaState.Ended -> {
                                // Park at the end of the track rather than at -1. The only formatter
                                // for these fields renders any negative as "NA:NA", and nothing here
                                // is guaranteed to follow: at the end of the queue the player simply
                                // stays ended, so a -1 written here stays on screen. Worse, the
                                // Progress branch below ignores negative values and the Loading
                                // branch restores `total` without touching `current`, which is how
                                // the player ends up showing a correct duration next to "NA:NA".
                                _timeline.update {
                                    it.copy(
                                        current = it.total.coerceAtLeast(0L),
                                        bufferedPercent = 0,
                                        loading = false,
                                    )
                                }
                            }

                            is SimpleMediaState.Progress -> {
                                if (mediaState.progress >= 0L && mediaState.progress != _timeline.value.current) {
                                    // A live stream never reports a length (ExoPlayer: C.TIME_UNSET), so
                                    // a missing one means "loading" for everything except a live stream.
                                    if (_timeline.value.total > 0L || _timeline.value.isLive) {
                                        _timeline.update {
                                            it.copy(
                                                total = mediaPlayerHandler.getPlayerDuration().takeIf { d -> d > 0L } ?: it.total,
                                                current = mediaState.progress,
                                                loading = false,
                                            )
                                        }
                                    } else {
                                        _timeline.update {
                                            it.copy(
                                                current = mediaState.progress,
                                                loading = true,
                                                total = mediaPlayerHandler.getPlayerDuration().takeIf { d -> d > 0L } ?: it.total,
                                            )
                                        }
                                    }
                                }
                                // When progress hasn't changed (same value polled again) or is negative,
                                // don't modify loading state. The loading flag is already managed by
                                // Buffering/Ready/Loading state events. Setting loading=true here would
                                // cause rapid flickering whenever the same value arrives twice,
                                // which it can: the handler's ticker and the adapter's position
                                // poll both run at 50ms and are not in step, so a poll is sometimes
                                // read twice. A repeat is not evidence of a stall, and the loading
                                // flag belongs to the Buffering/Ready events rather than to a
                                // guess made here.
                            }

                            is SimpleMediaState.Loading -> {
                                _timeline.update {
                                    it.copy(
                                        bufferedPercent = mediaState.bufferedPercentage,
                                        total = mediaState.duration,
                                        loading = true,
                                    )
                                }
                            }

                            is SimpleMediaState.Ready -> {
                                _timeline.update {
                                    it.copy(
                                        current = mediaPlayerHandler.getProgress(),
                                        loading = false,
                                        // The player's own duration wins, but ONLY when it has one.
                                        // ExoPlayer answers C.TIME_UNSET (a large negative, not
                                        // null) until it has parsed the container, and Ready is
                                        // also published from onIsLoadingChanged — which fires
                                        // before STATE_READY. Writing that would throw away the
                                        // metadata duration seeded on the track change above.
                                        total = mediaState.duration.takeIf { d -> d > 0L } ?: it.total,
                                    )
                                }
                            }
                        }
                    }
                }
            val controllerJob =
                launch {
                    Logger.w(tag, "ControllerJob is running")
                    mediaPlayerHandler.controlState.collectLatest {
                        Logger.w(tag, "ControlState is $it")
                        _controllerState.value = it
                        // Propagate crossfade state to timeline so UI can react
                        _timeline.update { timeline ->
                            timeline.copy(isCrossfading = it.isCrossfading)
                        }
                    }
                }
            val sleepTimerJob =
                launch {
                    mediaPlayerHandler.sleepTimerState.collectLatest {
                        _sleepTimerState.value = it
                    }
                }
            // currentSongIndex is NOT emitted on normal automatic transitions.
            // Observe the actual media item id instead, including when the app is in
            // the background, to reliably append the next Enhanced block.
            launch {
                mediaPlayerHandler.nowPlaying
                    .map { it?.mediaId }
                    .distinctUntilChanged()
                    .collectLatest { mediaId ->
                        if (mediaId != null) maybePrefetchEnhanced()
                    }
            }
            val playlistNameJob =
                launch {
                    mediaPlayerHandler.queueData.collectLatest { queue ->
                        if (!switchingSmartQueue && playingSmartQueueName != null &&
                            queue != null && queue.data.listTracks.isNotEmpty() &&
                            queue.data.playlistName != playingSmartQueueName
                        ) {
                            forgetSmartShuffle()
                        }
                        maybePrefetchEnhanced()
                        _nowPlayingScreenData.update {
                            it.copy(
                                playlistName = queue?.data?.playlistName ?: "",
                                isRadioQueue = queue?.data?.playlistId?.isEndlessQueueId() == true,
                            )
                        }
                    }
                }
            val liveStreamJob =
                launch {
                    // A track is only known to be live once its stream has been resolved, so this
                    // follows the registry as well as the track itself.
                    combine(mediaPlayerHandler.nowPlayingState, LiveStreamRegistry.liveVideoIds) { state, liveVideoIds ->
                        state.mediaItem.mediaId in liveVideoIds
                    }.distinctUntilChanged()
                        .collect { isLive -> _timeline.update { it.copy(isLive = isLive) } }
                }
            job1.join()
            controllerJob.join()
            sleepTimerJob.join()
            playlistNameJob.join()
            liveStreamJob.join()
        }
        // Reset downloading songs & playlists to not downloaded
        checkAllDownloadingSongs()
        checkAllDownloadingPlaylists()
        checkAllDownloadingLocalPlaylists()
    }

    // Shared songs are one-shot actions, not conflated navigation state.
    fun setIntent(intent: GenericIntent?): Boolean {
        val data = intent?.data
        val videoId = data?.let {
            externalSongVideoId(it.scheme, it.host, it.pathSegments, it.getQueryParameter("v"))
        }
        if (videoId != null) {
            _intent.value = null
            loadSharedMediaItem(videoId)
            return true
        }
        _intent.value = intent
        return false
    }

    /**
     * Finishes a Last.fm login from the `wordbyword://lastfm-auth` callback.
     *
     * It lands here, and not on the login screen, because the callback arrives at the app rather
     * than at any one screen: the user left for their browser, and the screen they left from may
     * not even exist any more if the process was killed. Routing the token onwards through
     * navigation would push a second copy of the login screen on top of the one already open.
     *
     * The screen learns it succeeded by watching the stored session key, not by being told.
     */
    fun completeLastfmLogin(token: String) {
        if (token.isEmpty()) return
        viewModelScope.launch {
            val session = completeLogin(token)
            if (session != null) {
                dataStoreManager.setLastfmSession(
                    sessionKey = session.sessionKey,
                    username = session.username,
                )
                makeToast(getString(Res.string.login_success))
            } else {
                makeToast(getString(Res.string.lastfm_login_failed))
            }
        }
    }

    /**
     * Finishes a Discord login from the `simpmusic://discord-auth` redirect (Full builds). Like the
     * Last.fm callback, the login screen is already open and closes itself once a login is stored.
     */
    fun completeDiscordLogin(callbackUrl: String) {
        viewModelScope.launch {
            if (discordRepository.completeLogin(callbackUrl)) {
                makeToast(getString(Res.string.login_success))
            } else {
                makeToast(getString(Res.string.discord_login_failed))
            }
        }
    }

    fun showNotificationPermissionDialog() {
        _showNotificationPermissionDialog.value = true
    }

    fun dismissNotificationPermissionDialog(doNotShowAgain: Boolean) {
        _showNotificationPermissionDialog.value = false
        if (doNotShowAgain) {
            putString("notification_permission_do_not_ask", "true")
        }
    }

    private fun getLikeStatus(videoId: String?) {
        // Only the latest track may write: a slower reply for the previous track would otherwise
        // land on this one.
        likeStatusJob?.cancel()
        likeStatusJob =
            viewModelScope.launch {
                val id = videoId?.removePrefix("Video")
                if (!id.isNullOrBlank()) {
                    // Preserve the last verified status for the SAME track. Clearing
                    // it on a refresh caused a visible heart flicker in the Android shade.
                    if (EnhancedMediaBridge.youtubeLikeVideoId.value != id) {
                        EnhancedMediaBridge.youtubeLikeVideoId.value = id
                        EnhancedMediaBridge.youtubeLiked.value = null
                        _likeStatus.value = YouTubeLikeStatus.INDIFFERENT
                    }
                    val revisionAtStart = EnhancedMediaBridge.likeMutationRevision.value
                    songRepository.getLikeStatus(id).collectLatest { status ->
                        // A remote LIKE/UNLIKE can complete before this older read.
                        // Never let an old response undo the just-confirmed status.
                        if (EnhancedMediaBridge.youtubeLikeVideoId.value == id &&
                            EnhancedMediaBridge.likeMutationRevision.value == revisionAtStart
                        ) {
                            _likeStatus.value = status
                            EnhancedMediaBridge.youtubeLiked.value = status == YouTubeLikeStatus.LIKE
                        }
                    }
                } else {
                    _likeStatus.value = YouTubeLikeStatus.INDIFFERENT
                    EnhancedMediaBridge.youtubeLikeVideoId.value = null
                    EnhancedMediaBridge.youtubeLiked.value = null
                }
            }
    }

    private fun getCanvas(
        videoId: String,
        duration: Int,
    ) {
        Logger.w(tag, "Start getCanvas: $videoId $duration")
//        canvasJob?.cancel()
        viewModelScope.launch {
            // Both sources fill the same slot, so they are tried in order rather than raced:
            // animated artwork first, and a Spotify canvas only if that found nothing AND the user
            // has that switch on too. Neither switch touches the other — a track with no animated
            // artwork still gets its canvas, and turning Spotify off still means no canvas at all.
            val sources =
                buildList {
                    if (dataStoreManager.amAnimatedArtwork.first() == TRUE) {
                        add(lyricsCanvasRepository.getAMAnimatedArtwork(videoId))
                    }
                    if (dataStoreManager.spotifyCanvas.first() == TRUE) {
                        add(lyricsCanvasRepository.getCanvas(dataStoreManager, videoId, duration))
                    }
                }
            if (sources.isEmpty()) return@launch

            var resolved = false
            for (source in sources) {
                if (resolved) break
                source.cancellable().collect { response ->
                    val data = response.data
                    if (response is Resource.Success && data != null && nowPlayingState.value?.mediaItem?.mediaId == videoId) {
                        resolved = true
                        _canvas.value = data
                        _nowPlayingScreenData.update {
                            it.copy(
                                canvasData =
                                    NowPlayingScreenData.CanvasData(
                                        isVideo = data.isVideo,
                                        url = data.canvasUrl,
                                        thumbUrl = data.canvasThumbUrl,
                                    ),
                            )
                        }
                        // Save canvas video url
                        if (data.isVideo) lyricsCanvasRepository.updateCanvasUrl(videoId, data.canvasUrl)
                        // Save canvas thumb url
                        data.canvasThumbUrl?.let { lyricsCanvasRepository.updateCanvasThumbUrl(videoId, it) }
                    } else {
                        log("Get canvas miss from a source: ${response.message}")
                    }
                }
            }

            if (!resolved) {
                nowPlayingState.value?.songEntity?.canvasUrl?.let { url ->
                    _nowPlayingScreenData.update {
                        it.copy(
                            canvasData =
                                NowPlayingScreenData.CanvasData(
                                    isVideo = url.isCanvasVideoUrl(),
                                    url = url,
                                    thumbUrl = nowPlayingState.value?.songEntity?.canvasThumbUrl,
                                ),
                        )
                    }
                }
            }
        }
    }

    fun getString(key: String): String? = runBlocking { dataStoreManager.getString(key).first() }

    /**
     * The `promos` block the last config fetch saved, as it changes. Every DataStore write re-emits
     * the whole settings file (the playback position is saved every few seconds), so only a change
     * to this block's own text gets through.
     */
    fun cachedPromos(): Flow<List<Promo>> =
        dataStoreManager
            .getString(Promo.cacheKey(appIdentity.isDevBuild))
            .distinctUntilChanged()
            .map(::decodePromos)

    /** The same block's entries placed under the lyrics, as it changes. */
    fun cachedLyricsPromos(): Flow<List<LyricsPromo>> =
        dataStoreManager
            .getString(Promo.cacheKey(appIdentity.isDevBuild))
            .distinctUntilChanged()
            .map(::decodeLyricsPromos)

    /** The ids of the launch banners this app version has already shown. */
    suspend fun shownPromos(): Set<String> = shownPromosFlow().first()

    /** The same ids as they change: the lyrics line stays on screen, and on two pages at once. */
    fun shownPromosFlow(): Flow<Set<String>> =
        dataStoreManager
            .getString(Promo.shownKey(appIdentity.isDevBuild))
            .distinctUntilChanged()
            .map { shownPromoIds(stored = it, appVersion = VersionManager.getVersionName()) }

    /** Each banner once per app version, however it was closed. */
    fun markPromoShown(id: String) {
        viewModelScope.launch {
            val key = Promo.shownKey(appIdentity.isDevBuild)
            dataStoreManager.putString(
                key,
                withShownPromo(dataStoreManager.getString(key).first(), VersionManager.getVersionName(), id),
            )
        }
    }

    // A Library tab asked for from outside the Library screen (a deep link); the screen selects it
    // the next time it composes and clears the request.
    private val _libraryTabRequest = MutableStateFlow<LibraryChipType?>(null)
    val libraryTabRequest: StateFlow<LibraryChipType?> = _libraryTabRequest.asStateFlow()

    fun requestLibraryTab(tab: LibraryChipType?) {
        _libraryTabRequest.value = tab
    }

    // The song recognition sheet asked for from outside Search (simpmusic://recognize, the Quick
    // Settings tile); Search opens it the next time it composes and clears the request.
    private val _songRecognitionRequest = MutableStateFlow(false)
    val songRecognitionRequest: StateFlow<Boolean> = _songRecognitionRequest.asStateFlow()

    fun requestSongRecognition(requested: Boolean) {
        _songRecognitionRequest.value = requested
    }

    fun putString(
        key: String,
        value: String,
    ) {
        runBlocking { dataStoreManager.putString(key, value) }
    }

    fun setSleepTimer(minutes: Int) {
        mediaPlayerHandler.sleepStart(minutes)
    }

    fun stopSleepTimer() {
        mediaPlayerHandler.sleepStop()
    }

    private var _downloadState: MutableStateFlow<DownloadHandler.Download?> = MutableStateFlow(null)
    var downloadState: StateFlow<DownloadHandler.Download?> = _downloadState.asStateFlow()

    fun checkIsRestoring() {
        viewModelScope.launch {
            val downloadedCacheKeys = cacheRepository.getAllCacheKeys(DOWNLOAD_CACHE)
            songRepository.getDownloadedSongs().first().let { songs ->
                songs?.forEach { song ->
                    if (!downloadedCacheKeys.contains(song.videoId)) {
                        songRepository.updateDownloadState(
                            song.videoId,
                            DownloadState.STATE_NOT_DOWNLOADED,
                        )
                    }
                }
            }
            playlistRepository.getAllDownloadedPlaylist().first().let { list ->
                for (data in list) {
                    when (data) {
                        is AlbumEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                albumRepository.updateAlbumDownloadState(
                                    data.browseId,
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                )
                            }
                        }

                        is PlaylistEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                playlistRepository.updatePlaylistDownloadState(
                                    data.id,
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                )
                            }
                        }

                        is LocalPlaylistEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                localPlaylistRepository.updateLocalPlaylistDownloadState(
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                    data.id,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun insertLyrics(lyrics: LyricsEntity) {
        viewModelScope.launch {
            lyricsCanvasRepository.insertLyrics(lyrics)
        }
    }

    private fun getSavedLyrics(track: Track) {
        viewModelScope.launch {
            lyricsCanvasRepository.getSavedLyrics(track.videoId).cancellable().collectLatest { lyrics ->
                if (lyrics != null) {
                    val lyricsData = lyrics.toLyrics()
                    Logger.d(tag, "Saved Lyrics $lyricsData")
                    updateLyrics(
                        track.videoId,
                        track.durationSeconds ?: 0,
                        lyricsData,
                        false,
                        LyricsProvider.OFFLINE,
                    )
                    getAITranslationLyrics(
                        track.videoId,
                        lyricsData,
                    )
                } else if (_nowPlayingState.value?.songEntity?.videoId == track.videoId) {
                    // The end of every provider and of the offline cache: the one place the app
                    // knows this song has no lyrics, which is what offers Add lyrics.
                    _nowPlayingScreenData.update { it.copy(lyricsNotFound = true) }
                }
            }
        }
    }

    /**
     * Lyrics typed into Add lyrics take the offline lyrics' path: [updateLyrics] caches and shows
     * them, and contributes them when Help build lyrics database is on. The cache write of its own
     * keeps them for a song that ended while they were being typed, which [updateLyrics] skips.
     */
    fun saveUserLyrics(
        videoId: String,
        lyrics: Lyrics,
    ) {
        updateLyrics(videoId, (timeline.value.total / 1000).toInt(), lyrics, false, LyricsProvider.OFFLINE)
        insertLyrics(lyrics.toLyricsEntity(videoId))
        viewModelScope.launch { getAITranslationLyrics(videoId, lyrics) }
    }

    /**
     * Delete lyrics in the song menu, for [shown], the lyrics on screen when it was tapped, with the song and
     * the ids they carry. They go from this device with their saved translation, and from the screen if it
     * still shows them. SimpMusic lyrics, and a SimpMusic translation shown with them, are also taken off the
     * server on their own, with nothing waiting for it; see [removeFromSimpMusic].
     */
    fun deleteLyrics(shown: NowPlayingScreenData.LyricsData) {
        val videoId = shown.videoId
        val onScreen = _nowPlayingScreenData.value.lyricsData
        if (onScreen != null && onScreen.videoId == videoId && onScreen.lyrics == shown.lyrics) {
            resetLyricsVoteState()
            _nowPlayingScreenData.update { it.copy(lyricsData = null, lyricsNotFound = true) }
        }
        val translatedId = shown.translatedLyrics?.takeIf { it.second == LyricsProvider.SIMPMUSIC }?.first?.simpMusicLyrics?.id
        viewModelScope.launch {
            // A provider's copy is remembered by its id, and so is a SimpMusic translation, which would otherwise
            // come back under other lyrics; the offline copy only has to go from the cache.
            lyricsCanvasRepository.deleteLyrics(
                videoId,
                listOfNotNull(
                    shown.lyrics.id
                        ?.takeIf { shown.lyricsProvider != LyricsProvider.OFFLINE }
                        ?.let { shown.lyricsProvider.name to it },
                    translatedId?.let { LyricsProvider.SIMPMUSIC.name to it },
                ),
            )
        }
        val lyricsId = shown.lyrics.simpMusicLyrics?.id
        if (shown.lyricsProvider == LyricsProvider.SIMPMUSIC && lyricsId != null) {
            viewModelScope.launch { removeFromSimpMusic(lyricsId, translated = false) }
        }
        if (translatedId != null) {
            viewModelScope.launch { removeFromSimpMusic(translatedId, translated = true) }
        }
    }

    /**
     * Deletes SimpMusic lyrics or a translation [id] on the server under the contributor email, which the server
     * checks against the one it was contributed with. Without an email, or when the server refuses (someone
     * else's), it is voted down instead.
     */
    private suspend fun removeFromSimpMusic(
        id: String,
        translated: Boolean,
    ) {
        val email = dataStoreManager.contributorEmail.first().trim()
        val deleted =
            email.isNotEmpty() &&
                (
                    if (translated) {
                        lyricsCanvasRepository.deleteSimpMusicTranslatedLyrics(id, email)
                    } else {
                        lyricsCanvasRepository.deleteSimpMusicLyrics(id, email)
                    }
                ).first() is Resource.Success
        if (!deleted) {
            if (translated) {
                lyricsCanvasRepository.voteSimpMusicTranslatedLyrics(id, false).first()
            } else {
                lyricsCanvasRepository.voteSimpMusicLyrics(id, false).first()
            }
        }
    }

    private var sharedSongLoadJob: Job? = null

    fun loadSharedMediaItem(videoId: String) {
        val request = mediaPlayerHandler.captureSharedSongRequest()
        sharedSongLoadJob?.cancel()
        sharedSongLoadJob = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                val localSong = songRepository.getSongById(videoId).firstOrNull()
                if (!mediaPlayerHandler.isSelectedRadioRequestCurrent(request)) return@launch
                if (localSong != null) {
                    playSharedSongIfCurrent(request, videoId, localSong.toTrack())
                } else {
                    val response = streamRepository.getFullMetadata(videoId).firstOrNull {
                        it is Resource.Success || it is Resource.Error
                    }
                    if (!mediaPlayerHandler.isSelectedRadioRequestCurrent(request)) return@launch
                    val track = response?.data
                    if (response is Resource.Success && track != null) {
                        playSharedSongIfCurrent(request, videoId, track)
                    } else {
                        log("Load shared media item error: ${response?.message}", LogLevel.WARN)
                        makeToast("${getString(Res.string.error)}: ${response?.message.orEmpty()}")
                    }
                }
            } finally {
                mediaPlayerHandler.finishSharedSongRequest(request)
            }
        }
    }

    private suspend fun playSharedSongIfCurrent(request: SelectedRadioRequest, videoId: String, track: Track) {
        mediaPlayerHandler.applySharedSongIfCurrent(
            request,
            QueueData.Data(
                listTracks = arrayListOf(track),
                firstPlayedTrack = track,
                playlistId = "RDAMVM$videoId",
                playlistName = getString(Res.string.shared),
                playlistType = PlaylistType.RADIO,
                continuation = null,
            ),
        )
    }

    fun loadMediaItemFromTrack(
        track: Track,
        type: String,
        index: Int? = null,
    ) {
        viewModelScope.launch {
            mediaPlayerHandler.clearMediaItems()
            songRepository.insertSong(track.toSongEntity()).lastOrNull()?.let {
                println("insertSong: $it")
                songRepository
                    .getSongById(track.videoId)
                    .collect { songEntity ->
                        if (songEntity != null) {
                            Logger.w("Check like", "loadMediaItemFromTrack ${songEntity.liked}")
                            _liked.value = songEntity.liked
                        }
                    }
            }
            track.durationSeconds?.let {
                songRepository.updateDurationSeconds(
                    it,
                    track.videoId,
                )
            }
            withContext(Dispatchers.Main) {
                mediaPlayerHandler.addMediaItem(track.toGenericMediaItem(), playWhenReady = type != RECOVER_TRACK_QUEUE)
            }

            when (type) {
                SONG_CLICK -> {
                    mediaPlayerHandler.getRelated(track.videoId)
                }

                VIDEO_CLICK -> {
                    mediaPlayerHandler.getRelated(track.videoId)
                }

                SHARE -> {
                    mediaPlayerHandler.getRelated(track.videoId)
                }

                PLAYLIST_CLICK -> {
                    if (index == null) {
//                                        fetchSourceFromQueue(downloaded = downloaded ?: 0)
                        loadPlaylistOrAlbum(index = 0)
                    } else {
//                                        fetchSourceFromQueue(index!!, downloaded = downloaded ?: 0)
                        loadPlaylistOrAlbum(index = index)
                    }
                }

                ALBUM_CLICK -> {
                    if (index == null) {
//                                        fetchSourceFromQueue(downloaded = downloaded ?: 0)
                        loadPlaylistOrAlbum(index = 0)
                    } else {
//                                        fetchSourceFromQueue(index!!, downloaded = downloaded ?: 0)
                        loadPlaylistOrAlbum(index = index)
                    }
                }
            }
        }
    }

    fun onUIEvent(uiEvent: UIEvent) =
        viewModelScope.launch {
            when (uiEvent) {
                UIEvent.Backward -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.Backward,
                    )
                }

                UIEvent.Forward -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Forward)
                }

                UIEvent.PlayPause -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.PlayPause,
                    )
                }

                UIEvent.Next -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Next)
                }

                UIEvent.Previous -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.Previous,
                    )
                }

                UIEvent.SkipToPrevious -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.SkipToPrevious,
                    )
                }

                UIEvent.Stop -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Stop)
                }

                is UIEvent.UpdateProgress -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.UpdateProgress(
                            uiEvent.newProgress,
                        ),
                    )
                }

                UIEvent.Repeat -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Repeat)
                }

                UIEvent.Shuffle -> {
                    cycleShuffleFromPlayer()
                }

                UIEvent.ToggleLike -> {
                    Logger.w(tag, "ToggleLike")
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.ToggleLike)
                }

                is UIEvent.UpdateVolume -> {
                    val newVolume = uiEvent.newVolume
                    // Apply to the player first: persisting to DataStore is a suspending disk write
                    // and must not sit between the user's gesture and the audible change.
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.UpdateVolume(newVolume))
                    dataStoreManager.setPlayerVolume(newVolume)
                }
            }
        }

    override fun onCleared() {
        EnhancedMediaBridge.onShuffleClick = null
        EnhancedMediaBridge.onRadioQueueCommitted = null
        Logger.w("Check onCleared", "onCleared")
        super.onCleared()
    }

    fun getLocation() {
        regionCode = runBlocking { dataStoreManager.location.first() }
        language = runBlocking { dataStoreManager.getString(SELECTED_LANGUAGE).first() }
    }

    private fun checkAllDownloadingLocalPlaylists() {
        viewModelScope.launch {
            localPlaylistRepository.getAllDownloadingLocalPlaylists().collectLatest { playlists ->
                playlists.forEach { playlist ->
                    localPlaylistRepository.updateDownloadState(playlist.id, 0, successMessage = getString(Res.string.updated)).lastOrNull()
                }
            }
        }
    }

    private fun checkAllDownloadingPlaylists() {
        viewModelScope.launch {
            playlistRepository.getAllDownloadingPlaylist().collectLatest { list ->
                list.forEach { data ->
                    when (data) {
                        is AlbumEntity -> {
                            albumRepository.updateAlbumDownloadState(data.browseId, 0)
                        }

                        is PlaylistEntity -> {
                            playlistRepository.updatePlaylistDownloadState(data.id, 0)
                        }

                        else -> {
                            // Skip
                        }
                    }
                }
            }
        }
    }

    private fun checkAllDownloadingSongs() {
        viewModelScope.launch {
            songRepository.getDownloadingSongs().collect { songs ->
                songs?.forEach { song ->
                    songRepository.updateDownloadState(
                        song.videoId,
                        DownloadState.STATE_NOT_DOWNLOADED,
                    )
                }
            }
            songRepository.getPreparingSongs().collect { songs ->
                songs.forEach { song ->
                    songRepository.updateDownloadState(
                        song.videoId,
                        DownloadState.STATE_NOT_DOWNLOADED,
                    )
                }
            }
        }
    }

    private var smartDownloadsJob: Job? = null

    /**
     * Smart downloads, asked for by MainActivity.onStart: every time the app comes onto the screen,
     * the only moment Android lets it start the download service. Not from init: the Glance widgets
     * create this ViewModel with the app in the background. Opening the app many times a day stays
     * cheap: three settings are read, the pass itself runs at most once a day (the run is stamped
     * before it starts), and never twice at once.
     */
    fun runSmartDownloadsIfDue() {
        if (getPlatform() != Platform.Android) return
        if (smartDownloadsJob?.isActive == true) return
        smartDownloadsJob =
            viewModelScope.launch {
                if (dataStoreManager.smartDownloadsEnabled.first() != TRUE) return@launch
                if (dataStoreManager.localTrackingEnabled.first() != TRUE) return@launch
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val sinceLastRun = nowMillis - dataStoreManager.smartDownloadsLastRun.first()
                // A last run stamped in the future (the clock was moved back) does not block the pass.
                if (sinceLastRun in 0 until 1.days.inWholeMilliseconds) return@launch
                if (!isOnUnmeteredNetwork()) return@launch
                // Stamped first: a pass that fails is not retried at every launch, and a call arriving
                // while this one runs finds the day already done.
                dataStoreManager.setSmartDownloadsLastRun(nowMillis)
                songRepository.runSmartDownloads(dataStoreManager.smartDownloadsCount.first())
            }
    }

    private fun getFormat(mediaId: String?) {
        if (mediaId != _format.value?.videoId && !mediaId.isNullOrEmpty()) {
            _format.value = null
            _extractSource.value = streamRepository.getExtractSource(mediaId)
            getFormatFlowJob?.cancel()
            getFormatFlowJob =
                viewModelScope.launch {
                    streamRepository.getFormatFlow(mediaId).cancellable().collectLatest { f ->
                        Logger.d(tag, "Get format for $mediaId: itag ${f?.itag}, expires ${f?.expiredTime}")
                        if (f != null) {
                            _format.emit(f)
                        } else {
                            _format.emit(null)
                        }
                        // Re-read on every emission: the first one usually lands before the
                        // extractor has finished, so the source is only known on a later pass.
                        _extractSource.value = streamRepository.getExtractSource(mediaId)
                    }
                }
        }
    }

    private var songInfoJob: Job? = null

    fun getSongInfo(mediaId: String?) {
        songInfoJob?.cancel()
        songInfoJob =
            viewModelScope.launch {
                if (mediaId != null) {
                    songRepository.getSongInfo(mediaId).collect { song ->
                        _nowPlayingScreenData.update {
                            it.copy(
                                songInfoData = song,
                            )
                        }
                    }
                }
            }
    }

    private var _updateResponse = MutableStateFlow<UpdateData?>(null)
    val updateResponse: StateFlow<UpdateData?> = _updateResponse
    var forkUpdateDownloadUrl: String? = null
        private set

    /** A safe end-to-end network test for the separate Update Lab package. */
    fun inspectEnhancedReleaseInLab() {
        if (BuildKonfig.enhancedBuildChannel != "Update Lab") return
        _enhancedReleaseDiagnostic.value = "Checking our GitHub release..."
        viewModelScope.launch {
            val release = EnhancedForkUpdateClient.check()
            _enhancedReleaseDiagnostic.value = if (release == null) {
                "Release unavailable or invalid. No APK offered."
            } else {
                "Enhanced Stable: Android build ${release.buildCode}. No APK offered to this Lab."
            }
        }
    }

    fun checkForUpdate() {
        // Raised before the coroutine starts, so Home's launch banner, which reads it right after
        // startup, can never miss a check that is already under way but not yet marked.
        _isCheckingUpdate.value = true
        viewModelScope.launch {
            val updateChannel = dataStoreManager.updateChannel.first()
            dataStoreManager.putString(
                "CheckForUpdateAt",
                System.currentTimeMillis().toString(),
            )
            // Fork packages never check upstream or the other fork channel.
            if (BuildKonfig.enhancedBuildChannel.isNotBlank()) {
                _updateResponse.value = null
                showedUpdateDialog = false
                forkUpdateDownloadUrl = null
                if (getPlatform() == Platform.Android) {
                    val revision = BuildKonfig.enhancedLabRevision.toLongOrNull() ?: 0L
                    val forkRelease = when {
                        isEnhancedStablePackage(BuildKonfig.enhancedBuildChannel, appIdentity.applicationId) ->
                            EnhancedForkUpdateClient.check()?.takeIf { it.buildCode > BuildKonfig.versionCode }
                        isSharedEnhancedLab(BuildKonfig.enhancedBuildChannel, appIdentity.applicationId, revision) ->
                            EnhancedForkUpdateClient.checkLab(BuildKonfig.versionCode, revision)
                        else -> null
                    }
                    if (forkRelease != null) {
                        forkUpdateDownloadUrl = forkRelease.downloadUrl
                        _updateResponse.value = UpdateData(
                            tagName = if (forkRelease.labRevision > 0) "Lab build ${forkRelease.buildCode} · r${forkRelease.labRevision}" else "Enhanced build ${forkRelease.buildCode}",
                            releaseTime = forkRelease.releaseTime,
                            body = enhancedUserNotes(forkRelease.notes),
                        )
                        showedUpdateDialog = true
                    }
                }
                return@launch
            }

            if (updateChannel == DataStoreManager.GITHUB) {
                updateRepository.checkForGithubReleaseUpdate().collectLatest { response ->
                    val data = response.data
                    when (response) {
                        is Resource.Success if (data != null) -> {
                            _updateResponse.value = data
                            showedUpdateDialog = true
                        }

                        else -> {
                            log("Check for update error: ${response.message}", LogLevel.WARN)
                        }
                    }
                    _isCheckingUpdate.value = false
                }
            } else if (updateChannel == DataStoreManager.FDROID) {
                updateRepository.checkForFdroidUpdate().collectLatest { response ->
                    val data = response.data
                    when (response) {
                        is Resource.Success if (data != null) -> {
                            _updateResponse.value = data
                            showedUpdateDialog = true
                        }

                        else -> {
                            log("Check for update error: ${response.message}", LogLevel.WARN)
                        }
                    }
                    _isCheckingUpdate.value = false
                }
            }
        }.invokeOnCompletion {
            // Also for a channel neither branch handles, and for a check that throws: the launch
            // banner waits for this flag, so it must never stay raised.
            _isCheckingUpdate.value = false
        }
    }

    /**
     * [signingCerts]: SHA-256 hex of each certificate this APK is signed with. A failed fetch leaves
     * the app usable — it plays offline, and an unknown answer must not lock out our own users.
     */
    fun checkOfficialBuild(
        packageName: String,
        signingCerts: List<String>,
    ) {
        if (packageName !in Config.OFFICIAL_PACKAGE_NAMES) {
            _isOfficialBuild.value = false
            return
        }
        viewModelScope.launch {
            updateRepository.getFdroidSigningKeys().collect { response ->
                val keys = response.data
                // No certificate read at all is an unknown answer, and unknown never blocks.
                if (response is Resource.Success && keys != null && signingCerts.isNotEmpty() && keys.none { it in signingCerts }) {
                    _isOfficialBuild.value = false
                }
            }
        }
    }

    fun stopPlayer() {
        _nowPlayingScreenData.value = NowPlayingScreenData.initial()
        _nowPlayingState.value = null
        mediaPlayerHandler.resetSongAndQueue()
        onUIEvent(UIEvent.Stop)
    }

    fun createLocalPlaylist(title: String) {
        viewModelScope.launch {
            localPlaylistRepository
                .insertLocalPlaylist(
                    LocalPlaylistEntity(title = title),
                    getString(Res.string.added_local_playlist),
                ).lastOrNull()
            makeToast(getString(Res.string.added_local_playlist))
        }
    }

    private fun loadPlaylistOrAlbum(index: Int? = null) {
        mediaPlayerHandler.loadPlaylistOrAlbum(index)
    }

    private fun updateLyrics(
        videoId: String,
        duration: Int, // 0 if translated lyrics
        inputLyrics: Lyrics?,
        isTranslatedLyrics: Boolean,
        lyricsProvider: LyricsProvider = LyricsProvider.SIMPMUSIC,
    ) {
        if (inputLyrics == null) {
            _nowPlayingScreenData.update {
                it.copy(
                    lyricsData = null,
                )
            }
            return
        }

        val lyrics =
            inputLyrics.copy(
                lines =
                    inputLyrics.lines?.map { line ->
                        line.copy(
                            words = decodeHtmlEntities(line.words),
                        )
                    },
            )

        if (isTranslatedLyrics && lyricsProvider != LyricsProvider.AI) {
            // Skip sync validation for AI translations — timestamps are copied programmatically
            val originalLyrics = _nowPlayingScreenData.value.lyricsData?.lyrics
            val originalLines = originalLyrics?.lines
            val lyricsLines = lyrics.lines
            if (originalLyrics != null && originalLines != null && lyricsLines != null) {
                var timeSyncErrorCount = 0
                val totalLines = originalLines.size

                if (originalLines.size == lyricsLines.size) {
                    // Line counts match: compare by index (1:1 mapping)
                    originalLines.forEachIndexed { index, originalLine ->
                        val originalTime = originalLine.startTimeMs.toLongOrNull() ?: 0L
                        val translatedLine = lyricsLines[index]
                        val translatedTime = translatedLine.startTimeMs.toLongOrNull() ?: 0L
                        val timeDiff = abs(originalTime - translatedTime)

                        if (timeDiff > 1000L) {
                            timeSyncErrorCount++
                        }
                    }
                } else {
                    // Line count mismatch: use timestamp-based matching with used-line tracking
                    val usedIndices = mutableSetOf<Int>()
                    originalLines.forEach { originalLine ->
                        val originalTime = originalLine.startTimeMs.toLongOrNull() ?: 0L
                        var bestIndex = -1
                        var bestDiff = Long.MAX_VALUE
                        lyricsLines.forEachIndexed { index, line ->
                            if (index !in usedIndices) {
                                val diff = abs((line.startTimeMs.toLongOrNull() ?: 0L) - originalTime)
                                if (diff < bestDiff) {
                                    bestDiff = diff
                                    bestIndex = index
                                }
                            }
                        }
                        if (bestIndex >= 0) {
                            usedIndices.add(bestIndex)
                            if (bestDiff > 1000L) {
                                timeSyncErrorCount++
                            }
                        } else {
                            timeSyncErrorCount++
                        }
                    }
                }

                // Use percentage-based threshold: reject if >25% of lines are out of sync
                val syncErrorRatio = if (totalLines > 0) timeSyncErrorCount.toFloat() / totalLines else 0f
                if (syncErrorRatio > 0.25f || (totalLines > 0 && timeSyncErrorCount > totalLines / 2)) {
                    Logger.w(
                        tag,
                        "Translated lyrics out of sync: $timeSyncErrorCount/$totalLines lines with time diff > 1s (${(syncErrorRatio * 100).toInt()}%)",
                    )

                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                it.lyricsData?.copy(
                                    translatedLyrics = null,
                                ),
                        )
                    }

                    viewModelScope.launch {
                        lyricsCanvasRepository.removeTranslatedLyrics(
                            videoId,
                            dataStoreManager.translationLanguage.first(),
                        )
                        log("Removed out-of-sync translated lyrics for $videoId")
                        val simpMusicLyricsId = lyrics.simpMusicLyrics?.id
                        if (lyricsProvider == LyricsProvider.SIMPMUSIC && !simpMusicLyricsId.isNullOrEmpty()) {
                            viewModelScope.launch {
                                lyricsCanvasRepository
                                    .voteSimpMusicTranslatedLyrics(
                                        translatedLyricsId = simpMusicLyricsId,
                                        false,
                                    ).collectLatest {
                                        when (it) {
                                            is Resource.Error -> {
                                                Logger.w(tag, "Vote SimpMusic Translated Lyrics Error ${it.message}")
                                            }

                                            is Resource.Success -> {
                                                Logger.d(tag, "Vote SimpMusic Translated Lyrics Success")
                                            }
                                        }
                                    }
                            }
                        }
                        nowPlayingScreenData.value.lyricsData?.lyrics?.let {
                            getAITranslationLyrics(
                                videoId,
                                it,
                            )
                        }
                    }
                    return
                }
            }
        }

        val shouldSendLyricsToSimpMusic =
            runBlocking {
                dataStoreManager.helpBuildLyricsDatabase.first() == TRUE
            } &&
                lyricsProvider != LyricsProvider.SIMPMUSIC
        if (_nowPlayingState.value?.songEntity?.videoId == videoId) {
            val track = _nowPlayingState.value?.track
            when (isTranslatedLyrics) {
                true -> {
                    if (lyricsProvider == LyricsProvider.SIMPMUSIC) {
                        _translatedVoteState.value =
                            VoteData(
                                id = lyrics.simpMusicLyrics?.id ?: "",
                                vote = lyrics.simpMusicLyrics?.vote ?: 0,
                                state = VoteState.Idle,
                            )
                    }
                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                it.lyricsData?.copy(
                                    translatedLyrics = lyrics to lyricsProvider,
                                ),
                        )
                    }
                    if (shouldSendLyricsToSimpMusic && track != null) {
                        viewModelScope.launch {
                            lyricsCanvasRepository
                                .insertSimpMusicTranslatedLyrics(
                                    dataStoreManager,
                                    track,
                                    lyrics,
                                    dataStoreManager.translationLanguage.first(),
                                ).collect {
                                    when (it) {
                                        is Resource.Error -> {
                                            log("Insert SimpMusic Translated Lyrics Error ${it.message}", LogLevel.WARN)
                                        }

                                        is Resource.Success -> {
                                            log("Insert SimpMusic Translated Lyrics Success")
                                        }
                                    }
                                }
                        }
                    }
                }

                false -> {
                    if (lyricsProvider == LyricsProvider.SIMPMUSIC) {
                        _lyricsVoteState.value =
                            VoteData(
                                id = lyrics.simpMusicLyrics?.id ?: "",
                                vote = lyrics.simpMusicLyrics?.vote ?: 0,
                                state = VoteState.Idle,
                            )
                    }
                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                NowPlayingScreenData.LyricsData(
                                    videoId = videoId,
                                    lyrics = lyrics,
                                    lyricsProvider = lyricsProvider,
                                ),
                        )
                    }
                    // Save lyrics to database
                    viewModelScope.launch {
                        lyricsCanvasRepository.insertLyrics(
                            LyricsEntity(
                                videoId = videoId,
                                error = false,
                                lines = lyrics.lines,
                                syncType = lyrics.syncType,
                            ),
                        )
                    }
                    if (shouldSendLyricsToSimpMusic && track != null) {
                        viewModelScope.launch {
                            lyricsCanvasRepository
                                .insertSimpMusicLyrics(
                                    dataStoreManager,
                                    track,
                                    duration,
                                    lyrics,
                                ).collect {
                                    when (it) {
                                        is Resource.Error -> {
                                            Logger.w(tag, "Insert SimpMusic Lyrics Error ${it.message}")
                                        }

                                        is Resource.Success -> {
                                            Logger.d(tag, "Insert SimpMusic Lyrics Success")
                                        }
                                    }
                                }
                        }
                    }
                }
            }
        }
    }

    private fun getLyricsFromFormat(
        isVideo: Boolean,
        song: SongEntity,
        duration: Int,
    ) {
        // A live broadcast has nothing to sync lyrics to — the "duration" mpv reports for it is only
        // its seek window — so no provider is asked. Every caller comes through here.
        if (LiveStreamRegistry.isLive(song.videoId)) return
        // A fetch in flight is not "no lyrics": switching the provider re-fetches the same song, and
        // Add lyrics offered meanwhile could be saved over the lyrics the new provider finds.
        _nowPlayingScreenData.update { it.copy(lyricsNotFound = false) }
        viewModelScope.launch {
            val videoId = song.videoId
            log("Get Lyrics From Format for $videoId", LogLevel.WARN)
            val artistName = song.artistName
            val artist =
                if (artistName?.firstOrNull() != null &&
                    artistName
                        .firstOrNull()
                        ?.contains("Various Artists") == false
                ) {
                    artistName.firstOrNull()
                } else {
                    mediaPlayerHandler.nowPlaying
                        .first()
                        ?.metadata
                        ?.artist
                        ?: ""
                }
            resetLyricsVoteState()
            val lyricsProvider = dataStoreManager.lyricsProvider.first()
            when (lyricsProvider) {
                DataStoreManager.SIMPMUSIC -> {
                    getSimpMusicLyrics(
                        videoId,
                        song,
                        (artist ?: ""),
                        duration,
                    )
                }

                DataStoreManager.LRCLIB -> {
                    getLrclibLyrics(
                        song,
                        (artist ?: ""),
                        duration,
                    )
                }

                DataStoreManager.YOUTUBE -> {
                    getYouTubeCaption(
                        videoId,
                        song,
                        (artist ?: ""),
                        duration,
                    )
                }

                DataStoreManager.BETTER_LYRICS -> {
                    getBetterLyrics(
                        song,
                        (artist ?: "").toString(),
                        duration,
                    )
                }
            }
        }
    }

    /** Lyrics the user deleted from this provider are passed over, as if the provider had none. */
    private suspend fun Lyrics.isDeleted(
        videoId: String,
        provider: LyricsProvider,
    ): Boolean = id?.let { lyricsCanvasRepository.isLyricsDeleted(videoId, provider.name, it) } == true

    private suspend fun getSimpMusicLyrics(
        videoId: String,
        song: SongEntity,
        artist: String?,
        duration: Int,
    ) {
        lyricsCanvasRepository.getSimpMusicLyrics(videoId).collectLatest {
            Logger.d(tag, "Get SimpMusic Lyrics for $videoId: ${it::class.simpleName}")
            val data = it.data
            if (it is Resource.Success && data != null && !data.isDeleted(videoId, LyricsProvider.SIMPMUSIC)) {
                Logger.d(tag, "Get SimpMusic Lyrics Success")
                updateLyrics(
                    videoId,
                    duration,
                    data,
                    false,
                    LyricsProvider.SIMPMUSIC,
                )
                insertLyrics(
                    data.toLyricsEntity(videoId),
                )
                getSimpMusicTranslatedLyrics(
                    videoId,
                    data,
                )
            } else if (dataStoreManager.spotifyLyrics.first() == TRUE) {
                getSpotifyLyrics(
                    song.toTrack().copy(durationSeconds = duration),
                    "${song.title} $artist",
                    duration,
                )
            } else {
                getLrclibLyrics(
                    song,
                    (artist ?: ""),
                    duration,
                )
            }
        }
    }

    private suspend fun getYouTubeCaption(
        videoId: String,
        song: SongEntity,
        artist: String?,
        duration: Int,
    ) {
        lyricsCanvasRepository
            .getYouTubeCaption(dataStoreManager.youtubeSubtitleLanguage.first(), videoId)
            .cancellable()
            .collect { response ->
                val data = response.data
                when (response) {
                    is Resource.Success if (data != null && !data.first.isDeleted(videoId, LyricsProvider.YOUTUBE)) -> {
                        val lyrics = data.first
                        val translatedLyrics = data.second
                        insertLyrics(lyrics.toLyricsEntity(videoId))
                        updateLyrics(
                            videoId,
                            duration,
                            lyrics,
                            false,
                            LyricsProvider.YOUTUBE,
                        )
                        if (translatedLyrics != null) {
                            updateLyrics(
                                videoId,
                                duration,
                                translatedLyrics,
                                true,
                                LyricsProvider.YOUTUBE,
                            )
                        } else {
                            getAITranslationLyrics(
                                videoId,
                                lyrics,
                            )
                        }
                    }

                    else -> {
                        getSimpMusicLyrics(
                            videoId,
                            song,
                            (artist ?: ""),
                            duration,
                        )
                    }
                }
            }
    }

    private fun getLrclibLyrics(
        song: SongEntity,
        artist: String,
        duration: Int,
    ) {
        viewModelScope.launch {
            lyricsCanvasRepository
                .getLrclibLyricsData(
                    artist,
                    song.title,
                    duration,
                ).collectLatest { res ->
                    val data = res.data
                    when (res) {
                        is Resource.Success if (data != null && !data.isDeleted(song.videoId, LyricsProvider.LRCLIB)) -> {
                            Logger.d(tag, "Get Lyrics Data Success")
                            updateLyrics(
                                song.videoId,
                                duration,
                                res.data,
                                false,
                                LyricsProvider.LRCLIB,
                            )
                            insertLyrics(
                                res.data?.toLyricsEntity(
                                    song.videoId,
                                ) ?: return@collectLatest,
                            )
                            getAITranslationLyrics(
                                song.videoId,
                                data,
                            )
                        }

                        else -> {
                            getSavedLyrics(
                                song.toTrack().copy(
                                    durationSeconds = duration,
                                ),
                            )
                        }
                    }
                }
        }
    }

    private fun getBetterLyrics(
        song: SongEntity,
        artist: String,
        duration: Int,
    ) {
        viewModelScope.launch {
            lyricsCanvasRepository
                .getBetterLyrics(
                    artist,
                    song.title,
                    duration,
                ).collectLatest { res ->
                    val data = res.data
                    when (res) {
                        is Resource.Success if (data != null && !data.isDeleted(song.videoId, LyricsProvider.BETTER_LYRICS)) -> {
                            Logger.d(tag, "Get BetterLyrics Success")
                            updateLyrics(
                                song.videoId,
                                duration,
                                data,
                                false,
                                LyricsProvider.BETTER_LYRICS,
                            )
                            insertLyrics(
                                data.toLyricsEntity(
                                    song.videoId,
                                ),
                            )
                            getAITranslationLyrics(
                                song.videoId,
                                data,
                            )
                        }

                        else -> {
                            log("Get BetterLyrics Error: ${res.message}", LogLevel.WARN)
                            getSimpMusicLyrics(
                                song.videoId,
                                song,
                                artist,
                                duration,
                            )
                        }
                    }
                }
        }
    }

    private suspend fun getSimpMusicTranslatedLyrics(
        videoId: String,
        lyrics: Lyrics,
    ) {
        val translationLanguage =
            dataStoreManager.translationLanguage.first()
        lyricsCanvasRepository.getSimpMusicTranslatedLyrics(videoId, translationLanguage).collectLatest { response ->
            val data = response.data
            when (response) {
                is Resource.Success if (data != null && !data.isDeleted(videoId, LyricsProvider.SIMPMUSIC)) -> {
                    // If SimpMusic translated lyrics are RICH_SYNCED (word-by-word),
                    // convert to LINE_SYNCED, downvote, and fallback to AI translation
                    if (data.syncType == "RICH_SYNCED") {
                        Logger.w(tag, "SimpMusic translated lyrics are RICH_SYNCED, downvoting and falling back to AI")
                        val simpMusicLyricsId = data.simpMusicLyrics?.id
                        if (!simpMusicLyricsId.isNullOrEmpty()) {
                            viewModelScope.launch {
                                lyricsCanvasRepository
                                    .voteSimpMusicTranslatedLyrics(simpMusicLyricsId, false)
                                    .collectLatest { voteResult ->
                                        when (voteResult) {
                                            is Resource.Error -> Logger.w(tag, "Downvote RICH_SYNCED translated lyrics error: ${voteResult.message}")
                                            is Resource.Success -> Logger.d(tag, "Downvote RICH_SYNCED translated lyrics success")
                                        }
                                    }
                            }
                        }
                        // Fallback to AI translation
                        getAITranslationLyrics(videoId, lyrics)
                    } else {
                        Logger.d(tag, "Get SimpMusic Translated Lyrics Success")
                        updateLyrics(
                            videoId,
                            0,
                            data,
                            true,
                            LyricsProvider.SIMPMUSIC,
                        )
                    }
                }

                else -> {
                    Logger.d(tag, "Get SimpMusic Translated Lyrics Error: ${response.message}")
                    getAITranslationLyrics(
                        videoId,
                        lyrics,
                    )
                }
            }
        }
    }

    private suspend fun getAITranslationLyrics(
        videoId: String,
        lyrics: Lyrics,
    ) {
        Logger.d(tag, "Get AI Translation Lyrics for $videoId")
        if (dataStoreManager.useAITranslation.first() == TRUE &&
            dataStoreManager.aiApiKey.first().isNotEmpty() &&
            dataStoreManager.enableTranslateLyric.first() == FALSE
        ) {
            val savedTranslatedLyrics =
                lyricsCanvasRepository
                    .getSavedTranslatedLyrics(
                        videoId,
                        dataStoreManager.translationLanguage.first(),
                    ).firstOrNull()
            if (savedTranslatedLyrics != null) {
                Logger.d(tag, "Get Saved Translated Lyrics")
                updateLyrics(
                    videoId,
                    0,
                    savedTranslatedLyrics.toLyrics(),
                    true,
                    LyricsProvider.AI,
                )
            } else {
                // Convert RICH_SYNCED to LINE_SYNCED before sending to AI
                // AI should only work with line-level or plain lyrics
                val lyricsForAi =
                    if (lyrics.syncType == "RICH_SYNCED") {
                        lyrics.toSyncedLyrics()
                    } else {
                        lyrics
                    }
                lyricsCanvasRepository
                    .getAITranslationLyrics(
                        lyricsForAi,
                        dataStoreManager.translationLanguage.first(),
                    ).cancellable()
                    .collectLatest {
                        val data = it.data
                        when (it) {
                            is Resource.Success if (data != null) -> {
                                Logger.d(tag, "Get AI Translate Lyrics Success")
                                // Lyrics deleted while the AI was translating them are gone from the cache; their
                                // translation is dropped, or it would be cached and shown under the next lyrics.
                                if (lyricsCanvasRepository.getSavedLyrics(videoId).first() == null) return@collectLatest
                                lyricsCanvasRepository.insertTranslatedLyrics(
                                    TranslatedLyricsEntity(
                                        videoId = videoId,
                                        language = dataStoreManager.translationLanguage.first(),
                                        error = false,
                                        lines = data.lines,
                                        syncType = data.syncType,
                                    ),
                                )
                                updateLyrics(
                                    videoId,
                                    0,
                                    data,
                                    true,
                                    LyricsProvider.AI,
                                )
                            }

                            else -> {
                                Logger.w(tag, "Get AI Translate Lyrics Error: ${it.message}")
                            }
                        }
                    }
            }
        }
    }

    private fun getSpotifyLyrics(
        track: Track,
        query: String,
        duration: Int? = null,
    ) {
        viewModelScope.launch {
            Logger.d("Check SpotifyLyrics", "SpotifyLyrics $query")
            lyricsCanvasRepository
                .getSpotifyLyrics(dataStoreManager, query, duration, track.title, track.artists?.map { it.name }.orEmpty())
                .cancellable()
                .collect { response ->
                Logger.d("Check SpotifyLyrics", response.toString())
                val data = response.data
                when (response) {
                    is Resource.Success if (data != null && !data.isDeleted(track.videoId, LyricsProvider.SPOTIFY)) -> {
                        insertLyrics(
                            data.toLyricsEntity(
                                track.videoId,
                            ),
                        )
                        updateLyrics(
                            track.videoId,
                            duration ?: 0,
                            data,
                            false,
                            LyricsProvider.SPOTIFY,
                        )
                        getAITranslationLyrics(
                            track.videoId,
                            data,
                        )
                    }

                    else -> {
                        getLrclibLyrics(
                            track.toSongEntity(),
                            track.artists.toListName().firstOrNull() ?: "",
                            duration ?: 0,
                        )
                    }
                }
            }
        }
    }

    private fun setLyricsProvider() {
        viewModelScope.launch {
            val songEntity = nowPlayingState.value?.songEntity ?: return@launch
            val isVideo = nowPlayingState.value?.mediaItem?.isVideo() ?: false
            getLyricsFromFormat(isVideo, songEntity, timeline.value.total.toInt() / 1000)
        }
    }

    private var _recreateActivity: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val recreateActivity: StateFlow<Boolean> = _recreateActivity

    fun activityRecreate() {
        _recreateActivity.value = true
    }

    fun activityRecreateDone() {
        _recreateActivity.value = false
    }

    fun addListToQueue(listTrack: ArrayList<Track>) {
        viewModelScope.launch {
            // A radio, a mix or an Endless queue has no end to append to, so a single song (the swipe
            // on a song row) goes right after the current one instead.
            val endlessQueue = dataStoreManager.endlessQueue.first() == TRUE
            if (listTrack.size == 1 && mediaPlayerHandler.queueData.value.addToQueueBlock(endlessQueue) != null) {
                mediaPlayerHandler.playNext(listTrack.first())
                makeToast(getString(Res.string.play_next))
            } else {
                mediaPlayerHandler.loadMoreCatalog(listTrack)
                makeToast(getString(Res.string.added_to_queue))
            }
        }
    }

    fun addToYouTubeLiked() {
        // The notification heart, mini-player and full player all call the same
        // server-verified YouTube like action. No local favourite is modified.
        mediaPlayerHandler.toggleLike()
    }

    /**
     * Dislikes [videoId], the track the sheet was opened for. While the request is out the action
     * reads "Disliking…" and cannot be pressed again; a failure puts it back as it was.
     */
    fun addToYouTubeDisliked(videoId: String) {
        if (videoId.isEmpty() || _dislikingVideoId.value == videoId) return
        _dislikingVideoId.value = videoId
        viewModelScope.launch {
            try {
                songRepository.addToYouTubeDisliked(videoId).collect { response ->
                    if (response == 200) {
                        // The reply can arrive after the player moved on; it belongs to the
                        // track it was sent for, so it only shows if that track is still playing.
                        if (mediaPlayerHandler.nowPlaying.value?.mediaId == videoId) {
                            _likeStatus.value = YouTubeLikeStatus.DISLIKE
                        }
                        makeToast(getString(Res.string.disliked))
                    } else {
                        makeToast(getString(Res.string.error))
                    }
                }
            } finally {
                _dislikingVideoId.compareAndSet(videoId, null)
            }
        }
    }

    fun getEnableLiquidGlass() = dataStoreManager.enableLiquidGlass

    /** "Scroll long text": on unless the user turned it off, so a fresh install keeps scrolling. */
    fun getTitleMarquee(): Flow<Boolean> = dataStoreManager.getString(TITLE_MARQUEE_KEY).map { it != DataStoreManager.FALSE }

    fun getLocalTrackingEnabled() = dataStoreManager.localTrackingEnabled

    // Drives the Mix for you tab: YouTube hands an anonymous session no mixes at all.
    fun getYouTubeLoggedIn() = dataStoreManager.loggedIn

    fun getThemeMode() = dataStoreManager.themeMode

    fun getThemeColorSource() = dataStoreManager.themeColorSource

    fun getCustomThemeColor() = dataStoreManager.customThemeColor

    fun getNowPlayingStyle() = dataStoreManager.nowPlayingStyle

    fun getLyricsStyle() = dataStoreManager.lyricsStyle

    // One shared observer for every lyric layout. The original setting remains the default.
    val bluetoothLyricsOffsets: StateFlow<Map<String, Int>> = dataStoreManager
        .getString(LYRICS_OUTPUT_OFFSETS_KEY)
        .distinctUntilChanged()
        .map(LyricsOutputOffsetProfiles::decode)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val bluetoothLyricsOffsetWriteMutex = Mutex()

    internal fun setBluetoothLyricsOffset(deviceKey: String, offsetMs: Int?) {
        viewModelScope.launch {
            try {
                bluetoothLyricsOffsetWriteMutex.withLock {
                    // Read after taking the lock, not from an asynchronously updated UI snapshot.
                    val previous = LyricsOutputOffsetProfiles.decode(dataStoreManager.getString(LYRICS_OUTPUT_OFFSETS_KEY).first())
                    val next = LyricsOutputOffsetProfiles.update(previous, deviceKey, offsetMs)
                    if (next != previous) {
                        dataStoreManager.putString(LYRICS_OUTPUT_OFFSETS_KEY, LyricsOutputOffsetProfiles.encode(next))
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w("LyricsOffset", "Could not save Bluetooth lyrics offset: ${e.message}")
            }
        }
    }

    fun getLyricsOffsetMs() = dataStoreManager.lyricsOffsetMs

    fun setLyricsOffsetMs(offsetMs: Int) {
        viewModelScope.launch {
            dataStoreManager.setLyricsOffsetMs(offsetMs)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            dataStoreManager.setThemeMode(mode)
        }
    }

    fun setThemeColorSource(source: String) {
        viewModelScope.launch {
            dataStoreManager.setThemeColorSource(source)
        }
    }

    fun setCustomThemeColor(argbHex: String) {
        viewModelScope.launch {
            dataStoreManager.setCustomThemeColor(argbHex)
        }
    }

    fun setNowPlayingStyle(style: String) {
        viewModelScope.launch {
            dataStoreManager.setNowPlayingStyle(style)
        }
    }

    fun setLyricsStyle(style: String) {
        viewModelScope.launch {
            dataStoreManager.setLyricsStyle(style)
        }
    }

    fun getRomanizationLanguages() = dataStoreManager.romanizationLanguages

    fun setRomanizationLanguages(languages: Set<RomanizationLanguage>) {
        viewModelScope.launch {
            // Sorted by name so the stored string is stable: an unsorted Set writes a different
            // value for the same selection depending on iteration order, which makes the DataStore
            // flow emit on a change that did not happen.
            dataStoreManager.setRomanizationLanguages(languages.map { it.name }.sorted().joinToString(","))
        }
    }

    private val _reloadDestination: MutableStateFlow<KClass<*>?> = MutableStateFlow(null)
    val reloadDestination: StateFlow<KClass<*>?> = _reloadDestination.asStateFlow()

    fun reloadDestination(destination: KClass<*>) {
        _reloadDestination.value = destination
    }

    fun reloadDestinationDone() {
        _reloadDestination.value = null
    }

    fun shouldCheckForUpdate(): Boolean = runBlocking { dataStoreManager.autoCheckForUpdates.first() == TRUE }

    private var _downloadFileProgress = MutableStateFlow<DownloadProgress>(DownloadProgress.INIT)
    val downloadFileProgress: StateFlow<DownloadProgress> get() = _downloadFileProgress

    fun downloadFile(bitmap: ImageBitmap) {
        val fileName =
            "${nowPlayingScreenData.value.nowPlayingTitle} - ${nowPlayingScreenData.value.artistName}"
                .replace(Regex("""[|\\?*<":>]"""), "")
                .replace(" ", "_")
        val path =
            "${getDownloadFolderPath()}/$fileName"
        viewModelScope.launch {
            nowPlayingState.value?.track?.let { track ->
                val bytesArray = bitmap.toByteArray()
                try {
                    val fileOutputStream = FileOutputStream("$path.jpg")
                    fileOutputStream.write(bytesArray)
                    fileOutputStream.close()
                    Logger.d(tag, "Thumbnail saved to $path.jpg")
                } catch (e: Exception) {
                    throw RuntimeException(e)
                }
                songRepository
                    .downloadToFile(
                        track = track,
                        videoId = track.videoId,
                        path = path,
                        isVideo = nowPlayingScreenData.value.isVideo && getVideo.value,
                    ).collectLatest {
                        _downloadFileProgress.value = it
                    }
            }
        }
    }

    fun downloadFileDone() {
        _downloadFileProgress.value = DownloadProgress.INIT
    }

    fun onDoneReview(isDismissOnly: Boolean = true) {
        viewModelScope.launch {
            if (!isDismissOnly) {
                dataStoreManager.doneOpenAppTime()
            } else {
                dataStoreManager.openApp()
            }
        }
    }

    fun onDoneRequestingShareLyrics(contributor: Pair<String, String>? = null) {
        viewModelScope.launch {
            dataStoreManager.setHelpBuildLyricsDatabase(true)
            dataStoreManager.setContributorLyricsDatabase(
                contributor,
            )
        }
    }

    fun setBitmap(bitmap: ImageBitmap?) {
        _nowPlayingScreenData.update {
            it.copy(bitmap = bitmap)
        }
    }

    // Vote state for translated lyrics
    private val _translatedVoteState = MutableStateFlow<VoteData?>(null)
    val translatedVoteState: StateFlow<VoteData?> = _translatedVoteState.asStateFlow()

    // Vote state for original lyrics
    private val _lyricsVoteState = MutableStateFlow<VoteData?>(null)
    val lyricsVoteState: StateFlow<VoteData?> = _lyricsVoteState.asStateFlow()

    /**
     * Vote for SimpMusic original lyrics (upvote or downvote)
     * @param upvote true for upvote, false for downvote
     */
    fun voteLyrics(upvote: Boolean) {
        val lyricsData = _nowPlayingScreenData.value.lyricsData
        val lyricsProvider = lyricsData?.lyricsProvider
        val simpMusicLyricsId = lyricsData?.lyrics?.simpMusicLyrics?.id ?: return

        if (lyricsProvider != LyricsProvider.SIMPMUSIC || simpMusicLyricsId.isEmpty()) {
            Logger.w(tag, "Cannot vote: not a SimpMusic lyrics or missing ID")
            return
        }

        viewModelScope.launch {
            _lyricsVoteState.update {
                it?.copy(
                    state = VoteState.Loading,
                )
            }
            lyricsCanvasRepository
                .voteSimpMusicLyrics(
                    lyricsId = simpMusicLyricsId,
                    upvote = upvote,
                ).collectLatest { result ->
                    when (result) {
                        is Resource.Error -> {
                            Logger.w(tag, "Vote SimpMusic Lyrics Error ${result.message}")
                            _lyricsVoteState.update {
                                it?.copy(
                                    state = VoteState.Error(result.message ?: "Unknown error"),
                                )
                            }
                        }

                        is Resource.Success -> {
                            Logger.d(tag, "Vote SimpMusic Lyrics Success")
                            _lyricsVoteState.update {
                                it?.copy(
                                    state = VoteState.Success(upvote),
                                    vote = it.vote + if (upvote) 1 else -1,
                                )
                            }
                            makeToast(getString(Res.string.vote_submitted))
                        }
                    }
                }
        }
    }

    private fun resetLyricsVoteState() {
        _lyricsVoteState.value = null
        _translatedVoteState.value = null
    }

    /**
     * Vote for SimpMusic translated lyrics (upvote or downvote)
     * @param upvote true for upvote, false for downvote
     */
    fun voteTranslatedLyrics(upvote: Boolean) {
        val translatedLyrics = _nowPlayingScreenData.value.lyricsData?.translatedLyrics
        val lyricsProvider = translatedLyrics?.second
        val simpMusicLyricsId = translatedLyrics?.first?.simpMusicLyrics?.id ?: return

        if (lyricsProvider != LyricsProvider.SIMPMUSIC || simpMusicLyricsId.isEmpty()) {
            Logger.w(tag, "Cannot vote: not a SimpMusic translated lyrics or missing ID")
            return
        }

        viewModelScope.launch {
            _translatedVoteState.update {
                it?.copy(
                    state = VoteState.Loading,
                )
            }
            lyricsCanvasRepository
                .voteSimpMusicTranslatedLyrics(
                    translatedLyricsId = simpMusicLyricsId,
                    upvote = upvote,
                ).collectLatest { result ->
                    when (result) {
                        is Resource.Error -> {
                            Logger.w(tag, "Vote SimpMusic Translated Lyrics Error ${result.message}")
                            _translatedVoteState.update {
                                it?.copy(
                                    state = VoteState.Error(result.message ?: "Unknown error"),
                                )
                            }
                        }

                        is Resource.Success -> {
                            Logger.d(tag, "Vote SimpMusic Translated Lyrics Success")
                            _translatedVoteState.update {
                                it?.copy(
                                    state = VoteState.Success(upvote),
                                    vote = it.vote + if (upvote) 1 else -1,
                                )
                            }
                            makeToast(getString(Res.string.vote_submitted))
                        }
                    }
                }
        }
    }

    fun shouldStopMusicService(): Boolean = runBlocking { dataStoreManager.killServiceOnExit.first() == TRUE }

    fun isUserLoggedIn(): Boolean = runBlocking { dataStoreManager.cookie.first().isNotEmpty() }

    // Flow-based variant of [isUserLoggedIn] so composables can collect login state once
    // instead of calling runBlocking inside composition (used by NowPlayingScreenContent).
    fun isUserLoggedInFlow(): Flow<Boolean> = dataStoreManager.cookie.map { it.isNotEmpty() }

    fun isCombineFavoriteAndYTLiked(): Boolean = runBlocking { dataStoreManager.combineLocalAndYouTubeLiked.first() == TRUE }
}

sealed class UIEvent {
    data object PlayPause : UIEvent()

    data object Backward : UIEvent()

    data object Forward : UIEvent()

    data object Next : UIEvent()

    data object Previous : UIEvent()

    /**
     * Always advances to the previous track — bypasses the 3-second
     * "seek to start of current track" rule used by [Previous]. Used by the
     * NowPlaying artwork pager swipe.
     */
    data object SkipToPrevious : UIEvent()

    data object Stop : UIEvent()

    data object Shuffle : UIEvent()

    data object Repeat : UIEvent()

    data class UpdateProgress(
        val newProgress: Float,
    ) : UIEvent()

    data class UpdateVolume(
        val newVolume: Float,
    ) : UIEvent()

    data object ToggleLike : UIEvent()
}

enum class LyricsProvider {
    SIMPMUSIC,
    YOUTUBE,
    SPOTIFY,
    LRCLIB,
    BETTER_LYRICS,
    AI,
    OFFLINE,
}

data class NowPlayingScreenData(
    val playlistName: String,
    /** The queue plays from a radio or mix id, so the top bar says Radio/Mix instead of Now Playing. */
    val isRadioQueue: Boolean = false,
    val nowPlayingTitle: String,
    val artistName: String,
    val isVideo: Boolean,
    val isExplicit: Boolean = false,
    val thumbnailURL: String?,
    val canvasData: CanvasData? = null,
    val lyricsData: LyricsData? = null,
    /** Every provider and the offline cache came back empty for this song; offers Add lyrics. */
    val lyricsNotFound: Boolean = false,
    val songInfoData: SongInfoEntity? = null,
    val bitmap: ImageBitmap? = null,
) {
    data class CanvasData(
        val isVideo: Boolean,
        val url: String,
        // A still of the clip at the clip's own size — Apple Music's animated artwork sends one.
        // The Apple Music player shows it under the clip while that loads, and reads the clip's
        // proportions off it, so the frame is the right shape before the first video frame arrives.
        val thumbUrl: String? = null,
    )

    data class LyricsData(
        /** The song these lyrics belong to. */
        val videoId: String,
        val lyrics: Lyrics,
        val translatedLyrics: Pair<Lyrics, LyricsProvider>? = null,
        val lyricsProvider: LyricsProvider,
    )

    companion object {
        fun initial(): NowPlayingScreenData =
            NowPlayingScreenData(
                nowPlayingTitle = "",
                artistName = "",
                isVideo = false,
                thumbnailURL = null,
                canvasData = null,
                lyricsData = null,
                songInfoData = null,
                playlistName = "",
            )
    }
}

data class VoteData(
    val id: String,
    val vote: Int,
    val state: VoteState,
)

sealed class VoteState {
    data object Idle : VoteState()

    data object Loading : VoteState()

    data class Success(
        val upvote: Boolean,
    ) : VoteState()

    data class Error(
        val message: String,
    ) : VoteState()
}

/**
 * Whether a stored canvas url points at something a player should open rather than an image.
 *
 * The column holds whatever the active source wrote: a Spotify canvas is an `.mp4`, while AM
 * animated artwork is an HLS `.m3u8` master playlist. Testing only for `.mp4` — as this did before
 * AM existed — sends every AM artwork down the still-image branch, and because the branch that
 * reads this is the one that restores a *cached* url, the failure only appears from the second play
 * of a track onwards.
 */
private fun String.isCanvasVideoUrl(): Boolean = contains(".mp4") || contains(".m3u8")
