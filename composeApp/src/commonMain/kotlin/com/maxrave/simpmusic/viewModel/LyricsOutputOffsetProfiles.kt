package com.maxrave.simpmusic.viewModel

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// Stored in the existing settings DataStore: both manual and automatic backups
// already include this file. An older backup without the key uses the default.
internal const val LYRICS_OUTPUT_OFFSETS_KEY = "lyrics_output_offsets_v2"

internal object LyricsOutputOffsetProfiles {
    fun decode(raw: String?): Map<String, Int> =
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { Json.decodeFromString<Map<String, Int>>(raw) }.getOrDefault(emptyMap())

    fun encode(profiles: Map<String, Int>): String = Json.encodeToString(profiles)

    fun update(profiles: Map<String, Int>, key: String, offsetMs: Int?): Map<String, Int> =
        if (offsetMs == null) profiles - key else profiles + (key to offsetMs)

    fun effective(defaultMs: Int, profiles: Map<String, Int>, key: String?): Int =
        if (key == null) defaultMs else profiles[key] ?: defaultMs
}
