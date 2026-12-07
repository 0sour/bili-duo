package cn.xfangfang.biliduo.ui.player

import cn.xfangfang.biliduo.data.model.VideoShotData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoShotMathTest {

    private fun data(
        index: List<Int> = List(150) { it * 10 },
        sheets: Int = 2,
    ) = VideoShotData(
        image = List(sheets) { "//i0.hdslb.com/bfs/videoshot/$it.jpg" },
        index = index,
        imgXLen = 10,
        imgYLen = 10,
        imgXSize = 160,
        imgYSize = 90,
    )

    @Test
    fun picksNearestFrame() {
        val d = data()
        // Frame 1 is at 10s, frame 2 at 20s.
        assertEquals(1, videoShotFrameAt(d, 14_000L)?.let { it.srcX / 160 })
        assertEquals(2, videoShotFrameAt(d, 16_000L)?.let { it.srcX / 160 })
    }

    @Test
    fun mapsRowAndColumnWithinSheet() {
        val d = data()
        val first = videoShotFrameAt(d, 0L)
        assertEquals(0, first?.sheet)
        assertEquals(0, first?.srcX)
        assertEquals(0, first?.srcY)

        val ninth = videoShotFrameAt(d, 90_000L)
        assertEquals(0, ninth?.sheet)
        assertEquals(9 * 160, ninth?.srcX)
        assertEquals(0, ninth?.srcY)

        val tenth = videoShotFrameAt(d, 100_000L)
        assertEquals(0, tenth?.sheet)
        assertEquals(0, tenth?.srcX)
        assertEquals(90, tenth?.srcY)
    }

    @Test
    fun switchesToSecondSheet() {
        val frame = videoShotFrameAt(data(), 1_000_000L)
        assertEquals(1, frame?.sheet)
        assertEquals(0, frame?.srcX)
        assertEquals(0, frame?.srcY)
    }

    @Test
    fun clampsBeforeFirstAndAfterLast() {
        val first = videoShotFrameAt(data(index = listOf(5, 15, 25)), 0L)
        assertEquals(0, first?.let { it.srcX / 160 })
        val last = videoShotFrameAt(data(index = listOf(5, 15, 25)), 10_000_000L)
        assertEquals(2, last?.let { it.srcX / 160 })
    }

    @Test
    fun returnsNullWhenFrameHasNoSheet() {
        val d = data(index = List(250) { it * 10 }, sheets = 2)
        assertNull(videoShotFrameAt(d, 2_450_000L))
    }

    @Test
    fun rejectsMalformedMetadata() {
        assertNull(videoShotFrameAt(data().copy(index = null), 1_000L))
        assertNull(videoShotFrameAt(data().copy(image = null), 1_000L))
        assertNull(videoShotFrameAt(data().copy(imgXLen = 0), 1_000L))
        assertNull(videoShotFrameAt(data().copy(imgYSize = null), 1_000L))
    }

    @Test
    fun resolvesProtocolRelativeSheetUrls() {
        assertEquals(
            "https://i0.hdslb.com/bfs/videoshot/0.jpg",
            data().resolvedImages.first(),
        )
    }
}
