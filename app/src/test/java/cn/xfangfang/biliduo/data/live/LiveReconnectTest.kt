package cn.xfangfang.biliduo.data.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveReconnectTest {

    @Test
    fun firstRetryIsOneSecond() {
        assertEquals(1_000L, liveReconnectDelayMs(0))
    }

    @Test
    fun delayDoublesAndCaps() {
        assertEquals(2_000L, liveReconnectDelayMs(1))
        assertEquals(4_000L, liveReconnectDelayMs(2))
        assertEquals(8_000L, liveReconnectDelayMs(3))
        assertEquals(16_000L, liveReconnectDelayMs(4))
        assertEquals(LIVE_RECONNECT_MAX_MS, liveReconnectDelayMs(5))
        assertEquals(LIVE_RECONNECT_MAX_MS, liveReconnectDelayMs(50))
    }

    @Test
    fun delayNeverShrinks() {
        var previous = 0L
        for (attempt in 0..20) {
            val delay = liveReconnectDelayMs(attempt)
            assertTrue(delay >= previous)
            assertTrue(delay in LIVE_RECONNECT_BASE_MS..LIVE_RECONNECT_MAX_MS)
            previous = delay
        }
    }
}
