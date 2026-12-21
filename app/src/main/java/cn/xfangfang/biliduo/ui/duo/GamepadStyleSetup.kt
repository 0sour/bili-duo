package cn.xfangfang.biliduo.ui.duo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.xfangfang.biliduo.data.local.GamepadLabels
import cn.xfangfang.biliduo.data.local.GamepadStyle
import cn.xfangfang.biliduo.data.local.GamepadStyleStore
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.ui.common.DuoPalette
import kotlinx.coroutines.delay
import androidx.compose.foundation.interaction.MutableInteractionSource
import cn.xfangfang.biliduo.ui.duo.duoPressEffect

/**
 * First-run handheld-style chooser. It is intentionally skippable: skipping
 * saves Xbox, which is what the app used before this setting existed.
 */
@Composable
fun GamepadStyleSetupOverlay(
    onChoose: (GamepadStyle) -> Unit,
    onSkip: () -> Unit,
    session: DuoSessionViewModel? = null,
) {
    val focuses = remember { List(4) { FocusRequester() } }
    var focusedIndex by remember { mutableIntStateOf(-1) }
    val currentStyle by GamepadStyleStore.style.collectAsState()

    DisposableEffect(session) {
        session?.setBackInterceptor { true }
        session?.setHintOverride(
            "方向键选择 · ${currentStyle.confirmLabel} 确认 · ${currentStyle.backLabel} 返回",
        )
        onDispose {
            session?.setBackInterceptor(null)
            session?.setHintOverride(null)
        }
    }
    LaunchedEffect(Unit) {
        // The Home feed may request focus after its first cards arrive; keep
        // the setup layer's focus until it is dismissed.
        while (true) {
            if (focusedIndex < 0) {
                requestDuoFocusWhenReady(
                    focuses[0],
                    DuoFocusController.interactionEpoch(),
                    allowRailLocked = true,
                    maxFrames = 1,
                )
            }
            delay(120L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DuoPalette.Scrim)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(380.dp)
                .background(DuoPalette.SurfaceHigh, RoundedCornerShape(16.dp))
                .border(1.dp, DuoPalette.Outline, RoundedCornerShape(16.dp))
                .padding(18.dp),
        ) {
            Text(
                text = "选择手柄风格",
                color = DuoPalette.Text,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "按键位置固定：底部确认、右侧返回、左侧刷新。\n" +
                    "Xbox / Retro 用于 RP Duo 内置手柄，提示固定按实体印字显示" +
                    "（${GamepadLabels.CONFIRM} 确认 · ${GamepadLabels.BACK} 返回 · " +
                    "${GamepadLabels.ACTION} 刷新 · ${GamepadLabels.UNBOUND} 未绑定）；\n" +
                    "DS 用于外接索尼 DualSense / DS4，提示为 " +
                    "${GamepadLabels.DS_CONFIRM} 确认 · ${GamepadLabels.DS_BACK} 返回 · " +
                    "${GamepadLabels.DS_ACTION} 刷新 · ${GamepadLabels.DS_UNBOUND} 未绑定。\n" +
                    "之后可在 设置 → 手柄 修改。",
                color = DuoPalette.Secondary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(14.dp))

            GamepadOptionRow(
                style = GamepadStyle.XBOX,
                focusRequester = focuses[0],
                onFocused = { focusedIndex = if (it) 0 else -1 },
                onClick = { onChoose(GamepadStyle.XBOX) },
            )
            Spacer(Modifier.height(8.dp))
            GamepadOptionRow(
                style = GamepadStyle.RETRO,
                focusRequester = focuses[1],
                onFocused = { focusedIndex = if (it) 1 else -1 },
                onClick = { onChoose(GamepadStyle.RETRO) },
            )
            Spacer(Modifier.height(8.dp))
            GamepadOptionRow(
                style = GamepadStyle.DS,
                focusRequester = focuses[2],
                onFocused = { focusedIndex = if (it) 2 else -1 },
                onClick = { onChoose(GamepadStyle.DS) },
            )
            Spacer(Modifier.height(12.dp))

            val skipPress = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .focusRequester(focuses[3])
                    .onFocusChanged {
                        if (it.isFocused) focusedIndex = 3 else if (focusedIndex == 3) focusedIndex = -1
                    }
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .duoPressEffect(skipPress)
                    .duoClickable(enabled = true, interactionSource = skipPress, onClick = onSkip)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "稍后设置（默认 Xbox 映射）",
                    color = DuoPalette.Secondary,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "方向键选择 · ${currentStyle.confirmLabel} 确认 · ${currentStyle.backLabel} 返回",
                color = DuoPalette.Tertiary,
                fontSize = 9.sp,
            )
        }
    }
}

@Composable
private fun GamepadOptionRow(
    style: GamepadStyle,
    focusRequester: FocusRequester,
    onFocused: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val pressSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { onFocused(it.isFocused) }
            .duoFocusRing(RoundedCornerShape(10.dp))
            .duoPressEffect(pressSource)
            .background(DuoPalette.Surface, RoundedCornerShape(10.dp))
            .border(1.dp, DuoPalette.Outline, RoundedCornerShape(10.dp))
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = style.label,
                color = DuoPalette.Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = style.systemHint,
                color = DuoPalette.Secondary,
                fontSize = 10.sp,
            )
        }
        if (style == GamepadStyle.XBOX) {
            Text(
                text = "默认",
                color = DuoPalette.Tertiary,
                fontSize = 9.sp,
            )
        }
    }
}
