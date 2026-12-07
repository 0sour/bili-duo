package cn.xfangfang.biliduo.ui.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackPrefetchTest {

    @Test
    fun startsOnlyInsideTailWindow() {
        val duration = 10 * 60_000L
        assertFalse(shouldPrefetchNext(0L, duration))
        assertFalse(shouldPrefetchNext(duration - NEXT_PREFETCH_BEFORE_END_MS - 1L, duration))
        assertTrue(shouldPrefetchNext(duration - NEXT_PREFETCH_BEFORE_END_MS, duration))
    }

    @Test
    fun ignoresEndedPosition() {
        val duration = 10 * 60_000L
        assertFalse(shouldPrefetchNext(duration, duration))
        assertFalse(shouldPrefetchNext(duration + 1_000L, duration))
    }

    @Test
    fun ignoresUnknownDurationAndShortClips() {
        assertFalse(shouldPrefetchNext(1_000L, 0L))
        assertFalse(shouldPrefetchNext(1_000L, NEXT_PREFETCH_MIN_DURATION_MS - 1L))
    }

    @Test
    fun triggersForShortButValidClip() {
        val duration = NEXT_PREFETCH_MIN_DURATION_MS
        assertTrue(shouldPrefetchNext(duration - 1_000L, duration))
    }
}
