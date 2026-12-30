package com.zabid.adskipper.engine

import com.zabid.adskipper.model.SkipTarget

sealed interface ServiceCommand {
    data object MuteAudio : ServiceCommand
    data class UnmuteAudio(val reason: String) : ServiceCommand
    data class ClickNode(val nodeId: Int, val target: SkipTarget) : ServiceCommand
    data class TapCoordinates(val x: Float, val y: Float) : ServiceCommand
    data object SwipeUpShorts : ServiceCommand
    data class ExitShorts(val homeTabNodeId: Int?) : ServiceCommand
    data object RecordAdMuted : ServiceCommand
    data class RecordAdSkipped(val estimatedSeconds: Int) : ServiceCommand
    data object RecordShortsBlocked : ServiceCommand
    data class LogEvent(val category: String, val message: String) : ServiceCommand
}
