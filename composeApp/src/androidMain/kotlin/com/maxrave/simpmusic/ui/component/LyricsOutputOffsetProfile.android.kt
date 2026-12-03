package com.maxrave.simpmusic.ui.component

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private fun AudioDeviceInfo.toLyricsRoute(): LyricsAudioRoute =
    LyricsAudioRoute(
        bluetooth = when (type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_BLE_BROADCAST -> true
            else -> false
        },
        address = if (Build.VERSION.SDK_INT >= 28) address else null,
        name = productName?.toString().orEmpty(),
    )

// Shared by all lyric surfaces and Settings, with no scan, polling timer or
// new Nearby Devices permission. Release the platform callbacks when the
// last consumer leaves composition.
@Suppress("DEPRECATION")
private class LyricsOutputMonitor(context: Context) {
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val router = context.getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter
    private val handler = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    var output by mutableStateOf<LyricsBluetoothOutput?>(null)
        private set
    private var users = 0
    private var audioRegistered = false
    private var routeRegistered = false

    private fun readOutput(): LyricsBluetoothOutput? {
        val audio = manager ?: return null
        return try {
            val selected = router?.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_AUDIO)
            if (selected?.playbackType == MediaRouter.RouteInfo.PLAYBACK_TYPE_REMOTE) return null
            if (Build.VERSION.SDK_INT >= 33) {
                selectLyricsMediaOutput(audio.getAudioDevicesForAttributes(attributes).map { it.toLyricsRoute() })
            } else {
                val bluetoothName =
                    if (Build.VERSION.SDK_INT >= 24 &&
                        selected?.deviceType == MediaRouter.RouteInfo.DEVICE_TYPE_BLUETOOTH
                    ) selected.name.toString() else null
                selectLegacyLyricsMediaOutput(
                    audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.toLyricsRoute() },
                    bluetoothName,
                )
            }
        } catch (_: SecurityException) {
            null
        }
    }

    private val refreshTask = Runnable { if (users > 0) output = readOutput() }

    fun refresh() {
        // Coalesce callbacks in the same main-loop turn; allow the system to
        // finish publishing the new route. No periodic work is scheduled.
        handler.removeCallbacks(refreshTask)
        if (users > 0) handler.post(refreshTask)
    }

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) = refresh()
        override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) = refresh()
    }

    private val routeCallback = object : MediaRouter.SimpleCallback() {
        override fun onRouteSelected(router: MediaRouter, type: Int, info: MediaRouter.RouteInfo) = refresh()
        override fun onRouteUnselected(router: MediaRouter, type: Int, info: MediaRouter.RouteInfo) = refresh()
        override fun onRouteChanged(router: MediaRouter, info: MediaRouter.RouteInfo) = refresh()
    }

    fun acquire() {
        if (users++ != 0) return
        if (manager != null) {
            try {
                manager.registerAudioDeviceCallback(deviceCallback, handler)
                audioRegistered = true
            } catch (_: SecurityException) {
                // Fall back to the normal global offset if routing cannot be read.
            }
        }
        if (router != null) {
            try {
                router.addCallback(MediaRouter.ROUTE_TYPE_LIVE_AUDIO, routeCallback)
                routeRegistered = true
            } catch (_: SecurityException) {
                // Connection callbacks and a foreground refresh remain available.
            }
        }
        output = readOutput()
        refresh()
    }

    fun release() {
        if (--users != 0) return
        handler.removeCallbacks(refreshTask)
        if (audioRegistered) manager?.unregisterAudioDeviceCallback(deviceCallback)
        if (routeRegistered) router?.removeCallback(routeCallback)
        audioRegistered = false
        routeRegistered = false
        output = null
    }
}

// Compose and MediaRouter are main-thread owned. Only the application context
// is retained; activity recreation cannot create a second platform observer.
private var sharedMonitor: LyricsOutputMonitor? = null

@Composable
internal actual fun rememberLyricsBluetoothOutput(): LyricsBluetoothOutput? {
    val context = LocalContext.current.applicationContext
    val monitor = remember(context) {
        sharedMonitor ?: LyricsOutputMonitor(context).also { sharedMonitor = it }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(monitor, lifecycle) {
        monitor.acquire()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) monitor.refresh()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            monitor.release()
        }
    }
    return monitor.output
}
