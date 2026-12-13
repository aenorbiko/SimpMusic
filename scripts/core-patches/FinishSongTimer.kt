package com.maxrave.domain.mediaservice.player

import com.maxrave.domain.data.player.AudioOutput
import com.maxrave.domain.data.player.AudioOutputKind

/** One duration timer, owned by the service. No track ID or estimated end to invalidate on Next/seek. */
class FinishSongTimer(
    minutes: Int,
    outputs: List<AudioOutput>,
    private val elapsedMs: () -> Long,
) {
    private val deadline = elapsedMs() + minutes * 60_000L
    private var bluetooth = bluetoothIds(outputs)

    val remainingMs: Long get() = (deadline - elapsedMs()).coerceAtLeast(0L)
    val isDue: Boolean get() = remainingMs == 0L

    // Only the overlap needs a prediction. The stop itself always uses the actual end event.
    fun blocksOverlap(trackRemainingMs: Long): Boolean = remainingMs <= trackRemainingMs.coerceAtLeast(0L)

    fun addedBluetoothOutput(outputs: List<AudioOutput>): Boolean {
        val previous = bluetooth
        bluetooth = bluetoothIds(outputs)
        return bluetooth.any { it !in previous }
    }

    private fun bluetoothIds(outputs: List<AudioOutput>) =
        outputs.filter { it.kind == AudioOutputKind.BLUETOOTH }.map { it.id }.toSet()
}
