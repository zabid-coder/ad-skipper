package com.zabid.adskipper.model

data class SkipTarget(
    val nodeId: Int,
    val bounds: NodeBounds,
    val label: String
)

sealed interface DetectionResult {
    data object NonYouTube : DetectionResult
    data object NormalVideo : DetectionResult
    data class VideoAdWait(val reason: String) : DetectionResult
    data class VideoAdSkippable(val target: SkipTarget, val reason: String) : DetectionResult
    data class ShortsNormal(val homeTabNodeId: Int?) : DetectionResult
    data class ShortsAd(val homeTabNodeId: Int?, val reason: String) : DetectionResult
}
