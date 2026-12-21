@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package cn.xfangfang.biliduo.ui.common

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.duo.DuoImeState
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.duo.duoPressEffect
import cn.xfangfang.biliduo.ui.duo.rememberDuoEnterProgress
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.duo.duoTextFieldNavigation
import cn.xfangfang.biliduo.ui.duo.showDuoIme
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import kotlinx.coroutines.delay

/** Shared palette for secondary pages; values follow the active light/dark theme. */
object DuoPalette {
    val Bg: Color @Composable get() = DuoTheme.colors.bg
    val Surface: Color @Composable get() = DuoTheme.colors.surface1
    val SurfaceHigh: Color @Composable get() = DuoTheme.colors.surface2
    val SurfaceHighest: Color @Composable get() = DuoTheme.colors.surface3
    val Text: Color @Composable get() = DuoTheme.colors.text
    val Secondary: Color @Composable get() = DuoTheme.colors.secondary
    val Tertiary: Color @Composable get() = DuoTheme.colors.tertiary
    val Pink: Color @Composable get() = DuoTheme.colors.pinkInk
    val OnPink: Color @Composable get() = DuoTheme.colors.onPink
    val Outline: Color @Composable get() = DuoTheme.colors.outline
    val Error: Color @Composable get() = DuoTheme.colors.error
    val Success: Color @Composable get() = DuoTheme.colors.success
    val Warning: Color @Composable get() = DuoTheme.colors.warning
    val Scrim: Color @Composable get() = DuoTheme.colors.scrim
}

@Composable
fun DuoPageHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            // 56dp leaves 8dp above/below the 40dp button so the 5.75dp
            // focus ring is not clipped by the screen edge or the content.
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DuoIconAction(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "返回",
            onClick = onBack,
            modifier = backModifier,
        )
        // 8dp keeps the back button's 5.75dp ring clear of the title text.
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = DuoPalette.Text,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

@Composable
fun DuoIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = DuoPalette.Text,
    enabled: Boolean = true,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    val pressSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(40.dp)
            .duoFocusRing(RoundedCornerShape(8.dp))
            .duoPressEffect(pressSource, enabled)
            .clip(RoundedCornerShape(8.dp))
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .duoClickable(enabled = enabled, interactionSource = pressSource, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else DuoPalette.Tertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Search field that participates in the bottom-screen focus tree. Focus alone
 * only shows the border; A/Enter or a touch tap opens the IME.
 */
@Composable
fun DuoSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    onFocusChanged: (Boolean) -> Unit = {},
    onSubmit: () -> Unit = {},
    onClear: () -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var gateFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(editing) {
        if (editing) {
            DuoImeState.onShown()
            val generation = DuoImeState.generation
            androidx.compose.runtime.withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
            showDuoIme(keyboard, generation, initialDelayMs = 44L)
        }
    }
    Box(modifier = modifier.height(38.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = editing,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (editing) {
                        Modifier
                            .focusRequester(focusRequester)
                            .duoTextFieldNavigation()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        if (event.type == PointerEventType.Press) {
                                            DuoImeState.onShown()
                                        }
                                    }
                                }
                            }
                    } else {
                        Modifier
                    }
                )
                .onFocusChanged {
                    focused = it.isFocused
                    onFocusChanged(it.isFocused)
                    if (it.isFocused) {
                        wasFocused = true
                    } else if (wasFocused) {
                        wasFocused = false
                        editing = false
                    }
                }
                .onPreviewKeyEvent { event ->
                    if (editing && event.type == KeyEventType.KeyDown &&
                        (event.key == Key.DirectionCenter || event.key == Key.Enter)
                    ) {
                        DuoImeState.onShown()
                        keyboard?.show()
                        true
                    } else {
                        false
                    }
                }
                .clip(RoundedCornerShape(19.dp))
                .background(DuoPalette.Surface)
                .border(
                    width = 1.dp,
                    color = if (focused || gateFocused) DuoPalette.Pink else DuoPalette.Outline,
                    shape = RoundedCornerShape(19.dp),
                ),
            textStyle = TextStyle(color = DuoPalette.Text, fontSize = 13.sp),
            singleLine = true,
            cursorBrush = SolidColor(DuoPalette.Pink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = DuoPalette.Tertiary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = DuoPalette.Tertiary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                    if (value.isNotEmpty() && editing) {
                        val clearPress = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .duoFocusRing(CircleShape)
                                .duoPressEffect(clearPress)
                                .clip(CircleShape)
                                .duoClickable(enabled = true, interactionSource = clearPress, onClick = onClear),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "清除",
                                tint = DuoPalette.Secondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            },
        )
        if (!editing) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .focusRequester(focusRequester)
                    .duoTextFieldNavigation()
                    .onFocusChanged {
                        gateFocused = it.isFocused
                        onFocusChanged(it.isFocused)
                    }
                    .duoClickable {
                        editing = true
                        DuoImeState.onShown()
                    },
            )
        }
    }
}

@Composable
fun DuoEmptyState(
    title: String,
    hint: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    upFocus: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    val enterProgress = rememberDuoEnterProgress(DuoMotion.STATE_MS)
    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = enterProgress
                translationY = (1f - enterProgress) * 8.dp.toPx()
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = title, color = DuoPalette.Secondary, fontSize = 14.sp)
        if (!hint.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(text = hint, color = DuoPalette.Tertiary, fontSize = 11.sp)
        }
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            DuoPillButton(
                text = actionText,
                onClick = onAction,
                focusRequester = focusRequester,
                modifier = if (upFocus != null) {
                    Modifier.focusProperties { up = upFocus }
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
fun DuoPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
) {
    val pressSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(34.dp)
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
            )
            .duoFocusRing(RoundedCornerShape(8.dp))
            .duoPressEffect(pressSource, enabled)
            .clip(RoundedCornerShape(8.dp))
            .background(if (primary) DuoPalette.Pink else DuoPalette.SurfaceHigh)
            .duoClickable(enabled = enabled, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = when {
                !enabled -> DuoPalette.Tertiary
                primary -> DuoPalette.OnPink
                else -> DuoPalette.Text
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Duo-safe confirmation card. Compose Dialog cannot live in a Presentation,
 * so this is an in-tree overlay with its own focus/keys. B (routed through
 * DuoSessionViewModel) cancels it instead of popping the page.
 */
@Composable
fun DuoConfirmOverlay(
    title: String,
    message: String,
    confirmText: String = "删除",
    danger: Boolean = true,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    session: DuoSessionViewModel? = null,
) {
    val cancelFocus = remember { FocusRequester() }
    val confirmFocus = remember { FocusRequester() }
    // Dangerous confirmations start on "取消"; neutral ones start on the action.
    val initialFocus = if (danger) cancelFocus else confirmFocus
    var ghostEmitted by remember { mutableStateOf(false) }
    fun emitGhost() {
        if (ghostEmitted) return
        ghostEmitted = true
        DuoConfirmGhostState.show(
            DuoConfirmGhostData(
                title = title,
                message = message,
                confirmText = confirmText,
                danger = danger,
            )
        )
    }
    val handleCancel: () -> Unit = {
        emitGhost()
        onCancel()
    }
    val handleConfirm: () -> Unit = {
        emitGhost()
        onConfirm()
    }

    LaunchedEffect(Unit) {
        DuoConfirmGhostState.clear()
        requestDuoFocusWhenReady(
            initialFocus,
            DuoFocusController.interactionEpoch(),
            allowRailLocked = true,
            maxFrames = 4,
        )
    }
    DisposableEffect(session) {
        session?.setBackInterceptor {
            handleCancel()
            true
        }
        onDispose { session?.setBackInterceptor(null) }
    }

    val enterProgress = rememberDuoEnterProgress()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DuoPalette.Scrim.copy(alpha = 0.62f * enterProgress))
            // Vertical keys stay inside the two-button dialog; Left/Right are
            // handled by Compose focus navigation between the real buttons.
            .onPreviewKeyEvent { event ->
                event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionUp || event.key == Key.DirectionDown)
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = handleCancel,
                ),
        )
        Column(
            modifier = Modifier
                .width(340.dp)
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = enterProgress
                    scaleX = 0.96f + 0.04f * enterProgress
                    scaleY = 0.96f + 0.04f * enterProgress
                }
                .clip(RoundedCornerShape(16.dp))
                .background(DuoPalette.SurfaceHigh)
                .border(1.dp, DuoPalette.Outline, RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(20.dp),
        ) {
            Text(
                text = title,
                color = DuoPalette.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(text = message, color = DuoPalette.Secondary, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ConfirmActionButton(
                    text = "取消",
                    danger = false,
                    focusRequester = cancelFocus,
                    modifier = Modifier
                        .weight(1f)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = confirmFocus
                            up = FocusRequester.Cancel
                            down = FocusRequester.Cancel
                        },
                    onClick = handleCancel,
                )
                ConfirmActionButton(
                    text = confirmText,
                    danger = danger,
                    focusRequester = confirmFocus,
                    modifier = Modifier
                        .weight(1f)
                        .focusProperties {
                            left = cancelFocus
                            right = FocusRequester.Cancel
                            up = FocusRequester.Cancel
                            down = FocusRequester.Cancel
                        },
                    onClick = handleConfirm,
                )
            }
        }
    }
}

@Composable
private fun ConfirmActionButton(
    text: String,
    danger: Boolean,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pressSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .focusRequester(focusRequester)
            .duoFocusRing(RoundedCornerShape(8.dp))
            .duoPressEffect(pressSource)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (danger) DuoPalette.Error.copy(alpha = 0.14f) else DuoPalette.Surface
            )
            .border(
                width = 1.dp,
                color = if (danger) DuoPalette.Error.copy(alpha = 0.45f) else DuoPalette.Outline,
                shape = RoundedCornerShape(8.dp),
            )
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .height(40.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (danger) DuoPalette.Error else DuoPalette.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
