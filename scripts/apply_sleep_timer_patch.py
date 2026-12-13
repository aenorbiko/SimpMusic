"""Install the Android finish-song option into the temporary pinned Core checkout."""
from pathlib import Path


def apply_sleep_timer_patch(root, edit):
    patches = Path(__file__).parent / "core-patches"
    domain = "domain/src/commonMain/kotlin/com/maxrave/domain/mediaservice/"
    media = "media/media3/src/main/java/com/maxrave/media3/"
    handler = "data/src/androidMain/kotlin/com/maxrave/data/mediaservice/MediaServiceHandlerImpl.kt"
    adapter = media + "exoplayer/CrossfadeExoPlayerAdapter.kt"
    cast = media + "cast/CastHandoffManager.kt"
    timer_import = "import com.maxrave.domain.mediaservice.player.FinishSongTimer\n"
    (root / domain / "player/FinishSongTimer.kt").write_text((patches / "FinishSongTimer.kt").read_text())
    for path in (handler, adapter):
        anchor = "import com.maxrave.domain.mediaservice.player.MediaPlayerInterface"
        edit(path, anchor, timer_import + anchor)
    edit(domain + "handler/MediaPlayerHandler.kt", "    fun sleepStart(minutes: Int)", """    fun sleepStart(minutes: Int)

    fun sleepStart(minutes: Int, finishCurrentSong: Boolean) = sleepStart(minutes)""")
    edit(domain + "player/MediaPlayerInterface.kt", "    // Playback control", """    var finishSongTimer: FinishSongTimer?
        get() = null
        set(value) {}

    fun onFinishSongDeadline() {}

    // Playback control""")
    edit(handler, """    override fun sleepStart(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob =
            coroutineScope.launch(Dispatchers.Main) {
                var stoppedPlayback = false""",
         (patches / "FinishSongHandler.kt.fragment").read_text() + "\n" + """    override fun sleepStart(minutes: Int) = sleepStart(minutes, false)

    override fun sleepStart(minutes: Int, finishCurrentSong: Boolean) {
        sleepTimerJob?.cancel()
        player.finishSongTimer = null
        sleepTimerJob =
            coroutineScope.launch(Dispatchers.Main) {
                if (finishCurrentSong && minutes in 1 until Int.MAX_VALUE) {
                    runFinishSongTimer(minutes)
                    return@launch
                }
                var stoppedPlayback = false""")
    edit(handler, "    override fun sleepStop() {", """    override fun sleepStop() {
        player.finishSongTimer = null""")
    edit(handler, "            sleepTimerJob = null", """            sleepTimerJob = null
            player.finishSongTimer = null""")
    edit(handler, "                _simpleMediaState.value = SimpleMediaState.Ended", """                if (player.finishSongTimer?.isDue == true) completeFinishSongTimer()
                _simpleMediaState.value = SimpleMediaState.Ended""")
    # A SponsorBlock outro can overshoot the duration and call Next without an end event.
    edit(handler, "                                        if (current in firstPart..secondPart) {", """                                        if (current in firstPart..secondPart) {
                                            val skipTo = (secondPart * player.duration).toLong() / 100 + SPONSOR_BLOCK_SKIP_MARGIN_MS
                                            if (skipTo >= player.duration && player.finishSongTimer?.isDue == true) continue""")
    edit(handler, """                                            skipSegment(
                                                (secondPart * player.duration).toLong() / 100 + SPONSOR_BLOCK_SKIP_MARGIN_MS,
                                            )""", "                                            skipSegment(skipTo)")
    edit(handler, """                                showToast(ToastType.ExplicitContent)
                                if (player.hasNextMediaItem()) {""", """                                showToast(ToastType.ExplicitContent)
                                if (player.finishSongTimer?.isDue == true) {
                                    player.pause()
                                    completeFinishSongTimer()
                                } else if (player.hasNextMediaItem()) {""")

    edit(adapter, "    override var crossfadeSuppressed: Boolean = false", """    override var crossfadeSuppressed: Boolean = false

    override var finishSongTimer: FinishSongTimer? = null
        set(value) {
            val restoreRepeat = field?.isDue == true && value == null && internalRepeatMode == PlayerConstants.REPEAT_MODE_ONE
            field = value
            if (restoreRepeat) castRemotePlayer?.repeatMode = Player.REPEAT_MODE_ONE
        }

    override fun onFinishSongDeadline() {
        // The Cast receiver advances independently through its small preloaded window.
        val remote = castRemotePlayer ?: return
        remote.repeatMode = Player.REPEAT_MODE_OFF
        val from = remote.currentMediaItemIndex + 1
        if (from in 1 until remote.mediaItemCount) remote.removeMediaItems(from, remote.mediaItemCount)
    }""")
    edit(adapter, '                            Logger.d(TAG, "End of stream reached")', '''                            Logger.d(TAG, "End of stream reached")
                            // Decide before PREPARING, Repeat One, or any automatic queue advance.
                            if (!isCastActive && finishSongTimer?.isDue == true) {
                                if (player !== currentPlayer && player !== secondaryPlayer) return
                                if (isCrossfading && player === secondaryPlayer) commitIncomingAsCurrentInternal()
                                forwardingPlayer.suppressPlaybackEnded = false
                                internalPlayWhenReady = false
                                player.pause()
                                transitionToState(InternalState.ENDED)
                                notifyEqualizerIntent(false)
                                return
                            }''')
    edit(adapter, "                                    if (reached) {", """                                    if (reached && finishSongTimer?.blocksOverlap(timeRemaining) != true) {""")
    edit(adapter, "        if (internalShuffleModeEnabled) pinnedNextItems.add(playlist[nextIndex])", """        val pendingTimer = finishSongTimer
        if (internalShuffleModeEnabled) pinnedNextItems.add(playlist[nextIndex])""")
    edit(adapter, """                setCrossfading(true)
                val nextMediaItem = playlist[nextIndex]""", """                // The overlap launch can be queued behind expiry or an end event on Main.
                if (pendingTimer != null && internalState == InternalState.ENDED) return@launch
                if (finishSongTimer?.isDue == true && internalState != InternalState.PREPARING) return@launch
                setCrossfading(true)
                val nextMediaItem = playlist[nextIndex]""")
    edit(cast, """                adapter.notifyRemotePlaybackState(playbackState)
                if (playbackState == Player.STATE_ENDED && adapter.hasNextMediaItem()) {""", """                val finish = adapter.finishSongTimer?.isDue == true
                adapter.notifyRemotePlaybackState(playbackState)
                if (!finish && playbackState == Player.STATE_ENDED && adapter.hasNextMediaItem()) {""")
    edit(cast, "                    remoteToPlaylist = resolved.map { it.first }", """                    val finish = adapter.finishSongTimer?.isDue == true
                    val items = if (finish) resolved.take(1) else resolved
                    remoteToPlaylist = items.map { it.first }""")
    edit(cast, "if (adapter.repeatMode == Player.REPEAT_MODE_ONE)", "if (!finish && adapter.repeatMode == Player.REPEAT_MODE_ONE)")
    edit(cast, "sessionPlayer.setMediaItems(resolved.map", "sessionPlayer.setMediaItems(items.map")
    edit(cast, "if (remoteIndex == remoteToPlaylist.lastIndex && !adapter.shuffleModeEnabled)", "if (adapter.finishSongTimer?.isDue != true && remoteIndex == remoteToPlaylist.lastIndex && !adapter.shuffleModeEnabled)")
    edit(cast, "                sessionPlayer.addMediaItem(item.toCastMediaItem(stream))", """                if (adapter.finishSongTimer?.isDue == true) return@launch
                sessionPlayer.addMediaItem(item.toCastMediaItem(stream))""")
    edit(cast, "if (resolveFailureCount <= MAX_RESOLVE_FAILURES && adapter.hasNextMediaItem())", "if (adapter.finishSongTimer?.isDue != true && resolveFailureCount <= MAX_RESOLVE_FAILURES && adapter.hasNextMediaItem())")
    edit(cast, "} else if (adapter.hasNextMediaItem()) {", "} else if (adapter.finishSongTimer?.isDue != true && adapter.hasNextMediaItem()) {")
    tests = root / "data/src/jvmTest/kotlin/com/maxrave/data/mediaservice"
    (tests / "FinishSongTimerTest.kt").write_text((patches / "FinishSongTimerTest.kt").read_text())
