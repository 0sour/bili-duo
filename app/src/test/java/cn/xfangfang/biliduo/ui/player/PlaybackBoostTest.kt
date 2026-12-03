package cn.xfangfang.biliduo.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackBoostTest {

    @Test
    fun startsAtTwoTimes() {
        assertEquals(2f, PLAYER_BOOST_START_SPEED)
    }

    @Test
    fun slowLadderStartsAndFloorsAtHalfSpeed() {
        assertEquals(0.75f, PLAYER_SLOW_START_SPEED)
        assertEquals(0.5f, PLAYER_SLOW_MIN_SPEED)
    }

    @Test
    fun stepsUpToFourTimes() {
        assertEquals(3f, nextPlaybackBoostSpeed(2f))
        assertEquals(4f, nextPlaybackBoostSpeed(3f))
    }

    @Test
    fun stepsDownToHalfSpeed() {
        assertEquals(0.5f, nextPlaybackSlowSpeed(0.75f))
        assertEquals(0.5f, nextPlaybackSlowSpeed(0.5f))
    }

    @Test
    fun clampsAtCap() {
        assertEquals(4f, nextPlaybackBoostSpeed(4f))
        assertEquals(4f, nextPlaybackBoostSpeed(4.5f))
        assertEquals(PLAYER_BOOST_MAX_SPEED, nextPlaybackBoostSpeed(3.9f))
    }

    @Test
    fun seekHoldRateIsPositive() {
        assertTrue(PLAYER_SEEK_STEP_MS > 0L)
        assertTrue(PLAYER_SEEK_INTERVAL_MS > 0L)
    }
}
