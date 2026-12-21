package cn.xfangfang.biliduo.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.rememberDuoReduceMotion

/**
 * Snapshot of the last confirm dialog, rendered for a short non-interactive
 * fade-out after the real overlay leaves composition. The real overlay owns
 * input/focus/back handling; this ghost has no focusable/clickable/key nodes so
 * synchronous focus restore and rapid input are never affected.
 */
data class DuoConfirmGhostData(
    val title: String,
    val message: String,
    val confirmText: String,
    val danger: Boolean,
)

object DuoConfirmGhostState {
    var current by mutableStateOf<DuoConfirmGhostData?>(null)

    fun show(data: DuoConfirmGhostData) {
        current = data
    }

    fun clear() {
        current = null
    }
}

@Composable
fun DuoConfirmGhostHost() {
    val data = DuoConfirmGhostState.current ?: return
    val reduceMotion = rememberDuoReduceMotion()
    val exit = remember(data) { Animatable(1f) }
    LaunchedEffect(data) {
        if (reduceMotion) {
            exit.snapTo(0f)
        } else {
            exit.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = DuoMotion.DIALOG_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        if (DuoConfirmGhostState.current === data) {
            DuoConfirmGhostState.clear()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DuoPalette.Scrim.copy(alpha = 0.62f * exit.value))
            .clearAndSetSemantics { },
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = exit.value
                    scaleX = 0.96f + 0.04f * exit.value
                    scaleY = 0.96f + 0.04f * exit.value
                }
                .clip(RoundedCornerShape(16.dp))
                .background(DuoPalette.SurfaceHigh)
                .border(1.dp, DuoPalette.Outline, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Text(
                text = data.title,
                color = DuoPalette.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(text = data.message, color = DuoPalette.Secondary, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostConfirmButton(
                    text = "取消",
                    danger = false,
                    modifier = Modifier.weight(1f),
                )
                GhostConfirmButton(
                    text = data.confirmText,
                    danger = data.danger,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun GhostConfirmButton(
    text: String,
    danger: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (danger) DuoPalette.Error.copy(alpha = 0.14f) else DuoPalette.Surface
            )
            .border(
                width = 1.dp,
                color = if (danger) DuoPalette.Error.copy(alpha = 0.45f) else DuoPalette.Outline,
                shape = RoundedCornerShape(8.dp),
            ),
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
