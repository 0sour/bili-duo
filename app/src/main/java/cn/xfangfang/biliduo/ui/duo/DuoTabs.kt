package cn.xfangfang.biliduo.ui.duo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Incoming-only tab panel transition: the new panel fades in (160ms) and
 * rises 8dp while the old panel is removed immediately. Keeping only one
 * panel composed preserves all FocusRequesters (many tabs share the same
 * first-focus requester) and existing focus/scroll logic.
 */
@Composable
fun DuoAnimatedTabContent(
    tabKey: Any?,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val reduceMotion = rememberDuoReduceMotion()
    val progress = remember(tabKey) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(tabKey, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DuoMotion.STATE_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 8.dp.toPx()
        },
        content = content,
    )
}

/**
 * Same incoming-only fade+rise transition for tab panels whose branches emit
 * multiple sibling rows (e.g. Settings categories) that were previously direct
 * children of a Column. Keeps them vertically stacked with the same spacing.
 */
@Composable
fun DuoAnimatedTabColumn(
    tabKey: Any?,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val reduceMotion = rememberDuoReduceMotion()
    val progress = remember(tabKey) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(tabKey, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DuoMotion.STATE_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }
    androidx.compose.foundation.layout.Column(
        modifier = modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 8.dp.toPx()
        },
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/**
 * Sliding underline / pill indicator positioned from the selected tab's
 * bounds inside its parent row. Callers measure each tab with
 * `Modifier.onGloballyPositioned { coords -> ... = coords.boundsInParent() }`
 * and place this composable in a Box wrapping the row (the Row must be at the
 * Box origin so boundsInParent coordinates line up).
 */
@Composable
fun DuoSlidingIndicator(
    bounds: Rect?,
    containerOrigin: Offset = Offset.Zero,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
    horizontalInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    shape: Shape = RoundedCornerShape(1.dp),
    durationMs: Int = DuoMotion.PAGE_MS,
    borderColor: Color? = null,
    borderWidth: Dp = 0.dp,
) {
    if (bounds == null) return
    val density = LocalDensity.current
    val reduceMotion = rememberDuoReduceMotion()
    val hPx = with(density) { height.toPx() }
    val insetPx = with(density) { horizontalInset.toPx() }
    val bottomPx = with(density) { bottomInset.toPx() }
    val localLeft = bounds.left - containerOrigin.x
    val localBottom = bounds.bottom - containerOrigin.y
    val targetLeft = localLeft + insetPx
    val targetTop = localBottom - hPx - bottomPx
    val targetWidth = (bounds.width - insetPx * 2f).coerceAtLeast(1f)
    val left = remember { Animatable(targetLeft) }
    val top = remember { Animatable(targetTop) }
    val width = remember { Animatable(targetWidth) }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(bounds, containerOrigin, reduceMotion, durationMs) {
        if (!initialized || reduceMotion) {
            left.snapTo(targetLeft)
            top.snapTo(targetTop)
            width.snapTo(targetWidth)
            initialized = true
        } else {
            val spec = tween<Float>(
                durationMillis = durationMs,
                easing = FastOutSlowInEasing,
            )
            coroutineScope {
                launch { left.animateTo(targetLeft, spec) }
                launch { top.animateTo(targetTop, spec) }
                launch { width.animateTo(targetWidth, spec) }
            }
        }
    }
    Box(
        modifier = modifier
            .offset { IntOffset(left.value.roundToInt(), top.value.roundToInt()) }
            .width(with(density) { width.value.toDp() })
            .height(height)
            .clip(shape)
            .background(color)
            .then(
                if (borderColor != null && borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, shape)
                } else {
                    Modifier
                }
            ),
    )
}

/** Shared 34dp rounded track used by secondary filter rails. */
@Composable
fun DuoFilterRailSurface(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(DuoTheme.colors.surface1)
            .border(1.dp, DuoTheme.colors.outline.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
        content = content,
    )
}


/** 11px filter / sort glyph used at the left edge of a secondary rail. */
@Composable
fun DuoFilterLeadIcon(
    sort: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val color = DuoTheme.colors.tertiary
    androidx.compose.foundation.Canvas(
        modifier = modifier.size(11.dp),
    ) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()
        if (sort) {
            drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.15f), androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.85f), stroke, StrokeCap.Round)
            drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.15f), androidx.compose.ui.geometry.Offset(w * 0.08f, h * 0.35f), stroke, StrokeCap.Round)
            drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.15f), androidx.compose.ui.geometry.Offset(w * 0.48f, h * 0.35f), stroke, StrokeCap.Round)
            drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.15f), androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.85f), stroke, StrokeCap.Round)
            drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.85f), androidx.compose.ui.geometry.Offset(w * 0.52f, h * 0.65f), stroke, StrokeCap.Round)
            drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.85f), androidx.compose.ui.geometry.Offset(w * 0.92f, h * 0.65f), stroke, StrokeCap.Round)
        } else {
            drawLine(color, androidx.compose.ui.geometry.Offset(0f, h * 0.22f), androidx.compose.ui.geometry.Offset(w, h * 0.22f), stroke, StrokeCap.Round)
            drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.52f), androidx.compose.ui.geometry.Offset(w * 0.82f, h * 0.52f), stroke, StrokeCap.Round)
            drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.36f, h * 0.82f), androidx.compose.ui.geometry.Offset(w * 0.64f, h * 0.82f), stroke, StrokeCap.Round)
        }
    }
}
