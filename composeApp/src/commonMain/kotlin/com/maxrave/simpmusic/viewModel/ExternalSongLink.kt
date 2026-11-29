package com.maxrave.simpmusic.viewModel

/** Recognize the song routes formerly handled by App's intent effect. */
internal fun externalSongVideoId(
    scheme: String?,
    host: String?,
    segments: List<String>,
    queryVideoId: String?,
): String? {
    val path = segments.firstOrNull()
    val id = when {
        scheme == "wordbyword" && host == "lastfm-auth" -> null
        scheme == "simpmusic" -> if (host == "watch") queryVideoId else null
        host == "simpmusic.org" -> if (segments.getOrNull(1) == "watch") queryVideoId else null
        path == "watch" -> queryVideoId
        path == "playlist" || path == "channel" || path == "c" -> null
        host == "youtu.be" -> path
        else -> null
    }
    return id?.takeIf { it.isNotBlank() }
}
