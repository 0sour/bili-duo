package cn.xfangfang.biliduo.ui.player

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import cn.xfangfang.biliduo.data.model.VideoShotData
import cn.xfangfang.biliduo.ui.common.DuoChoiceOption
import cn.xfangfang.biliduo.ui.common.DuoChoiceRequest
import cn.xfangfang.biliduo.ui.common.LocalDuoChoiceController
import cn.xfangfang.biliduo.ui.duo.rememberDuoAnimatedProgress
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 42dp menu affordance at the far right of the right-pane tab strip. */
@Composable
fun SingleTabMenuButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "菜单",
            tint = DuoTheme.colors.secondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

data class SinglePlayerChromeActions(
    val onBack: () -> Unit,
    val onTogglePlay: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onToggleDanmaku: () -> Unit,
    val onOpenDanmakuMenu: () -> Unit,
    val onToggleSubtitle: () -> Unit,
    val onOpenSubtitleMenu: () -> Unit,
    val onQuality: () -> Unit,
    val onSpeed: () -> Unit,
    /** Fullscreen top-right menu icon. */
    val onOpenMenu: () -> Unit,
    /** Fullscreen top-right camera, left of the menu icon (VOD only). */
    val onCaptureScreenshot: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onBrightness: (Float) -> Unit = {},
    val onVolume: (Float) -> Unit = {},
    /** Non-null = temporarily apply this speed; null = restore. */
    val onSpeedBoost: (Float?) -> Unit = {},
)

/**
 * Touch chrome over the embedded video.
 *
 * Gestures (both split and fullscreen):
 *  - single tap: show/hide the chrome (after the double-tap window)
 *  - double tap: play/pause
 *  - horizontal drag anywhere: scrub to the previewed position
 *  - vertical drag on the left half: brightness; right half: volume
 *  - long press left/right: hold 0.5x/2x, restore on release
 *
 * Live only has the middle double-tap (play/pause), brightness/volume and
 * single tap: seeking, progress dragging and speed boost do not apply.
 *
 * Split: back + progress/play/quality/subtitle/danmaku/fullscreen.
 * Fullscreen: top bar + one compact control row; the menu lives top-right.
 */
@Composable
fun SinglePlayerChrome(
    playback: PlayerController.State,
    title: String,
    subtitle: String,
    isLive: Boolean,
    qualityLabel: String,
    speedLabel: String,
    danmakuEnabled: Boolean,
    subtitleEnabled: Boolean,
    subtitleAvailable: Boolean,
    brightness: Float,
    fullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    actions: SinglePlayerChromeActions,
    videoShot: VideoShotData? = null,
    modifier: Modifier = Modifier,
) {
    // Keep this state across split/fullscreen. Keying it on `fullscreen`
    // replaced the MutableState while the still-running pointerInput coroutine
    // kept writing to the old instance, so every tap in fullscreen looked dead.
    var visible by remember { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    var lastControlAt by remember { mutableLongStateOf(0L) }
    var lastTapAt by remember { mutableLongStateOf(0L) }
    var tapJob by remember { mutableStateOf<Job?>(null) }
    var longPressSpeed by remember { mutableStateOf<Float?>(null) }
    var hint by remember { mutableStateOf<String?>(null) }
    val latestActions by rememberUpdatedState(actions)
    val currentBrightness by rememberUpdatedState(brightness)
    val currentVolume by rememberUpdatedState(playback.volume)
    // pointerInput(isLive) outlives recompositions; read seek targets through
    // this holder instead of the captured State from the first composition.
    val currentPlayback by rememberUpdatedState(playback)
    val scope = rememberCoroutineScope()

    fun markControl() {
        lastControlAt = SystemClock.uptimeMillis()
        interaction++
    }

    LaunchedEffect(visible, interaction, playback.isPlaying) {
        if (visible && playback.isPlaying) {
            delay(4_200L)
            visible = false
        }
    }
    LaunchedEffect(hint) {
        if (hint != null) {
            delay(1_150L)
            hint = null
        }
    }
    VideoShotSheetPreloader(if (fullscreen) videoShot else null)

    Box(
        modifier = modifier
            .fillMaxSize()
            // A nearly transparent draw layer keeps the gesture surface above
            // the PlayerView/DFM AndroidViews in the interop z-order. The video
            // views also decline touches (see TopPlayerSurface/DfmDanmakuView),
            // otherwise the PlayerView swallows DOWN and Compose never sees it.
            .background(Color.Black.copy(alpha = 0.01f))
            .zIndex(1f)
            .pointerInput(isLive) {
                detectTapGestures(
                    onTap = {
                        val now = SystemClock.uptimeMillis()
                        // Ignore the release of a HUD button press.
                        if (now - lastControlAt < 250L) return@detectTapGestures
                        if (lastTapAt > 0L && now - lastTapAt < 280L) {
                            // Second tap anywhere: play/pause. Cancel the
                            // pending single-tap HUD toggle so a double tap
                            // does not also show/hide chrome.
                            lastTapAt = 0L
                            tapJob?.cancel()
                            latestActions.onTogglePlay()
                        } else {
                            lastTapAt = now
                            tapJob?.cancel()
                            tapJob = scope.launch {
                                // Slightly longer than the 280ms double-tap
                                // window, so a second tap can never both toggle
                                // the HUD and trigger play/pause.
                                delay(300L)
                                visible = !visible
                                interaction++
                            }
                        }
                    },
                    onLongPress = { offset ->
                        if (!isLive) {
                            val slow = offset.x < size.width / 2f
                            val target = if (slow) 0.5f else 2f
                            longPressSpeed = target
                            latestActions.onSpeedBoost(target)
                            // Do not set a local hint here: the shared video
                            // layer already renders the "慢放 0.5x / 快进 2x"
                            // badge from controller.boostSpeed. Two hints
                            // looked like a duplicated toast.
                        }
                    },
                    onPress = {
                        tryAwaitRelease()
                        if (longPressSpeed != null) {
                            longPressSpeed = null
                            latestActions.onSpeedBoost(null)
                        }
                    },
                )
            }
            .pointerInput(isLive) {
                var sideLeft = true
                var startBrightness = 0f
                var startVolume = 0f
                var accumulated = 0f
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        sideLeft = offset.x < size.width / 2f
                        startBrightness = currentBrightness
                        startVolume = currentVolume
                        accumulated = 0f
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accumulated -= dragAmount / size.height.coerceAtLeast(1)
                        if (sideLeft) {
                            val value = (startBrightness + accumulated).coerceIn(0.02f, 1f)
                            latestActions.onBrightness(value)
                            hint = "亮度 ${(value * 100).toInt()}%"
                        } else {
                            val value = (startVolume + accumulated).coerceIn(0f, 1f)
                            latestActions.onVolume(value)
                            hint = "音量 ${(value * 100).toInt()}%"
                        }
                    },
                    onDragEnd = { Unit },
                    onDragCancel = { Unit },
                )
            }
            .pointerInput(isLive) {
                // Horizontal scrub anywhere over the video. Live has no
                // seekable timeline, so the detector stays idle there.
                var startPosition = 0L
                var dragTotal = 0f
                var seekTarget: Long? = null
                detectHorizontalDragGestures(
                    onDragStart = {
                        if (!isLive) {
                            startPosition = currentPlayback.positionMs
                            dragTotal = 0f
                            seekTarget = null
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (!isLive) {
                            change.consume()
                            dragTotal += dragAmount
                            val duration = currentPlayback.durationMs
                            if (duration > 0L) {
                                val deltaMs =
                                    dragTotal.toDouble() / size.width.coerceAtLeast(1) * duration
                                val target = (startPosition + deltaMs.toLong())
                                    .coerceIn(0L, duration)
                                seekTarget = target
                                hint = "${singleClock(target)} / ${singleClock(duration)}"
                            }
                        }
                    },
                    onDragEnd = {
                        if (!isLive) {
                            seekTarget?.let { latestActions.onSeek(it) }
                            seekTarget = null
                        }
                    },
                    onDragCancel = { seekTarget = null },
                )
            },
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (fullscreen) {
                FullscreenChrome(
                    playback = playback,
                    title = title,
                    subtitle = subtitle,
                    isLive = isLive,
                    qualityLabel = qualityLabel,
                    speedLabel = speedLabel,
                    danmakuEnabled = danmakuEnabled,
                    subtitleEnabled = subtitleEnabled,
                    subtitleAvailable = subtitleAvailable,
                    onToggleFullscreen = onToggleFullscreen,
                    onInteraction = ::markControl,
                    actions = actions,
                    videoShot = videoShot,
                )
            } else {
                SplitChrome(
                    playback = playback,
                    isLive = isLive,
                    qualityLabel = qualityLabel,
                    danmakuEnabled = danmakuEnabled,
                    subtitleEnabled = subtitleEnabled,
                    subtitleAvailable = subtitleAvailable,
                    onToggleFullscreen = onToggleFullscreen,
                    onInteraction = ::markControl,
                    actions = actions,
                    // Thumbnails are a fullscreen-only affordance; the split
                    // layout already keeps the video visible above the bar.
                    videoShot = null,
                )
            }
        }
        hint?.let {
            Text(
                text = it,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }
    }
}

@Composable
private fun SplitChrome(
    playback: PlayerController.State,
    isLive: Boolean,
    qualityLabel: String,
    danmakuEnabled: Boolean,
    subtitleEnabled: Boolean,
    subtitleAvailable: Boolean,
    onToggleFullscreen: () -> Unit,
    onInteraction: () -> Unit,
    actions: SinglePlayerChromeActions,
    videoShot: VideoShotData?,
) {
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(84.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
                    )
                ),
        )
        RoundIconButton(
            icon = Icons.Default.ArrowBack,
            description = "返回",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            onClick = actions.onBack,
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                    )
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            if (!isLive) {
                TouchSeekBar(
                    positionMs = playback.positionMs,
                    durationMs = playback.durationMs,
                    onSeek = actions.onSeek,
                    onInteraction = onInteraction,
                    videoShot = videoShot,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RoundIconButton(
                    icon = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    description = if (playback.isPlaying) "暂停" else "播放",
                    filled = true,
                    onClick = {
                        onInteraction()
                        actions.onTogglePlay()
                    },
                )
                if (isLive) {
                    RoundIconButton(
                        icon = Icons.Default.Refresh,
                        description = "刷新直播",
                        compact = true,
                        onClick = {
                            onInteraction()
                            actions.onRefresh()
                        },
                    )
                }
                if (!isLive) {
                    Text(
                        text = "${singleClock(playback.positionMs)} / " +
                            singleClock(playback.durationMs),
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                SmallHudChip(
                    label = qualityLabel,
                    onClick = {
                        onInteraction()
                        actions.onQuality()
                    },
                )
                if (!isLive) {
                    LongPressHudButton(
                        icon = Icons.Default.Chat,
                        description = if (danmakuEnabled) "关闭弹幕" else "打开弹幕",
                        active = danmakuEnabled,
                        onTap = {
                            onInteraction()
                            actions.onToggleDanmaku()
                        },
                        onLongPress = {
                            onInteraction()
                            actions.onOpenDanmakuMenu()
                        },
                    )
                    LongPressHudButton(
                        icon = Icons.Default.Subtitles,
                        description = if (subtitleEnabled) "关闭字幕" else "打开字幕",
                        active = subtitleEnabled,
                        enabled = subtitleAvailable,
                        onTap = {
                            onInteraction()
                            actions.onToggleSubtitle()
                        },
                        onLongPress = {
                            onInteraction()
                            actions.onOpenSubtitleMenu()
                        },
                    )
                } else {
                    LongPressHudButton(
                        icon = Icons.Default.Chat,
                        description = if (danmakuEnabled) "关闭弹幕" else "打开弹幕",
                        active = danmakuEnabled,
                        onTap = {
                            onInteraction()
                            actions.onToggleDanmaku()
                        },
                        onLongPress = {
                            onInteraction()
                            actions.onOpenDanmakuMenu()
                        },
                    )
                }
                RoundIconButton(
                    icon = Icons.Default.Fullscreen,
                    description = "全屏",
                    onClick = {
                        onInteraction()
                        onToggleFullscreen()
                    },
                )
            }
        }
    }
}

@Composable
private fun FullscreenChrome(
    playback: PlayerController.State,
    title: String,
    subtitle: String,
    isLive: Boolean,
    qualityLabel: String,
    speedLabel: String,
    danmakuEnabled: Boolean,
    subtitleEnabled: Boolean,
    subtitleAvailable: Boolean,
    onToggleFullscreen: () -> Unit,
    onInteraction: () -> Unit,
    actions: SinglePlayerChromeActions,
    videoShot: VideoShotData?,
) {
    Box(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(
                icon = Icons.Default.ArrowBack,
                description = "返回",
                onClick = actions.onBack,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title.ifBlank { if (isLive) "直播" else "视频" },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isLive) {
                Text(
                    text = "LIVE",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(DuoTheme.colors.pink)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            if (!isLive) {
                RoundIconButton(
                    icon = Icons.Outlined.PhotoCamera,
                    description = "截图",
                    onClick = {
                        onInteraction()
                        actions.onCaptureScreenshot()
                    },
                )
                Spacer(Modifier.width(8.dp))
            }
            RoundIconButton(
                icon = Icons.Default.Menu,
                description = "菜单",
                onClick = {
                    onInteraction()
                    actions.onOpenMenu()
                },
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (!isLive) {
                TouchSeekBar(
                    positionMs = playback.positionMs,
                    durationMs = playback.durationMs,
                    onSeek = actions.onSeek,
                    onInteraction = onInteraction,
                    videoShot = videoShot,
                    showPreview = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
            }
            // One compact control row: no second chip row, no comments entry.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RoundIconButton(
                    icon = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    description = if (playback.isPlaying) "暂停" else "播放",
                    filled = true,
                    onClick = {
                        onInteraction()
                        actions.onTogglePlay()
                    },
                )
                if (isLive) {
                    RoundIconButton(
                        icon = Icons.Default.Refresh,
                        description = "刷新直播",
                        compact = true,
                        onClick = {
                            onInteraction()
                            actions.onRefresh()
                        },
                    )
                }
                if (!isLive) {
                    RoundIconButton(
                        icon = Icons.Default.Replay10,
                        description = "后退10秒",
                        onClick = {
                            onInteraction()
                            actions.onSeek((playback.positionMs - 10_000L).coerceAtLeast(0L))
                        },
                    )
                    RoundIconButton(
                        icon = Icons.Default.Forward10,
                        description = "前进10秒",
                        onClick = {
                            onInteraction()
                            actions.onSeek(playback.positionMs + 10_000L)
                        },
                    )
                    Text(
                        text = "${singleClock(playback.positionMs)} / " +
                            singleClock(playback.durationMs),
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(DuoTheme.colors.pink)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "直播中",
                            color = Color.White.copy(alpha = 0.86f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                SmallHudChip(
                    label = qualityLabel,
                    onClick = {
                        onInteraction()
                        actions.onQuality()
                    },
                )
                if (!isLive) {
                    SmallHudChip(
                        label = speedLabel,
                        onClick = {
                            onInteraction()
                            actions.onSpeed()
                        },
                    )
                }
                LongPressHudButton(
                    icon = Icons.Default.Chat,
                    description = if (danmakuEnabled) "关闭弹幕" else "打开弹幕",
                    active = danmakuEnabled,
                    onTap = {
                        onInteraction()
                        actions.onToggleDanmaku()
                    },
                    onLongPress = {
                        onInteraction()
                        actions.onOpenDanmakuMenu()
                    },
                )
                if (!isLive) {
                    LongPressHudButton(
                        icon = Icons.Default.Subtitles,
                        description = if (subtitleEnabled) "关闭字幕" else "打开字幕",
                        active = subtitleEnabled,
                        enabled = subtitleAvailable,
                        onTap = {
                            onInteraction()
                            actions.onToggleSubtitle()
                        },
                        onLongPress = {
                            onInteraction()
                            actions.onOpenSubtitleMenu()
                        },
                    )
                }
                RoundIconButton(
                    icon = Icons.Default.FullscreenExit,
                    description = "退出全屏",
                    onClick = {
                        onInteraction()
                        onToggleFullscreen()
                    },
                )
            }
        }
    }
}

@Composable
private fun RoundIconButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    filled: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .size(
                when {
                    compact -> 30.dp
                    filled -> 40.dp
                    else -> 36.dp
                }
            )
            .clip(CircleShape)
            .background(
                when {
                    filled -> DuoTheme.colors.pink
                    active -> DuoTheme.colors.pink.copy(alpha = 0.26f)
                    else -> Color.Black.copy(alpha = 0.48f)
                }
            )
            .then(
                if (filled) Modifier
                else Modifier.border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (filled) Color.White else Color.White.copy(alpha = 0.94f),
            modifier = Modifier.size(
                when {
                    compact -> 15.dp
                    filled -> 20.dp
                    else -> 17.dp
                }
            ),
        )
    }
}

/** Tap = on/off, long press = open the matching side-menu tab. */
@Composable
private fun LongPressHudButton(
    icon: ImageVector,
    description: String,
    active: Boolean,
    enabled: Boolean = true,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
                when {
                    active -> DuoTheme.colors.pink.copy(alpha = 0.26f)
                    else -> Color.Black.copy(alpha = 0.48f)
                }
            )
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            .pointerInput(enabled) {
                detectTapGestures(
                    onTap = { if (enabled) onTap() else onLongPress() },
                    onLongPress = { onLongPress() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White.copy(alpha = if (enabled) 0.94f else 0.35f),
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun SmallHudChip(
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (active) DuoTheme.colors.pinkInk else Color.White,
        fontSize = 10.5.sp,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) DuoTheme.colors.pink.copy(alpha = 0.30f)
                else Color.White.copy(alpha = 0.14f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

/**
 * Thin touch seek bar: tap anywhere or drag. While dragging only the preview
 * moves; the actual seek fires on release so ExoPlayer is not spammed.
 */
@Composable
fun TouchSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onInteraction: () -> Unit = {},
    videoShot: VideoShotData? = null,
    /** Fullscreen only: show the thumbnail/time card while dragging. */
    showPreview: Boolean = false,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableIntStateOf(1) }
    val rawFraction =
        if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    // Playback ticks arrive coarsely; ease the thumb along so it glides instead
    // of stepping. While dragging, use the finger position with no smoothing.
    val animatedFraction = rememberDuoAnimatedProgress(rawFraction, resetKey = durationMs)
    val fraction = dragFraction ?: animatedFraction
    val pink = DuoTheme.colors.pink
    val density = LocalDensity.current
    val previewWidth = 160.dp
    val previewHeight = 90.dp
    val barHeight = 22.dp
    val previewWidthPx = with(density) { previewWidth.toPx() }
    val previewHeightPx = with(density) { previewHeight.toPx() }
    // Anchor the card just above the thumb, not above the 22dp touch box.
    // Measuring from the box top left an extra 11dp of empty bar between the
    // card and the visible 3dp track.
    val thumbTopPx = with(density) { (barHeight / 2 - 5.dp).toPx() }
    val previewGapPx = with(density) { 3.dp.toPx() }

    Box(modifier = modifier.height(barHeight)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs <= 0L) return@detectTapGestures
                        widthPx = size.width.coerceAtLeast(1)
                        val f = (offset.x / widthPx).coerceIn(0f, 1f)
                        onInteraction()
                        onSeek((durationMs * f).toLong())
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (durationMs <= 0L) return@detectHorizontalDragGestures
                            widthPx = size.width.coerceAtLeast(1)
                            dragFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                            onInteraction()
                        },
                        onDragEnd = {
                            val f = dragFraction
                            if (f != null && durationMs > 0L) {
                                onSeek((durationMs * f).toLong())
                            }
                            dragFraction = null
                        },
                        onDragCancel = { dragFraction = null },
                        onHorizontalDrag = { change, _ ->
                            if (durationMs <= 0L) return@detectHorizontalDragGestures
                            change.consume()
                            widthPx = size.width.coerceAtLeast(1)
                            dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                        },
                    )
                },
        ) {
            val trackY = size.height / 2f
            val trackH = 3.dp.toPx()
            val r = trackH / 2f
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(r, trackY),
                end = Offset(size.width - r, trackY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            val x = (size.width * fraction).coerceIn(r, size.width - r)
            drawLine(
                color = pink,
                start = Offset(r, trackY),
                end = Offset(x, trackY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx(),
                center = Offset(x, trackY),
            )
        }

        val drag = dragFraction
        if (showPreview && drag != null && durationMs > 0L) {
            val target = (durationMs * drag).toLong()
            if (videoShot != null) {
                // Keep the card on-screen at the two ends of the bar.
                val previewX = (widthPx * drag - previewWidthPx / 2f)
                    .coerceIn(0f, (widthPx - previewWidthPx).coerceAtLeast(0f))
                SeekThumbnailPreview(
                    data = videoShot,
                    positionMs = target,
                    width = previewWidth,
                    height = previewHeight,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                previewX.roundToInt(),
                                (-(previewHeightPx - thumbTopPx + previewGapPx))
                                    .roundToInt(),
                            )
                        }
                        .zIndex(3f),
                )
            } else {
                Text(
                    text = singleClock(target),
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-26).dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
fun SinglePlayerMenuPanel(
    visible: Boolean,
    isLive: Boolean,
    tab: Int,
    onTab: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    hudStyle: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val bg = if (hudStyle) Color.Black.copy(alpha = 0.82f) else DuoTheme.colors.surface1
    val textColor = if (hudStyle) Color.White else DuoTheme.colors.text
    val secondary = if (hudStyle) Color.White.copy(alpha = 0.68f)
    else DuoTheme.colors.secondary
    val divider = if (hudStyle) Color.White.copy(alpha = 0.12f)
    else DuoTheme.colors.outline
    val accent = if (hudStyle) Color(0xFFFF8FB1) else DuoTheme.colors.pink

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInHorizontally(tween(220)) { it } + fadeIn(tween(160)),
        exit = slideOutHorizontally(tween(180)) { it } + fadeOut(tween(120)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                val tabs = singleMenuTabs(isLive)
                tabs.forEachIndexed { index, label ->
                    Text(
                        text = label,
                        color = if (tab == index) accent else secondary,
                        fontSize = 12.sp,
                        fontWeight = if (tab == index) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onTab(index) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "关闭菜单",
                        tint = secondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(divider))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                content = content,
            )
        }
    }
}

@Composable
fun SingleMenuSectionLabel(text: String, hudStyle: Boolean = false) {
    Text(
        text = text,
        color = if (hudStyle) Color.White.copy(alpha = 0.5f) else DuoTheme.colors.tertiary,
        fontSize = 9.5.sp,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

@Composable
fun SingleMenuActionRow(
    label: String,
    value: String = "",
    chevron: Boolean = false,
    hudStyle: Boolean = false,
    onClick: () -> Unit,
) {
    val textColor = if (hudStyle) Color.White else DuoTheme.colors.text
    val secondary = if (hudStyle) Color.White.copy(alpha = 0.68f)
    else DuoTheme.colors.secondary
    val tertiary = if (hudStyle) Color.White.copy(alpha = 0.5f)
    else DuoTheme.colors.tertiary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            color = secondary,
            fontSize = 11.sp,
            maxLines = 1,
        )
        if (chevron) {
            Spacer(Modifier.width(6.dp))
            Text(text = "›", color = tertiary, fontSize = 14.sp)
        }
    }
}

/** Value row that opens the shared DuoChoice popup without closing the menu. */
@Composable
fun SingleMenuChoiceRow(
    label: String,
    value: String,
    options: List<DuoChoiceOption>,
    hudStyle: Boolean = false,
    onSelect: (Int) -> Unit,
) {
    val controller = LocalDuoChoiceController.current
    SingleMenuActionRow(
        label = label,
        value = value,
        chevron = true,
        hudStyle = hudStyle,
        onClick = {
            controller?.show(
                DuoChoiceRequest(
                    title = label,
                    options = options,
                    onSelect = onSelect,
                )
            )
        },
    )
}

@Composable
fun SingleMenuSwitchRow(
    label: String,
    checked: Boolean,
    hudStyle: Boolean = false,
    onToggle: () -> Unit,
) {
    val textColor = if (hudStyle) Color.White else DuoTheme.colors.text
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    if (checked) DuoTheme.colors.pink
                    else if (hudStyle) Color.White.copy(alpha = 0.20f)
                    else DuoTheme.colors.surface3
                ),
        ) {
            Box(
                modifier = Modifier
                    .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(2.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

/**
 * Centered status for the single-screen video area. In dual-screen the console
 * has its own buffering buttons/banners; in single-screen the video is the whole
 * panel, so a cold live room or playurl fetch would otherwise leave a black
 * rectangle with no indication that anything is happening.
 *
 * Pass [detail] for a failure: the spinner is replaced by the error text.
 */
@Composable
fun SinglePlayerLoadingOverlay(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(160)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 24.dp, vertical = 18.dp),
            ) {
                if (detail == null) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = DuoTheme.colors.pink,
                        strokeWidth = 2.5.dp,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    text = message,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (detail != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = detail,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

internal fun singleClock(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
