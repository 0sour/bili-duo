package cn.xfangfang.biliduo.ui.player

/** First level of the persistent R3 fast-forward boost. */
const val PLAYER_BOOST_START_SPEED = 2f

/** Highest boost level the fast-forward ladder may reach. */
const val PLAYER_BOOST_MAX_SPEED = 4f

/** First level of the persistent L3 slow-down ladder. */
const val PLAYER_SLOW_START_SPEED = 0.75f

/** Lowest speed the slow-down ladder may reach. */
const val PLAYER_SLOW_MIN_SPEED = 0.5f

/**
 * While L2/R2 is held the controller pauses and scans by sync points: the
 * requested step is [scrubStepMs], but the actual jump snaps to the
 * next/previous keyframe (`NEXT_SYNC` / `PREVIOUS_SYNC`), the same fast-seek
 * approach as mpv/VLC and Telegram's ExoPlayer player. Each step waits for its
 * rendered frame, then waits [PLAYER_SEEK_INTERVAL_MS] so the picture is
 * visible; the progress bar only moves when its frame does. Playback resumes
 * on release.
 *
 * The step grows while the key is held (4s -> 8s -> 15s). A constant 3s step
 * meant a decoder flush, a CDN read and a rendered-frame wait every ~3s of
 * content, which felt like "loading" stutter during a long hold. Accelerating
 * reduces the number of seeks while still allowing fine 4s nudges at the
 * start.
 */
const val PLAYER_SEEK_STEP_MS = 4_000L
const val PLAYER_SEEK_FAST_STEP_MS = 8_000L
const val PLAYER_SEEK_FASTEST_STEP_MS = 15_000L
const val PLAYER_SEEK_ACCEL_AFTER_MS = 1_200L
const val PLAYER_SEEK_ACCEL2_AFTER_MS = 2_800L
const val PLAYER_SEEK_INTERVAL_MS = 60L

/** Step for a hold that has lasted [heldMs]; non-decreasing. */
fun scrubStepMs(heldMs: Long): Long = when {
    heldMs < PLAYER_SEEK_ACCEL_AFTER_MS -> PLAYER_SEEK_STEP_MS
    heldMs < PLAYER_SEEK_ACCEL2_AFTER_MS -> PLAYER_SEEK_FAST_STEP_MS
    else -> PLAYER_SEEK_FASTEST_STEP_MS
}

/**
 * Next persistent fast-forward level: 2x -> 3x -> 4x.
 * The result is clamped, so pressing the speed key again at the cap is a no-op.
 */
fun nextPlaybackBoostSpeed(current: Float): Float =
    (current + 1f).coerceAtMost(PLAYER_BOOST_MAX_SPEED)

/**
 * Next persistent slow-down level: 0.75x -> 0.5x.
 * The result is clamped, so pressing the slow key again at the floor is a no-op.
 */
fun nextPlaybackSlowSpeed(current: Float): Float =
    (current - 0.25f).coerceAtLeast(PLAYER_SLOW_MIN_SPEED)
