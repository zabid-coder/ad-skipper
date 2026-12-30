package com.zabid.adskipper.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.zabid.adskipper.data.RuntimeMonitor
import com.zabid.adskipper.data.SettingsRepository
import com.zabid.adskipper.engine.AdActionStateMachine
import com.zabid.adskipper.engine.ServiceCommand
import com.zabid.adskipper.engine.YouTubeNodeAnalyzer
import com.zabid.adskipper.model.AppSettings
import com.zabid.adskipper.model.DetectionResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AdSkipperAccessibilityService : AccessibilityService() {

    companion object {
        private const val SCAN_THROTTLE_MS = 150L
        private const val WATCHDOG_INTERVAL_MS = 350L
        private const val TAP_DURATION_MS = 45L
        private const val SWIPE_DURATION_MS = 220L
    }

    private val analyzer = YouTubeNodeAnalyzer()
    private val stateMachine = AdActionStateMachine()
    private lateinit var audioController: AudioController
    private lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watchdogJob: Job? = null
    private var currentSettings: AppSettings = AppSettings()
    private var lastScanElapsedMs: Long = 0L
    private var screenReceiverRegistered: Boolean = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                val cmds = stateMachine.onScreenOff(SystemClock.elapsedRealtime())
                executeCommands(cmds, session = null)
                stopWatchdog()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        audioController = AudioController(AndroidAudioStreamDelegate(this))
        settingsRepository = SettingsRepository(applicationContext)

        RuntimeMonitor.setServiceConnected(true)
        RuntimeMonitor.logEvent("SERVICE", "Ad Skipper service connected")

        registerScreenOffReceiver()

        serviceScope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                if (!settings.masterEnabled) {
                    val cmds = stateMachine.onReset()
                    executeCommands(cmds, session = null)
                    RuntimeMonitor.updateStatus("Paused", audioController.isMutedByUs)
                } else if (!audioController.isMutedByUs) {
                    RuntimeMonitor.updateStatus("Watching YouTube", false)
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val pkg = event.packageName?.toString()
        val nowMs = SystemClock.elapsedRealtime()

        // Immediate restore if user leaves YouTube
        if (pkg != null && pkg != YouTubeNodeAnalyzer.YOUTUBE_PACKAGE) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                val cmds = stateMachine.onDetection(DetectionResult.NonYouTube, currentSettings, nowMs)
                executeCommands(cmds, session = null)
                stopWatchdog()
            }
            return
        }

        if (nowMs - lastScanElapsedMs < SCAN_THROTTLE_MS &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) {
            return
        }
        lastScanElapsedMs = nowMs

        scanCurrentWindow(nowMs)
    }

    override fun onInterrupt() {
        restoreAudioSafely("Service interrupted")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        restoreAudioSafely("Service disconnected")
        RuntimeMonitor.setServiceConnected(false)
        unregisterScreenOffReceiver()
        stopWatchdog()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        restoreAudioSafely("Service destroyed")
        RuntimeMonitor.setServiceConnected(false)
        unregisterScreenOffReceiver()
        stopWatchdog()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun scanCurrentWindow(nowMs: Long) {
        val activeRoot = rootInActiveWindow
        val activePkg = activeRoot?.packageName?.toString()

        if (activeRoot == null || activePkg != YouTubeNodeAnalyzer.YOUTUBE_PACKAGE) {
            val cmds = stateMachine.onDetection(DetectionResult.NonYouTube, currentSettings, nowMs)
            executeCommands(cmds, session = null)
            stopWatchdog()
            return
        }

        val session = NodeSnapshotter.capture(activeRoot)
        val detection = analyzer.analyze(activePkg, session?.root)
        val commands = stateMachine.onDetection(detection, currentSettings, nowMs)
        executeCommands(commands, session)

        if (stateMachine.isAdActive || audioController.isMutedByUs) {
            ensureWatchdogRunning()
        } else {
            stopWatchdog()
        }
    }

    private fun executeCommands(commands: List<ServiceCommand>, session: SnapshotSession?) {
        for (cmd in commands) {
            when (cmd) {
                ServiceCommand.MuteAudio -> {
                    val muted = audioController.muteIfNotAlreadyMuted()
                    stateMachine.onAudioMutedByUsChanged(audioController.isMutedByUs)
                    if (muted) {
                        RuntimeMonitor.updateStatus("Ad Muted", true)
                    }
                }

                is ServiceCommand.UnmuteAudio -> {
                    audioController.unmuteIfMutedByUs()
                    stateMachine.onAudioMutedByUsChanged(false)
                    val label = if (currentSettings.masterEnabled) "Watching YouTube" else "Paused"
                    RuntimeMonitor.updateStatus(label, false)
                }

                is ServiceCommand.ClickNode -> {
                    session?.clickNode(cmd.nodeId)
                }

                is ServiceCommand.TapCoordinates -> {
                    dispatchTap(cmd.x, cmd.y)
                }

                ServiceCommand.SwipeUpShorts -> {
                    dispatchShortsSwipeUp()
                }

                is ServiceCommand.ExitShorts -> {
                    val clickedHome = cmd.homeTabNodeId?.let { session?.clickNode(it) } == true
                    if (!clickedHome) {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                    }
                }

                ServiceCommand.RecordAdMuted -> {
                    serviceScope.launch { settingsRepository.incrementAdsMuted() }
                }

                is ServiceCommand.RecordAdSkipped -> {
                    serviceScope.launch { settingsRepository.incrementAdsSkipped(cmd.estimatedSeconds) }
                }

                ServiceCommand.RecordShortsBlocked -> {
                    serviceScope.launch { settingsRepository.incrementShortsBlocked() }
                }

                is ServiceCommand.LogEvent -> {
                    RuntimeMonitor.logEvent(cmd.category, cmd.message)
                }
            }
        }
    }

    private fun ensureWatchdogRunning() {
        if (watchdogJob?.isActive == true) return
        watchdogJob = serviceScope.launch {
            while (isActive && (stateMachine.isAdActive || audioController.isMutedByUs)) {
                delay(WATCHDOG_INTERVAL_MS)
                scanCurrentWindow(SystemClock.elapsedRealtime())
            }
        }
    }

    private fun stopWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = null
    }

    private fun dispatchTap(x: Float, y: Float) {
        if (x <= 0f || y <= 0f) return
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, TAP_DURATION_MS)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    private fun dispatchShortsSwipeUp() {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.5f
        val startY = metrics.heightPixels * 0.78f
        val endY = metrics.heightPixels * 0.22f
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, SWIPE_DURATION_MS)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    private fun restoreAudioSafely(reason: String) {
        if (::audioController.isInitialized) {
            audioController.unmuteIfMutedByUs()
        }
        stateMachine.onAudioMutedByUsChanged(false)
        stateMachine.onReset()
        RuntimeMonitor.logEvent("AUDIO", "Safety restore ($reason)")
    }

    private fun registerScreenOffReceiver() {
        if (screenReceiverRegistered) return
        try {
            ContextCompat.registerReceiver(
                this,
                screenOffReceiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            screenReceiverRegistered = true
        } catch (_: Exception) {
            // Safe fallback if system disallows registration
        }
    }

    private fun unregisterScreenOffReceiver() {
        if (!screenReceiverRegistered) return
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (_: Exception) {
            // Already unregistered
        } finally {
            screenReceiverRegistered = false
        }
    }
}
