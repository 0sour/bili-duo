package cn.xfangfang.biliduo.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class DanmakuClockSpeedTest {

    @Test
    fun pausedPlayerFreezesDanmakuClock() {
        assertEquals(0f, danmakuClockSpeed(isPlaying = false, playbackSpeed = 1f))
        assertEquals(0f, danmakuClockSpeed(isPlaying = false, playbackSpeed = 4f))
    }

    @Test
    fun playingKeepsPlaybackSpeed() {
        assertEquals(1f, danmakuClockSpeed(isPlaying = true, playbackSpeed = 1f))
        assertEquals(2f, danmakuClockSpeed(isPlaying = true, playbackSpeed = 2f))
        assertEquals(4f, danmakuClockSpeed(isPlaying = true, playbackSpeed = 4f))
    }

    @Test
    fun clampsUnusualSpeeds() {
        assertEquals(0.1f, danmakuClockSpeed(isPlaying = true, playbackSpeed = 0f))
        assertEquals(8f, danmakuClockSpeed(isPlaying = true, playbackSpeed = 20f))
    }
}
