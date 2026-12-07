package cn.xfangfang.biliduo.data.live

/** First retry waits 1s, then doubles up to 30s. */
const val LIVE_RECONNECT_BASE_MS = 1_000L
const val LIVE_RECONNECT_MAX_MS = 30_000L

/**
 * Exponential reconnect delay. A fixed 3s loop hammered the chat server when
 * auth failed or the network was down; backoff keeps retries bounded.
 *
 * @param attempt 0 for the first failure, 1 for the second, ...
 */
fun liveReconnectDelayMs(attempt: Int): Long {
    val exponent = attempt.coerceIn(0, 5)
    return (LIVE_RECONNECT_BASE_MS shl exponent).coerceAtMost(LIVE_RECONNECT_MAX_MS)
}
