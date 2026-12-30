package com.zabid.adskipper.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioControllerTest {

    private class FakeAudioStreamDelegate(
        var muted: Boolean = false,
        var volume: Int = 8
    ) : AudioStreamDelegate {
        var muteCalls = 0
        var unmuteCalls = 0

        override fun isMusicStreamMuted(): Boolean = muted
        override fun getMusicStreamVolume(): Int = volume
        override fun muteMusicStream() {
            muteCalls++
            muted = true
        }
        override fun unmuteMusicStream() {
            unmuteCalls++
            muted = false
        }
    }

    @Test
    fun mutesAndRestoresWhenUserHadSoundOn() {
        val delegate = FakeAudioStreamDelegate(muted = false, volume = 7)
        val controller = AudioController(delegate)

        assertTrue(controller.muteIfNotAlreadyMuted())
        assertTrue(controller.isMutedByUs)
        assertEquals(1, delegate.muteCalls)

        // Idempotent while already muted by us
        assertFalse(controller.muteIfNotAlreadyMuted())
        assertEquals(1, delegate.muteCalls)

        assertTrue(controller.unmuteIfMutedByUs())
        assertFalse(controller.isMutedByUs)
        assertEquals(1, delegate.unmuteCalls)
    }

    @Test
    fun neverMutesOrUnmutesIfUserAlreadyMutedDevice() {
        val mutedDelegate = FakeAudioStreamDelegate(muted = true, volume = 5)
        val controller1 = AudioController(mutedDelegate)
        assertFalse(controller1.muteIfNotAlreadyMuted())
        assertFalse(controller1.isMutedByUs)
        assertFalse(controller1.unmuteIfMutedByUs())
        assertEquals(0, mutedDelegate.muteCalls)
        assertEquals(0, mutedDelegate.unmuteCalls)

        val zeroVolDelegate = FakeAudioStreamDelegate(muted = false, volume = 0)
        val controller2 = AudioController(zeroVolDelegate)
        assertFalse(controller2.muteIfNotAlreadyMuted())
        assertFalse(controller2.isMutedByUs)
        assertEquals(0, zeroVolDelegate.muteCalls)
    }
}
