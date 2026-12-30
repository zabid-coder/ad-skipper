package com.zabid.adskipper.model

data class AppSettings(
    val masterEnabled: Boolean = true,
    val muteAdsEnabled: Boolean = true,
    val autoSkipEnabled: Boolean = true,
    val noShortsEnabled: Boolean = false,
    val shortsAutoSwipeEnabled: Boolean = false,
    val skipDelayMs: Long = 200L,
    val adsSkippedCount: Int = 0,
    val adsMutedCount: Int = 0,
    val shortsBlockedCount: Int = 0,
    val estimatedSecondsSaved: Long = 0L
)
