package com.maxrave.simpmusic.viewModel

import com.maxrave.simpmusic.ui.component.LyricsAudioRoute
import com.maxrave.simpmusic.ui.component.lyricsBluetoothOutput
import com.maxrave.simpmusic.ui.component.selectLyricsMediaOutput
import com.maxrave.simpmusic.ui.component.selectLegacyLyricsMediaOutput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class LyricsOutputOffsetProfilesTest {
    private val car = LyricsAudioRoute(true, "AA:BB:CC:DD:EE:01", "Car")
    private val headphones = LyricsAudioRoute(true, "AA:BB:CC:DD:EE:02", "Headphones")
    private val speaker = LyricsAudioRoute(false, null, "Phone")

    @Test
    fun unconfiguredDeviceAndLocalOutputInheritExistingDefault() {
        val carKey = lyricsBluetoothOutput(car)!!.key
        val saved = mapOf(carKey to 1200)
        assertEquals(100, LyricsOutputOffsetProfiles.effective(100, saved, null))
        assertEquals(100, LyricsOutputOffsetProfiles.effective(100, saved, lyricsBluetoothOutput(headphones)!!.key))
        assertEquals(1200, LyricsOutputOffsetProfiles.effective(100, saved, carKey))
        assertEquals(1200, LyricsOutputOffsetProfiles.effective(400, saved, carKey))
    }

    @Test
    fun changesPersistIndependentlyIncludingZeroAndNegativeAndReset() {
        val a = lyricsBluetoothOutput(car)!!.key
        val b = lyricsBluetoothOutput(headphones)!!.key
        val one = LyricsOutputOffsetProfiles.update(emptyMap(), a, 1200)
        val two = LyricsOutputOffsetProfiles.update(one, b, -200)
        val three = LyricsOutputOffsetProfiles.update(two, a, 0)
        val restored = LyricsOutputOffsetProfiles.decode(LyricsOutputOffsetProfiles.encode(three))
        assertEquals(0, LyricsOutputOffsetProfiles.effective(800, restored, a))
        assertEquals(-200, LyricsOutputOffsetProfiles.effective(800, restored, b))
        val reset = LyricsOutputOffsetProfiles.update(restored, a, null)
        assertEquals(800, LyricsOutputOffsetProfiles.effective(800, reset, a))
        assertEquals(-200, LyricsOutputOffsetProfiles.effective(800, reset, b))
    }

    @Test
    fun missingOrMalformedOldBackupUsesDefault() {
        assertEquals(emptyMap(), LyricsOutputOffsetProfiles.decode(null))
        assertEquals(emptyMap(), LyricsOutputOffsetProfiles.decode(""))
        assertEquals(emptyMap(), LyricsOutputOffsetProfiles.decode("{broken"))
    }

    @Test
    fun mediaRouteMustBeBluetoothAndUnambiguous() {
        assertNull(selectLyricsMediaOutput(emptyList()))
        assertNull(selectLyricsMediaOutput(listOf(speaker)))
        assertNull(selectLyricsMediaOutput(listOf(speaker, car)))
        assertNull(selectLyricsMediaOutput(listOf(car, headphones)))
        assertEquals(lyricsBluetoothOutput(car), selectLyricsMediaOutput(listOf(car)))
        assertEquals(lyricsBluetoothOutput(headphones), selectLyricsMediaOutput(listOf(headphones)))
    }

    @Test
    fun legacyRouteRequiresSystemSelectedBluetoothAndUniqueMatch() {
        val connected = listOf(speaker, car, headphones)
        assertNull(selectLegacyLyricsMediaOutput(connected, null))
        assertNull(selectLegacyLyricsMediaOutput(connected, "Unknown"))
        assertEquals(lyricsBluetoothOutput(car), selectLegacyLyricsMediaOutput(connected, "Car"))
        assertEquals(lyricsBluetoothOutput(headphones), selectLegacyLyricsMediaOutput(connected, "Headphones"))
        assertNull(selectLegacyLyricsMediaOutput(listOf(car, headphones.copy(name = "Car")), "Car"))
    }

    @Test
    fun stableAddressDistinguishesIdenticalNamesAndSurvivesRename() {
        val key = lyricsBluetoothOutput(car)!!.key
        assertEquals(key, lyricsBluetoothOutput(car.copy(name = "New name"))!!.key)
        assertNotEquals(key, lyricsBluetoothOutput(headphones.copy(name = "Car"))!!.key)
        assertEquals("bt:name:Car", lyricsBluetoothOutput(car.copy(address = "02:00:00:00:00:00"))!!.key)
        assertNull(lyricsBluetoothOutput(car.copy(address = null, name = "")))
    }
}
