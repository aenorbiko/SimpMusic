package com.maxrave.data.mediaservice

import com.maxrave.domain.data.player.AudioOutput
import com.maxrave.domain.data.player.AudioOutputKind
import com.maxrave.domain.mediaservice.player.FinishSongTimer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FinishSongTimerTest {
    private var now = 10_000L
    private val headset = AudioOutput("1", "B8", AudioOutputKind.BLUETOOTH, true)
    private val car = AudioOutput("2", "Car", AudioOutputKind.BLUETOOTH, false)
    private val speaker = AudioOutput("3", "Phone", AudioOutputKind.DEVICE_SPEAKER, false)
    private val timer = FinishSongTimer(15, listOf(headset, speaker)) { now }

    @Test
    fun pausedPlayerStillExpiresAndStaysArmedUntilAnEndEvent() {
        assertEquals(900_000L, timer.remainingMs)
        now += 899_999L
        assertFalse(timer.isDue)
        now++
        assertTrue(timer.isDue)
        now += 600_000L
        assertEquals(0L, timer.remainingMs)
        assertTrue(timer.isDue)
    }

    @Test
    fun blockOnlyOverlapsThatCanReachTheDeadline() {
        now += 890_000L
        assertFalse(timer.blocksOverlap(9_999L))
        assertTrue(timer.blocksOverlap(10_000L))
        assertTrue(timer.blocksOverlap(12_000L))
        now += 10_000L
        assertTrue(timer.blocksOverlap(0L))
        assertTrue(timer.blocksOverlap(-5L))
    }

    @Test
    fun initialSnapshotRouteChangesAndNonBluetoothDevicesAreIgnored() {
        assertFalse(timer.addedBluetoothOutput(listOf(headset, speaker)))
        assertFalse(timer.addedBluetoothOutput(listOf(speaker.copy(isActive = true), headset.copy(isActive = false))))
        assertFalse(timer.addedBluetoothOutput(listOf(headset, speaker.copy(kind = AudioOutputKind.USB))))
        assertTrue(timer.addedBluetoothOutput(listOf(headset, car)))
    }

    @Test
    fun disconnectThenReconnectCountsAsNewEvenAfterExpiry() {
        assertFalse(timer.addedBluetoothOutput(listOf(speaker)))
        now += 910_000L
        assertTrue(timer.addedBluetoothOutput(listOf(headset, speaker)))
    }

    @Test
    fun replacementTimerStartsWithFreshDeadlineAndOutputs() {
        now += 910_000L
        val next = FinishSongTimer(1, listOf(car)) { now }
        assertTrue(timer.isDue)
        assertFalse(next.isDue)
        assertFalse(next.addedBluetoothOutput(listOf(car)))
        assertTrue(next.addedBluetoothOutput(listOf(headset)))
    }
}
