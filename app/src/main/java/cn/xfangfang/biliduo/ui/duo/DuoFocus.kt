package cn.xfangfang.biliduo.ui.duo



import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import cn.xfangfang.biliduo.data.local.GamepadStyleStore
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import cn.xfangfang.biliduo.duo.DuoImeState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.xfangfang.biliduo.duo.DuoSessionViewModel

import androidx.compose.runtime.Stable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BarBg: Color @Composable get() = DuoTheme.colors.surface1
private val BarText: Color @Composable get() = DuoTheme.colors.text
private val Accent: Color @Composable get() = DuoTheme.colors.pinkInk
private val Muted: Color @Composable get() = DuoTheme.colors.tertiary

/**
 * While the app rail owns focus after a navigation, destination pages must not
 * pull focus into their first card/row. Several pages request that focus from
 * a delayed LaunchedEffect, which previously caused the ring to flash on the
 * page and then jump back to the rail. [DuoRailFocusState] toggles this flag
 * synchronously, and [requestPageFocus] is the guarded entry point.
 */
object DuoPageFocusGate {
    @Volatile
    var railLocked: Boolean = false
}

/** Requests page focus unless a rail navigation still owns it. */
fun FocusRequester.requestPageFocus() {
    if (DuoPageFocusGate.railLocked) return
    runCatching { requestFocus() }
}

/**
 * Restores focus to the control that opened an overlay.
 *
 * Try synchronously first: the opener usually remains composed while the
 * overlay is removed, so a quick D-pad press immediately after B must move
 * from that row instead of being swallowed by a delayed focus request. Only
 * retry on the next frame if the node was not attached yet; long 80/260/300ms
 * retries used to snap the ring back after the user had already moved.
 */
fun restoreDuoFocusNow(target: FocusRequester?): Boolean =
    target != null && runCatching { target.requestFocus() }.isSuccess

suspend fun restoreDuoFocus(target: FocusRequester?) {
    if (restoreDuoFocusNow(target)) return
    withFrameNanos { }
    restoreDuoFocusNow(target)
}

/** Page-level restore that must not pull focus away from a locked app rail. */
fun restoreDuoPageFocusNow(target: FocusRequester?): Boolean {
    if (DuoPageFocusGate.railLocked) return true
    return restoreDuoFocusNow(target)
}

suspend fun restoreDuoPageFocus(target: FocusRequester?) {
    if (DuoPageFocusGate.railLocked) return
    if (restoreDuoFocusNow(target)) return
    withFrameNanos { }
    if (DuoPageFocusGate.railLocked) return
    restoreDuoFocusNow(target)
}

/** Non-suspending close-path entry point for page screens. */
fun restoreDuoPageFocusLater(target: FocusRequester?, scope: CoroutineScope) {
    if (restoreDuoPageFocusNow(target)) return
    scope.launch { restoreDuoPageFocus(target) }
}

/**
 * bili-duo focus indicator: a thin white ring outside the content with a dark
 * separator edge, leaving a 4dp gap so the ring never covers text or artwork.
 *
 * The ring is drawn outside the measured bounds, so this modifier must be
 * placed *before* any `clip(...)` in the chain; otherwise the clip layer hides
 * the ring. See docs/ui/INPUT_AND_FOCUS.md.
 *
 * [focused] lets a wrapper own the focus target while this node only draws the
 * ring. Scrollable lists use that to keep transparent clearance inside the
 * focus bounds, so focus-driven scrolling cannot clip the ring at an edge.
 */
fun Modifier.duoFocusRing(
    shape: Shape = RoundedCornerShape(8.dp),
    enabled: Boolean = true,
    focused: Boolean? = null,
): Modifier = composed {
    var localFocused by remember { mutableStateOf(false) }
    val isFocused = focused ?: localFocused
    // Fade in to make focus easy to follow, but drop the ring immediately when
    // focus leaves. A 120ms fade-out left a ghost ring on the previous rail
    // item/page while the new one was already highlighted, which read as the
    // indicator flashing to the wrong place.
    val progress = remember { Animatable(0f) }
    val themeColors = DuoTheme.colors
    val reduceMotion = rememberDuoReduceMotion()
    LaunchedEffect(enabled, isFocused, reduceMotion) {
        if (enabled && isFocused) {
            if (reduceMotion) {
                progress.snapTo(1f)
            } else {
                progress.animateTo(1f, tween(durationMillis = DuoMotion.FOCUS_MS))
            }
        } else {
            progress.snapTo(0f)
        }
    }
    this
        .then(
            if (focused == null) {
                Modifier.onFocusChanged { localFocused = it.isFocused }
            } else {
                Modifier
            },
        )
        .drawWithContent {
            drawContent()
            val ringAlpha = progress.value
            if (ringAlpha <= 0.01f) return@drawWithContent
            val gap = 4.dp.toPx()
            val ringWidth = 1.5.dp.toPx()
            val edgeWidth = 3.5.dp.toPx()

            fun outlineAt(expand: Float) = shape.createOutline(
                Size(size.width + expand * 2f, size.height + expand * 2f),
                layoutDirection,
                this,
            )

            // The halo separates the ring from busy covers; the ring inverts
            // with the theme (white on dark, ink on light).
            translate(-gap, -gap) {
                drawFocusOutline(
                    outline = outlineAt(gap),
                    color = themeColors.focusHalo.copy(alpha = 0.55f * ringAlpha),
                    strokeWidth = edgeWidth,
                )
                drawFocusOutline(
                    outline = outlineAt(gap),
                    color = themeColors.focusRing.copy(alpha = 0.96f * ringAlpha),
                    strokeWidth = ringWidth,
                )
            }
        }
}

private fun DrawScope.drawFocusOutline(
    outline: Outline,
    color: Color,
    strokeWidth: Float,
) {
    when (outline) {
        is Outline.Rectangle -> drawRect(
            color = color,
            topLeft = outline.rect.topLeft,
            size = outline.rect.size,
            style = Stroke(width = strokeWidth),
        )
        is Outline.Rounded -> drawPath(
            path = Path().apply { addRoundRect(outline.roundRect) },
            color = color,
            style = Stroke(width = strokeWidth),
        )
        is Outline.Generic -> drawPath(
            path = outline.path,
            color = color,
            style = Stroke(width = strokeWidth),
        )
    }
}

/**
 * A clickable that is also a D-pad focus target and activates on center/Enter.
 * Compose's plain clickable does not expose a focus target in this setup, so
 * TV-style controls need an explicit focusable + key handler.
 */
fun Modifier.duoClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    duoClickable(enabled, interactionSource, onClick)
}

/**
 * Same as [duoClickable] while letting the caller observe press state (for
 * [duoPressEffect]) through a shared [MutableInteractionSource].
 */
fun Modifier.duoClickable(
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
): Modifier = composed {
    val requester = remember { FocusRequester() }
    this
        .onKeyEvent { event ->
            if (enabled && event.type == KeyEventType.KeyDown && isActivationKey(event.key)) {
                DuoFocusController.notifyUserInteraction()
                onClick()
                true
            } else {
                false
            }
        }
        .focusRequester(requester)
        .focusable(enabled)
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
        ) {
            // Touch and gamepad share one focus model: clicking a focusable
            // control moves the ring there before running its action. Pure
            // scrolling never reaches onClick, so it leaves focus untouched.
            runCatching { requester.requestFocus() }
            DuoFocusController.notifyUserInteraction()
            onClick()
        }
}

@Stable
class DuoTextFieldState(initiallyEditing: Boolean = false) {
    var editing by mutableStateOf(initiallyEditing)
}

@Composable
fun rememberDuoTextFieldState(initiallyEditing: Boolean = false): DuoTextFieldState =
    remember { DuoTextFieldState(initiallyEditing) }

/**
 * Shows the IME after a gate field has focus. The first show right after a cold
 * start can be rejected while the Presentation updates its IME visibility, so
 * retry twice. B increments [DuoImeState.generation] and cancels the retries.
 */
internal suspend fun showDuoIme(
    keyboard: SoftwareKeyboardController?,
    generation: Int,
    initialDelayMs: Long = 60L,
) {
    delay(initialDelayMs)
    if (!DuoImeState.shown || generation != DuoImeState.generation) return
    keyboard?.show()
    for (wait in longArrayOf(300L, 600L)) {
        delay(wait)
        if (!DuoImeState.shown || generation != DuoImeState.generation) return
        keyboard?.show()
    }
}

/**
 * Wraps a text field with a focus-only overlay. The field is disabled while
 * the overlay owns focus; A/Enter or a tap swaps in the real editable field,
 * which starts a fresh input session. This avoids both the focus-time IME
 * flash and the "show() does nothing after hide()" session problem.
 *
 * [content] receives the current editing state, whether the gate currently
 * owns focus, and the modifier to apply to the real text field.
 */
@Composable
fun DuoTextFieldGate(
    state: DuoTextFieldState,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    downFocus: FocusRequester? = null,
    onGateFocusChanged: (Boolean) -> Unit = {},
    content: @Composable (editing: Boolean, gateFocused: Boolean, fieldModifier: Modifier) -> Unit,
) {
    var gateFocused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(state.editing) {
        if (state.editing && enabled) {
            DuoImeState.onShown()
            val generation = DuoImeState.generation
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
            showDuoIme(keyboard, generation, initialDelayMs = 44L)
        }
    }
    var fieldWasFocused by remember { mutableStateOf(false) }
    val fieldModifier = Modifier
        .then(if (state.editing) Modifier.focusRequester(focusRequester) else Modifier)
        .then(
            if (state.editing) {
                Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press) DuoImeState.onShown()
                        }
                    }
                }
            } else {
                Modifier
            }
        )
        .onFocusChanged {
            if (it.isFocused) {
                fieldWasFocused = true
            } else if (fieldWasFocused) {
                fieldWasFocused = false
                state.editing = false
            }
        }
        .onPreviewKeyEvent { event ->
            if (state.editing && event.type == KeyEventType.KeyDown &&
                (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
            ) {
                DuoImeState.onShown()
                keyboard?.show()
                true
            } else {
                false
            }
        }
    Box(modifier = modifier) {
        content(state.editing, gateFocused, fieldModifier)
        if (!state.editing && enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .focusRequester(focusRequester)
                    .duoTextFieldNavigation()
                    .then(
                        if (downFocus != null) {
                            Modifier.focusProperties { down = downFocus }
                        } else {
                            Modifier
                        }
                    )
                    .onFocusChanged {
                        gateFocused = it.isFocused
                        onGateFocusChanged(it.isFocused)
                    }
                    .duoClickable {
                        state.editing = true
                        DuoImeState.onShown()
                    },
            )
        }
    }
}

/**
 * Lets a single-line text field release Up/Down so the D-pad can leave it.
 * BasicTextField otherwise consumes these keys for cursor movement and traps
 * gamepad focus inside forms/search fields.
 */
fun Modifier.duoTextFieldNavigation(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionUp -> {
                focusManager.moveFocus(FocusDirection.Up)
                true
            }
            Key.DirectionDown -> {
                focusManager.moveFocus(FocusDirection.Down)
                true
            }
            else -> false
        }
    }
}

/**
 * Page-level shoulder shortcuts: L1/R1 move to the previous/next top tab and
 * L2/R2 to the previous/next secondary row (live areas, dynamic filters,
 * dynamic UP filters...). Apply to the page root: the preview handler sees the
 * event before the focused child, so it works wherever focus currently sits.
 *
 * `InputRouter` swallows auto-repeat for these keys, so holding a shoulder
 * button advances exactly one step.
 */
internal fun interface DuoShoulderEntry {
    fun handle(key: Key): Boolean
}

private class DuoShoulderActions(
    val onPreviousTab: (() -> Unit)?,
    val onNextTab: (() -> Unit)?,
    val onPreviousSection: (() -> Unit)?,
    val onNextSection: (() -> Unit)?,
) {
    fun handle(key: Key): Boolean {
        val action: (() -> Unit)? = when (key) {
            Key.ButtonL1 -> onPreviousTab
            Key.ButtonR1 -> onNextTab
            Key.ButtonL2 -> onPreviousSection
            Key.ButtonR2 -> onNextSection
            else -> null
        }
        if (action == null) return false
        action()
        return true
    }
}

/**
 * The page root normally receives L1/R1 through its focus tree. When the app
 * rail owns focus the page is outside that tree, so MainScreen forwards the
 * shoulder keys to the most recently composed page.
 */
internal object DuoShoulderDispatcher {
    private val entries = mutableListOf<DuoShoulderEntry>()

    fun push(entry: DuoShoulderEntry) {
        entries.add(entry)
    }

    fun remove(entry: DuoShoulderEntry) {
        entries.remove(entry)
    }

    fun dispatch(key: Key): Boolean = entries.lastOrNull()?.handle(key) ?: false
}

fun Modifier.duoTabCycling(
    onPreviousTab: (() -> Unit)? = null,
    onNextTab: (() -> Unit)? = null,
    onPreviousSection: (() -> Unit)? = null,
    onNextSection: (() -> Unit)? = null,
): Modifier = composed {
    val latest = rememberUpdatedState(
        DuoShoulderActions(
            onPreviousTab = onPreviousTab,
            onNextTab = onNextTab,
            onPreviousSection = onPreviousSection,
            onNextSection = onNextSection,
        )
    )
    DisposableEffect(Unit) {
        val entry = DuoShoulderEntry { key -> latest.value.handle(key) }
        DuoShoulderDispatcher.push(entry)
        onDispose { DuoShoulderDispatcher.remove(entry) }
    }
    this.onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val action: (() -> Unit)? = when (event.key) {
            Key.ButtonL1 -> onPreviousTab
            Key.ButtonR1 -> onNextTab
            Key.ButtonL2 -> onPreviousSection
            Key.ButtonR2 -> onNextSection
            else -> null
        }
        if (action == null) {
            false
        } else {
            action()
            true
        }
    }
}

/**
 * Adds a focus target + center/Enter activation without adding another touch
 * clickable. Use this when the caller already has its own click handling.
 */
fun Modifier.duoFocusable(
    enabled: Boolean = true,
    onActivate: () -> Unit,
): Modifier = composed {
    this
        .onKeyEvent { event ->
            if (enabled && event.type == KeyEventType.KeyDown && isActivationKey(event.key)) {
                onActivate()
                true
            } else {
                false
            }
        }
        .focusable(enabled)
}

private fun isActivationKey(key: Key): Boolean =
    key == Key.DirectionCenter ||
        key == Key.Enter ||
        key == Key.NumPadEnter ||
        key == Key.Spacebar

@Composable
fun DuoModeBar(
    session: DuoSessionViewModel,
    enabled: Boolean,
    pageHint: String? = null,
) {
    val overlay by session.overlay.collectAsState()
    val hintOverride by session.hintOverride.collectAsState()
    val playerActive by session.playerActive.collectAsState()
    val gamepadConnected by session.gamepadConnected.collectAsState()
    val gamepadStyle by GamepadStyleStore.style.collectAsState()

    val label = when {
        !enabled -> "单屏模式 · 触摸操作"
        !gamepadConnected -> "手柄未连接 · 触屏操作"
        overlay != null -> "菜单"
        !playerActive -> "浏览"
        else -> "播放控制"
    }
    val middle = when {
        !enabled || !gamepadConnected -> null
        overlay != null -> "${gamepadStyle.backLabel} 关闭 · 方向键选择"
        !playerActive -> "${gamepadStyle.backLabel} 返回"
        else -> "${gamepadStyle.backLabel} 返回"
    }
    val right = when {
        !enabled || !gamepadConnected -> null
        overlay != null -> "${gamepadStyle.confirmLabel} 确认"
        !playerActive -> "${gamepadStyle.confirmLabel} 确认"
        else -> "${gamepadStyle.confirmLabel} 确认"
    }
    val dotColorTarget = when {
        !enabled || !gamepadConnected -> Muted
        overlay != null -> Color(0xFFFFC65C)
        !playerActive -> Color(0xFF6FB7FF)
        else -> Accent
    }
    val dotColor by animateColorAsState(
        targetValue = dotColorTarget,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "modeBarDot",
    )
    val contextHint = when {
        !enabled || !gamepadConnected -> null
        // The modal itself already prints its own B/A and direction hints;
        // don't show a stale page hint behind it.
        overlay != null -> null
        else -> (hintOverride ?: pageHint)?.takeIf { it.isNotBlank() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(BarBg)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).background(dotColor, CircleShape))
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            color = BarText,
            fontSize = 10.sp,
            maxLines = 1,
        )
        Spacer(Modifier.width(8.dp))
        if (contextHint != null) {
            GamepadHintText(
                text = contextHint,
                style = gamepadStyle,
                color = Muted,
                fontSize = 9.sp,
                keycapSize = 15.dp,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (middle != null) {
            Spacer(Modifier.width(10.dp))
            GamepadHintText(
                text = middle,
                style = gamepadStyle,
                color = Muted,
                fontSize = 10.sp,
                keycapSize = 16.dp,
            )
        }
        if (right != null) {
            Spacer(Modifier.width(12.dp))
            GamepadHintText(
                text = right,
                style = gamepadStyle,
                color = Muted,
                fontSize = 10.sp,
                keycapSize = 16.dp,
            )
        }
    }
}
