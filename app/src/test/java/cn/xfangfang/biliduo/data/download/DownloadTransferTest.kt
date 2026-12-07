package cn.xfangfang.biliduo.data.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadTransferTest {

    @Test
    fun partialResponseKeepsRequestedOffset() {
        assertEquals(
            1_024L,
            DownloadTransfer.effectiveStart(1_024L, DownloadTransfer.HTTP_PARTIAL_CONTENT),
        )
    }

    @Test
    fun ignoredRangeRestartsFromZero() {
        assertEquals(0L, DownloadTransfer.effectiveStart(1_024L, 200))
        assertEquals(0L, DownloadTransfer.effectiveStart(0L, 200))
    }

    @Test
    fun expectedTotalAddsTheExistingPrefix() {
        assertEquals(2_024L, DownloadTransfer.expectedTotal(1_024L, 1_000L))
        assertEquals(1_000L, DownloadTransfer.expectedTotal(0L, 1_000L))
        assertEquals(-1L, DownloadTransfer.expectedTotal(1_024L, -1L))
    }

    @Test
    fun completionRequiresTheExactReportedSize() {
        assertTrue(DownloadTransfer.isComplete(2_024L, 2_024L))
        assertFalse(DownloadTransfer.isComplete(1_900L, 2_024L))
        // Chunked responses have no total; do not fail them on size.
        assertTrue(DownloadTransfer.isComplete(1_900L, -1L))
    }
}
