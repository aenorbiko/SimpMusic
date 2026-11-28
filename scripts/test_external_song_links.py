#!/usr/bin/env python3
"""Verify direct delivery and reuse of the existing guarded playback commit."""
from pathlib import Path
app = Path("composeApp/src/commonMain/kotlin/com/maxrave/simpmusic")
vm = (app / "viewModel/SharedViewModel.kt").read_text()
delivery = vm.split("fun setIntent(", 1)[1].split("fun completeLastfmLogin", 1)[0]
assert delivery.index("loadSharedMediaItem(videoId)") < delivery.index("_intent.value = intent")
assert "loadSharedMediaItem(" not in (app / "App.kt").read_text()
load = vm.split("fun loadSharedMediaItem(", 1)[1].split("fun loadMediaItemFromTrack(", 1)[0]
assert load.index("captureSharedSongRequest()") < load.index("viewModelScope.launch")
assert "sharedSongLoadJob?.cancel()" in load
assert load.count("isSelectedRadioRequestCurrent(request)") == 2
assert "applySharedSongIfCurrent(" in load
assert "finishSharedSongRequest(request)" in load
assert "setQueueData(" not in load and "loadMediaItemFromTrack(" not in load
for path in (
    "data/src/androidMain/kotlin/com/maxrave/data/mediaservice/MediaServiceHandlerImpl.kt",
    "data/src/jvmMain/kotlin/com/maxrave/data/mediaservice/JvmMediaPlayerHandlerImpl.kt",
):
    source = (Path("core") / path).read_text()
    restore = source.split("private suspend fun restoreSavedQueue(", 1)[1].split("override fun shouldReleaseOnTaskRemoved", 1)[0]
    assert restore.count("if (!playWhenReady && deferRestoreForSharedSong())") == 2
    assert restore.index("val savedPlaylistName") < restore.rindex("deferRestoreForSharedSong()") < restore.index("setQueueData(")
    apply = source.split("override suspend fun applySharedSongIfCurrent(", 1)[1].split("override fun toggleLike()", 1)[0]
    assert "restoreQueueMutex.withLock" in apply and "sharedSong = true" in apply
    assert "if (sharedSong) getRelated(track.videoId) else loadPlaylistOrAlbum(0)" in apply
print("PASS: shared links bypass conflated intent state and use the guarded playback commit.")
