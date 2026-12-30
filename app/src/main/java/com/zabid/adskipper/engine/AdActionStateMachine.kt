package com.zabid.adskipper.engine

import com.zabid.adskipper.model.AppSettings
import com.zabid.adskipper.model.DetectionResult
import com.zabid.adskipper.model.SkipTarget

class AdActionStateMachine {

    companion object {
        const val UNMUTE_DEBOUNCE_MS = 400L
        const val SKIP_COOLDOWN_MS = 1200L
        const val SKIP_GESTURE_FALLBACK_MS = 450L
        const val NO_SHORTS_COOLDOWN_MS = 800L
        const val NO_SHORTS_BURST_WINDOW_MS = 3000L
        const val NO_SHORTS_MAX_BURST = 2
        const val SHORTS_SWIPE_COOLDOWN_MS = 2500L
        const val VIDEO_AD_SAVED_SECONDS = 15
        const val SHORTS_AD_SAVED_SECONDS = 10
    }

    private var isMutedByUs: Boolean = false
    private var muteRequestedForAd: Boolean = false
    private var adActive: Boolean = false
    private var normalVideoSinceMs: Long? = null

    private var skipFirstSeenMs: Long? = null
    private var lastSkipClickMs: Long = Long.MIN_VALUE / 2
    private var gestureFallbackFired: Boolean = false

    private var shortsAdFirstSeenMs: Long? = null
    private var lastShortsSwipeMs: Long = Long.MIN_VALUE / 2

    private val recentShortsExits = ArrayDeque<Long>()

    val isAdActive: Boolean
        get() = adActive || isMutedByUs || skipFirstSeenMs != null || shortsAdFirstSeenMs != null

    fun onAudioMutedByUsChanged(mutedByUs: Boolean) {
        isMutedByUs = mutedByUs
        if (!mutedByUs) {
            muteRequestedForAd = false
        }
    }

    fun onScreenOff(nowMs: Long): List<ServiceCommand> {
        return forceRestore("Screen turned off")
    }

    fun onReset(): List<ServiceCommand> {
        return forceRestore("Service reset")
    }

    fun onDetection(
        result: DetectionResult,
        settings: AppSettings,
        nowMs: Long
    ): List<ServiceCommand> {
        if (!settings.masterEnabled) {
            return forceRestore("Protection paused")
        }

        return when (result) {
            DetectionResult.NonYouTube -> forceRestore("Left YouTube")
            is DetectionResult.VideoAdWait -> handleVideoAd(
                reason = result.reason,
                skipTarget = null,
                settings = settings,
                nowMs = nowMs
            )
            is DetectionResult.VideoAdSkippable -> handleVideoAd(
                reason = result.reason,
                skipTarget = result.target,
                settings = settings,
                nowMs = nowMs
            )
            DetectionResult.NormalVideo -> handleNormalVideo(nowMs)
            is DetectionResult.ShortsNormal -> handleShorts(
                homeTabNodeId = result.homeTabNodeId,
                isAd = false,
                adReason = null,
                settings = settings,
                nowMs = nowMs
            )
            is DetectionResult.ShortsAd -> handleShorts(
                homeTabNodeId = result.homeTabNodeId,
                isAd = true,
                adReason = result.reason,
                settings = settings,
                nowMs = nowMs
            )
        }
    }

    private fun handleVideoAd(
        reason: String,
        skipTarget: SkipTarget?,
        settings: AppSettings,
        nowMs: Long
    ): List<ServiceCommand> {
        val commands = mutableListOf<ServiceCommand>()
        adActive = true
        normalVideoSinceMs = null
        shortsAdFirstSeenMs = null

        if (settings.muteAdsEnabled) {
            if (!isMutedByUs && !muteRequestedForAd) {
                muteRequestedForAd = true
                commands += ServiceCommand.MuteAudio
                commands += ServiceCommand.RecordAdMuted
                commands += ServiceCommand.LogEvent("AD", "Ad detected ($reason) → Muting")
            }
        } else if (isMutedByUs) {
            muteRequestedForAd = false
            commands += ServiceCommand.UnmuteAudio("Mute toggle turned off")
            commands += ServiceCommand.LogEvent("AUDIO", "Unmuted (mute disabled)")
        }

        if (skipTarget != null && settings.autoSkipEnabled) {
            if (skipFirstSeenMs == null) {
                skipFirstSeenMs = nowMs
            }

            val elapsedSinceFirstSeen = nowMs - (skipFirstSeenMs ?: nowMs)
            val elapsedSinceLastClick = nowMs - lastSkipClickMs

            if (elapsedSinceFirstSeen >= settings.skipDelayMs && elapsedSinceLastClick >= SKIP_COOLDOWN_MS) {
                lastSkipClickMs = nowMs
                gestureFallbackFired = false
                commands += ServiceCommand.ClickNode(skipTarget.nodeId, skipTarget)
                commands += ServiceCommand.RecordAdSkipped(VIDEO_AD_SAVED_SECONDS)
                commands += ServiceCommand.LogEvent("SKIP", "Clicked '${skipTarget.label}'")
            } else if (!gestureFallbackFired &&
                elapsedSinceLastClick in SKIP_GESTURE_FALLBACK_MS until SKIP_COOLDOWN_MS &&
                skipTarget.bounds.isValid
            ) {
                gestureFallbackFired = true
                commands += ServiceCommand.TapCoordinates(
                    x = skipTarget.bounds.centerX,
                    y = skipTarget.bounds.centerY
                )
                commands += ServiceCommand.LogEvent(
                    "SKIP",
                    "Gesture tap fallback (${skipTarget.bounds.centerX.toInt()}, ${skipTarget.bounds.centerY.toInt()})"
                )
            }
        } else {
            skipFirstSeenMs = null
        }

        return commands
    }

    private fun handleNormalVideo(nowMs: Long): List<ServiceCommand> {
        val commands = mutableListOf<ServiceCommand>()
        skipFirstSeenMs = null
        shortsAdFirstSeenMs = null
        muteRequestedForAd = false

        if (adActive || isMutedByUs) {
            val since = normalVideoSinceMs ?: nowMs.also { normalVideoSinceMs = it }
            if (nowMs - since >= UNMUTE_DEBOUNCE_MS) {
                adActive = false
                normalVideoSinceMs = null
                if (isMutedByUs) {
                    commands += ServiceCommand.UnmuteAudio("Ad finished")
                    commands += ServiceCommand.LogEvent("AUDIO", "Ad ended → Audio restored")
                }
            }
        }

        return commands
    }

    private fun handleShorts(
        homeTabNodeId: Int?,
        isAd: Boolean,
        adReason: String?,
        settings: AppSettings,
        nowMs: Long
    ): List<ServiceCommand> {
        val commands = mutableListOf<ServiceCommand>()
        skipFirstSeenMs = null
        adActive = false
        normalVideoSinceMs = null
        muteRequestedForAd = false

        if (isMutedByUs) {
            commands += ServiceCommand.UnmuteAudio("Switched to Shorts")
            commands += ServiceCommand.LogEvent("AUDIO", "Audio restored")
        }

        if (settings.noShortsEnabled) {
            shortsAdFirstSeenMs = null
            while (recentShortsExits.isNotEmpty() && nowMs - recentShortsExits.first() > NO_SHORTS_BURST_WINDOW_MS) {
                recentShortsExits.removeFirst()
            }
            val lastExit = recentShortsExits.lastOrNull() ?: (Long.MIN_VALUE / 2)
            if (nowMs - lastExit >= NO_SHORTS_COOLDOWN_MS && recentShortsExits.size < NO_SHORTS_MAX_BURST) {
                recentShortsExits.addLast(nowMs)
                commands += ServiceCommand.ExitShorts(homeTabNodeId)
                commands += ServiceCommand.RecordShortsBlocked
                commands += ServiceCommand.LogEvent("SHORTS", "No Shorts → Exited Shorts player")
            }
            return commands
        }

        if (isAd && settings.shortsAutoSwipeEnabled) {
            val seenAt = shortsAdFirstSeenMs ?: nowMs.also { shortsAdFirstSeenMs = it }
            if (nowMs - seenAt >= settings.skipDelayMs && nowMs - lastShortsSwipeMs >= SHORTS_SWIPE_COOLDOWN_MS) {
                lastShortsSwipeMs = nowMs
                shortsAdFirstSeenMs = null
                commands += ServiceCommand.SwipeUpShorts
                commands += ServiceCommand.RecordAdSkipped(SHORTS_AD_SAVED_SECONDS)
                commands += ServiceCommand.LogEvent("SHORTS", "Shorts ad (${adReason ?: "Sponsored"}) → Swiped up")
            }
        } else {
            shortsAdFirstSeenMs = null
        }

        return commands
    }

    private fun forceRestore(reason: String): List<ServiceCommand> {
        val commands = mutableListOf<ServiceCommand>()
        adActive = false
        normalVideoSinceMs = null
        skipFirstSeenMs = null
        shortsAdFirstSeenMs = null
        muteRequestedForAd = false

        if (isMutedByUs) {
            commands += ServiceCommand.UnmuteAudio(reason)
            commands += ServiceCommand.LogEvent("AUDIO", "Audio restored ($reason)")
        }
        return commands
    }
}
