package com.zabid.adskipper.engine

import com.zabid.adskipper.model.DetectionResult
import com.zabid.adskipper.model.NodeBounds
import com.zabid.adskipper.model.SkipTarget
import com.zabid.adskipper.model.UiNodeSnapshot

class YouTubeNodeAnalyzer {

    companion object {
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"

        private const val MAX_COMPACT_BUTTON_HEIGHT_PX = 260

        private val SKIP_BUTTON_IDS = setOf(
            "skip_ad_button",
            "skip_ad_button_container",
            "skip_ad_button_text",
            "modern_skip_ad_text"
        )

        private val AD_INDICATOR_IDS = setOf(
            "ad_progress_text",
            "ad_badge",
            "sponsored_badge",
            "ad_info_button",
            "player_learn_more_button",
            "ad_cta_button",
            "ad_countdown",
            "visit_advertiser"
        )

        private val SHORTS_CONTAINER_IDS = setOf(
            "reel_player_page_container",
            "reel_watch_player",
            "reel_recycler",
            "reel_player_overlay_container"
        )

        private val SHORTS_AD_IDS = setOf(
            "reel_ad_badge",
            "ad_badge",
            "sponsored_badge"
        )

        private val IGNORED_TEXT_ID_FRAGMENTS = listOf(
            "title",
            "video_title",
            "comment",
            "description",
            "channel_name",
            "metadata"
        )

        private val SKIP_EXACT_LABELS = setOf(
            "skip",
            "skip ad",
            "skip ads",
            "跳过",
            "跳过广告",
            "跳过此广告"
        )

        private val AD_EXACT_LABELS = setOf(
            "sponsored",
            "广告",
            "赞助"
        )

        private val AD_PREFIX_LABELS = listOf(
            "ad ·",
            "ad 1 of",
            "ad 2 of",
            "ad 3 of",
            "sponsored ·",
            "广告 ·"
        )

        private val COUNTDOWN_CUES = listOf(
            "skip in ",
            "秒后可跳过",
            "后可跳过"
        )

        private val SHORTS_BADGE_EXACT = setOf(
            "sponsored",
            "ad",
            "赞助",
            "广告"
        )

        private val SHORTS_CTA_PREFIXES = listOf(
            "shop",
            "install",
            "learn more",
            "visit",
            "sign up",
            "download",
            "立即下载",
            "了解详情",
            "去看看"
        )
    }

    private class ScanAccumulator {
        var skipTarget: SkipTarget? = null
        var skipReason: String? = null
        var adWaitReason: String? = null
        var inShorts: Boolean = false
        var shortsAdResourceIdFound: Boolean = false
        var shortsAdReason: String? = null
        var shortsAdBadgeFound: Boolean = false
        var shortsAdCtaFound: Boolean = false
        var homeTabNodeId: Int? = null
    }

    fun analyze(packageName: String?, root: UiNodeSnapshot?): DetectionResult {
        if (packageName != YOUTUBE_PACKAGE || root == null) {
            return DetectionResult.NonYouTube
        }

        val acc = ScanAccumulator()
        traverse(
            node = root,
            clickableAncestorId = null,
            clickableAncestorBounds = null,
            insideIgnoredContent = false,
            insideShorts = false,
            insidePivotBar = false,
            acc = acc
        )

        if (acc.inShorts) {
            if (acc.shortsAdResourceIdFound || (acc.shortsAdBadgeFound && acc.shortsAdCtaFound)) {
                return DetectionResult.ShortsAd(
                    homeTabNodeId = acc.homeTabNodeId,
                    reason = acc.shortsAdReason ?: "Sponsored Short"
                )
            }
            return DetectionResult.ShortsNormal(homeTabNodeId = acc.homeTabNodeId)
        }

        val target = acc.skipTarget
        if (target != null) {
            return DetectionResult.VideoAdSkippable(
                target = target,
                reason = acc.skipReason ?: "skip_button"
            )
        }

        val waitReason = acc.adWaitReason
        if (waitReason != null) {
            return DetectionResult.VideoAdWait(reason = waitReason)
        }

        return DetectionResult.NormalVideo
    }

    private fun traverse(
        node: UiNodeSnapshot,
        clickableAncestorId: Int?,
        clickableAncestorBounds: NodeBounds?,
        insideIgnoredContent: Boolean,
        insideShorts: Boolean,
        insidePivotBar: Boolean,
        acc: ScanAccumulator
    ) {
        if (!node.isVisibleToUser) return

        val shortId = extractShortId(node.viewIdResourceName)
        val isIgnored = insideIgnoredContent || isIgnoredId(shortId)
        val isShorts = insideShorts || (shortId != null && shortId in SHORTS_CONTAINER_IDS)
        val isPivot = insidePivotBar || (shortId != null && shortId.contains("pivot_bar"))

        if (isShorts) {
            acc.inShorts = true
        }

        val effectiveClickableId = if (node.isClickable) node.nodeId else clickableAncestorId
        val effectiveClickableBounds = when {
            node.isClickable && node.bounds.isValid -> node.bounds
            clickableAncestorBounds != null && clickableAncestorBounds.isValid -> clickableAncestorBounds
            else -> node.bounds
        }

        val textTrimmed = node.text?.trim().orEmpty()
        val descTrimmed = node.contentDescription?.trim().orEmpty()
        val textLower = textTrimmed.lowercase()
        val descLower = descTrimmed.lowercase()

        // Locate Home tab for clean No Shorts exit
        if (acc.homeTabNodeId == null && isPivot && (isHomeLabel(textLower) || isHomeLabel(descLower))) {
            acc.homeTabNodeId = effectiveClickableId ?: node.nodeId
        }

        if (isShorts) {
            inspectShortsNode(shortId, textLower, descLower, isIgnored, acc)
        } else {
            inspectVideoNode(
                shortId = shortId,
                textTrimmed = textTrimmed,
                textLower = textLower,
                descLower = descLower,
                isIgnored = isIgnored,
                effectiveClickableId = effectiveClickableId,
                effectiveClickableBounds = effectiveClickableBounds,
                acc = acc
            )
        }

        for (child in node.children) {
            traverse(
                node = child,
                clickableAncestorId = effectiveClickableId,
                clickableAncestorBounds = effectiveClickableBounds.takeIf { it.isValid },
                insideIgnoredContent = isIgnored,
                insideShorts = isShorts,
                insidePivotBar = isPivot,
                acc = acc
            )
        }
    }

    private fun inspectVideoNode(
        shortId: String?,
        textTrimmed: String,
        textLower: String,
        descLower: String,
        isIgnored: Boolean,
        effectiveClickableId: Int?,
        effectiveClickableBounds: NodeBounds,
        acc: ScanAccumulator
    ) {
        val isCountdownText = COUNTDOWN_CUES.any { cue ->
            textLower.contains(cue) || descLower.contains(cue)
        }

        if (isCountdownText) {
            if (acc.adWaitReason == null) acc.adWaitReason = "ad_countdown"
            return
        }

        // 1. Resource-ID skip match
        if (shortId != null && shortId in SKIP_BUTTON_IDS && effectiveClickableId != null && effectiveClickableBounds.isValid) {
            val label = textTrimmed.takeIf { it.isNotBlank() && it.all { ch -> ch.code < 128 } } ?: "Skip"
            if (acc.skipTarget == null) {
                acc.skipTarget = SkipTarget(
                    nodeId = effectiveClickableId,
                    bounds = effectiveClickableBounds,
                    label = label
                )
                acc.skipReason = shortId
            }
            return
        }

        // 2. Resource-ID ad wait match
        if (shortId != null && shortId in AD_INDICATOR_IDS) {
            if (acc.adWaitReason == null) acc.adWaitReason = shortId
        }

        if (isIgnored) return

        // 3. Text/description skip match (strictly compact & clickable to prevent title/comment false positives)
        val matchedSkipText = textLower in SKIP_EXACT_LABELS || descLower in SKIP_EXACT_LABELS
        if (matchedSkipText &&
            effectiveClickableId != null &&
            effectiveClickableBounds.isValid &&
            effectiveClickableBounds.height <= MAX_COMPACT_BUTTON_HEIGHT_PX
        ) {
            if (acc.skipTarget == null) {
                val rawLabel = textTrimmed.ifBlank { descLower.ifBlank { "Skip" } }
                val label = rawLabel.takeIf { it.all { ch -> ch.code < 128 } } ?: "Skip"
                acc.skipTarget = SkipTarget(
                    nodeId = effectiveClickableId,
                    bounds = effectiveClickableBounds,
                    label = label
                )
                acc.skipReason = "text:$label"
            }
            return
        }

        // 4. Text/description ad wait match
        val matchedAdText = textLower in AD_EXACT_LABELS ||
            descLower in AD_EXACT_LABELS ||
            AD_PREFIX_LABELS.any { textLower.startsWith(it) || descLower.startsWith(it) }
        if (matchedAdText && acc.adWaitReason == null) {
            val raw = textTrimmed.ifBlank { descLower }
            val safeReason = raw.takeIf { it.all { ch -> ch.code < 128 } } ?: "ad_label"
            acc.adWaitReason = "text:$safeReason"
        }
    }

    private fun inspectShortsNode(
        shortId: String?,
        textLower: String,
        descLower: String,
        isIgnored: Boolean,
        acc: ScanAccumulator
    ) {
        if (shortId != null && shortId in SHORTS_AD_IDS) {
            acc.shortsAdResourceIdFound = true
            if (acc.shortsAdReason == null) acc.shortsAdReason = shortId
        }

        if (isIgnored) return

        if (textLower in SHORTS_BADGE_EXACT ||
            descLower in SHORTS_BADGE_EXACT ||
            textLower.startsWith("sponsored ·") ||
            textLower.startsWith("ad ·")
        ) {
            acc.shortsAdBadgeFound = true
            if (acc.shortsAdReason == null) acc.shortsAdReason = "Sponsored"
        }

        if (SHORTS_CTA_PREFIXES.any { textLower.startsWith(it) || descLower.startsWith(it) }) {
            acc.shortsAdCtaFound = true
        }
    }

    private fun extractShortId(fullId: String?): String? {
        if (fullId.isNullOrBlank()) return null
        val idx = fullId.indexOf(":id/")
        return if (idx >= 0) fullId.substring(idx + 4).lowercase() else fullId.lowercase()
    }

    private fun isIgnoredId(shortId: String?): Boolean {
        if (shortId == null) return false
        return IGNORED_TEXT_ID_FRAGMENTS.any { shortId.contains(it) }
    }

    private fun isHomeLabel(labelLower: String): Boolean {
        return labelLower == "home" || labelLower == "首页"
    }
}
