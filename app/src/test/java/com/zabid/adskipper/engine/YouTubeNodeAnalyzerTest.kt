package com.zabid.adskipper.engine

import com.zabid.adskipper.model.DetectionResult
import com.zabid.adskipper.model.NodeBounds
import com.zabid.adskipper.model.UiNodeSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeNodeAnalyzerTest {

    private val analyzer = YouTubeNodeAnalyzer()
    private val ytPkg = "com.google.android.youtube"

    @Test
    fun returnsNonYouTubeForOtherPackages() {
        val root = UiNodeSnapshot(nodeId = 1, text = "Skip Ad", isClickable = true)
        val result = analyzer.analyze("com.android.chrome", root)
        assertEquals(DetectionResult.NonYouTube, result)
    }

    @Test
    fun ignoresNormalVideoWithSkipAndSponsoredInTitleOrComments() {
        val root = UiNodeSnapshot(
            nodeId = 1,
            viewIdResourceName = "com.google.android.youtube:id/watch_while_time_bar_view",
            children = listOf(
                UiNodeSnapshot(
                    nodeId = 2,
                    viewIdResourceName = "com.google.android.youtube:id/title",
                    text = "How to Skip Sponsored Ads on Android",
                    isClickable = true,
                    bounds = NodeBounds(20, 650, 900, 740)
                ),
                UiNodeSnapshot(
                    nodeId = 3,
                    viewIdResourceName = "com.google.android.youtube:id/comment_text",
                    text = "Skip",
                    isClickable = true,
                    bounds = NodeBounds(20, 900, 300, 960)
                )
            )
        )

        val result = analyzer.analyze(ytPkg, root)
        assertEquals(DetectionResult.NormalVideo, result)
    }

    @Test
    fun detectsUnskippableAdByResourceId() {
        val root = UiNodeSnapshot(
            nodeId = 1,
            children = listOf(
                UiNodeSnapshot(
                    nodeId = 2,
                    viewIdResourceName = "com.google.android.youtube:id/ad_progress_text",
                    text = "Ad 1 of 2 · 0:12",
                    bounds = NodeBounds(30, 520, 320, 570)
                )
            )
        )

        val result = analyzer.analyze(ytPkg, root)
        assertTrue(result is DetectionResult.VideoAdWait)
    }

    @Test
    fun detectsSkippableAdByResourceIdAndResolvesClickableParent() {
        val root = UiNodeSnapshot(
            nodeId = 1,
            children = listOf(
                UiNodeSnapshot(
                    nodeId = 10,
                    viewIdResourceName = "com.google.android.youtube:id/skip_ad_button_container",
                    isClickable = true,
                    bounds = NodeBounds(760, 480, 1040, 580),
                    children = listOf(
                        UiNodeSnapshot(
                            nodeId = 11,
                            viewIdResourceName = "com.google.android.youtube:id/skip_ad_button_text",
                            text = "Skip",
                            isClickable = false,
                            bounds = NodeBounds(800, 500, 1000, 560)
                        )
                    )
                )
            )
        )

        val result = analyzer.analyze(ytPkg, root)
        assertTrue(result is DetectionResult.VideoAdSkippable)
        val skippable = result as DetectionResult.VideoAdSkippable
        assertEquals(10, skippable.target.nodeId)
        assertEquals(900f, skippable.target.bounds.centerX, 0.1f)
    }

    @Test
    fun detectsSkippableAdByEnglishTextOnCompactButton() {
        val root = UiNodeSnapshot(
            nodeId = 1,
            children = listOf(
                UiNodeSnapshot(
                    nodeId = 20,
                    className = "android.widget.Button",
                    text = "Skip Ad",
                    isClickable = true,
                    bounds = NodeBounds(750, 460, 1040, 550)
                )
            )
        )

        val result = analyzer.analyze(ytPkg, root)
        assertTrue(result is DetectionResult.VideoAdSkippable)
        assertEquals(20, (result as DetectionResult.VideoAdSkippable).target.nodeId)
    }

    @Test
    fun detectsSkippableAdByChineseText() {
        val root = UiNodeSnapshot(
            nodeId = 1,
            children = listOf(
                UiNodeSnapshot(
                    nodeId = 25,
                    text = "跳过广告",
                    isClickable = true,
                    bounds = NodeBounds(760, 460, 1040, 550)
                )
            )
        )

        val result = analyzer.analyze(ytPkg, root)
        assertTrue(result is DetectionResult.VideoAdSkippable)
        assertEquals(25, (result as DetectionResult.VideoAdSkippable).target.nodeId)
    }

    @Test
    fun detectsNormalShortsAndFindsHomeTab() {
        val root = UiNodeSnapshot(
            nodeId = 1,
            children = listOf(
                UiNodeSnapshot(
                    nodeId = 30,
                    viewIdResourceName = "com.google.android.youtube:id/reel_player_page_container",
                    bounds = NodeBounds(0, 0, 1080, 2100),
                    children = listOf(
                        UiNodeSnapshot(
                            nodeId = 31,
                            text = "@creator_channel",
                            bounds = NodeBounds(40, 1800, 400, 1860)
                        )
                    )
                ),
                UiNodeSnapshot(
                    nodeId = 40,
                    viewIdResourceName = "com.google.android.youtube:id/pivot_bar",
                    bounds = NodeBounds(0, 2100, 1080, 2300),
                    children = listOf(
                        UiNodeSnapshot(
                            nodeId = 41,
                            contentDescription = "Home",
                            isClickable = true,
                            bounds = NodeBounds(0, 2100, 216, 2300)
                        )
                    )
                )
            )
        )

        val result = analyzer.analyze(ytPkg, root)
        assertEquals(DetectionResult.ShortsNormal(homeTabNodeId = 41), result)
    }

    @Test
    fun detectsSponsoredShortsAdInsideShortsContainer() {
        val root = UiNodeSnapshot(
            nodeId = 1,
            children = listOf(
                UiNodeSnapshot(
                    nodeId = 50,
                    viewIdResourceName = "com.google.android.youtube:id/reel_watch_player",
                    bounds = NodeBounds(0, 0, 1080, 2100),
                    children = listOf(
                        UiNodeSnapshot(
                            nodeId = 51,
                            text = "Sponsored",
                            bounds = NodeBounds(40, 1740, 240, 1790)
                        ),
                        UiNodeSnapshot(
                            nodeId = 52,
                            text = "Install",
                            isClickable = true,
                            bounds = NodeBounds(40, 1820, 400, 1920)
                        )
                    )
                )
            )
        )

        val result = analyzer.analyze(ytPkg, root)
        assertTrue(result is DetectionResult.ShortsAd)
    }
}
