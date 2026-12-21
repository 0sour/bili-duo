package cn.xfangfang.biliduo.ui.duo

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

/**
 * Shared motion tokens for Bili-Duo (see docs/ui/mockups/motion-system.html
 * and DESIGN_SYSTEM §10). Durations are intentionally short so 120Hz input
 * never feels blocked by an animation.
 */
object DuoMotion {
    const val FOCUS_MS = 120
    const val PRESS_MS = 80
    const val RELEASE_MS = 140
    const val STATE_MS = 160
    const val PAGE_MS = 180
    const val PUSH_MS = 200
    const val SCRIM_MS = 140
    const val DIALOG_MS = 160
    const val SHEET_MS = 220
    const val PROGRESS_MS = 250
    const val COLLAPSE_MS = 160
    const val RAIL_MS = 180
    const val SKELETON_MS = 1000
}

/**
 * True when the system animator duration scale is 0. Continuous or decorative
 * animation should then switch instantly instead of running a loop.
 */
@Composable
fun rememberDuoReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Scales a pressable control to 0.97 while pressed (80ms down, 140ms release).
 * Place it before background/clip so the whole control shrinks, and share the
 * same [interactionSource] with [duoClickable].
 */
fun Modifier.duoPressEffect(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberDuoReduceMotion()
    val target = if (enabled && pressed && !reduceMotion) 0.97f else 1f
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else if (pressed) DuoMotion.PRESS_MS else DuoMotion.RELEASE_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "duoPressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}


/**
 * One-shot entry progress (0 -> 1) for modal dialogs/sheets. Callers multiply
 * the scrim alpha and apply scale/alpha +graphicsLayer. Duration honours the
 * system animator scale.
 */
@Composable
fun rememberDuoEnterProgress(durationMs: Int = DuoMotion.DIALOG_MS): Float {
    val reduceMotion = rememberDuoReduceMotion()
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else durationMs,
            easing = FastOutSlowInEasing,
        ),
        label = "duoModalEnter",
    )
    return progress
}


/**
 * Smooths a continuously updated fraction (playback progress, download
 * progress) with the 250ms progress token. Reset [resetKey] when the item
 * changes so a new video snaps instead of sweeping from the previous one.
 */
@Composable
fun rememberDuoAnimatedProgress(
    target: Float,
    resetKey: Any? = Unit,
    durationMs: Int = DuoMotion.PROGRESS_MS,
): Float {
    val reduceMotion = rememberDuoReduceMotion()
    val progress = remember(resetKey) { Animatable(target) }
    LaunchedEffect(target, reduceMotion, resetKey) {
        if (reduceMotion) {
            progress.snapTo(target)
        } else {
            progress.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }
    return progress.value
}

/** One-pass shimmer progress for first-load skeletons (0 -> 1 over 1000ms). */
@Composable
fun rememberDuoShimmerProgress(): Float {
    val reduceMotion = rememberDuoReduceMotion()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DuoMotion.SKELETON_MS,
                    easing = LinearEasing,
                ),
            )
        }
    }
    return progress.value
}

/**
 * Skeleton fill with a single diagonal sweep highlight. Draws only (no layout
 * animation), so it is safe inside lazy grids.
 */
fun Modifier.duoShimmer(
    progress: Float,
    shape: Shape,
    base: Color,
    highlight: Color,
): Modifier = composed {
    this
        .clip(shape)
        .drawBehind {
            drawRect(base)
            if (progress in 0f..1f) {
                val span = size.width * 0.55f
                val sweep = -span + progress * (size.width + span)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, highlight, Color.Transparent),
                        start = Offset(sweep, 0f),
                        end = Offset(sweep + span, size.height),
                    ),
                    topLeft = Offset(sweep, 0f),
                    size = Size(span, size.height),
                )
            }
        }
}
