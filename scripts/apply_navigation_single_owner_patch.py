"""Preserve Enhanced Repeat One cancellation on upstream single-owner navigation."""
def apply_navigation_single_owner_patch(edit):
    edit("media/media3/src/main/java/com/maxrave/media3/service/callback/SimpleMediaSessionCallback.kt",
         """        if (event != null) {
            scope.launch { mediaPlayerHandler.onPlayerEvent(event) }
            return SessionResult.RESULT_INFO_SKIPPED
        }""",
         """        if (event != null) {
            scope.launch {
                if (event == PlayerEvent.Next && session.player.repeatMode == ExoPlayer.REPEAT_MODE_ONE) {
                    session.player.repeatMode = ExoPlayer.REPEAT_MODE_OFF
                }
                mediaPlayerHandler.onPlayerEvent(event)
            }
            return SessionResult.RESULT_INFO_SKIPPED
        }""")
