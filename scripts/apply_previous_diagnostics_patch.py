#!/usr/bin/env python3
"""Temporary Lab-only trace. Log navigation without altering decisions or dispatch."""


def apply_previous_diagnostics_patch(edit):
    edit("media/media3/src/main/java/com/maxrave/media3/service/callback/SimpleMediaSessionCallback.kt",
         "    override fun onPlayerCommandRequest(\n",
         "    // Diagnostics only: observe raw headset/car media keys before Media3 handles them.\n    @Suppress(\"DEPRECATION\")\n    override fun onMediaButtonEvent(\n        session: MediaSession,\n        controllerInfo: MediaSession.ControllerInfo,\n        intent: android.content.Intent,\n    ): Boolean {\n        val key = intent.getParcelableExtra<android.view.KeyEvent>(android.content.Intent.EXTRA_KEY_EVENT)\n        if (key != null && (key.keyCode == android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS ||\n                key.keyCode == android.view.KeyEvent.KEYCODE_MEDIA_NEXT)\n        ) {\n            Logger.i(\"PreviousTrace\", \"mediaKey controller=${controllerInfo.packageName} code=${key.keyCode} action=${key.action} repeat=${key.repeatCount} eventTime=${key.eventTime} downTime=${key.downTime}\")\n        }\n        return super.onMediaButtonEvent(session, controllerInfo, intent)\n    }\n\n    override fun onPlayerCommandRequest(\n")
    edit("media/media3/src/main/java/com/maxrave/media3/service/callback/SimpleMediaSessionCallback.kt",
         "        Logger.w(TAG, \"Player Command $playerCommand\")\n        scope.launch {",
         "        Logger.w(TAG, \"Player Command $playerCommand\")\n        if (playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS ||\n            playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM ||\n            playerCommand == Player.COMMAND_SEEK_TO_NEXT ||\n            playerCommand == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM\n        ) {\n            val commandName = when (playerCommand) {\n                Player.COMMAND_SEEK_TO_PREVIOUS -> \"Previous\"\n                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> \"PreviousMediaItem\"\n                Player.COMMAND_SEEK_TO_NEXT -> \"Next\"\n                else -> \"NextMediaItem\"\n            }\n            val snapshot = runCatching {\n                val id = session.player.currentMediaItem?.mediaId.orEmpty()\n                \"id=$id posMs=${session.player.currentPosition} recommended=${id.removePrefix(\"Video\") in EnhancedMediaBridge.recommendedTrackIds.value}\"\n            }.getOrDefault(\"sessionState=unavailable\")\n            Logger.i(\"PreviousTrace\", \"session command=$commandName controller=${controller.packageName} $snapshot\")\n        }\n        scope.launch {")
    edit("media/media3/src/main/java/com/maxrave/media3/service/callback/SimpleMediaSessionCallback.kt",
         "                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Previous)\n",
         "                    Logger.i(\"PreviousTrace\", \"session manual dispatch Previous\")\n                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Previous)\n")
    edit("media/media3/src/main/java/com/maxrave/media3/service/callback/SimpleMediaSessionCallback.kt",
         "        return super.onPlayerCommandRequest(session, controller, playerCommand)",
         "        val result = super.onPlayerCommandRequest(session, controller, playerCommand)\n        if (playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS ||\n            playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM ||\n            playerCommand == Player.COMMAND_SEEK_TO_NEXT ||\n            playerCommand == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM\n        ) {\n            Logger.i(\"PreviousTrace\", \"session result command=$playerCommand result=$result\")\n        }\n        return result")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/DelegatingForwardingPlayer.kt",
         "    override fun seekToPrevious() {\n        val nav = playlistNavigationProvider",
         "    override fun seekToPrevious() {\n        Logger.i(\"PreviousTrace\", \"forwarding seekToPrevious\")\n        val nav = playlistNavigationProvider")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/DelegatingForwardingPlayer.kt",
         "    override fun seekToPreviousMediaItem() {\n        val nav = playlistNavigationProvider",
         "    override fun seekToPreviousMediaItem() {\n        Logger.i(\"PreviousTrace\", \"forwarding seekToPreviousMediaItem\")\n        val nav = playlistNavigationProvider")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/DelegatingForwardingPlayer.kt",
         "    override fun seekToNext() {\n        val nav = playlistNavigationProvider",
         "    override fun seekToNext() {\n        Logger.i(\"PreviousTrace\", \"forwarding seekToNext\")\n        val nav = playlistNavigationProvider")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/DelegatingForwardingPlayer.kt",
         "    override fun seekToNextMediaItem() {\n        val nav = playlistNavigationProvider",
         "    override fun seekToNextMediaItem() {\n        Logger.i(\"PreviousTrace\", \"forwarding seekToNextMediaItem\")\n        val nav = playlistNavigationProvider")
    edit("data/src/androidMain/kotlin/com/maxrave/data/mediaservice/MediaServiceHandlerImpl.kt",
         "            PlayerEvent.Previous -> {\n                startRadioRequestRevision.incrementAndGet()\n                resetCrossfade()",
         "            PlayerEvent.Previous -> {\n                startRadioRequestRevision.incrementAndGet()\n                Logger.i(\"PreviousTrace\", \"handler Previous id=${player.currentMediaItem?.mediaId} index=${player.currentMediaItemIndex} posMs=${player.currentPosition}\")\n                resetCrossfade()")
    edit("data/src/androidMain/kotlin/com/maxrave/data/mediaservice/MediaServiceHandlerImpl.kt",
         "            PlayerEvent.SkipToPrevious -> {\n                startRadioRequestRevision.incrementAndGet()\n                resetCrossfade()",
         "            PlayerEvent.SkipToPrevious -> {\n                startRadioRequestRevision.incrementAndGet()\n                Logger.i(\"PreviousTrace\", \"handler SkipToPrevious id=${player.currentMediaItem?.mediaId} index=${player.currentMediaItemIndex} posMs=${player.currentPosition}\")\n                resetCrossfade()")
    edit("data/src/androidMain/kotlin/com/maxrave/data/mediaservice/MediaServiceHandlerImpl.kt",
         "            PlayerEvent.Next -> {\n                startRadioRequestRevision.incrementAndGet()\n                resetCrossfade()",
         "            PlayerEvent.Next -> {\n                startRadioRequestRevision.incrementAndGet()\n                Logger.i(\"PreviousTrace\", \"handler Next id=${player.currentMediaItem?.mediaId} index=${player.currentMediaItemIndex} posMs=${player.currentPosition}\")\n                resetCrossfade()")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "import com.maxrave.domain.data.player.GenericMediaItem\n",
         "import com.maxrave.domain.data.player.GenericMediaItem\nimport com.maxrave.domain.data.player.EnhancedMediaBridge\n")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "    override fun seekToPrevious() {\n",
         "    private fun logPreviousTrace(event: String) {\n        val id = currentMediaItem?.mediaId.orEmpty()\n        val actualPosition = runCatching { currentPlayer?.currentPosition }.getOrNull()\n        Logger.i(\"PreviousTrace\", \"adapter $event id=$id index=$localCurrentMediaItemIndex cachedMs=$cachedPosition actualMs=$actualPosition crossfade=$isCrossfading recommended=${id.removePrefix(\"Video\") in EnhancedMediaBridge.recommendedTrackIds.value} mode=${EnhancedMediaBridge.shuffleMode.value}\")\n    }\n\n    override fun seekToPrevious() {\n")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "    override fun seekToPrevious() {\n        coroutineScope.launch {",
         "    override fun seekToPrevious() {\n        logPreviousTrace(\"seekToPrevious entry\")\n        coroutineScope.launch {\n            logPreviousTrace(\"seekToPrevious execute\")")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "    override fun seekToPreviousMediaItem() {\n        coroutineScope.launch {",
         "    override fun seekToPreviousMediaItem() {\n        logPreviousTrace(\"seekToPreviousMediaItem entry\")\n        coroutineScope.launch {\n            logPreviousTrace(\"seekToPreviousMediaItem execute\")")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "    override fun seekToNext() {\n        coroutineScope.launch {",
         "    override fun seekToNext() {\n        logPreviousTrace(\"seekToNext entry\")\n        coroutineScope.launch {\n            logPreviousTrace(\"seekToNext execute\")")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "            if (position > positionThresholdMs && !isCurrentTrackLive()) {\n                Logger.d(TAG, \"seekToPrevious:",
         "            if (position > positionThresholdMs && !isCurrentTrackLive()) {\n                logPreviousTrace(\"Previous decision=restart evaluatedMs=$position\")\n                Logger.d(TAG, \"seekToPrevious:")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "                val prevIndex = getPreviousMediaItemIndex()\n                seekTo(prevIndex, 0)",
         "                val prevIndex = getPreviousMediaItemIndex()\n                logPreviousTrace(\"Previous decision=previous evaluatedMs=$position targetIndex=$prevIndex\")\n                seekTo(prevIndex, 0)")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "                Logger.d(TAG, \"seekToPrevious: No previous item, seeking to start\")\n                seekTo(0)",
         "                Logger.d(TAG, \"seekToPrevious: No previous item, seeking to start\")\n                logPreviousTrace(\"Previous decision=restart-no-previous evaluatedMs=$position\")\n                seekTo(0)")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "                Logger.d(TAG, \"seekToPreviousMediaItem: jumping to previous index=$prevIndex\")\n                seekTo(prevIndex, 0)",
         "                Logger.d(TAG, \"seekToPreviousMediaItem: jumping to previous index=$prevIndex\")\n                logPreviousTrace(\"PreviousMediaItem decision=previous targetIndex=$prevIndex\")\n                seekTo(prevIndex, 0)")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "                Logger.d(TAG, \"seekToPreviousMediaItem: No previous item — no-op\")",
         "                Logger.d(TAG, \"seekToPreviousMediaItem: No previous item — no-op\")\n                logPreviousTrace(\"PreviousMediaItem decision=no-op\")")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "        // Reflected immediately so the progress bar does not snap back while the seek is queued.\n        cachedPosition = positionMs",
         "        // Reflected immediately so the progress bar does not snap back while the seek is queued.\n        if (positionMs == 0L) logPreviousTrace(\"seekTo zero before cache update\")\n        cachedPosition = positionMs")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "                try {\n                    player.seekTo(positionMs)\n                } catch (e: Exception) {",
         "                try {\n                    if (positionMs == 0L) logPreviousTrace(\"seekTo zero actual call\")\n                    player.seekTo(positionMs)\n                } catch (e: Exception) {")
    edit("media/media3/src/main/java/com/maxrave/media3/exoplayer/CrossfadeExoPlayerAdapter.kt",
         "            // Load the new track\n            localCurrentMediaItemIndex = mediaItemIndex",
         "            // Load the new track\n            if (positionMs == 0L) logPreviousTrace(\"indexedSeek targetIndex=$mediaItemIndex targetId=${playlist.getOrNull(mediaItemIndex)?.mediaId}\")\n            localCurrentMediaItemIndex = mediaItemIndex")
