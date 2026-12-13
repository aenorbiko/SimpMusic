"""Check the real patched call sites as well as the JVM timer policy tests."""
from pathlib import Path

def source(name):
    (path,) = Path("core").rglob(name + ".kt")
    return path.read_text()

adapter = source("CrossfadeExoPlayerAdapter")
end = adapter.split('Logger.d(TAG, "End of stream reached")', 1)[1].split('handleTrackEndInternal()', 1)[0]
assert end.index("finishSongTimer?.isDue") < end.index("internalRepeatMode")
assert end.index("internalPlayWhenReady = false") < end.index("transitionToState(InternalState.ENDED)") < end.index("return\n", end.index("notifyEqualizerIntent(false)"))
assert "if (reached && finishSongTimer?.blocksOverlap(timeRemaining) != true)" in adapter
manual = adapter.split("override fun seekToNext()", 2)[-1].split("override fun seekToPrevious()", 1)[0]
assert "seekTo(getNextMediaItemIndex(), 0)" in manual and "finishSongTimer" not in manual
handler = source("MediaServiceHandlerImpl")
assert "finishCurrentSong && minutes in 1 until Int.MAX_VALUE" in handler
assert "if (player.finishSongTimer?.isDue == true) completeFinishSongTimer()" in handler
assert "timer.addedBluetoothOutput(outputs)) sleepStop()" in handler
assert "skipTo >= player.duration && player.finishSongTimer?.isDue" in handler
timer = handler.split("private suspend fun runFinishSongTimer", 1)[1].split("private fun completeFinishSongTimer", 1)[0]
assert all(token not in timer for token in ("player.duration", "currentPosition", "player.isPlaying", "fadeOutForSleep"))
assert "if (minutes == Int.MAX_VALUE)" in handler and "fadeOutForSleep(sleepFadeDurationMs)" in handler
cast = source("CastHandoffManager")
assert "if (!finish && playbackState == Player.STATE_ENDED" in cast
assert "if (finish) resolved.take(1)" in cast
assert "TYPE_BLUETOOTH_SCO" not in source("AudioOutputRouter")
print("PASS: Finish song intercepts automatic transitions, keeps manual Next and legacy timer paths.")
