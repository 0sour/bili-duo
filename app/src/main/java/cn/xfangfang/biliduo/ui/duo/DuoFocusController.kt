package cn.xfangfang.biliduo.ui.duo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester

/**
 * Shared page-focus coordinator.
 *
 * Pages declare one explicit primary focus target (the item that should own
 * focus when the rail releases into the page, or when an async load finishes
 * without further user input). This replaces Compose's geometry-based search
 * from the rail as well as the fixed 80/120ms delays that pages used to guess
 * when a lazy list had composed.
 *
 * The controller is intentionally small and synchronous on the hot path:
 * - [registerPrimary] is called from each screen's composition.
 * - [requestPrimary] is used when the user presses Right on the app rail.
 * - [notifyUserInteraction] bumps an epoch on every deliberate key/touch so a
 *   late async focus request can tell that the user has already moved on.
 */
object DuoFocusController {
    private var primaryOwner: Any? = null
    private var primaryRequester: FocusRequester? = null

    @Volatile
    private var interactionEpoch: Long = 0L

    fun registerPrimary(owner: Any, requester: FocusRequester) {
        primaryOwner = owner
        primaryRequester = requester
    }

    fun unregisterPrimary(owner: Any, requester: FocusRequester) {
        if (primaryOwner === owner && primaryRequester === requester) {
            primaryOwner = null
            primaryRequester = null
        }
    }

    /** Focuses the current page's declared primary target, if any. */
    fun requestPrimary(): Boolean {
        if (DuoPageFocusGate.railLocked) return false
        val requester = primaryRequester ?: return false
        return runCatching { requester.requestFocus() }.isSuccess
    }

    fun currentPrimary(): FocusRequester? = primaryRequester

    fun interactionEpoch(): Long = interactionEpoch

    fun notifyUserInteraction() {
        interactionEpoch++
    }

    /**
     * Requests [requester] only if the user has not interacted since
     * [sinceEpoch], and the rail lock is not active (unless explicitly allowed).
     * Returns true when the request was accepted.
     */
    fun requestIfUninterrupted(
        requester: FocusRequester?,
        sinceEpoch: Long,
        allowRailLocked: Boolean = false,
    ): Boolean {
        if (requester == null) return false
        if (!allowRailLocked && DuoPageFocusGate.railLocked) return false
        if (interactionEpoch != sinceEpoch) return false
        return runCatching { requester.requestFocus() }.isSuccess
    }

    /**
     * Tries to focus [requester] for a few frames so a node composed by the
     * same state change can attach, without a fixed sleep. Gives up as soon as
     * the user interacts or the rail takes focus back.
     */
    suspend fun awaitFocus(
        requester: FocusRequester?,
        sinceEpoch: Long,
        allowRailLocked: Boolean = false,
        maxFrames: Int = 3,
    ): Boolean {
        if (requester == null) return false
        repeat(maxFrames) { attempt ->
            if (requestIfUninterrupted(requester, sinceEpoch, allowRailLocked)) return true
            if (!allowRailLocked && DuoPageFocusGate.railLocked) return false
            if (interactionEpoch != sinceEpoch) return false
            if (attempt < maxFrames - 1) withFrameNanos { }
        }
        return false
    }
}

/**
 * Registers [requester] as the current screen's primary focus target while
 * this composable is on screen. Owner identity prevents a leaving screen's
 * DisposableEffect from clearing the newly composed destination's target.
 */
@Composable
fun RegisterDuoPrimaryFocus(owner: Any, requester: FocusRequester) {
    DisposableEffect(owner, requester) {
        DuoFocusController.registerPrimary(owner, requester)
        onDispose { DuoFocusController.unregisterPrimary(owner, requester) }
    }
}

/**
 * Focuses a page target after an async state change only when the user has
 * not interacted since [sinceEpoch] and the rail does not own focus.
 */
suspend fun requestDuoFocusWhenReady(
    requester: FocusRequester?,
    sinceEpoch: Long,
    allowRailLocked: Boolean = false,
    maxFrames: Int = 3,
): Boolean = DuoFocusController.awaitFocus(
    requester = requester,
    sinceEpoch = sinceEpoch,
    allowRailLocked = allowRailLocked,
    maxFrames = maxFrames,
)

/**
 * Focuses the opener/primary target after a pop or overlay close. Tries
 * synchronously, then once on the next frame if the node was not attached yet.
 * Never overrides a rail navigation that started in the meantime.
 */
suspend fun requestDuoFocusRestore(
    requester: FocusRequester?,
    allowRailLocked: Boolean = false,
): Boolean {
    if (requester == null) return false
    if (!allowRailLocked && DuoPageFocusGate.railLocked) return false
    if (runCatching { requester.requestFocus() }.isSuccess) return true
    withFrameNanos { }
    if (!allowRailLocked && DuoPageFocusGate.railLocked) return false
    return runCatching { requester.requestFocus() }.isSuccess
}
