package cn.xfangfang.biliduo.ui.player

/** Start warming the next part this long before the current one ends. */
const val NEXT_PREFETCH_BEFORE_END_MS = 12_000L

/** Very short clips are usually one-shot and not worth prefetching. */
const val NEXT_PREFETCH_MIN_DURATION_MS = 30_000L

/**
 * True once playback is close enough to the end that the play URL and danmaku
 * of the next part can be fetched without competing with the current stream.
 */
fun shouldPrefetchNext(positionMs: Long, durationMs: Long): Boolean {
    if (durationMs < NEXT_PREFETCH_MIN_DURATION_MS) return false
    if (positionMs <= 0L) return false
    return positionMs >= durationMs - NEXT_PREFETCH_BEFORE_END_MS &&
        positionMs < durationMs
}
