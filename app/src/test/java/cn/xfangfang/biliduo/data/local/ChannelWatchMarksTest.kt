package cn.xfangfang.biliduo.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChannelWatchMarksTest {
    @Test fun ignoreAccidentalStartsAndUnknownDuration() {
        assertNull(ChannelWatchMarks.fraction(4, 100))
        assertNull(ChannelWatchMarks.fraction(5, 0))
        assertNull(ChannelWatchMarks.fraction(-1, 100))
    }

    @Test fun completionMatchesResumeThreshold() {
        assertEquals(0.05f, ChannelWatchMarks.fraction(5, 100))
        assertEquals(0.94f, ChannelWatchMarks.fraction(94, 100))
        assertEquals(1f, ChannelWatchMarks.fraction(95, 100))
        assertEquals(1f, ChannelWatchMarks.fraction(105, 100))
        assertEquals(1f, ChannelWatchMarks.fraction(3, 3))
    }
}
