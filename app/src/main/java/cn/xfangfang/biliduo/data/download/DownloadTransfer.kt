package cn.xfangfang.biliduo.data.download

/**
 * Pure helpers for resumable range downloads.
 *
 * A CDN that ignores `Range` answers `200 OK` with the whole file. Appending
 * that body to the already downloaded prefix duplicated bytes and corrupted
 * the file, so the transfer must restart from zero when [effectiveStart]
 * returns 0 for a partial request.
 */
object DownloadTransfer {

    const val HTTP_PARTIAL_CONTENT = 206

    /** Where the body actually starts, given the requested offset and status. */
    fun effectiveStart(requestedStart: Long, statusCode: Int): Long {
        val start = requestedStart.coerceAtLeast(0L)
        return if (start > 0L && statusCode == HTTP_PARTIAL_CONTENT) start else 0L
    }

    /** Total file size when the server reports a length; -1 when unknown. */
    fun expectedTotal(effectiveStart: Long, contentLength: Long): Long {
        if (contentLength <= 0L) return -1L
        return effectiveStart.coerceAtLeast(0L) + contentLength
    }

    /** True when the final file matches the server-reported total. */
    fun isComplete(fileSize: Long, expectedTotal: Long): Boolean =
        expectedTotal <= 0L || fileSize == expectedTotal
}
