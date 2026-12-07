package cn.xfangfang.biliduo.ui.player

import cn.xfangfang.biliduo.data.model.VideoShotData
import kotlin.math.abs

/** One 160x90 tile inside a videoshot sprite sheet. */
data class VideoShotFrame(
    val sheet: Int,
    val srcX: Int,
    val srcY: Int,
    val width: Int,
    val height: Int,
)

/**
 * Map a playback position to the closest sprite tile.
 *
 * `index` is in seconds and ascending, with occasional duplicate zeroes at
 * the start. The sheets are filled row-major: frame 0 is top-left, frame
 * `imgXLen` starts the second row, and frame `imgXLen * imgYLen` starts the
 * next sheet. Returns null for missing/inconsistent metadata or when the
 * frame points past the available sheets.
 */
fun videoShotFrameAt(data: VideoShotData, positionMs: Long): VideoShotFrame? {
    val index = data.index ?: return null
    val xLen = data.imgXLen ?: return null
    val yLen = data.imgYLen ?: return null
    val xSize = data.imgXSize ?: return null
    val ySize = data.imgYSize ?: return null
    if (index.isEmpty() || xLen <= 0 || yLen <= 0 || xSize <= 0 || ySize <= 0) return null
    val sheets = data.resolvedImages
    if (sheets.isEmpty()) return null

    val perSheet = xLen.toLong() * yLen.toLong()
    if (perSheet <= 0L) return null
    val seconds = (positionMs.coerceAtLeast(0L) / 1000L)
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toInt()

    // Last entry whose timestamp is <= the target. The endpoint's list is
    // sorted, so binary search is safe even for long videos.
    var low = 0
    var high = index.lastIndex
    var atOrBefore = 0
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (index[mid] <= seconds) {
            atOrBefore = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    val next = atOrBefore + 1
    val frame = if (
        next <= index.lastIndex &&
        abs(index[next].toLong() - seconds) < abs(index[atOrBefore].toLong() - seconds)
    ) {
        next
    } else {
        atOrBefore
    }

    val sheet = (frame.toLong() / perSheet).toInt()
    if (sheet !in sheets.indices) return null
    val tile = (frame.toLong() % perSheet).toInt()
    return VideoShotFrame(
        sheet = sheet,
        srcX = (tile % xLen) * xSize,
        srcY = (tile / xLen) * ySize,
        width = xSize,
        height = ySize,
    )
}
