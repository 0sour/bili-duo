package cn.xfangfang.biliduo.ui.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmakuAlignmentTest {

    @Test
    fun ordinaryPauseResumeKeepsTimeline() {
        assertFalse(shouldRealignDanmaku(playerPositionMs = 60_000L, dfmTimeMs = 59_900L))
    }

    @Test
    fun seekWhilePausedRealigns() {
        assertTrue(shouldRealignDanmaku(playerPositionMs = 120_000L, dfmTimeMs = 60_000L))
    }

    @Test
    fun playerMovedWhileDfmWasFrozenRealigns() {
        assertTrue(shouldRealignDanmaku(playerPositionMs = 65_000L, dfmTimeMs = 60_000L))
    }

    @Test
    fun droppedPauseMessageIsDetectedByClockDifference() {
        assertTrue(shouldRealignDanmaku(playerPositionMs = 90_000L, dfmTimeMs = 60_000L))
    }

    @Test
    fun smallDiscontinuityDoesNotRelayout() {
        assertFalse(shouldRealignDanmaku(playerPositionMs = 60_300L, dfmTimeMs = 60_100L))
    }
}
