package com.maxrave.simpmusic.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxrave.simpmusic.viewModel.LyricsOutputOffsetProfiles
import com.maxrave.simpmusic.viewModel.SharedViewModel
import org.koin.compose.koinInject

internal data class LyricsBluetoothOutput(val key: String, val name: String)
internal data class LyricsAudioRoute(val bluetooth: Boolean, val address: String?, val name: String)

// Do not use AudioDeviceInfo.id, which changes on reconnect. A product-name
// fallback is best effort only, when Android does not expose an address.
internal fun lyricsBluetoothOutput(route: LyricsAudioRoute): LyricsBluetoothOutput? {
    if (!route.bluetooth) return null
    val name = route.name.trim()
    val address = route.address?.trim()?.lowercase().orEmpty()
    val key = when {
        address.isNotEmpty() && address != "02:00:00:00:00:00" && address != "00:00:00:00:00:00" -> "bt:address:$address"
        name.isNotEmpty() -> "bt:name:$name"
        else -> return null
    }
    return LyricsBluetoothOutput(key, name.ifBlank { "Bluetooth audio" })
}

// For current Android use only the unambiguous media route, never a merely
// connected headset. A duplicated path is not a single output.
internal fun selectLyricsMediaOutput(routes: List<LyricsAudioRoute>): LyricsBluetoothOutput? =
    routes.distinct().singleOrNull()?.let(::lyricsBluetoothOutput)

// Legacy Android: a system-selected Bluetooth route must be confirmed before
// inspecting attached devices. With multiple outputs require a unique name match.
internal fun selectLegacyLyricsMediaOutput(
    routes: List<LyricsAudioRoute>,
    selectedBluetoothName: String?,
): LyricsBluetoothOutput? {
    if (selectedBluetoothName == null) return null
    val candidates = routes.filter { it.bluetooth }.distinct()
    val route = candidates.singleOrNull()
        ?: candidates.filter { it.name == selectedBluetoothName }.singleOrNull()
    return route?.let(::lyricsBluetoothOutput)
}

internal data class LyricsOutputOffsetProfile(
    val offsetMs: Int,
    val deviceName: String?,
    val hasOverride: Boolean,
    val updateOffset: (Int) -> Unit,
    val resetToDefault: () -> Unit,
)

@Composable
internal expect fun rememberLyricsBluetoothOutput(): LyricsBluetoothOutput?

@Composable
internal fun rememberLyricsOutputOffsetProfile(
    globalOffsetMs: Int,
    updateGlobalOffset: (Int) -> Unit,
    sharedViewModel: SharedViewModel = koinInject(),
): LyricsOutputOffsetProfile {
    val output = rememberLyricsBluetoothOutput()
    val profiles by sharedViewModel.bluetoothLyricsOffsets.collectAsStateWithLifecycle()
    val key = output?.key
    return LyricsOutputOffsetProfile(
        offsetMs = LyricsOutputOffsetProfiles.effective(globalOffsetMs, profiles, key),
        deviceName = output?.name,
        hasOverride = key != null && profiles.containsKey(key),
        updateOffset = { value ->
            if (key == null) updateGlobalOffset(value)
            else sharedViewModel.setBluetoothLyricsOffset(key, value)
        },
        resetToDefault = {
            if (key != null) sharedViewModel.setBluetoothLyricsOffset(key, null)
        },
    )
}
