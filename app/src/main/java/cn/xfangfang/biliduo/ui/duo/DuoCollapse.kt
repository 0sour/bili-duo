package cn.xfangfang.biliduo.ui.duo

import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Runs a UI-delayed action on the main thread even if the screen leaves
 * composition during the delay. Used so a collapse animation can play before
 * the underlying list data is actually removed.
 */
object DuoDeferred {
    private val handler = Handler(Looper.getMainLooper())

    fun runAfter(delayMs: Long, action: () -> Unit) {
        handler.postDelayed(action, delayMs)
    }
}

/**
 * Height+fade collapse for a row that is about to be removed from a list.
 * The row stays composed while the caller defers data removal by
 * [DuoMotion.COLLAPSE_MS], so the collapse really animates. If the flag turns
 * false again (e.g. the request failed and the row stays in the list), the row
 * expands back. The caller must disable the row's focus/click handlers while
 * `removing` is true so focus can already sit on the next row.
 */
@Composable
fun DuoCollapsibleRow(
    removing: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = rememberDuoReduceMotion()
    val visibleState = remember { MutableTransitionState(true) }
    LaunchedEffect(removing, reduceMotion) {
        visibleState.targetState = !removing
    }
    AnimatedVisibility(
        visibleState = visibleState,
        modifier = modifier,
        enter = EnterTransition.None,
        exit = shrinkVertically(
            animationSpec = tween(if (reduceMotion) 0 else DuoMotion.COLLAPSE_MS),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(
            animationSpec = tween(if (reduceMotion) 0 else DuoMotion.SCRIM_MS),
        ),
    ) {
        content()
    }
}
