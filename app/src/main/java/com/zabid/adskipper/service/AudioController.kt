package com.zabid.adskipper.service

import android.content.Context
import android.media.AudioManager

interface AudioStreamDelegate {
    fun isMusicStreamMuted(): Boolean
    fun getMusicStreamVolume(): Int
    fun muteMusicStream()
    fun unmuteMusicStream()
}

class AndroidAudioStreamDelegate(context: Context) : AudioStreamDelegate {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    override fun isMusicStreamMuted(): Boolean {
        return audioManager.isStreamMute(AudioManager.STREAM_MUSIC)
    }

    override fun getMusicStreamVolume(): Int {
        return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

    override fun muteMusicStream() {
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
    }

    override fun unmuteMusicStream() {
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
    }
}

class AudioController(private val delegate: AudioStreamDelegate) {

    @Volatile
    var isMutedByUs: Boolean = false
        private set

    fun muteIfNotAlreadyMuted(): Boolean {
        if (isMutedByUs) return false
        if (delegate.isMusicStreamMuted() || delegate.getMusicStreamVolume() <= 0) {
            return false
        }
        delegate.muteMusicStream()
        isMutedByUs = true
        return true
    }

    fun unmuteIfMutedByUs(): Boolean {
        if (!isMutedByUs) return false
        delegate.unmuteMusicStream()
        isMutedByUs = false
        return true
    }
}
