package com.zabid.adskipper.engine

import com.zabid.adskipper.model.AppSettings
import com.zabid.adskipper.model.DetectionResult
import com.zabid.adskipper.model.NodeBounds
import com.zabid.adskipper.model.SkipTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdActionStateMachineTest {

    private val defaultSettings = AppSettings(
        masterEnabled = true,
        muteAdsEnabled = true,
        autoSkipEnabled = true,
        noShortsEnabled = false,
        shortsAutoSwipeEnabled = false,
        skipDelayMs = 300L
    )

    private val sampleSkip = SkipTarget(
        nodeId = 10,
        bounds = NodeBounds(760, 480, 1040, 580),
        label = "Skip"
    )

    @Test
    fun mutesOnAdAndDebouncesUnmuteOnNormalVideo() {
        val fsm = AdActionStateMachine()

        val enterCmds = fsm.onDetection(DetectionResult.VideoAdWait("ad_progress_text"), defaultSettings, 1000L)
        assertTrue(enterCmds.contains(ServiceCommand.MuteAudio))
        assertTrue(enterCmds.contains(ServiceCommand.RecordAdMuted))
        fsm.onAudioMutedByUsChanged(true)

        // Repeated ad frames should not double-mute
        val repeatCmds = fsm.onDetection(DetectionResult.VideoAdWait("ad_progress_text"), defaultSettings, 1150L)
        assertFalse(repeatCmds.contains(ServiceCommand.MuteAudio))

        // Brief transition to normal video (< 400ms) must not unmute yet
        val earlyNormal = fsm.onDetection(DetectionResult.NormalVideo, defaultSettings, 1300L)
        assertFalse(earlyNormal.any { it is ServiceCommand.UnmuteAudio })

        // Flicker back to ad cancels unmute debounce
        fsm.onDetection(DetectionResult.VideoAdWait("ad_progress_text"), defaultSettings, 1450L)
        val afterFlickerNormal = fsm.onDetection(DetectionResult.NormalVideo, defaultSettings, 1600L)
        assertFalse(afterFlickerNormal.any { it is ServiceCommand.UnmuteAudio })

        // After >= 400ms of steady normal video, unmutes cleanly
        val unmuteCmds = fsm.onDetection(DetectionResult.NormalVideo, defaultSettings, 2000L)
        assertTrue(unmuteCmds.any { it is ServiceCommand.UnmuteAudio })
    }

    @Test
    fun unmutesImmediatelyWhenLeavingYouTubeOrScreenOff() {
        val fsm = AdActionStateMachine()
        fsm.onDetection(DetectionResult.VideoAdWait("ad_badge"), defaultSettings, 1000L)
        fsm.onAudioMutedByUsChanged(true)

        val leaveCmds = fsm.onDetection(DetectionResult.NonYouTube, defaultSettings, 1050L)
        assertTrue(leaveCmds.any { it is ServiceCommand.UnmuteAudio })
        fsm.onAudioMutedByUsChanged(false)

        fsm.onDetection(DetectionResult.VideoAdWait("ad_badge"), defaultSettings, 2000L)
        fsm.onAudioMutedByUsChanged(true)
        val screenOffCmds = fsm.onScreenOff(2010L)
        assertTrue(screenOffCmds.any { it is ServiceCommand.UnmuteAudio })
    }

    @Test
    fun unmutesImmediatelyWhenMasterOrMuteToggleDisabled() {
        val fsm = AdActionStateMachine()
        fsm.onDetection(DetectionResult.VideoAdWait("ad_badge"), defaultSettings, 1000L)
        fsm.onAudioMutedByUsChanged(true)

        val disabled = defaultSettings.copy(muteAdsEnabled = false)
        val cmds = fsm.onDetection(DetectionResult.VideoAdWait("ad_badge"), disabled, 1050L)
        assertTrue(cmds.any { it is ServiceCommand.UnmuteAudio })
    }

    @Test
    fun skipsAfterConfiguredDelayAndTriggersGestureFallbackIfStillVisible() {
        val fsm = AdActionStateMachine()
        val skippable = DetectionResult.VideoAdSkippable(sampleSkip, "skip_ad_button")

        // First sighting at t=1000 -> wait 300ms
        val t0 = fsm.onDetection(skippable, defaultSettings, 1000L)
        assertFalse(t0.any { it is ServiceCommand.ClickNode })

        // Still before delay at t=1200
        val t1 = fsm.onDetection(skippable, defaultSettings, 1200L)
        assertFalse(t1.any { it is ServiceCommand.ClickNode })

        // Delay reached at t=1300 -> click node
        val t2 = fsm.onDetection(skippable, defaultSettings, 1300L)
        assertTrue(t2.contains(ServiceCommand.ClickNode(10, sampleSkip)))
        assertTrue(t2.contains(ServiceCommand.RecordAdSkipped(15)))

        // Still visible 200ms later -> not fallback yet
        val t3 = fsm.onDetection(skippable, defaultSettings, 1500L)
        assertFalse(t3.any { it is ServiceCommand.TapCoordinates })

        // Still visible 450ms after click -> dispatch gesture coordinate fallback once
        val t4 = fsm.onDetection(skippable, defaultSettings, 1760L)
        assertTrue(t4.contains(ServiceCommand.TapCoordinates(900f, 530f)))

        // Should not fire fallback twice inside cooldown
        val t5 = fsm.onDetection(skippable, defaultSettings, 1900L)
        assertFalse(t5.any { it is ServiceCommand.TapCoordinates || it is ServiceCommand.ClickNode })
    }

    @Test
    fun noShortsExitsBothNormalAndAdShortsWithCooldownAndBurstCap() {
        val fsm = AdActionStateMachine()
        val settings = defaultSettings.copy(noShortsEnabled = true, shortsAutoSwipeEnabled = true)

        val first = fsm.onDetection(DetectionResult.ShortsAd(homeTabNodeId = 41, reason = "Sponsored"), settings, 1000L)
        assertTrue(first.contains(ServiceCommand.ExitShorts(41)))
        assertTrue(first.contains(ServiceCommand.RecordShortsBlocked))
        assertFalse(first.contains(ServiceCommand.SwipeUpShorts))

        // Inside 800ms cooldown -> no duplicate exit
        val tooSoon = fsm.onDetection(DetectionResult.ShortsNormal(homeTabNodeId = 41), settings, 1500L)
        assertFalse(tooSoon.any { it is ServiceCommand.ExitShorts })

        // After 800ms -> second exit allowed
        val second = fsm.onDetection(DetectionResult.ShortsNormal(homeTabNodeId = 41), settings, 1850L)
        assertTrue(second.contains(ServiceCommand.ExitShorts(41)))

        // 3rd exit inside 3000ms burst window -> suppressed to avoid exiting YouTube
        val burstCapped = fsm.onDetection(DetectionResult.ShortsNormal(homeTabNodeId = 41), settings, 2700L)
        assertFalse(burstCapped.any { it is ServiceCommand.ExitShorts })

        // After 3000ms window clears -> allowed again
        val afterWindow = fsm.onDetection(DetectionResult.ShortsNormal(homeTabNodeId = 41), settings, 4200L)
        assertTrue(afterWindow.contains(ServiceCommand.ExitShorts(41)))
    }

    @Test
    fun shortsAutoSwipeTriggersAfterDelayOnlyWhenNoShortsIsOff() {
        val fsm = AdActionStateMachine()
        val settings = defaultSettings.copy(noShortsEnabled = false, shortsAutoSwipeEnabled = true, skipDelayMs = 200L)

        // Normal Shorts are ignored
        val normal = fsm.onDetection(DetectionResult.ShortsNormal(41), settings, 1000L)
        assertEquals(emptyList<ServiceCommand>(), normal)

        // Shorts ad waits delay then swipes once
        val seen = fsm.onDetection(DetectionResult.ShortsAd(41, "Sponsored"), settings, 2000L)
        assertFalse(seen.contains(ServiceCommand.SwipeUpShorts))

        val swiped = fsm.onDetection(DetectionResult.ShortsAd(41, "Sponsored"), settings, 2250L)
        assertTrue(swiped.contains(ServiceCommand.SwipeUpShorts))
        assertTrue(swiped.contains(ServiceCommand.RecordAdSkipped(10)))

        // Respects 2500ms cooldown
        val cooldown = fsm.onDetection(DetectionResult.ShortsAd(41, "Sponsored"), settings, 3500L)
        assertFalse(cooldown.contains(ServiceCommand.SwipeUpShorts))
    }
}
