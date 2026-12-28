@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package cn.xfangfang.biliduo.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import cn.xfangfang.biliduo.duo.DuoImeState
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import cn.xfangfang.biliduo.ui.common.DuoPillButton
import cn.xfangfang.biliduo.ui.common.DuoChoiceHost
import cn.xfangfang.biliduo.ui.common.DuoChoiceOption
import cn.xfangfang.biliduo.ui.common.DuoChoiceOverlay
import cn.xfangfang.biliduo.ui.common.DuoChoiceRequest
import cn.xfangfang.biliduo.ui.common.LocalDuoChoiceController
import cn.xfangfang.biliduo.ui.common.dismissDuoChoice
import cn.xfangfang.biliduo.ui.common.rememberDuoChoiceController
import cn.xfangfang.biliduo.ui.common.DuoVipBadge
import cn.xfangfang.biliduo.ui.common.DuoZoomableImage
import cn.xfangfang.biliduo.ui.common.rememberImageZoomState
import cn.xfangfang.biliduo.ui.top.PlayerVideoLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import cn.xfangfang.biliduo.BilibiliApp
import cn.xfangfang.biliduo.BuildConfig
import cn.xfangfang.biliduo.data.api.BilibiliApi
import cn.xfangfang.biliduo.data.local.GamepadStyleStore
import cn.xfangfang.biliduo.data.local.VideoPreferenceManager
import cn.xfangfang.biliduo.data.local.videoSpeedLabel
import cn.xfangfang.biliduo.data.download.DownloadManager
import cn.xfangfang.biliduo.data.local.AppSettings
import cn.xfangfang.biliduo.data.model.CommentItem
import cn.xfangfang.biliduo.data.model.DanmakuItem
import cn.xfangfang.biliduo.data.model.FavFolder
import cn.xfangfang.biliduo.data.model.CommentPicture
import cn.xfangfang.biliduo.data.model.QualityOption
import cn.xfangfang.biliduo.data.model.UserVideoItem
import cn.xfangfang.biliduo.data.model.VideoPage
import cn.xfangfang.biliduo.data.model.VideoShotData
import cn.xfangfang.biliduo.data.repository.BilibiliRepository
import cn.xfangfang.biliduo.duo.DuoMode
import cn.xfangfang.biliduo.duo.DuoOverlay
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.ui.detail.parseDedeUserId
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.duo.DuoTextFieldGate
import cn.xfangfang.biliduo.ui.duo.duoTextFieldNavigation
import cn.xfangfang.biliduo.ui.duo.rememberDuoTextFieldState
import cn.xfangfang.biliduo.ui.duo.restoreDuoFocus
import cn.xfangfang.biliduo.ui.duo.restoreDuoFocusNow
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.GamepadHintText
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.rememberDuoAnimatedProgress
import cn.xfangfang.biliduo.ui.duo.duoPressEffect
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabContent
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabColumn
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.duo.readWindowBrightness
import cn.xfangfang.biliduo.util.fixPic
import cn.xfangfang.biliduo.util.saveScreenshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateMapOf
import cn.xfangfang.biliduo.ui.duo.DuoSlidingIndicator
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot

private val LocalHudOverlay = staticCompositionLocalOf { false }

/**
 * Fullscreen single-screen overlays reuse the translucent HUD palette instead
 * of the normal dark surface theme. Defaults to false, so dual-screen and the
 * split layout keep the existing look.
 */
private val DuoBg: Color @Composable get() =
    if (LocalHudOverlay.current) Color.Black else DuoTheme.colors.bg
private val DuoSurface: Color @Composable get() =
    if (LocalHudOverlay.current) Color.Black.copy(alpha = 0.90f)
    else DuoTheme.colors.surface1
private val DuoSurfaceHigh: Color @Composable get() =
    if (LocalHudOverlay.current) Color.White.copy(alpha = 0.12f)
    else DuoTheme.colors.surface3
private val DuoPink: Color @Composable get() =
    if (LocalHudOverlay.current) Color(0xFFFF8FB1) else DuoTheme.colors.pinkInk
private val DuoTextPrimary: Color @Composable get() =
    if (LocalHudOverlay.current) Color.White else DuoTheme.colors.text
private val DuoTextSecondary: Color @Composable get() =
    if (LocalHudOverlay.current) Color.White.copy(alpha = 0.70f)
    else DuoTheme.colors.secondary
private val DuoTextTertiary: Color @Composable get() =
    if (LocalHudOverlay.current) Color.White.copy(alpha = 0.50f)
    else DuoTheme.colors.tertiary
private val DuoDivider: Color @Composable get() = DuoTheme.colors.outline

private val speedOptions = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f, 4f)

/** Official Bilibili VIP page; the app never starts an in-app purchase. */
private const val BILI_VIP_URL = "https://big.bilibili.com/mobile/big-vip"

/**
 * Bottom-screen player console. Owns no ExoPlayer: all transport commands go to
 * [PlayerController], all metadata comes from the Activity-scoped [PlayerViewModel].
 *
 * In single-screen mode the same console is used, but the left column embeds
 * the video and the intro content, and the right pane drops the intro tab.
 */
@Composable
fun PlayerConsoleScreen(
    bvid: String,
    controller: PlayerController,
    vm: PlayerViewModel,
    session: DuoSessionViewModel,
    onBack: () -> Unit,
    singleScreen: Boolean = false,
    startCid: Long? = null,
    source: PlaybackSource = PlaybackSource.ONLINE,
    pgcSeasonId: Long? = null,
    onUploaderClick: (Long) -> Unit = {},
) {
    val ui by vm.uiState.collectAsState()
    val gamepadStyle by GamepadStyleStore.style.collectAsState()
    val playback by controller.state.collectAsState()
    val overlay by session.overlay.collectAsState()
    val focusEpoch by session.focusEpoch.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { BilibiliRepository() }
    // Single-screen only: warm the sprite metadata after the first frame so it
    // never competes with startup. The dual console shows the video on the top
    // panel while dragging, so it deliberately has no thumbnail fetch.
    val videoShot by produceState<VideoShotData?>(
        initialValue = null,
        singleScreen,
        ui.currentPage?.cid,
        ui.videoInfo?.bvid,
        playback.hasRenderedFrame,
    ) {
        val cid = ui.currentPage?.cid ?: return@produceState
        val shotBvid = ui.videoInfo?.bvid.orEmpty()
        if (!singleScreen || ui.isLive || ui.isPreview ||
            ui.localFiles.isNotEmpty() || shotBvid.isBlank() || cid <= 0L ||
            !playback.hasRenderedFrame
        ) {
            return@produceState
        }
        value = repository.getVideoShot(shotBvid, cid).getOrNull()
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val videoPreferenceManager = remember {
        VideoPreferenceManager(
            context.getSharedPreferences("bili_prefs", android.content.Context.MODE_PRIVATE)
        )
    }

    var selectedTab by remember { mutableIntStateOf(defaultPlayerTab(singleScreen)) }
    var singleMenuOpen by remember { mutableStateOf(false) }
    var singleMenuTab by remember { mutableIntStateOf(0) }
    var singleFullscreen by remember { mutableStateOf(false) }
    // Single-screen menu shortcuts can open the playback settings sheet at a
    // specific tab (audio / sleep). Consumed when the overlay composes.
    var pendingSettingsSection by remember { mutableIntStateOf(-1) }
    val singleMenuChoice = rememberDuoChoiceController()
    // Gesture brightness belongs to the window that hosts the app (top Activity
    // or, later, the bottom Presentation), not always the default display.
    val hostWindow = cn.xfangfang.biliduo.ui.duo.LocalDuoHostWindow.current
    var gestureBrightness by remember {
        androidx.compose.runtime.mutableFloatStateOf(
            readWindowBrightness(hostWindow, context)
        )
    }
    // Speed changes are layered: the touch long-press hold is transient and the
    // L3/R3 latch survives until cancelled. L2/R2 are separate seek controls
    // (continuous rewind / fast-forward), not speed changes.
    var touchHoldSpeed by remember { mutableStateOf<Float?>(null) }
    var latchBoostSpeed by remember { mutableStateOf<Float?>(null) }
    /** true = R3 fast-forward latch, false = L3 slow-down latch. */
    var latchBoostFast by remember { mutableStateOf(true) }
    // Speed to restore when every boost is cleared.
    var speedBeforeBoost by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var seekHoldJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun captureBaseSpeedIfIdle() {
        if (touchHoldSpeed == null && latchBoostSpeed == null) {
            speedBeforeBoost = playback.speed
        }
    }

    fun publishBoostSpeed() {
        val target = touchHoldSpeed ?: latchBoostSpeed
        controller.setSpeed(target ?: speedBeforeBoost)
        controller.setBoostSpeed(target)
    }

    fun setTouchHold(target: Float?) {
        if (target == null) {
            if (touchHoldSpeed == null) return
            touchHoldSpeed = null
        } else {
            captureBaseSpeedIfIdle()
            touchHoldSpeed = target
        }
        publishBoostSpeed()
    }

    fun cancelSeekHold() {
        seekHoldJob?.cancel()
        seekHoldJob = null
        controller.setSeekHint(0)
    }

    fun stopSeekHold() {
        cancelSeekHold()
        controller.endSeekScrub()
    }

    /**
     * L2/R2 hold: scan backwards/forwards until released. The controller
     * pauses and switches to sync-point seeks (mpv fast-seek / Telegram
     * NEXT_SYNC / PREVIOUS_SYNC), waits for the rendered frame of each step so
     * the bar and the picture stay together, then resumes on release.
     */
    fun startSeekHold(direction: Int) {
        cancelSeekHold()
        controller.beginSeekScrub(direction)
        controller.setSeekHint(direction)
        seekHoldJob = scope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            while (true) {
                val step = scrubStepMs(SystemClock.elapsedRealtime() - startedAt)
                if (!controller.seekStepAndAwaitFrame(direction * step)) {
                    break
                }
                delay(PLAYER_SEEK_INTERVAL_MS)
            }
            // Stopped at 0/end while the key is still held. Keep the job
            // reference so the key-up can still end the paused scrub.
            controller.setSeekHint(0)
        }
    }

    /**
     * R3 steps fast-forward 2x -> 3x -> 4x; L3 steps slow-down
     * 0.75x -> 0.5x. Once either latch is active, pressing the opposite
     * stick button cancels it.
     */
    fun toggleLatchBoost(keyCode: Int) {
        val wantsFast = keyCode == android.view.KeyEvent.KEYCODE_BUTTON_THUMBR
        val current = latchBoostSpeed
        if (current == null) {
            captureBaseSpeedIfIdle()
            latchBoostFast = wantsFast
            latchBoostSpeed = if (wantsFast) {
                PLAYER_BOOST_START_SPEED
            } else {
                PLAYER_SLOW_START_SPEED
            }
        } else if (latchBoostFast == wantsFast) {
            latchBoostSpeed = if (wantsFast) {
                nextPlaybackBoostSpeed(current)
            } else {
                nextPlaybackSlowSpeed(current)
            }
        } else {
            latchBoostSpeed = null
        }
        publishBoostSpeed()
    }

    fun clearHoldBoosts() {
        stopSeekHold()
        if (touchHoldSpeed == null) return
        touchHoldSpeed = null
        controller.setSpeed(latchBoostSpeed ?: speedBeforeBoost)
        controller.setBoostSpeed(latchBoostSpeed)
    }

    /** Picking a speed in the menu replaces the whole boost layer. */
    fun openSpeedOverlay() {
        stopSeekHold()
        val hadBoost = touchHoldSpeed != null || latchBoostSpeed != null
        touchHoldSpeed = null
        latchBoostSpeed = null
        controller.setBoostSpeed(null)
        if (hadBoost) controller.setSpeed(speedBeforeBoost)
        session.openOverlay(DuoOverlay.SPEED)
    }
    androidx.compose.runtime.DisposableEffect(hostWindow) {
        val original = hostWindow?.attributes?.screenBrightness ?: -1f
        onDispose {
            hostWindow?.let { window ->
                window.attributes = window.attributes.apply { screenBrightness = original }
            }
        }
    }
    var seekDrag by remember { mutableStateOf<Float?>(null) }
    val playFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    RegisterDuoPrimaryFocus("player_primary", playFocus)
    val sliderFocus = remember { FocusRequester() }
    val tabFocus = remember { List(5) { FocusRequester() } }
    val seasonFirstFocus = remember { FocusRequester() }
    val seasonEpisodes = remember(ui.videoInfo?.ugcSeason) {
        ui.videoInfo?.ugcSeason.episodeItems()
    }
    val hasSeason = seasonEpisodes.isNotEmpty()
    val nextPageFocus = remember { FocusRequester() }
    val qualityFocus = remember { FocusRequester() }
    val speedFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }
    val danmakuSendFocus = remember { FocusRequester() }
    val likeFocus = remember { FocusRequester() }
    val coinFocus = remember { FocusRequester() }
    val favoriteFocus = remember { FocusRequester() }
    val watchLaterFocus = remember { FocusRequester() }
    val shareFocus = remember { FocusRequester() }
    val downloadFocus = remember { FocusRequester() }
    val uploaderFocus = remember { FocusRequester() }
    val followFocus = remember { FocusRequester() }
    var playFocused by remember { mutableStateOf(false) }
    var rightPaneFocused by remember { mutableStateOf(false) }
    val rightPaneFocusedState by rememberUpdatedState(rightPaneFocused)
    var initialFocusApplied by remember { mutableStateOf(false) }
    var pendingOverlayFocus by remember { mutableStateOf<FocusRequester?>(null) }
    var observedOverlay by remember { mutableStateOf<DuoOverlay?>(null) }
    var danmakuDraft by remember { mutableStateOf("") }
    var danmakuSending by remember { mutableStateOf(false) }
    var danmakuSendError by remember { mutableStateOf<String?>(null) }
    var lastSentDmid by remember { mutableStateOf(0L) }
    var lastSentCid by remember { mutableStateOf(0L) }
    var danmakuMode by remember { mutableStateOf(1) }
    var danmakuColor by remember { mutableStateOf(0xFFFFFFL) }
    var recallingDanmaku by remember { mutableStateOf(false) }
    var downloadQuality by remember { mutableStateOf<QualityOption?>(null) }
    var downloadRange by remember { mutableIntStateOf(0) }
    var downloadPicked by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val aid = ui.videoInfo?.aid
    val videoBvid = ui.videoInfo?.bvid
    val ownerMid = ui.videoInfo?.owner?.mid
    var isFollowed by remember(ownerMid) { mutableStateOf<Boolean?>(null) }
    var followBusy by remember(ownerMid) { mutableStateOf(false) }
    var isFavorited by remember(aid) { mutableStateOf<Boolean?>(null) }
    var favBusy by remember(aid) { mutableStateOf(false) }
    var favDelta by remember(aid) { mutableStateOf(0L) }
    var isLiked by remember(aid) { mutableStateOf<Boolean?>(null) }
    var likeBusy by remember(aid) { mutableStateOf(false) }
    var likeDelta by remember(aid) { mutableStateOf(0L) }
    var coinsGiven by remember(aid) { mutableStateOf<Int?>(null) }
    var coinBusy by remember(aid) { mutableStateOf(false) }
    var coinDelta by remember(aid) { mutableStateOf(0L) }
    var coinChoice by remember { mutableIntStateOf(1) }
    var favFolders by remember { mutableStateOf<List<FavFolder>>(emptyList()) }
    var favFoldersLoading by remember { mutableStateOf(false) }
    var favFoldersError by remember { mutableStateOf<String?>(null) }

    var watchLaterBusy by remember(aid) { mutableStateOf(false) }
    val pgcFollowFocus = remember { FocusRequester() }
    var pgcFollowed by remember(pgcSeasonId) { mutableStateOf<Boolean?>(null) }
    var pgcFollowBusy by remember(pgcSeasonId) { mutableStateOf(false) }

    var comments by remember(aid) { mutableStateOf<List<CommentItem>>(emptyList()) }
    var commentsLoading by remember(aid) { mutableStateOf(false) }
    var commentsEnded by remember(aid) { mutableStateOf(false) }
    var commentsError by remember(aid) { mutableStateOf<String?>(null) }
    val selfMid = remember { BilibiliApi.parseSelfMid() }
    val commentComposeFocus = remember { FocusRequester() }
    val commentHotFocus = remember { FocusRequester() }
    val commentLatestFocus = remember { FocusRequester() }
    var commentDraft by remember { mutableStateOf("") }
    var commentReplyTarget by remember { mutableStateOf<CommentItem?>(null) }
    var commentReplyRoot by remember { mutableStateOf<CommentItem?>(null) }
    var commentSending by remember { mutableStateOf(false) }
    var commentSendError by remember { mutableStateOf<String?>(null) }
    var commentDeleteTarget by remember { mutableStateOf<CommentItem?>(null) }
    var commentDeleting by remember { mutableStateOf(false) }
    var commentDeleteError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(overlay) {
        val previous = observedOverlay
        observedOverlay = overlay
        if (previous != null && overlay == null) {
            val target = pendingOverlayFocus ?: if (singleScreen) null else playFocus
            pendingOverlayFocus = null
            // Immediate restore keeps a quick Down after B on the opener and
            // moves it to the next row. The old 300ms retry snapped the ring
            // back to the opener after the user had already moved.
            if (target != null) restoreDuoFocus(target)
        }
    }
    var nextCursor by remember(aid) { mutableIntStateOf(0) }
    var commentsLoaded by remember(aid) { mutableStateOf(false) }
    var commentsRequestId by remember(aid) { mutableIntStateOf(0) }
    var commentSort by remember(aid) { mutableIntStateOf(3) }
    var commentLikeState by remember(aid) { mutableStateOf<Map<Long, Boolean>>(emptyMap()) }
    var commentLikeDelta by remember(aid) { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    var commentDislikeState by remember(aid) { mutableStateOf<Map<Long, Boolean>>(emptyMap()) }
    var expandedReplies by remember(aid) { mutableStateOf<Set<Long>>(emptySet()) }
    var repliesByRoot by remember(aid) { mutableStateOf<Map<Long, List<CommentItem>>>(emptyMap()) }
    var repliesLoading by remember(aid) { mutableStateOf<Set<Long>>(emptySet()) }
    var repliesError by remember(aid) { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var repliesPage by remember(aid) { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    var expandedComments by remember(aid) { mutableStateOf<Set<Long>>(emptySet()) }
    var viewerPictures by remember { mutableStateOf<List<CommentPicture>>(emptyList()) }
    var viewerStartIndex by remember { mutableIntStateOf(0) }

    var related by remember(ownerMid, videoBvid) { mutableStateOf<List<UserVideoItem>>(emptyList()) }
    var relatedLoading by remember(ownerMid, videoBvid) { mutableStateOf(false) }
    var relatedLoaded by remember(ownerMid, videoBvid) { mutableStateOf(false) }

    // Session-local sleep timer. 0 = off; remaining is updated once a second
    // for the settings row while the deadline drives the pause.
    var sleepDeadlineMs by remember { mutableLongStateOf(0L) }
    var sleepRemainingMs by remember { mutableLongStateOf(0L) }
    var sleepMinutes by remember { mutableIntStateOf(0) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun captureScreenshot() {
        scope.launch {
            val bitmap = controller.captureVideoFrame()
            if (bitmap == null) {
                toast("当前画面无法截图")
                return@launch
            }
            val uri = withContext(Dispatchers.IO) { saveScreenshot(context, bitmap) }
            bitmap.recycle()
            toast(if (uri == null) "截图保存失败" else "截图已保存到相册")
        }
    }

    LaunchedEffect(sleepDeadlineMs) {
        if (sleepDeadlineMs <= 0L) {
            sleepRemainingMs = 0L
            return@LaunchedEffect
        }
        while (true) {
            val remaining = (sleepDeadlineMs - System.currentTimeMillis()).coerceAtLeast(0L)
            sleepRemainingMs = remaining
            if (remaining <= 0L) {
                controller.pause()
                toast("睡眠定时结束，已暂停播放")
                sleepDeadlineMs = 0L
                sleepMinutes = 0
                break
            }
            delay(1_000L)
        }
    }

    LaunchedEffect(ui.qualityFallbackNotice) {
        val message = ui.qualityFallbackNotice ?: return@LaunchedEffect
        toast(message)
        vm.clearQualityFallbackNotice()
    }

    fun addToWatchLater() {
        if (watchLaterBusy) return
        val videoAid = aid ?: return
        if (selfMid == null) {
            toast("请先登录")
            return
        }
        watchLaterBusy = true
        scope.launch {
            repository.addWatchLater(videoAid)
                .onSuccess {
                    watchLaterBusy = false
                    toast("已加入稍后再看")
                }
                .onFailure {
                    watchLaterBusy = false
                    toast(it.message ?: "加入稍后再看失败")
                }
        }
    }

    LaunchedEffect(pgcSeasonId, selfMid, ui.isPgc) {
        val seasonId = pgcSeasonId ?: return@LaunchedEffect
        if (!ui.isPgc) return@LaunchedEffect
        repository.getPgcFollowStatus(seasonId).onSuccess { pgcFollowed = it }
    }

    fun togglePgcFollow() {
        val seasonId = pgcSeasonId ?: return
        if (pgcFollowBusy) return
        if (selfMid == null) {
            toast("请先登录")
            return
        }
        val target = pgcFollowed != true
        val previous = pgcFollowed
        pgcFollowed = target
        pgcFollowBusy = true
        scope.launch {
            repository.setPgcFollow(seasonId, target)
                .onSuccess {
                    pgcFollowBusy = false
                    toast(if (target) "已追番" else "已取消追番")
                }
                .onFailure {
                    pgcFollowBusy = false
                    pgcFollowed = previous
                    toast(it.message ?: "追番操作失败")
                }
        }
    }

    /** A Presentation cannot host a share chooser, so copy the link like the
     *  dynamic reader does. */
    fun shareVideo() {
        val url = ui.shareUrl
        if (url.isBlank()) {
            toast("暂无可分享链接")
            return
        }
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("Bili-Duo", url))
        toast("链接已复制")
    }

    fun recallLastDanmaku() {
        if (recallingDanmaku) return
        val dmid = lastSentDmid
        val cid = lastSentCid
        if (dmid <= 0L || cid <= 0L) return
        recallingDanmaku = true
        scope.launch {
            repository.recallDanmaku(cid = cid, dmid = dmid)
                .onSuccess {
                    recallingDanmaku = false
                    lastSentDmid = 0L
                    lastSentCid = 0L
                    toast("弹幕已撤回")
                    vm.refreshDanmaku()
                    requestDuoFocusWhenReady(
                        danmakuSendFocus,
                        DuoFocusController.interactionEpoch(),
                        allowRailLocked = true,
                    )
                }
                .onFailure { error ->
                    recallingDanmaku = false
                    toast(error.message ?: "撤回失败")
                }
        }
    }

    LaunchedEffect(overlay) {
        if (overlay != DuoOverlay.DANMAKU_SEND && overlay != DuoOverlay.COMMENT_SEND) {
            keyboard?.hide()
        }
    }

    fun submitDanmaku() {
        if (danmakuSending) return
        val text = danmakuDraft.trim()
        val validation = validateDanmakuText(text)
        if (validation != null) {
            danmakuSendError = validation
            return
        }
        if (ui.isPgc) {
            danmakuSendError = "番剧弹幕发送暂未开放"
            return
        }
        if (BilibiliApi.loginCookies.isBlank() || BilibiliApi.biliJct.isBlank()) {
            danmakuSendError = "请先登录"
            return
        }
        val aid = ui.videoInfo?.aid ?: 0L
        val cid = ui.currentPage?.cid ?: 0L
        if (aid <= 0L || cid <= 0L) {
            danmakuSendError = "当前视频暂不支持发送弹幕"
            return
        }
        danmakuSending = true
        danmakuSendError = null
        scope.launch {
            repository.sendDanmaku(
                aid = aid,
                cid = cid,
                bvid = ui.videoInfo?.bvid ?: bvid,
                message = text,
                progressMs = playback.positionMs,
                mode = danmakuMode,
                color = danmakuColor,
            )
                .onSuccess { dmid ->
                    danmakuSending = false
                    danmakuDraft = ""
                    danmakuSendError = null
                    lastSentDmid = dmid
                    lastSentCid = cid
                    session.closeOverlay()
                    keyboard?.hide()
                    toast("弹幕已发送")
                    vm.refreshDanmaku()
                }
                .onFailure { error ->
                    danmakuSending = false
                    danmakuSendError = error.message ?: "发送失败"
                }
        }
    }

    fun openImages(
        pictures: List<CommentPicture>,
        index: Int,
        requester: FocusRequester,
    ) {
        if (pictures.isEmpty()) return
        viewerPictures = pictures
        viewerStartIndex = index.coerceIn(0, pictures.lastIndex)
        // Return the ring to the thumbnail that opened the viewer, not to the
        // play button on the other pane.
        pendingOverlayFocus = requester
        session.openOverlay(DuoOverlay.IMAGE)
    }

    fun leave() {
        controller.stop()
        vm.reset()
        session.onPlayerExited()
        onBack()
    }

    BackHandler {
        when {
            !singleScreen -> leave()
            overlay != null || DuoImeState.shown -> session.handleBackKey()
            singleMenuChoice.request != null -> dismissDuoChoice(singleMenuChoice, scope)
            singleMenuOpen -> singleMenuOpen = false
            singleFullscreen -> singleFullscreen = false
            else -> session.handleBackKey()
        }
    }

    LaunchedEffect(Unit) {
        session.onPlayerEntered()
        when {
            pgcSeasonId != null -> vm.loadPgc(pgcSeasonId, startCid)
            bvid.isNotBlank() -> vm.load(bvid, startCid, source)
        }
    }

    // Settings defaults apply when a video/page is opened; changing speed in
    // the console only affects this video and is not written back. A new page
    // also drops any boost left over from the previous video.
    LaunchedEffect(ui.videoInfo?.bvid, ui.currentPage?.cid, source) {
        if (ui.currentPage != null) {
            val defaultSpeed = videoPreferenceManager.load().speed
            stopSeekHold()
            touchHoldSpeed = null
            latchBoostSpeed = null
            latchBoostFast = true
            speedBeforeBoost = defaultSpeed
            controller.setBoostSpeed(null)
            controller.setSpeed(defaultSpeed)
        }
    }

    // A modal takes focus away from the player, so releases of held L2/R2 may
    // never reach this screen. Drop transient holds when a menu opens.
    LaunchedEffect(overlay) {
        if (overlay != null) clearHoldBoosts()
    }

    // Same safety net when the window host stops (background/home): a lost
    // key-up must not leave the player stuck at 2x.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) clearHoldBoosts()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(focusEpoch) {
        if (session.mode.value == DuoMode.PLAYER && overlay == null) {
            val epoch = DuoFocusController.interactionEpoch()
            val ok = requestDuoFocusWhenReady(
                playFocus,
                epoch,
                allowRailLocked = true,
                maxFrames = 4,
            )
            if (ok) initialFocusApplied = true
            if (BuildConfig.DEBUG) {
                Log.d(BilibiliApp.TAG, "PlayerConsole: focus play result=$ok")
            }
        }
    }
    // The play button is disabled while playurl loads, so the first attempt can
    // fail. Focus it once media becomes active, but never steal focus later.
    LaunchedEffect(playback.isActive) {
        if (!initialFocusApplied && playback.isActive) {
            val ok = requestDuoFocusWhenReady(
                playFocus,
                DuoFocusController.interactionEpoch(),
                allowRailLocked = true,
                maxFrames = 4,
            )
            if (ok) initialFocusApplied = true
        }
    }
    // Same safety net as the top screen: if the XML fetch was never scheduled
    // for this page, request it once the media is active.
    LaunchedEffect(playback.isActive, ui.currentPage?.cid) {
        if (playback.isActive) vm.ensureDanmakuLoaded()
    }
    DisposableEffect(Unit) {
        session.setFocusBackInterceptor {
            if (rightPaneFocusedState) {
                if (!restoreDuoFocusNow(playFocus)) {
                    scope.launch { restoreDuoFocus(playFocus) }
                }
                true
            } else {
                false
            }
        }
        onDispose { session.setFocusBackInterceptor(null) }
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.stop()
            vm.reset()
            session.onPlayerExited()
        }
    }

    LaunchedEffect(aid) {
        val info = ui.videoInfo ?: return@LaunchedEffect
        isFollowed = null
        isFavorited = null
        isLiked = null
        coinsGiven = null
        if (BilibiliApi.loginCookies.isNotBlank()) {
            repository.checkRelation(info.owner.mid).onSuccess { isFollowed = it }
            repository.checkFavoured(info.aid).onSuccess { isFavorited = it }
            repository.checkVideoLiked(info.aid).onSuccess { isLiked = it }
            repository.checkVideoCoins(info.aid).onSuccess { coinsGiven = it }
        }
    }

    suspend fun loadComments(cursor: Int, force: Boolean = false) {
        val videoAid = ui.videoInfo?.aid ?: return
        if (commentsLoading && !force) return
        val requestId = ++commentsRequestId
        commentsLoading = true
        commentsError = null
        try {
            val result = repository.getComments(videoAid, page = cursor, mode = commentSort)
            result.onSuccess { list ->
                // A sort switch may have started a newer request; discard this
                // response instead of mixing two sort orders.
                if (requestId != commentsRequestId) return@onSuccess
                val fresh = (list.topReplies ?: emptyList()) + (list.replies ?: emptyList())
                comments = if (cursor == 0) {
                    fresh.distinctBy { it.rpid }
                } else {
                    (comments + fresh).distinctBy { it.rpid }
                }
                nextCursor = list.cursor?.next ?: 0
                commentsEnded = list.cursor?.isEnd ?: true
                commentsLoaded = true
            }.onFailure {
                if (requestId != commentsRequestId) return@onFailure
                commentsError = it.message ?: "评论加载失败"
            }
        } finally {
            if (requestId == commentsRequestId) commentsLoading = false
        }
    }

    LaunchedEffect(selectedTab, aid, commentSort) {
        if (selectedTab == TAB_COMMENTS && aid != null && !commentsLoaded) {
            loadComments(0, force = true)
        }
    }

    fun applyCommentSort(sort: Int) {
        if (sort == commentSort) return
        commentSort = sort
        comments = emptyList()
        commentsLoaded = false
        nextCursor = 0
        commentsEnded = false
        expandedReplies = emptySet()
        repliesByRoot = emptyMap()
        repliesPage = emptyMap()
        expandedComments = emptySet()
    }

    LaunchedEffect(selectedTab, ui.videoInfo?.bvid) {
        val relatedBvid = ui.videoInfo?.bvid ?: return@LaunchedEffect
        if (selectedTab == TAB_RELATED && !relatedLoaded) {
            relatedLoading = true
            repository.getRelatedVideos(relatedBvid)
                .onSuccess { videos ->
                    related = videos.filter { it.bvid != relatedBvid }.take(12)
                    relatedLoaded = true
                }
            relatedLoading = false
        }
    }

    fun toggleCommentLike(comment: CommentItem) {
        val videoAid = ui.videoInfo?.aid ?: return
        if (BilibiliApi.loginCookies.isBlank()) {
            toast("请先登录")
            return
        }
        val previousLiked = commentLikeState[comment.rpid] ?: (comment.action == 1)
        val previousDisliked = commentDislikeState[comment.rpid] ?: (comment.action == 2)
        val previousDelta = commentLikeDelta[comment.rpid] ?: 0
        val next = toggleLikeReaction(previousLiked, previousDisliked, previousDelta)
        commentLikeState = commentLikeState + (comment.rpid to next.liked)
        commentLikeDelta = commentLikeDelta + (comment.rpid to next.likeDelta)
        commentDislikeState = commentDislikeState + (comment.rpid to next.disliked)
        scope.launch {
            repository.likeComment(videoAid, comment.rpid, next.liked)
                .onFailure {
                    commentLikeState = commentLikeState + (comment.rpid to previousLiked)
                    commentLikeDelta = commentLikeDelta + (comment.rpid to previousDelta)
                    commentDislikeState = commentDislikeState + (comment.rpid to previousDisliked)
                    toast(it.message ?: "点赞失败")
                }
        }
    }

    fun toggleCommentDislike(comment: CommentItem) {
        val videoAid = ui.videoInfo?.aid ?: return
        if (BilibiliApi.loginCookies.isBlank() || BilibiliApi.biliJct.isBlank()) {
            toast("请先登录")
            return
        }
        val previousLiked = commentLikeState[comment.rpid] ?: (comment.action == 1)
        val previousDisliked = commentDislikeState[comment.rpid] ?: (comment.action == 2)
        val previousDelta = commentLikeDelta[comment.rpid] ?: 0
        val next = toggleDislikeReaction(previousLiked, previousDisliked, previousDelta)
        commentDislikeState = commentDislikeState + (comment.rpid to next.disliked)
        commentLikeState = commentLikeState + (comment.rpid to next.liked)
        commentLikeDelta = commentLikeDelta + (comment.rpid to next.likeDelta)
        scope.launch {
            repository.hateComment(videoAid, comment.rpid, next.disliked)
                .onFailure {
                    commentDislikeState = commentDislikeState + (comment.rpid to previousDisliked)
                    commentLikeState = commentLikeState + (comment.rpid to previousLiked)
                    commentLikeDelta = commentLikeDelta + (comment.rpid to previousDelta)
                    toast(it.message ?: "点踩失败")
                }
        }
    }

    fun openCommentComposer(target: CommentItem? = null, root: CommentItem? = null) {
        if (BilibiliApi.loginCookies.isBlank() || BilibiliApi.biliJct.isBlank()) {
            toast("请先登录")
            return
        }
        commentDraft = ""
        commentReplyTarget = target
        commentReplyRoot = root ?: target
        commentSendError = null
        pendingOverlayFocus = commentComposeFocus
        session.openOverlay(DuoOverlay.COMMENT_SEND)
    }

    fun submitComment() {
        if (commentSending) return
        val videoAid = ui.videoInfo?.aid ?: return
        if (BilibiliApi.loginCookies.isBlank() || BilibiliApi.biliJct.isBlank()) {
            commentSendError = "请先登录"
            return
        }
        val validation = validateComment(commentDraft)
        if (validation != null) {
            commentSendError = validation
            return
        }
        val text = commentDraft.trim()
        val target = commentReplyTarget
        val root = commentReplyRoot
        commentSending = true
        commentSendError = null
        scope.launch {
            repository.addComment(
                aid = videoAid,
                message = text,
                root = root?.rpid,
                parent = target?.rpid,
            ).onSuccess {
                commentSending = false
                session.closeOverlay()
                toast(if (root != null) "回复已发布" else "评论已发布")
                if (root == null) {
                    commentSort = 2
                    comments = emptyList()
                    commentsLoaded = false
                    nextCursor = 0
                    commentsEnded = false
                    expandedReplies = emptySet()
                    repliesByRoot = emptyMap()
                    repliesPage = emptyMap()
                    expandedComments = emptySet()
                    loadComments(0)
                } else {
                    repliesByRoot = repliesByRoot - root.rpid
                    repliesPage = repliesPage - root.rpid
                    expandedReplies = expandedReplies + root.rpid
                    repliesLoading = repliesLoading + root.rpid
                    repliesError = repliesError - root.rpid
                    val refreshed = repository.getReplies(videoAid, root.rpid, 1)
                    refreshed.onSuccess { list ->
                        repliesByRoot = repliesByRoot + (
                            root.rpid to list.replies.orEmpty().filter { it.rpid != root.rpid }
                        )
                        repliesPage = repliesPage + (root.rpid to 1)
                    }.onFailure { error ->
                        repliesError = repliesError + (root.rpid to (error.message ?: "回复加载失败"))
                    }
                    repliesLoading = repliesLoading - root.rpid
                }
            }.onFailure { error ->
                commentSending = false
                commentSendError = error.message ?: "发送失败"
            }
        }
    }

    fun requestDeleteComment(comment: CommentItem) {
        if (selfMid == null) {
            toast("请先登录")
            return
        }
        if (comment.member.mid != selfMid) {
            toast("只能删除自己的评论")
            return
        }
        commentDeleteTarget = comment
        commentDeleteError = null
        pendingOverlayFocus = commentComposeFocus
        session.openOverlay(DuoOverlay.COMMENT_DELETE)
    }

    fun confirmDeleteComment() {
        val target = commentDeleteTarget ?: return
        val videoAid = ui.videoInfo?.aid ?: return
        if (commentDeleting) return
        commentDeleting = true
        commentDeleteError = null
        scope.launch {
            repository.deleteComment(videoAid, target.rpid)
                .onSuccess {
                    commentDeleting = false
                    comments = comments.filterNot { it.rpid == target.rpid }
                    repliesByRoot = repliesByRoot.mapValues { (_, list) ->
                        list.filterNot { it.rpid == target.rpid }
                    }
                    session.closeOverlay()
                    toast("评论已删除")
                }
                .onFailure { error ->
                    commentDeleting = false
                    commentDeleteError = error.message ?: "删除失败"
                }
        }
    }

    fun toggleReplies(comment: CommentItem) {
        if (comment.rcount <= 0) return
        val root = comment.rpid
        if (root in expandedReplies) {
            expandedReplies = expandedReplies - root
            return
        }
        expandedReplies = expandedReplies + root
        if (repliesByRoot.containsKey(root) || root in repliesLoading) return
        val videoAid = ui.videoInfo?.aid ?: return
        repliesLoading = repliesLoading + root
        repliesError = repliesError - root
        scope.launch {
            repository.getReplies(videoAid, root = root, page = 1)
                .onSuccess { list ->
                    repliesByRoot = repliesByRoot + (
                        root to (list.replies.orEmpty().filter { it.rpid != root })
                    )
                    repliesPage = repliesPage + (root to 1)
                }
                .onFailure { error ->
                    repliesError = repliesError + (root to (error.message ?: "回复加载失败"))
                }
            repliesLoading = repliesLoading - root
        }
    }

    fun loadMoreReplies(comment: CommentItem) {
        val root = comment.rpid
        if (root in repliesLoading) return
        val videoAid = ui.videoInfo?.aid ?: return
        val nextPage = (repliesPage[root] ?: 1) + 1
        repliesLoading = repliesLoading + root
        repliesError = repliesError - root
        scope.launch {
            repository.getReplies(videoAid, root = root, page = nextPage)
                .onSuccess { list ->
                    val more = list.replies.orEmpty().filter { it.rpid != root }
                    val merged = (repliesByRoot[root].orEmpty() + more)
                        .distinctBy { it.rpid }
                    repliesByRoot = repliesByRoot + (root to merged)
                    repliesPage = repliesPage + (root to nextPage)
                }
                .onFailure { error ->
                    repliesError = repliesError + (root to (error.message ?: "回复加载失败"))
                }
            repliesLoading = repliesLoading - root
        }
    }

    fun toggleFollow() {
        val info = ui.videoInfo ?: return
        if (BilibiliApi.loginCookies.isBlank()) {
            toast("请先登录")
            return
        }
        if (followBusy) return
        if (isFollowed == null) {
            toast("关注状态加载中")
            return
        }
        val current = isFollowed == true
        scope.launch {
            followBusy = true
            repository.modifyRelation(info.owner.mid, if (current) 2 else 1)
                .onSuccess {
                    isFollowed = !current
                    toast(if (current) "已取消关注" else "已关注")
                }
                .onFailure { toast(it.message ?: "操作失败") }
            followBusy = false
        }
    }

    fun loadFavFolders() {
        val info = ui.videoInfo ?: return
        val uid = parseDedeUserId(BilibiliApi.loginCookies) ?: run {
            favFoldersError = "登录状态异常"
            return
        }
        favFoldersLoading = true
        favFoldersError = null
        scope.launch {
            repository.getFavFolders(uid, rid = info.aid)
                .onSuccess { folders ->
                    favFolders = folders
                    if (isFavorited == null) isFavorited = folders.any { it.favState == 1 }
                }
                .onFailure { favFoldersError = it.message ?: "收藏夹加载失败" }
            favFoldersLoading = false
        }
    }

    fun openFavoriteOverlay() {
        val info = ui.videoInfo ?: return
        if (BilibiliApi.loginCookies.isBlank()) {
            toast("请先登录")
            return
        }
        if (favBusy) return
        if (isFavorited == null) {
            toast("收藏状态加载中")
            return
        }
        pendingOverlayFocus = favoriteFocus
        favFolders = emptyList()
        session.openOverlay(DuoOverlay.FAVORITE)
        loadFavFolders()
    }

    fun selectFavoriteFolder(folder: FavFolder) {
        val info = ui.videoInfo ?: return
        if (favBusy) return
        val adding = folder.favState != 1
        scope.launch {
            favBusy = true
            val result = if (adding) {
                repository.dealFavResource(info.aid, folder.id.toString(), "")
            } else {
                repository.dealFavResource(info.aid, "", folder.id.toString())
            }
            result.onSuccess {
                val wasFavorited = isFavorited == true
                val stillFavorited = if (adding) {
                    true
                } else {
                    favFolders.any { it.id != folder.id && it.favState == 1 }
                }
                isFavorited = stillFavorited
                if (wasFavorited != stillFavorited) {
                    favDelta += if (stillFavorited) 1L else -1L
                }
                toast(if (adding) "已收藏到「${folder.title}」" else "已取消收藏")
                session.closeOverlay()
            }.onFailure { toast(it.message ?: "操作失败") }
            favBusy = false
        }
    }

    fun toggleLike() {
        val info = ui.videoInfo ?: return
        if (BilibiliApi.loginCookies.isBlank()) {
            toast("请先登录")
            return
        }
        if (likeBusy) return
        if (isLiked == null) {
            toast("点赞状态加载中")
            return
        }
        val current = isLiked == true
        scope.launch {
            likeBusy = true
            repository.likeVideo(info.aid, !current)
                .onSuccess {
                    isLiked = !current
                    likeDelta += if (current) -1L else 1L
                    toast(if (current) "已取消点赞" else "已点赞")
                }
                .onFailure { toast(it.message ?: "操作失败") }
            likeBusy = false
        }
    }

    fun openCoinOverlay() {
        val info = ui.videoInfo ?: return
        if (BilibiliApi.loginCookies.isBlank()) {
            toast("请先登录")
            return
        }
        if (coinBusy) return
        if (coinsGiven == null) {
            toast("投币状态加载中")
            return
        }
        if ((coinsGiven ?: 0) >= 2) {
            toast("已投过 2 枚硬币")
            return
        }
        coinChoice = 1
        pendingOverlayFocus = coinFocus
        session.openOverlay(DuoOverlay.COIN)
    }

    fun giveCoin(multiply: Int) {
        val info = ui.videoInfo ?: return
        if (BilibiliApi.loginCookies.isBlank()) {
            toast("请先登录")
            return
        }
        if (coinBusy) return
        val remaining = 2 - (coinsGiven ?: 0)
        if (remaining <= 0) {
            toast("已投过 2 枚硬币")
            return
        }
        val amount = multiply.coerceIn(1, remaining)
        scope.launch {
            coinBusy = true
            repository.addVideoCoin(info.aid, multiply = amount)
                .onSuccess {
                    coinsGiven = (coinsGiven ?: 0) + amount
                    coinDelta += amount.toLong()
                    toast("已投 $amount 枚硬币")
                    session.closeOverlay()
                }
                .onFailure { toast(it.message ?: "投币失败，请检查硬币余额") }
            coinBusy = false
        }
    }

    fun startDownload() {
        val info = ui.videoInfo ?: return
        if (ui.isPgc) {
            toast("番剧下载暂未开放")
            return
        }
        if (AppSettings.wifiOnlyDownload && !AppSettings.isWifiConnected(context)) {
            toast("已开启仅 Wi-Fi 下载")
            return
        }
        downloadQuality = ui.currentQuality ?: ui.availableQualities.firstOrNull()
        downloadRange = 0
        downloadPicked = emptySet()
        pendingOverlayFocus = downloadFocus
        session.openOverlay(DuoOverlay.DOWNLOAD)
    }

    fun enqueueDownload() {
        val info = ui.videoInfo ?: return
        val page = ui.currentPage ?: return
        val quality = downloadQuality ?: ui.currentQuality ?: return
        val manager = DownloadManager.getInstance(context)
        if (downloadRange == 2) {
            val picked = ui.pages.filter { it.cid in downloadPicked }
            if (picked.isEmpty()) {
                toast("请选择要下载的分P")
                return
            }
            val queued = manager.startBatchDownload(
                bvid = info.bvid,
                videoTitle = info.title,
                cover = info.pic,
                pages = picked.map {
                    DownloadManager.BatchPageInfo(
                        cid = it.cid,
                        page = it.page,
                        part = it.part,
                        aid = info.aid,
                    )
                },
                quality = quality.quality,
                qualityDesc = quality.description,
            )
            toast(if (queued > 0) "已加入 $queued 个分P" else "没有可加入的分P")
            session.closeOverlay()
        } else if (downloadRange == 1 && ui.pages.size > 1) {
            val queued = manager.startBatchDownload(
                bvid = info.bvid,
                videoTitle = info.title,
                cover = info.pic,
                pages = ui.pages.map {
                    DownloadManager.BatchPageInfo(
                        cid = it.cid,
                        page = it.page,
                        part = it.part,
                        aid = info.aid,
                    )
                },
                quality = quality.quality,
                qualityDesc = quality.description,
            )
            toast(if (queued > 0) "已加入 $queued 个分P" else "没有可加入的分P")
            session.closeOverlay()
        } else {
            scope.launch {
                repository.getPlayUrl(info.bvid, page.cid, quality.quality)
                    .onSuccess { url ->
                        manager.startDownload(
                            bvid = info.bvid,
                            cid = page.cid,
                            title = info.title,
                            cover = info.pic,
                            quality = quality.quality,
                            qualityDesc = quality.description,
                            url = url,
                            page = page.page,
                            part = page.part,
                            aid = info.aid,
                        )
                        toast("已加入下载")
                        session.closeOverlay()
                    }
                    .onFailure { toast(it.message ?: "获取下载地址失败") }
            }
        }
    }

    fun switchPage(page: VideoPage) {
        if (page.cid == ui.currentPage?.cid) return
        controller.reportNow()
        vm.selectPage(page)
    }

    /**
     * Switching from the related/season list to another tab removes the
     * focused node. Without a focused row the root key handler stops seeing
     * L1/R1, so put the ring on the first visible tab once the layout settles.
     */
    fun restoreTabFocusSoon() {
        val target = if (singleScreen) TAB_COMMENTS else TAB_INTRO
        val epoch = DuoFocusController.interactionEpoch()
        scope.launch {
            requestDuoFocusWhenReady(
                tabFocus[target],
                epoch,
                allowRailLocked = true,
                maxFrames = 4,
            )
        }
    }

    fun playRelated(item: UserVideoItem) {
        controller.reportNow()
        // Single-screen keeps the current tab (comments by default): the intro
        // content is always visible under the video, so jumping away from the
        // list the user is browsing is unnecessary.
        if (!singleScreen) selectedTab = TAB_INTRO
        vm.load(item.bvid)
        if (!singleScreen) restoreTabFocusSoon()
    }

    fun cycleTab(step: Int) {
        val next = cyclePlayerTab(selectedTab, step, singleScreen, hasSeason)
        selectedTab = next
        val epoch = DuoFocusController.interactionEpoch()
        scope.launch {
            requestDuoFocusWhenReady(
                tabFocus[next],
                epoch,
                allowRailLocked = true,
                maxFrames = 4,
            )
        }
    }

    LaunchedEffect(ui.videoInfo?.bvid, hasSeason) {
        if (!hasSeason && selectedTab == TAB_SEASON) {
            selectedTab = if (singleScreen) TAB_COMMENTS else TAB_INTRO
        }
    }

    val currentIndex = ui.pages.indexOfFirst { it.cid == ui.currentPage?.cid }
    val hasPrev = currentIndex > 0
    val hasNext = currentIndex in 0 until ui.pages.size - 1
    val nextPage = if (hasNext) ui.pages[currentIndex + 1] else null
    val info = ui.videoInfo
    val duration = playback.durationMs.coerceAtLeast(1L)
    val rawPosition = playback.positionMs.coerceIn(0L, duration).toFloat()
    val smoothPosition = rememberDuoAnimatedProgress(
        target = rawPosition,
        resetKey = ui.currentPage?.cid,
    )
    val sliderValue = seekDrag ?: smoothPosition

    @Composable
    fun ConsoleLeftPane() {
            // Left: playback controls, fixed 272dp like the 544px mockup column.
            Column(
                modifier = Modifier
                    .width(272.dp)
                    .fillMaxHeight(),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .focusRequester(backFocus)
                            .focusProperties {
                                up = FocusRequester.Cancel
                                down = sliderFocus
                            }
                            .duoFocusRing(CircleShape)
                            .clip(CircleShape)
                            .duoClickable(onClick = ::leave),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "退出播放",
                            tint = DuoTextSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = ui.title.ifBlank { if (ui.isLoading) "正在加载…" else "未选择视频" },
                        color = DuoTextPrimary,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (ui.isPreview) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .height(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(DuoPink.copy(alpha = 0.16f))
                                .border(1.dp, DuoPink.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("试看", color = DuoPink, fontSize = 9.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                if (ui.isPreview) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (playback.ended) {
                                ui.previewToast.ifBlank { "试看结束 · 完整内容需要大会员" }
                            } else {
                                "试看片段 · 完整内容需要大会员"
                            },
                            color = DuoPink,
                            fontSize = 9.5.sp,
                            maxLines = 2,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "了解大会员 ›",
                            color = DuoPink,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .duoClickable {
                                    session.openOverlay(DuoOverlay.VIP_GUIDE)
                                }
                                .padding(horizontal = 3.dp, vertical = 2.dp),
                        )
                    }
                }

                Spacer(Modifier.height(5.dp))
                Text(
                    text = buildString {
                        val owner = info?.owner?.name
                        if (!owner.isNullOrBlank()) append(owner)
                        val views = info?.stat?.view ?: 0L
                        if (views > 0) {
                            if (isNotEmpty()) append(" · ")
                            append("${formatCount(views)}播放")
                        }
                        val danmaku = info?.stat?.danmaku ?: 0L
                        if (danmaku > 0) {
                            if (isNotEmpty()) append(" · ")
                            append("${formatCount(danmaku)}弹幕")
                        }
                        if (isEmpty()) {
                            append(if (source == PlaybackSource.LOCAL) "本地视频" else "在线视频")
                        }
                    },
                    color = DuoTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatTime(seekDrag?.toLong() ?: playback.positionMs),
                        color = DuoTextTertiary,
                        fontSize = 10.5.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = formatTime(playback.durationMs),
                        color = DuoTextTertiary,
                        fontSize = 10.5.sp,
                    )
                }
                var sliderFocused by remember { mutableStateOf(false) }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .duoFocusRing(RoundedCornerShape(6.dp), focused = sliderFocused),
                    contentAlignment = Alignment.Center,
                ) {
                    Slider(
                        value = sliderValue,
                        onValueChange = { seekDrag = it },
                        onValueChangeFinished = {
                            seekDrag?.let { controller.seekTo(it.toLong()) }
                            seekDrag = null
                        },
                        valueRange = 0f..duration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = DuoPink,
                            activeTrackColor = DuoPink,
                            inactiveTrackColor = DuoDivider,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .focusRequester(sliderFocus)
                            .focusProperties {
                                up = backFocus
                                down = playFocus
                            }
                            .onFocusChanged { sliderFocused = it.hasFocus }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) {
                                    false
                                } else {
                                    when (event.key) {
                                        Key.DirectionLeft -> {
                                            controller.seekBy(-10_000L)
                                            true
                                        }
                                        Key.DirectionRight -> {
                                            controller.seekBy(10_000L)
                                            true
                                        }
                                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                            controller.togglePlay()
                                            true
                                        }
                                        else -> false
                                    }
                                }
                            },
                    )
                }

                // The slider ring extends ~5.75dp outside its 30dp box; keep
                // enough gap so it never touches the play/pause button ring.
                Spacer(Modifier.height(14.dp))
                val transportNav = Modifier.focusProperties {
                    up = sliderFocus
                    down = if (!ui.isPgc) danmakuSendFocus else qualityFocus
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TransportButton(
                        icon = Icons.Filled.SkipPrevious,
                        description = "上一P",
                        enabled = hasPrev,
                        onClick = { if (hasPrev) switchPage(ui.pages[currentIndex - 1]) },
                        modifier = transportNav,
                    )
                    TransportButton(
                        icon = Icons.Filled.Replay10,
                        description = "后退10秒",
                        enabled = playback.isActive,
                        onClick = { controller.seekBy(-10_000L) },
                        modifier = transportNav,
                    )
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .focusRequester(playFocus)
                            .focusProperties {
                                up = sliderFocus
                                down = if (!ui.isPgc) danmakuSendFocus else qualityFocus
                            }
                            .onFocusChanged {
                                playFocused = it.isFocused
                                if (BuildConfig.DEBUG) {
                                    Log.d(
                                        BilibiliApp.TAG,
                                        "PlayerConsole: play focus=${it.isFocused}",
                                    )
                                }
                            }
                            .duoFocusRing(CircleShape, focused = playFocused)
                            .clip(CircleShape)
                            .background(if (playback.isActive) DuoPink else DuoSurfaceHigh)
                            // Keep this focusable while playurl is loading so
                            // initial D-pad focus lands here; click is a no-op
                            // until media is active.
                            .duoClickable(enabled = true) {
                                if (playback.isActive) controller.togglePlay()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (playback.isBuffering || ui.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = DuoTheme.colors.onPink,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playback.isPlaying) "暂停" else "播放",
                                tint = DuoTheme.colors.onPink,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    TransportButton(
                        icon = Icons.Filled.Forward10,
                        description = "前进10秒",
                        enabled = playback.isActive,
                        onClick = { controller.seekBy(10_000L) },
                        modifier = transportNav,
                    )
                    TransportButton(
                        icon = Icons.Filled.SkipNext,
                        description = "下一P",
                        enabled = hasNext,
                        onClick = { if (hasNext) switchPage(ui.pages[currentIndex + 1]) },
                        modifier = transportNav,
                    )
                }

                if (!ui.isPgc) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Match the chips row's 8dp scroll inset so the
                            // input box and quality chip share a left edge.
                            .padding(horizontal = 8.dp)
                            .height(30.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .focusRequester(danmakuSendFocus)
                                .focusProperties {
                                    up = playFocus
                                    down = qualityFocus
                                }
                                .duoFocusRing(RoundedCornerShape(7.dp))
                                .clip(RoundedCornerShape(7.dp))
                                .background(DuoSurfaceHigh)
                                .border(1.dp, DuoDivider, RoundedCornerShape(7.dp))
                                .duoClickable {
                                    danmakuDraft = ""
                                    danmakuSendError = null
                                    pendingOverlayFocus = danmakuSendFocus
                                    session.openOverlay(DuoOverlay.DANMAKU_SEND)
                                }
                                .padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = DuoPink,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (BilibiliApi.loginCookies.isBlank()) {
                                    "登录后发弹幕…"
                                } else {
                                    "发一条弹幕…"
                                },
                                color = DuoTextTertiary,
                                fontSize = 9.5.sp,
                            )
                            Spacer(Modifier.weight(1f))
                            Text("滚动", color = DuoTextTertiary, fontSize = 8.sp)
                        }
                        if (lastSentDmid > 0L && lastSentCid == ui.currentPage?.cid) {
                            Box(
                                modifier = Modifier
                                    .width(54.dp)
                                    .height(30.dp)
                                    .duoFocusRing(RoundedCornerShape(7.dp))
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(DuoPink.copy(alpha = 0.10f))
                                    .border(1.dp, DuoPink.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                                    .duoClickable(enabled = !recallingDanmaku) {
                                        recallLastDanmaku()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (recallingDanmaku) "撤回中" else "撤回",
                                    color = DuoPink,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                val chipUp = if (!ui.isPgc) danmakuSendFocus else playFocus
                val chipDown = Modifier.focusProperties {
                    up = chipUp
                    // No next-page card means this is the bottom of the left
                    // pane; Down must not jump into the comment pane.
                    down = if (nextPage != null) nextPageFocus else FocusRequester.Cancel
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .horizontalScroll(rememberScrollState())
                        // Inset the chips inside the scroll viewport so the
                        // first/last chip's focus ring is not clipped.
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ConsoleChip(
                        text = ui.currentQuality?.description?.let(::shortQualityLabel)
                            ?: if (ui.isLoading) "清晰度" else "默认画质",
                        active = false,
                        modifier = chipDown.then(Modifier.focusRequester(qualityFocus)),
                        onClick = {
                            pendingOverlayFocus = qualityFocus
                            session.openOverlay(DuoOverlay.QUALITY)
                        },
                    )
                    ConsoleChip(
                        text = formatSpeed(playback.speed),
                        active = playback.speed != 1f,
                        modifier = chipDown.then(Modifier.focusRequester(speedFocus)),
                        onClick = {
                            pendingOverlayFocus = speedFocus
                            openSpeedOverlay()
                        },
                    )
                    ConsoleChip(
                        text = if (ui.danmakuEnabled) "弹幕 开" else "弹幕 关",
                        active = ui.danmakuEnabled,
                        modifier = chipDown,
                        onClick = { vm.toggleDanmaku() },
                    )
                    ConsoleIconChip(
                        icon = Icons.Outlined.PhotoCamera,
                        description = "截图",
                        modifier = chipDown,
                        onClick = { captureScreenshot() },
                    )
                    ConsoleIconChip(
                        icon = Icons.Filled.Settings,
                        description = "播放设置",
                        modifier = chipDown.then(Modifier.focusRequester(settingsFocus)),
                        onClick = {
                            pendingOverlayFocus = settingsFocus
                            session.openOverlay(DuoOverlay.SETTINGS)
                        },
                    )
                }

                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(DuoDivider))
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("接下来播放", color = DuoTextTertiary, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = when {
                            ui.isPgc -> "共 ${ui.pages.size} 集"
                            ui.pages.size > 1 -> "共 ${ui.pages.size}P"
                            else -> "单P"
                        },
                        color = DuoTextTertiary,
                        fontSize = 10.sp,
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (nextPage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(nextPageFocus)
                            .focusProperties {
                                up = qualityFocus
                                down = FocusRequester.Cancel
                            }
                            .duoFocusRing(RoundedCornerShape(7.dp))
                            .clip(RoundedCornerShape(7.dp))
                            .background(DuoSurface)
                            .duoClickable { switchPage(nextPage) }
                            .padding(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(32.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(DuoSurfaceHigh),
                        ) {
                            val preview = info?.pic.orEmpty()
                            if (preview.isNotBlank()) {
                                AsyncImage(
                                    model = fixPic(preview),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (nextPage.duration > 0) {
                                Text(
                                    text = formatTime(nextPage.duration * 1000L),
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.Black.copy(alpha = 0.7f))
                                        .padding(horizontal = 3.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (ui.isPgc) {
                                    "第 ${nextPage.page} 集 ${nextPage.part.ifBlank { "" }}"
                                } else {
                                    "P${nextPage.page} ${nextPage.part.ifBlank { "第 ${nextPage.page} 话" }}"
                                },
                                color = DuoTextPrimary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    info?.owner?.name?.takeIf { it.isNotBlank() }?.let { append(it) }
                                    val views = info?.stat?.view ?: 0L
                                    if (views > 0) {
                                        if (isNotEmpty()) append(" · ")
                                        append("${formatCount(views)}播放")
                                    }
                                },
                                color = DuoTextTertiary,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Text(
                        text = when {
                            ui.isPgc -> "已是最后一集"
                            ui.pages.size <= 1 -> "单P视频"
                            else -> "已是最后一P"
                        },
                        color = DuoTextTertiary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }

            }

    }

    @Composable
    fun RowScope.ConsoleRightPane() {
            // Right: comments / related / intro / parts panel. In single-screen
            // mode this is a flush, fixed-width column and the intro tab moves
            // under the video on the left.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onFocusChanged { rightPaneFocused = it.hasFocus }
                    .clip(
                        if (singleScreen) RoundedCornerShape(0.dp)
                        else RoundedCornerShape(12.dp)
                    )
                    .background(DuoSurface)
                    .then(
                        if (singleScreen) Modifier
                        else Modifier.border(1.dp, DuoDivider, RoundedCornerShape(12.dp))
                    ),
            ) {
                // The right pane's top edge: Up stays here instead of jumping
                // back to the left column.
                val tabUp = Modifier.focusProperties { up = FocusRequester.Cancel }
                val tabRects = remember { mutableStateMapOf<Int, Rect>() }
                var tabOrigin by remember { mutableStateOf(Offset.Zero) }
                Box(Modifier.fillMaxWidth().onGloballyPositioned { tabOrigin = it.positionInRoot() }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(
                        if (singleScreen) 14.dp else 18.dp
                    ),
                ) {
                    if (!singleScreen) {
                        ConsoleTab(
                            text = "简介",
                            selected = selectedTab == TAB_INTRO,
                            modifier = tabUp.onGloballyPositioned { tabRects[TAB_INTRO] = it.boundsInRoot() },
                            focusRequester = tabFocus[TAB_INTRO],
                            onClick = { selectedTab = TAB_INTRO },
                        )
                    }
                    ConsoleTab(
                        text = "评论",
                        count = ui.videoInfo?.stat?.reply ?: 0L,
                        selected = selectedTab == TAB_COMMENTS,
                        modifier = tabUp.onGloballyPositioned { tabRects[TAB_COMMENTS] = it.boundsInRoot() },
                        focusRequester = tabFocus[TAB_COMMENTS],
                        onClick = { selectedTab = TAB_COMMENTS },
                    )
                    ConsoleTab(
                        text = if (ui.isPgc) "选集" else "分P",
                        selected = selectedTab == TAB_PARTS,
                        modifier = tabUp.onGloballyPositioned { tabRects[TAB_PARTS] = it.boundsInRoot() },
                        focusRequester = tabFocus[TAB_PARTS],
                        onClick = { selectedTab = TAB_PARTS },
                    )
                    ConsoleTab(
                        text = "推荐",
                        selected = selectedTab == TAB_RELATED,
                        modifier = tabUp.onGloballyPositioned { tabRects[TAB_RELATED] = it.boundsInRoot() },
                        focusRequester = tabFocus[TAB_RELATED],
                        onClick = { selectedTab = TAB_RELATED },
                    )
                    if (hasSeason) {
                        ConsoleTab(
                            text = "合集",
                            count = seasonEpisodes.size.toLong(),
                            selected = selectedTab == TAB_SEASON,
                            modifier = Modifier.focusProperties {
                                up = FocusRequester.Cancel
                                down = seasonFirstFocus
                            }.onGloballyPositioned { tabRects[TAB_SEASON] = it.boundsInRoot() },
                            focusRequester = tabFocus[TAB_SEASON],
                            onClick = { selectedTab = TAB_SEASON },
                        )
                    }
                    if (singleScreen) {
                        Spacer(Modifier.weight(1f))
                        SingleTabMenuButton(onClick = {
                            singleMenuOpen = true
                            singleMenuTab = 0
                        })
                    }
                }
                DuoSlidingIndicator(
                    bounds = tabRects[selectedTab],
                    containerOrigin = tabOrigin,
                    color = DuoPink,
                    modifier = Modifier.align(Alignment.TopStart),
                    height = 2.5.dp,
                )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(DuoDivider))

                DuoAnimatedTabContent(
                    tabKey = selectedTab,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    when (selectedTab) {
                        TAB_COMMENTS -> CommentsTab(
                            comments = comments,
                            loading = commentsLoading,
                            ended = commentsEnded,
                            error = commentsError,
                            sortMode = commentSort,
                            likeState = commentLikeState,
                            likeDelta = commentLikeDelta,
                            dislikeState = commentDislikeState,
                            expandedReplies = expandedReplies,
                            repliesByRoot = repliesByRoot,
                            repliesLoading = repliesLoading,
                            repliesError = repliesError,
                            onSort = ::applyCommentSort,
                            onRetry = { scope.launch { loadComments(0) } },
                            onLoadMore = { scope.launch { loadComments(nextCursor) } },
                            onLike = ::toggleCommentLike,
                            onDislike = ::toggleCommentDislike,
                            onToggleReplies = ::toggleReplies,
                            onLoadMoreReplies = ::loadMoreReplies,
                            expandedComments = expandedComments,
                            onToggleCommentBody = { comment ->
                                expandedComments = if (comment.rpid in expandedComments) {
                                    expandedComments - comment.rpid
                                } else {
                                    expandedComments + comment.rpid
                                }
                            },
                            onOpenImages = ::openImages,
                            selfMid = selfMid,
                            composeFocus = commentComposeFocus,
                            onCompose = { openCommentComposer() },
                            onReply = { comment -> openCommentComposer(target = comment) },
                            onReplyToReply = { root, reply ->
                                openCommentComposer(target = reply, root = root)
                            },
                            onDelete = ::requestDeleteComment,
                            onAuthorClick = onUploaderClick,
                            hotSortFocus = commentHotFocus,
                            latestSortFocus = commentLatestFocus,
                        )
                        TAB_RELATED -> RelatedTab(
                            items = related,
                            loading = relatedLoading,
                            onPlay = { playRelated(it) },
                        )
                        TAB_INTRO -> IntroTab(
                            uiState = ui,
                            isPgc = ui.isPgc,
                            isFollowed = isFollowed,
                            followBusy = followBusy,
                            isFavorited = isFavorited,
                            favBusy = favBusy,
                            isLiked = isLiked,
                            likeBusy = likeBusy,
                            isCoined = (coinsGiven ?: 0) > 0,
                            coinBusy = coinBusy,
                            likeCount = (ui.videoInfo?.stat?.like ?: 0L) + likeDelta,
                            coinCount = (ui.videoInfo?.stat?.coin ?: 0L) + coinDelta,
                            favCount = (ui.videoInfo?.stat?.favorite ?: 0L) + favDelta,
                            onFollow = { toggleFollow() },
                            onLike = { toggleLike() },
                            onCoin = { openCoinOverlay() },
                            onFavorite = { openFavoriteOverlay() },
                            likeFocus = likeFocus,
                            coinFocus = coinFocus,
                            favoriteFocus = favoriteFocus,
                            watchLaterBusy = watchLaterBusy,
                            onWatchLater = { addToWatchLater() },
                            onShare = { shareVideo() },
                            watchLaterFocus = watchLaterFocus,
                            shareFocus = shareFocus,
                            downloadFocus = downloadFocus,
                            pgcFollowed = pgcFollowed,
                            pgcFollowBusy = pgcFollowBusy,
                            onPgcFollow = { togglePgcFollow() },
                            pgcFollowFocus = pgcFollowFocus,
                            onDownload = { startDownload() },
                            onPlay = { controller.togglePlay() },
                            singleScreen = singleScreen,
                            onUploaderClick = { ownerMid?.let(onUploaderClick) },
                            upFocus = tabFocus[TAB_INTRO],
                            uploaderFocus = uploaderFocus,
                            followFocus = followFocus,
                        )
                        TAB_PARTS -> PartsTab(
                            pages = ui.pages,
                            isPgc = ui.isPgc,
                            currentCid = ui.currentPage?.cid,
                            onSelect = { switchPage(it) },
                        )
                        TAB_SEASON -> SeasonTab(
                            episodes = seasonEpisodes,
                            currentBvid = ui.videoInfo?.bvid.orEmpty(),
                            currentCid = ui.currentPage?.cid ?: 0L,
                            firstFocus = seasonFirstFocus,
                            tabFocus = tabFocus[TAB_SEASON],
                            onPlay = { episode ->
                                controller.reportNow()
                                if (!singleScreen) {
                                    selectedTab = TAB_INTRO
                                    restoreTabFocusSoon()
                                }
                                vm.load(episode.bvid, episode.cid.takeIf { it > 0L })
                            },
                        )
                    }
                }
            }
    }

    /**
     * Single-screen split layout.
     *
     * The video layer is always mounted at one call site; only its bounds
     * change between the split video area and full screen, so toggling the HUD
     * never creates a second PlayerView. The right column reuses
     * [ConsoleRightPane] minus the intro tab, which moves under the video.
     */
    @Composable
    fun SingleScreenBody(modifier: Modifier) {
        BoxWithConstraints(
            modifier = modifier.fillMaxWidth(),
        ) {
            val totalWidth = maxWidth
            val totalHeight = maxHeight
            val rightWidth = singleRightPaneWidthDp(totalWidth.value.toInt()).dp
            val leftWidth = (totalWidth - rightWidth).coerceAtLeast(1.dp)
            val videoHeight = singleVideoHeightDp(leftWidth.value.toInt())
                .dp.coerceAtMost(totalHeight)

            Box(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxSize()) {
                    Spacer(Modifier.width(leftWidth))
                    ConsoleRightPane()
                }

                if (!singleFullscreen) {
                    Box(
                        modifier = Modifier
                            .offset(y = videoHeight)
                            .width(leftWidth)
                            .height((totalHeight - videoHeight).coerceAtLeast(0.dp))
                            .background(DuoBg),
                    ) {
                        IntroTab(
                            uiState = ui,
                            isPgc = ui.isPgc,
                            isFollowed = isFollowed,
                            followBusy = followBusy,
                            isFavorited = isFavorited,
                            favBusy = favBusy,
                            isLiked = isLiked,
                            likeBusy = likeBusy,
                            isCoined = (coinsGiven ?: 0) > 0,
                            coinBusy = coinBusy,
                            likeCount = (ui.videoInfo?.stat?.like ?: 0L) + likeDelta,
                            coinCount = (ui.videoInfo?.stat?.coin ?: 0L) + coinDelta,
                            favCount = (ui.videoInfo?.stat?.favorite ?: 0L) + favDelta,
                            onFollow = { toggleFollow() },
                            onLike = { toggleLike() },
                            onCoin = { openCoinOverlay() },
                            onFavorite = { openFavoriteOverlay() },
                            likeFocus = likeFocus,
                            coinFocus = coinFocus,
                            favoriteFocus = favoriteFocus,
                            watchLaterBusy = watchLaterBusy,
                            onWatchLater = { addToWatchLater() },
                            onShare = { shareVideo() },
                            watchLaterFocus = watchLaterFocus,
                            shareFocus = shareFocus,
                            downloadFocus = downloadFocus,
                            pgcFollowed = pgcFollowed,
                            pgcFollowBusy = pgcFollowBusy,
                            onPgcFollow = { togglePgcFollow() },
                            pgcFollowFocus = pgcFollowFocus,
                            onDownload = { startDownload() },
                            onPlay = { controller.togglePlay() },
                            singleScreen = true,
                            onUploaderClick = { ownerMid?.let(onUploaderClick) },
                            upFocus = tabFocus[TAB_INTRO],
                            uploaderFocus = uploaderFocus,
                            followFocus = followFocus,
                        )
                    }
                }

                // One PlayerView: split bounds or full-screen bounds.
                Box(
                    modifier = if (singleFullscreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.width(leftWidth).height(videoHeight)
                    },
                ) {
                    PlayerVideoLayer(
                        controller = controller,
                        playerViewModel = vm,
                        modifier = Modifier.fillMaxSize(),
                        subtitleBottomExtraDp = if (singleFullscreen) 92 else 52,
                        // The split video is much shorter than fullscreen; rerun
                        // the size-dependent danmaku mapping when it changes.
                        danmakuLayoutKey = singleFullscreen,
                    )
                    SinglePlayerChrome(
                        playback = playback,
                        title = ui.title,
                        subtitle = ui.videoInfo?.owner?.name.orEmpty(),
                        isLive = false,
                        qualityLabel = shortQualityLabel(
                            ui.currentQuality?.description ?: "清晰度"
                        ),
                        speedLabel = videoSpeedLabel(playback.speed),
                        danmakuEnabled = ui.danmakuEnabled,
                        subtitleEnabled = ui.subtitleEnabled,
                        subtitleAvailable = ui.availableSubtitles.isNotEmpty(),
                        brightness = gestureBrightness,
                        fullscreen = singleFullscreen,
                        onToggleFullscreen = {
                            singleMenuOpen = false
                            singleFullscreen = !singleFullscreen
                        },
                        actions = SinglePlayerChromeActions(
                            onBack = {
                                if (singleFullscreen) singleFullscreen = false else leave()
                            },
                            onTogglePlay = { controller.togglePlay() },
                            onSeek = { controller.seekTo(it) },
                            onToggleDanmaku = { vm.setDanmakuEnabled(!ui.danmakuEnabled) },
                            onOpenDanmakuMenu = {
                                singleMenuTab = 1
                                singleMenuOpen = true
                            },
                            onToggleSubtitle = { vm.toggleSubtitle() },
                            onOpenSubtitleMenu = {
                                singleMenuTab = 2
                                singleMenuOpen = true
                            },
                            onQuality = {
                                pendingOverlayFocus = null
                                session.openOverlay(DuoOverlay.QUALITY)
                            },
                            onSpeed = {
                                pendingOverlayFocus = null
                                openSpeedOverlay()
                            },
                            onOpenMenu = {
                                singleMenuTab = 0
                                singleMenuOpen = true
                            },
                            onCaptureScreenshot = { captureScreenshot() },
                            onBrightness = { value ->
                                gestureBrightness = value
                                hostWindow?.let { window ->
                                    window.attributes = window.attributes.apply {
                                        screenBrightness = value
                                    }
                                }
                            },
                            onVolume = { controller.setVolume(it) },
                            onSpeedBoost = { target -> setTouchHold(target) },
                        ),
                        videoShot = videoShot,
                    )
                }

                CompositionLocalProvider(LocalDuoChoiceController provides singleMenuChoice) {
                    SinglePlayerMenuPanel(
                        visible = singleMenuOpen,
                        isLive = false,
                        tab = singleMenuTab,
                        onTab = { singleMenuTab = it },
                        onClose = { singleMenuOpen = false },
                        hudStyle = singleFullscreen,
                        modifier = if (singleFullscreen) {
                            Modifier
                                .align(Alignment.CenterEnd)
                                .width(rightWidth)
                                .fillMaxHeight()
                        } else {
                            Modifier
                                .offset(x = leftWidth)
                                .width(rightWidth)
                                .fillMaxHeight()
                        },
                    ) {
                        when (singleMenuTab) {
                            0 -> {
                                SingleMenuActionRow(
                                    label = "清晰度",
                                    value = ui.currentQuality?.description ?: "自动",
                                    chevron = true,
                                    hudStyle = singleFullscreen,
                                    onClick = {
                                        pendingOverlayFocus = null
                                        session.openOverlay(DuoOverlay.QUALITY)
                                    },
                                )
                                SingleMenuActionRow(
                                    label = "倍速",
                                    value = videoSpeedLabel(playback.speed),
                                    chevron = true,
                                    hudStyle = singleFullscreen,
                                    onClick = {
                                        pendingOverlayFocus = null
                                        openSpeedOverlay()
                                    },
                                )
                                SingleMenuActionRow(
                                    label = "音轨",
                                    value = ui.currentAudio?.label ?: "自动",
                                    chevron = true,
                                    hudStyle = singleFullscreen,
                                    onClick = {
                                        pendingSettingsSection = 2
                                        pendingOverlayFocus = null
                                        session.openOverlay(DuoOverlay.SETTINGS)
                                    },
                                )
                                SingleMenuSwitchRow(
                                    label = "自动连播",
                                    checked = AppSettings.autoPlayNext,
                                    hudStyle = singleFullscreen,
                                    onToggle = {
                                        AppSettings.autoPlayNext = !AppSettings.autoPlayNext
                                    },
                                )
                                SingleMenuSwitchRow(
                                    label = "跳过片头",
                                    checked = AppSettings.skipOpening,
                                    hudStyle = singleFullscreen,
                                    onToggle = {
                                        AppSettings.skipOpening = !AppSettings.skipOpening
                                    },
                                )
                                SingleMenuSwitchRow(
                                    label = "跳过片尾",
                                    checked = AppSettings.skipEnding,
                                    hudStyle = singleFullscreen,
                                    onToggle = {
                                        AppSettings.skipEnding = !AppSettings.skipEnding
                                    },
                                )
                                SingleMenuChoiceRow(
                                    label = "睡眠定时",
                                    value = sleepTimerLabel(sleepRemainingMs),
                                    options = sleepTimerOptions.map { minutes ->
                                        DuoChoiceOption(
                                            label = if (minutes == 0) "关闭" else "$minutes 分钟",
                                            selected = minutes == sleepMinutes,
                                        )
                                    },
                                    hudStyle = singleFullscreen,
                                    onSelect = { index ->
                                        val minutes = sleepTimerOptions[index]
                                        sleepMinutes = minutes
                                        sleepDeadlineMs = if (minutes == 0) {
                                            0L
                                        } else {
                                            System.currentTimeMillis() + minutes * 60_000L
                                        }
                                    },
                                )
                            }

                            1 -> {
                                SingleMenuSwitchRow(
                                    label = "显示弹幕",
                                    checked = ui.danmakuEnabled,
                                    hudStyle = singleFullscreen,
                                    onToggle = { vm.setDanmakuEnabled(!ui.danmakuEnabled) },
                                )
                                SingleMenuChoiceRow(
                                    label = "泳道满时",
                                    value = if (ui.danmakuAllowOverlap) {
                                        "允许重叠"
                                    } else {
                                        "丢弃超出（不重叠）"
                                    },
                                    options = listOf(
                                        DuoChoiceOption(
                                            label = "丢弃超出（不重叠）",
                                            selected = !ui.danmakuAllowOverlap,
                                        ),
                                        DuoChoiceOption(
                                            label = "允许重叠",
                                            selected = ui.danmakuAllowOverlap,
                                        ),
                                    ),
                                    hudStyle = singleFullscreen,
                                    onSelect = { index ->
                                        vm.setDanmakuAllowOverlap(index == 1)
                                    },
                                )
                                SingleMenuChoiceRow(
                                    label = "不透明度",
                                    value = "${(ui.danmakuOpacity * 100).toInt()}%",
                                    options = danmakuOpacityOptions.map { value ->
                                        DuoChoiceOption(
                                            label = "${(value * 100).toInt()}%",
                                            selected = kotlin.math.abs(
                                                value - ui.danmakuOpacity
                                            ) < 0.01f,
                                        )
                                    },
                                    hudStyle = singleFullscreen,
                                    onSelect = { index ->
                                        vm.setDanmakuOpacity(danmakuOpacityOptions[index])
                                    },
                                )
                                SingleMenuChoiceRow(
                                    label = "弹幕速度",
                                    value = danmakuSpeedLabel(ui.danmakuSpeed),
                                    options = danmakuSpeedOptions.map { value ->
                                        DuoChoiceOption(
                                            label = danmakuSpeedLabel(value),
                                            selected = kotlin.math.abs(
                                                value - ui.danmakuSpeed
                                            ) < 0.01f,
                                        )
                                    },
                                    hudStyle = singleFullscreen,
                                    onSelect = { index ->
                                        vm.setDanmakuSpeed(danmakuSpeedOptions[index])
                                    },
                                )
                                SingleMenuChoiceRow(
                                    label = "字号",
                                    value = danmakuSizeLabel(ui.danmakuTextSize),
                                    options = danmakuTextSizeOptions.map { value ->
                                        DuoChoiceOption(
                                            label = danmakuSizeLabel(value),
                                            selected = kotlin.math.abs(
                                                value - ui.danmakuTextSize
                                            ) < 0.01f,
                                        )
                                    },
                                    hudStyle = singleFullscreen,
                                    onSelect = { index ->
                                        vm.setDanmakuTextSize(danmakuTextSizeOptions[index])
                                    },
                                )
                                SingleMenuChoiceRow(
                                    label = "显示区域",
                                    value = danmakuAreaLabel(ui.danmakuArea),
                                    options = danmakuAreaOptions.map { value ->
                                        DuoChoiceOption(
                                            label = danmakuAreaLabel(value),
                                            selected = kotlin.math.abs(
                                                value - ui.danmakuArea
                                            ) < 0.01f,
                                        )
                                    },
                                    hudStyle = singleFullscreen,
                                    onSelect = { index ->
                                        vm.setDanmakuArea(danmakuAreaOptions[index])
                                    },
                                )
                                SingleMenuChoiceRow(
                                    label = "弹幕描边",
                                    value = if (ui.danmakuStroke) "有描边" else "无描边",
                                    options = listOf(
                                        DuoChoiceOption(
                                            label = "有描边",
                                            selected = ui.danmakuStroke,
                                        ),
                                        DuoChoiceOption(
                                            label = "无描边",
                                            selected = !ui.danmakuStroke,
                                        ),
                                    ),
                                    hudStyle = singleFullscreen,
                                    onSelect = { index -> vm.setDanmakuStroke(index == 0) },
                                )
                                SingleMenuActionRow(
                                    label = "屏蔽词",
                                    value = if (ui.danmakuBlockedWords.isEmpty()) {
                                        "未设置"
                                    } else {
                                        "${ui.danmakuBlockedWords.size} 个"
                                    },
                                    chevron = true,
                                    hudStyle = singleFullscreen,
                                    onClick = {
                                        pendingSettingsSection = 0
                                        session.openOverlay(DuoOverlay.SETTINGS)
                                    },
                                )
                                SingleMenuChoiceRow(
                                    label = "同屏上限",
                                    value = danmakuMaxOnScreenLabel(ui.danmakuMaxOnScreen),
                                    options = danmakuMaxOnScreenOptions.map { value ->
                                        DuoChoiceOption(
                                            label = danmakuMaxOnScreenLabel(value),
                                            selected = value == ui.danmakuMaxOnScreen,
                                        )
                                    },
                                    hudStyle = singleFullscreen,
                                    onSelect = { index ->
                                        vm.setDanmakuMaxOnScreen(danmakuMaxOnScreenOptions[index])
                                    },
                                )
                            }

                            2 -> {
                                if (ui.availableSubtitles.isEmpty()) {
                                    SingleMenuActionRow(
                                        label = "字幕",
                                        value = "当前视频无可用字幕",
                                        hudStyle = singleFullscreen,
                                        onClick = {},
                                    )
                                } else {
                                    SingleMenuSwitchRow(
                                        label = "显示字幕",
                                        checked = ui.subtitleEnabled,
                                        hudStyle = singleFullscreen,
                                        onToggle = { vm.toggleSubtitle() },
                                    )
                                    SingleMenuChoiceRow(
                                        label = "字幕轨道",
                                        value = if (ui.subtitleEnabled) {
                                            ui.currentSubtitle?.displayName ?: "未选择"
                                        } else {
                                            "已关闭"
                                        },
                                        options = ui.availableSubtitles.map { track ->
                                            DuoChoiceOption(
                                                label = track.displayName,
                                                selected = track.lan == ui.currentSubtitle?.lan,
                                            )
                                        },
                                        hudStyle = singleFullscreen,
                                        onSelect = { index ->
                                            vm.selectSubtitle(ui.availableSubtitles[index])
                                        },
                                    )
                                    SingleMenuChoiceRow(
                                        label = "字幕字号",
                                        value = subtitleSizeLabel(ui.subtitleTextSizeSp),
                                        options = subtitleTextSizeOptions.map { value ->
                                            DuoChoiceOption(
                                                label = subtitleSizeLabel(value),
                                                selected = kotlin.math.abs(
                                                    value - ui.subtitleTextSizeSp
                                                ) < 0.01f,
                                            )
                                        },
                                        hudStyle = singleFullscreen,
                                        onSelect = { index ->
                                            vm.setSubtitleTextSize(
                                                subtitleTextSizeOptions[index]
                                            )
                                        },
                                    )
                                    SingleMenuChoiceRow(
                                        label = "字幕背景",
                                        value = subtitleBackgroundLabel(
                                            ui.subtitleBackgroundAlpha
                                        ),
                                        options = subtitleBackgroundOptions.map { value ->
                                            DuoChoiceOption(
                                                label = subtitleBackgroundLabel(value),
                                                selected = kotlin.math.abs(
                                                    value - ui.subtitleBackgroundAlpha
                                                ) < 0.01f,
                                            )
                                        },
                                        hudStyle = singleFullscreen,
                                        onSelect = { index ->
                                            vm.setSubtitleBackgroundAlpha(
                                                subtitleBackgroundOptions[index]
                                            )
                                        },
                                    )
                                    SingleMenuChoiceRow(
                                        label = "字幕位置",
                                        value = subtitlePositionLabel(
                                            ui.subtitleBottomPaddingDp
                                        ),
                                        options = subtitleBottomPaddingOptions.map { value ->
                                            DuoChoiceOption(
                                                label = subtitlePositionLabel(value),
                                                selected = value == ui.subtitleBottomPaddingDp,
                                            )
                                        },
                                        hudStyle = singleFullscreen,
                                        onSelect = { index ->
                                            vm.setSubtitleBottomPadding(
                                                subtitleBottomPaddingOptions[index]
                                            )
                                        },
                                    )
                                }
                            }

                            else -> {
                                if (!ui.isPgc && source == PlaybackSource.ONLINE) {
                                    SingleMenuActionRow(
                                        label = "下载",
                                        value = "选择清晰度 / 分P",
                                        chevron = true,
                                        hudStyle = singleFullscreen,
                                        onClick = { startDownload() },
                                    )
                                }
                                SingleMenuActionRow(
                                    label = "稍后再看",
                                    value = if (watchLaterBusy) "处理中…" else "",
                                    chevron = true,
                                    hudStyle = singleFullscreen,
                                    onClick = { addToWatchLater() },
                                )
                                SingleMenuActionRow(
                                    label = "分享",
                                    value = "复制链接 / 分享",
                                    chevron = true,
                                    hudStyle = singleFullscreen,
                                    onClick = { shareVideo() },
                                )
                                SingleMenuActionRow(
                                    label = "截图",
                                    value = "保存当前画面",
                                    chevron = true,
                                    hudStyle = singleFullscreen,
                                    onClick = {
                                        singleMenuOpen = false
                                        captureScreenshot()
                                    },
                                )
                                SingleMenuSectionLabel(
                                    text = if (ui.isPgc) {
                                        "番剧不提供下载；播放/弹幕/字幕在上方标签页"
                                    } else {
                                        "播放、弹幕与字幕选项在上方标签页"
                                    },
                                    hudStyle = singleFullscreen,
                                )
                            }
                        }
                    }
                }
                DuoChoiceHost(singleMenuChoice, hudStyle = singleFullscreen)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DuoBg)
            .onPreviewKeyEvent { event ->
                val code = event.key.nativeKeyCode
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                // L2/R2 hold: continuous rewind / fast-forward. The key-up is
                // always consumed so a release after a menu opened cannot leak
                // into the UI.
                if (code == android.view.KeyEvent.KEYCODE_BUTTON_L2 ||
                    code == android.view.KeyEvent.KEYCODE_BUTTON_R2
                ) {
                    return@onPreviewKeyEvent when {
                        isUp -> {
                            // The job may have finished at 0/end while the key
                            // was still held; the non-null reference must still
                            // end the paused scrub and resume playback.
                            val wasHeld = seekHoldJob != null
                            if (wasHeld) stopSeekHold()
                            wasHeld
                        }
                        isDown && event.nativeKeyEvent.repeatCount > 0 ->
                            seekHoldJob != null
                        isDown -> {
                            if (overlay == null && !ui.isLive &&
                                AppSettings.holdFastForward
                            ) {
                                startSeekHold(
                                    if (code == android.view.KeyEvent.KEYCODE_BUTTON_L2) {
                                        -1
                                    } else {
                                        1
                                    }
                                )
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
                // L3/R3 persistent speed: R3 steps fast-forward up, L3 steps
                // slow-down down, and the opposite button cancels. No setting.
                if (code == android.view.KeyEvent.KEYCODE_BUTTON_THUMBL ||
                    code == android.view.KeyEvent.KEYCODE_BUTTON_THUMBR
                ) {
                    return@onPreviewKeyEvent when {
                        isDown && event.nativeKeyEvent.repeatCount == 0 -> {
                            if (overlay == null && !ui.isLive) {
                                toggleLatchBoost(code)
                                true
                            } else {
                                false
                            }
                        }
                        isDown -> true
                        else -> false
                    }
                }
                if (overlay != null || !isDown) {
                    false
                } else {
                    when (code) {
                        android.view.KeyEvent.KEYCODE_BUTTON_L1 -> {
                            cycleTab(-1)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_R1 -> {
                            cycleTab(1)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_X,
                        android.view.KeyEvent.KEYCODE_X -> {
                            vm.toggleDanmaku()
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_START -> {
                            if (event.nativeKeyEvent.repeatCount == 0) controller.togglePlay()
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_SELECT,
                        android.view.KeyEvent.KEYCODE_MENU -> {
                            pendingOverlayFocus = if (singleScreen) null else settingsFocus
                            session.openOverlay(DuoOverlay.SETTINGS)
                            true
                        }
                        else -> false
                    }
                }
            },
    ) {
        if (ui.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = DuoPink,
                trackColor = Color.Transparent,
            )
        }

        val errorText = ui.error ?: playback.error
        if (errorText != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DuoTheme.colors.error.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = errorText,
                    color = DuoTheme.colors.error,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "重试",
                    color = DuoTextPrimary,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .duoFocusRing(RoundedCornerShape(5.dp))
                        .clip(RoundedCornerShape(5.dp))
                        .duoClickable { controller.retry() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        if (singleScreen) {
            SingleScreenBody(Modifier.weight(1f))
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ConsoleLeftPane()

                ConsoleRightPane()
            }
        }
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.QUALITY,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        val selectedIndex = ui.availableQualities
            .indexOfFirst { it.quality == ui.currentQuality?.quality }
            .coerceAtLeast(0)
        val qualityRowFocus = remember { FocusRequester() }
        val qualityCloseFocus = remember { FocusRequester() }
        var qualityFocusedRow by remember { mutableStateOf(selectedIndex) }
        val focusTrap = Modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                // Only one column: horizontal moves have nowhere to go, and
                // Down on the last row must not reach the console behind.
                Key.DirectionLeft, Key.DirectionRight -> true
                Key.DirectionDown -> qualityFocusedRow >= ui.availableQualities.lastIndex
                else -> false
            }
        }
        LaunchedEffect(focusEpoch, ui.availableQualities.size) {
            val target = if (ui.availableQualities.isEmpty()) qualityCloseFocus else qualityRowFocus
            requestDuoFocusWhenReady(
                target,
                DuoFocusController.interactionEpoch(),
                allowRailLocked = true,
            )
        }
        OverlayCard(
            title = "清晰度",
            onDismiss = { session.closeOverlay() },
            closeFocus = qualityCloseFocus,
            hudStyle = singleScreen && singleFullscreen,
            modifier = focusTrap,
        ) {
            if (ui.availableQualities.isEmpty()) {
                Text(
                    text = if (ui.isLoading) "清晰度加载中…" else "当前线路不支持切换清晰度",
                    color = DuoTextSecondary,
                    fontSize = 12.sp,
                )
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        // The scroll container clips to its own bounds. Inset
                        // rows so their focus rings are not cut on the sides.
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                ) {
                    ui.availableQualities.forEachIndexed { index, quality ->
                        val vipLocked = quality.vipOnly && ui.isVip == false
                        OverlayRow(
                            label = quality.description,
                            selected = quality.quality == ui.currentQuality?.quality,
                            vip = quality.vipOnly,
                            focusRequester = if (index == selectedIndex) qualityRowFocus else null,
                            onFocus = { qualityFocusedRow = index },
                            onClick = {
                                if (vipLocked) {
                                    session.openOverlay(DuoOverlay.VIP_GUIDE)
                                } else {
                                    session.closeOverlay()
                                    if (quality.quality != ui.currentQuality?.quality) {
                                        controller.reportNow()
                                        vm.selectQuality(quality)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.VOLUME,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        val volumeValues = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        DuoChoiceOverlay(
            request = DuoChoiceRequest(
                title = "音量",
                options = volumeValues.map { value ->
                    DuoChoiceOption(
                        label = "${(value * 100).toInt()}%",
                        selected = kotlin.math.abs(value - playback.volume) < 0.01f,
                    )
                },
                onSelect = {},
            ),
            onSelect = { index ->
                controller.setVolume(volumeValues[index])
                session.closeOverlay()
            },
            onDismiss = { session.closeOverlay() },
        )
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.SPEED,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        val speedIndex = speedOptions
            .indexOfFirst { kotlin.math.abs(playback.speed - it) < 0.01f }
            .coerceAtLeast(0)
        val speedRowFocus = remember { FocusRequester() }
        var speedFocusedRow by remember { mutableStateOf(speedIndex) }
        LaunchedEffect(focusEpoch) {
            requestDuoFocusWhenReady(
                speedRowFocus,
                DuoFocusController.interactionEpoch(),
                allowRailLocked = true,
            )
        }
        OverlayCard(
            title = "倍速",
            onDismiss = { session.closeOverlay() },
            hudStyle = singleScreen && singleFullscreen,
            modifier = Modifier.onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft, Key.DirectionRight -> true
                    Key.DirectionDown -> speedFocusedRow >= speedOptions.lastIndex
                    else -> false
                }
            },
        ) {
            Column(Modifier.fillMaxWidth()) {
                speedOptions.forEachIndexed { index, speed ->
                    OverlayRow(
                        label = formatSpeed(speed),
                        selected = kotlin.math.abs(playback.speed - speed) < 0.01f,
                        focusRequester = if (index == speedIndex) speedRowFocus else null,
                        onFocus = { speedFocusedRow = index },
                        onClick = {
                            session.closeOverlay()
                            controller.setSpeed(speed)
                        },
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.VIP_GUIDE,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        val vipFocus = remember { FocusRequester() }
        LaunchedEffect(focusEpoch) {
            requestDuoFocusWhenReady(
                vipFocus,
                DuoFocusController.interactionEpoch(),
                allowRailLocked = true,
            )
        }
        OverlayCard(
            title = "大会员专享",
            onDismiss = { session.closeOverlay() },
            hudStyle = singleScreen && singleFullscreen,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = "当前清晰度或内容需要大会员。请在哔哩哔哩官方渠道开通后重试，本应用不提供内购。",
                    color = DuoTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                )
                Spacer(Modifier.height(6.dp))
                OverlayRow(
                    label = "打开哔哩哔哩官方开通页",
                    selected = false,
                    focusRequester = vipFocus,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(BILI_VIP_URL))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        session.closeOverlay()
                    },
                )
                OverlayRow(
                    label = "关闭",
                    selected = false,
                    onClick = { session.closeOverlay() },
                )
            }
        }
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.DOWNLOAD,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        val selectedQuality = downloadQuality ?: ui.currentQuality
        val qualityFocus = remember { FocusRequester() }
        val startFocus = remember { FocusRequester() }
        val selectAllFocus = remember { FocusRequester() }
        val firstPartFocus = remember { FocusRequester() }
        var downloadStartFocused by remember { mutableStateOf(false) }
        LaunchedEffect(focusEpoch) {
            val target = if (ui.availableQualities.isEmpty()) startFocus else qualityFocus
            requestDuoFocusWhenReady(
                target,
                DuoFocusController.interactionEpoch(),
                allowRailLocked = true,
            )
        }
        OverlayCard(
            title = "下载视频",
            onDismiss = { session.closeOverlay() },
            hudStyle = singleScreen && singleFullscreen,
            modifier = Modifier.onPreviewKeyEvent { event ->
                // The start button is the last focus stop; Down must not reach
                // the console behind the scrim.
                event.type == KeyEventType.KeyDown &&
                    event.key == Key.DirectionDown && downloadStartFocused
            },
        ) {
            Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState())
                    // Keep chip focus rings clear of the scroll viewport.
                    .padding(horizontal = 8.dp, vertical = 7.dp),
            ) {
                Text("清晰度", color = DuoTextSecondary, fontSize = 10.sp)
                Spacer(Modifier.height(4.dp))
                if (ui.availableQualities.isEmpty()) {
                    Text("清晰度加载中…", color = DuoTextSecondary, fontSize = 12.sp)
                }
                var qualityIndex = 0
                ui.availableQualities.chunked(2).forEach { rowQualities ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowQualities.forEach { quality ->
                            val index = qualityIndex++
                            DownloadQualityChip(
                                label = quality.description,
                                selected = quality.quality == selectedQuality?.quality,
                                focusRequester = if (index == 0) qualityFocus else null,
                                vip = quality.vipOnly,
                                onClick = { downloadQuality = quality },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowQualities.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                if (ui.pages.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    Text("范围", color = DuoTextSecondary, fontSize = 10.sp)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DownloadQualityChip(
                            label = "当前P${ui.currentPage?.page ?: 1}",
                            selected = downloadRange == 0,
                            focusRequester = null,
                            onClick = { downloadRange = 0 },
                            modifier = Modifier.weight(1f),
                        )
                        DownloadQualityChip(
                            label = "全部 ${ui.pages.size}",
                            selected = downloadRange == 1,
                            focusRequester = null,
                            onClick = { downloadRange = 1 },
                            modifier = Modifier.weight(1f),
                        )
                        DownloadQualityChip(
                            label = "自选",
                            selected = downloadRange == 2,
                            focusRequester = null,
                            onClick = {
                                downloadRange = 2
                                if (downloadPicked.isEmpty()) {
                                    ui.currentPage?.let { downloadPicked = setOf(it.cid) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (downloadRange == 2) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "已选 ${downloadPicked.size} 个分P",
                                color = DuoTextSecondary,
                                fontSize = 10.sp,
                                modifier = Modifier.weight(1f),
                            )
                            val allPicked = ui.pages.isNotEmpty() &&
                                ui.pages.all { it.cid in downloadPicked }
                            Box(
                                modifier = Modifier
                                    .width(54.dp)
                                    .height(26.dp)
                                    .focusRequester(selectAllFocus)
                                    .focusProperties { down = firstPartFocus }
                                    .duoFocusRing(RoundedCornerShape(6.dp))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(DuoSurfaceHigh)
                                    .duoClickable {
                                        downloadPicked = if (allPicked) {
                                            emptySet()
                                        } else {
                                            ui.pages.map { it.cid }.toSet()
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (allPicked) "清空" else "全选",
                                    color = DuoTextSecondary,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        ui.pages.forEachIndexed { index, page ->
                            val checked = page.cid in downloadPicked
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                                    .then(
                                        if (index == 0) {
                                            Modifier.focusRequester(firstPartFocus)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .focusProperties { up = selectAllFocus }
                                    .duoFocusRing(RoundedCornerShape(5.dp))
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (checked) DuoPink.copy(alpha = 0.14f)
                                        else Color.Transparent
                                    )
                                    .duoClickable {
                                        downloadPicked = if (checked) {
                                            downloadPicked - page.cid
                                        } else {
                                            downloadPicked + page.cid
                                        }
                                    }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .border(
                                            1.dp,
                                            if (checked) DuoPink else DuoTextSecondary.copy(alpha = 0.5f),
                                            RoundedCornerShape(3.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (checked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = DuoPink,
                                            modifier = Modifier.size(10.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "P${page.page}  ${page.part.ifBlank { "分P ${page.page}" }}",
                                    color = if (checked) DuoTheme.colors.pinkInk else DuoTextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            DuoPillButton(
                text = if (downloadRange == 2) "下载已选 ${downloadPicked.size} 个" else "开始下载",
                primary = true,
                enabled = selectedQuality != null &&
                    (downloadRange != 2 || downloadPicked.isNotEmpty()),
                focusRequester = startFocus,
                onClick = { enqueueDownload() },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .onFocusChanged { downloadStartFocused = it.isFocused },
            )
            }
        }
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.COIN,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        val firstOptionFocus = remember { FocusRequester() }
        val secondOptionFocus = remember { FocusRequester() }
        val confirmFocus = remember { FocusRequester() }
        val remaining = (2 - (coinsGiven ?: 0)).coerceAtLeast(1)
        val amount = coinChoice.coerceIn(1, remaining)
        LaunchedEffect(focusEpoch) {
            requestDuoFocusWhenReady(
                firstOptionFocus,
                DuoFocusController.interactionEpoch(),
                allowRailLocked = true,
            )
        }
        OverlayCard(
            title = "投币",
            onDismiss = { session.closeOverlay() },
            hudStyle = singleScreen && singleFullscreen,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = "已投 ${coinsGiven ?: 0}/2 枚 · 本次可投 $remaining 枚",
                    color = DuoTextSecondary,
                    fontSize = 10.sp,
                )
                Spacer(Modifier.height(6.dp))
                OverlayRow(
                    label = "1 枚硬币",
                    selected = coinChoice == 1,
                    focusRequester = firstOptionFocus,
                    onClick = { coinChoice = 1 },
                )
                if (remaining >= 2) {
                    OverlayRow(
                        label = "2 枚硬币",
                        selected = coinChoice == 2,
                        focusRequester = secondOptionFocus,
                        onClick = { coinChoice = 2 },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .focusRequester(confirmFocus)
                        .focusProperties { down = FocusRequester.Cancel }
                        .duoFocusRing(RoundedCornerShape(7.dp))
                        .clip(RoundedCornerShape(7.dp))
                        .background(DuoPink)
                        .duoClickable(enabled = !coinBusy) { giveCoin(amount) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (coinBusy) "投币中…" else "确认投 $amount 枚",
                        color = DuoTheme.colors.onPink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.FAVORITE,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        val firstFolderFocus = remember { FocusRequester() }
        val favCloseFocus = remember { FocusRequester() }
        LaunchedEffect(focusEpoch, favFoldersLoading, favFolders.size) {
            if (!favFoldersLoading) {
                val target = if (favFolders.isEmpty()) favCloseFocus else firstFolderFocus
                requestDuoFocusWhenReady(
                    target,
                    DuoFocusController.interactionEpoch(),
                    allowRailLocked = true,
                )
            }
        }
        OverlayCard(
            title = "选择收藏夹",
            onDismiss = { session.closeOverlay() },
            closeFocus = favCloseFocus,
            hudStyle = singleScreen && singleFullscreen,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 7.dp),
            ) {
                when {
                    favFoldersLoading -> Text("收藏夹加载中…", color = DuoTextSecondary, fontSize = 12.sp)
                    favFoldersError != null -> {
                        Text(favFoldersError.orEmpty(), color = DuoTextSecondary, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        OverlayRow(
                            label = "重试",
                            selected = false,
                            focusRequester = firstFolderFocus,
                            onClick = { loadFavFolders() },
                        )
                    }
                    favFolders.isEmpty() -> Text(
                        "还没有收藏夹，请先在网页端创建。",
                        color = DuoTextSecondary,
                        fontSize = 11.sp,
                    )
                    else -> favFolders.forEachIndexed { index, folder ->
                        OverlayRow(
                            label = if (folder.favState == 1) "${folder.title} · 已收藏" else folder.title,
                            selected = folder.favState == 1,
                            focusRequester = if (index == 0) firstFolderFocus else null,
                            onClick = { selectFavoriteFolder(folder) },
                        )
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.SETTINGS,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        val danmakuFirstFocus = remember { FocusRequester() }
        val subtitleFirstFocus = remember { FocusRequester() }
        val audioFirstFocus = remember { FocusRequester() }
        val playFirstFocus = remember { FocusRequester() }
        val filterFirstFocus = remember { FocusRequester() }
        val settingsChoice = rememberDuoChoiceController()
        val sectionTabFocus = remember { List(4) { FocusRequester() } }
        val blockedFieldFocus = remember { FocusRequester() }
        val regexFieldFocus = remember { FocusRequester() }
        val authorFirstFocus = remember { FocusRequester() }
        var settingsSection by remember {
            mutableIntStateOf(pendingSettingsSection.takeIf { it in 0..3 } ?: 0)
        }
        LaunchedEffect(Unit) { pendingSettingsSection = -1 }
        // 0 main, 1 filter page, 2 blocked words, 3 regex, 4 blocked authors.
        var settingsPage by remember { mutableIntStateOf(0) }
        val editingBlocked = settingsPage == 2
        val editingRegex = settingsPage == 3
        var blockedDraft by remember { mutableStateOf("") }
        var regexDraft by remember { mutableStateOf("") }
        val keyboard = LocalSoftwareKeyboardController.current
        val hasSubtitles = ui.availableSubtitles.isNotEmpty()

        fun applyBlockedWords() {
            vm.setDanmakuBlockedWords(parseBlockedDanmakuWords(blockedDraft))
            settingsPage = 0
            keyboard?.hide()
        }

        fun applyRegex() {
            vm.setDanmakuBlockedRegex(regexDraft.trim())
            settingsPage = 1
            keyboard?.hide()
        }

        fun selectSection(section: Int, focusContent: Boolean) {
            settingsSection = section
            val epoch = DuoFocusController.interactionEpoch()
            val target = when {
                !focusContent -> sectionTabFocus[section]
                section == 0 -> danmakuFirstFocus
                section == 1 && hasSubtitles -> subtitleFirstFocus
                section == 2 && ui.availableAudioTracks.isNotEmpty() -> audioFirstFocus
                section == 3 -> playFirstFocus
                else -> sectionTabFocus[section]
            }
            scope.launch {
                requestDuoFocusWhenReady(target, epoch, allowRailLocked = true, maxFrames = 4)
            }
        }

        fun handleSectionKey(event: androidx.compose.ui.input.key.KeyEvent, current: Int): Boolean {
            if (event.type != KeyEventType.KeyDown) return false
            // Overlay mode does not get InputRouter's shoulder repeat guard;
            // consume held Left/Right without toggling again.
            if (event.nativeKeyEvent.repeatCount > 0) return true
            return when (event.key) {
                Key.DirectionLeft -> {
                    selectSection((current + 3) % 4, focusContent = false)
                    true
                }
                Key.DirectionRight -> {
                    selectSection((current + 1) % 4, focusContent = false)
                    true
                }
                else -> false
            }
        }

        LaunchedEffect(focusEpoch, settingsPage) {
            val target = when (settingsPage) {
                2 -> blockedFieldFocus
                3 -> regexFieldFocus
                1 -> filterFirstFocus
                4 -> authorFirstFocus
                else -> danmakuFirstFocus
            }
            requestDuoFocusWhenReady(
                target,
                DuoFocusController.interactionEpoch(),
                allowRailLocked = true,
                maxFrames = 4,
            )
            if (settingsPage == 2 || settingsPage == 3) {
                DuoImeState.onShown()
                keyboard?.show()
            }
        }
        LaunchedEffect(settingsPage) {
            when (settingsPage) {
                2 -> blockedDraft = ui.danmakuBlockedWords.joinToString(",")
                3 -> regexDraft = ui.danmakuBlockedRegex
            }
            if (settingsPage != 2 && settingsPage != 3) {
                keyboard?.hide()
            }
        }
        DisposableEffect(settingsPage, settingsChoice.request) {
            if (settingsChoice.request != null) {
                session.setOverlayBackInterceptor {
                    dismissDuoChoice(settingsChoice, scope)
                    true
                }
            } else {
                when (settingsPage) {
                    1, 2 -> session.setOverlayBackInterceptor {
                        settingsPage = 0
                        true
                    }
                    3 -> session.setOverlayBackInterceptor {
                        settingsPage = 1
                        true
                    }
                    4 -> session.setOverlayBackInterceptor {
                        settingsPage = 1
                        true
                    }
                    else -> session.setOverlayBackInterceptor(null)
                }
            }
            onDispose { session.setOverlayBackInterceptor(null) }
        }

        CompositionLocalProvider(LocalDuoChoiceController provides settingsChoice) {
        OverlayCard(
            hudStyle = singleScreen && singleFullscreen,
            title = when (settingsPage) {
                1 -> "弹幕过滤"
                2 -> "屏蔽词"
                3 -> "正则屏蔽"
                4 -> "屏蔽用户"
                else -> "播放设置"
            },
            onDismiss = { session.closeOverlay() },
            // Single-column pages swallow Left/Right so focus cannot leak to
            // the console behind the scrim. Text editors keep them for the caret.
            modifier = if (editingBlocked || editingRegex) {
                Modifier
            } else {
                Modifier.onKeyEvent { event ->
                    event.type == KeyEventType.KeyDown &&
                        (event.key == Key.DirectionLeft || event.key == Key.DirectionRight)
                }
            },
        ) {
            if (editingBlocked) {
                Column(Modifier.fillMaxWidth()) {
                    DanmakuFilterTextField(
                        value = blockedDraft,
                        onValueChange = { blockedDraft = it },
                        label = "用逗号或空格分隔",
                        focusRequester = blockedFieldFocus,
                        onDone = { applyBlockedWords() },
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OverlayActionButton(
                            text = "取消",
                            primary = false,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                settingsPage = 0
                                keyboard?.hide()
                            },
                        )
                        OverlayActionButton(
                            text = "保存",
                            primary = true,
                            modifier = Modifier.weight(1f),
                            onClick = { applyBlockedWords() },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "最多 50 个；保存后立即作用于上屏弹幕",
                        color = DuoTextTertiary,
                        fontSize = 10.sp,
                    )
                }
            } else if (editingRegex) {
                Column(Modifier.fillMaxWidth()) {
                    DanmakuFilterTextField(
                        value = regexDraft,
                        onValueChange = { regexDraft = it },
                        label = "例如 ^\\d+$|广告",
                        focusRequester = regexFieldFocus,
                        onDone = { applyRegex() },
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OverlayActionButton(
                            text = "取消",
                            primary = false,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                settingsPage = 1
                                keyboard?.hide()
                            },
                        )
                        OverlayActionButton(
                            text = "保存",
                            primary = true,
                            modifier = Modifier.weight(1f),
                            onClick = { applyRegex() },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "留空表示不启用；无效表达式会被忽略",
                        color = DuoTextTertiary,
                        fontSize = 10.sp,
                    )
                }
            } else if (settingsPage == 1) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    DanmakuSettingRow(
                        label = "屏蔽等级",
                        value = danmakuShieldLevelLabel(ui.danmakuShieldLevel),
                        choices = (0..10).map { level ->
                            DuoChoiceOption(
                                label = danmakuShieldLevelLabel(level),
                                selected = level == ui.danmakuShieldLevel,
                            )
                        },
                        onChoice = { index -> vm.setDanmakuShieldLevel(index) },
                        focusRequester = filterFirstFocus,
                        modifier = Modifier.focusProperties { up = FocusRequester.Cancel },
                    )
                    DanmakuSettingRow(
                        label = "滚动弹幕",
                        value = if (ui.danmakuShowScroll) "开" else "关",
                        onClick = { vm.setDanmakuShowScroll(!ui.danmakuShowScroll) },
                    )
                    DanmakuSettingRow(
                        label = "顶部弹幕",
                        value = if (ui.danmakuShowTop) "开" else "关",
                        onClick = { vm.setDanmakuShowTop(!ui.danmakuShowTop) },
                    )
                    DanmakuSettingRow(
                        label = "底部弹幕",
                        value = if (ui.danmakuShowBottom) "开" else "关",
                        onClick = { vm.setDanmakuShowBottom(!ui.danmakuShowBottom) },
                    )
                    DanmakuSettingRow(
                        label = "正则屏蔽",
                        value = if (ui.danmakuBlockedRegex.isBlank()) "未设置" else "已设置",
                        onClick = {
                            regexDraft = ui.danmakuBlockedRegex
                            settingsPage = 3
                        },
                    )
                    DanmakuSettingRow(
                        label = "屏蔽用户",
                        value = if (ui.danmakuBlockedUidHashes.isEmpty()) {
                            "未设置"
                        } else {
                            "${ui.danmakuBlockedUidHashes.size} 人"
                        },
                        modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                        onClick = { settingsPage = 4 },
                    )
                    Text(
                        text = "←/→ 调等级 · 等级 0 不过滤，数值越高保留越少",
                        color = DuoTextTertiary,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            } else if (settingsPage == 4) {
                val authorScroll = rememberScrollState()
                val authors = remember(ui.danmaku, ui.danmakuBlockedUidHashes) {
                    buildDanmakuAuthorList(ui.danmaku, ui.danmakuBlockedUidHashes)
                }
                Column(Modifier.fillMaxWidth()) {
                    if (authors.isEmpty()) {
                        Text(
                            text = "当前视频暂无可选弹幕\n看完一段后再打开可列出弹幕作者",
                            color = DuoTextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(authorFirstFocus)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                }
                                .duoFocusRing(RoundedCornerShape(6.dp))
                                .focusable()
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                        )
                    } else {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(authorScroll)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            authors.forEachIndexed { index, author ->
                                val edgeModifier = when {
                                    index == 0 && index == authors.lastIndex ->
                                        Modifier.focusProperties {
                                            up = FocusRequester.Cancel
                                            down = FocusRequester.Cancel
                                        }
                                    index == 0 ->
                                        Modifier.focusProperties { up = FocusRequester.Cancel }
                                    index == authors.lastIndex ->
                                        Modifier.focusProperties { down = FocusRequester.Cancel }
                                    else -> Modifier
                                }
                                DanmakuAuthorRow(
                                    author = author,
                                    focusRequester = if (index == 0) authorFirstFocus else null,
                                    modifier = edgeModifier,
                                    onClick = { vm.toggleDanmakuBlockedUid(author.uidHash) },
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                return@onPreviewKeyEvent false
                            }
                            when (event.key) {
                                Key.ButtonL1 -> {
                                    if (event.nativeKeyEvent.repeatCount == 0) {
                                        selectSection(
                                            (settingsSection + 3) % 4,
                                            focusContent = true,
                                        )
                                    }
                                    true
                                }
                                Key.ButtonR1 -> {
                                    if (event.nativeKeyEvent.repeatCount == 0) {
                                        selectSection(
                                            (settingsSection + 1) % 4,
                                            focusContent = true,
                                        )
                                    }
                                    true
                                }
                                else -> false
                            }
                        }
                        // The danmaku page can exceed the 440dp card. Inset the
                        // scroll viewport so focus rings are not clipped.
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    val sectionRects = remember { mutableStateMapOf<Int, Rect>() }
                    var sectionOrigin by remember { mutableStateOf(Offset.Zero) }
                    Box(Modifier.fillMaxWidth().onGloballyPositioned { sectionOrigin = it.positionInRoot() }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        SettingsSectionTab(
                            text = "弹幕",
                            selected = settingsSection == 0,
                            focusRequester = sectionTabFocus[0],
                            downFocus = danmakuFirstFocus,
                            onClick = { selectSection(0, focusContent = true) },
                            modifier = Modifier.onGloballyPositioned { sectionRects[0] = it.boundsInRoot() },
                            onKeyEvent = { event -> handleSectionKey(event, 0) },
                        )
                        SettingsSectionTab(
                            text = "字幕",
                            selected = settingsSection == 1,
                            focusRequester = sectionTabFocus[1],
                            downFocus = if (hasSubtitles) {
                                subtitleFirstFocus
                            } else {
                                FocusRequester.Cancel
                            },
                            onClick = { selectSection(1, focusContent = true) },
                            modifier = Modifier.onGloballyPositioned { sectionRects[1] = it.boundsInRoot() },
                            onKeyEvent = { event -> handleSectionKey(event, 1) },
                        )
                        SettingsSectionTab(
                            text = "音轨",
                            selected = settingsSection == 2,
                            focusRequester = sectionTabFocus[2],
                            downFocus = if (ui.availableAudioTracks.isNotEmpty()) {
                                audioFirstFocus
                            } else {
                                FocusRequester.Cancel
                            },
                            onClick = { selectSection(2, focusContent = true) },
                            modifier = Modifier.onGloballyPositioned { sectionRects[2] = it.boundsInRoot() },
                            onKeyEvent = { event -> handleSectionKey(event, 2) },
                        )
                        SettingsSectionTab(
                            text = "播放",
                            selected = settingsSection == 3,
                            focusRequester = sectionTabFocus[3],
                            downFocus = playFirstFocus,
                            onClick = { selectSection(3, focusContent = true) },
                            modifier = Modifier.onGloballyPositioned { sectionRects[3] = it.boundsInRoot() },
                            onKeyEvent = { event -> handleSectionKey(event, 3) },
                        )
                    }
                        DuoSlidingIndicator(
                            bounds = sectionRects[settingsSection],
                            containerOrigin = sectionOrigin,
                            color = DuoPink,
                            modifier = Modifier.align(Alignment.TopStart),
                            height = 2.dp,
                            horizontalInset = 4.dp,
                            bottomInset = 3.dp,
                        )
                    }
                    GamepadHintText(
                        text = "L1/R1 切标签",
                        style = gamepadStyle,
                        color = DuoTextTertiary,
                        fontSize = 9.sp,
                        keycapSize = 15.dp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    DuoAnimatedTabColumn(tabKey = settingsSection) {
                    if (settingsSection == 0) {
                        DanmakuSettingRow(
                            label = "显示弹幕",
                            value = if (ui.danmakuEnabled) "开" else "关",
                            focusRequester = danmakuFirstFocus,
                            modifier = Modifier.focusProperties { up = sectionTabFocus[0] },
                            onClick = { vm.setDanmakuEnabled(!ui.danmakuEnabled) },
                        )
                        DanmakuSettingRow(
                            label = "泳道满时",
                            value = if (ui.danmakuAllowOverlap) {
                                "允许重叠"
                            } else {
                                "丢弃超出（不重叠）"
                            },
                            choices = listOf(
                                DuoChoiceOption(
                                    label = "丢弃超出（不重叠）",
                                    selected = !ui.danmakuAllowOverlap,
                                ),
                                DuoChoiceOption(
                                    label = "允许重叠",
                                    selected = ui.danmakuAllowOverlap,
                                ),
                            ),
                            onChoice = { index ->
                                vm.setDanmakuAllowOverlap(index == 1)
                            },
                        )
                        DanmakuSettingRow(
                            label = "不透明度",
                            value = "${(ui.danmakuOpacity * 100).toInt()}%",
                            choices = danmakuOpacityOptions.map { value ->
                                DuoChoiceOption(
                                    label = "${(value * 100).toInt()}%",
                                    selected = kotlin.math.abs(value - ui.danmakuOpacity) < 0.01f,
                                )
                            },
                            onChoice = { index ->
                                vm.setDanmakuOpacity(danmakuOpacityOptions[index])
                            },
                        )
                        DanmakuSettingRow(
                            label = "弹幕速度",
                            value = danmakuSpeedLabel(ui.danmakuSpeed),
                            choices = danmakuSpeedOptions.map { value ->
                                DuoChoiceOption(
                                    label = danmakuSpeedLabel(value),
                                    selected = kotlin.math.abs(value - ui.danmakuSpeed) < 0.01f,
                                )
                            },
                            onChoice = { index ->
                                vm.setDanmakuSpeed(danmakuSpeedOptions[index])
                            },
                        )
                        DanmakuSettingRow(
                            label = "字号",
                            value = danmakuSizeLabel(ui.danmakuTextSize),
                            choices = danmakuTextSizeOptions.map { value ->
                                DuoChoiceOption(
                                    label = danmakuSizeLabel(value),
                                    selected = kotlin.math.abs(value - ui.danmakuTextSize) < 0.01f,
                                )
                            },
                            onChoice = { index ->
                                vm.setDanmakuTextSize(danmakuTextSizeOptions[index])
                            },
                        )
                        DanmakuSettingRow(
                            label = "显示区域",
                            value = danmakuAreaLabel(ui.danmakuArea),
                            choices = danmakuAreaOptions.map { value ->
                                DuoChoiceOption(
                                    label = danmakuAreaLabel(value),
                                    selected = kotlin.math.abs(value - ui.danmakuArea) < 0.01f,
                                )
                            },
                            onChoice = { index ->
                                vm.setDanmakuArea(danmakuAreaOptions[index])
                            },
                        )
                        DanmakuSettingRow(
                            label = "弹幕描边",
                            value = if (ui.danmakuStroke) "有描边" else "无描边",
                            choices = listOf(
                                DuoChoiceOption(
                                    label = "有描边",
                                    selected = ui.danmakuStroke,
                                ),
                                DuoChoiceOption(
                                    label = "无描边",
                                    selected = !ui.danmakuStroke,
                                ),
                            ),
                            onChoice = { index ->
                                vm.setDanmakuStroke(index == 0)
                            },
                        )
                        DanmakuSettingRow(
                            label = "屏蔽词",
                            value = if (ui.danmakuBlockedWords.isEmpty()) {
                                "未设置"
                            } else {
                                "${ui.danmakuBlockedWords.size} 个"
                            },
                            onClick = { settingsPage = 2 },
                        )
                        DanmakuSettingRow(
                            label = "同屏上限",
                            value = danmakuMaxOnScreenLabel(ui.danmakuMaxOnScreen),
                            choices = danmakuMaxOnScreenOptions.map { value ->
                                DuoChoiceOption(
                                    label = danmakuMaxOnScreenLabel(value),
                                    selected = value == ui.danmakuMaxOnScreen,
                                )
                            },
                            onChoice = { index ->
                                vm.setDanmakuMaxOnScreen(danmakuMaxOnScreenOptions[index])
                            },
                        )
                        DanmakuSettingRow(
                            label = "弹幕过滤",
                            value = danmakuFilterSummary(
                                shieldLevel = ui.danmakuShieldLevel,
                                showScroll = ui.danmakuShowScroll,
                                showTop = ui.danmakuShowTop,
                                showBottom = ui.danmakuShowBottom,
                                hasRegex = ui.danmakuBlockedRegex.isNotBlank(),
                            ),
                            modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                            onClick = { settingsPage = 1 },
                        )
                    } else if (settingsSection == 1) {
                        if (!hasSubtitles) {
                            Text(
                                text = "当前视频没有字幕",
                                color = DuoTextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            )
                        } else {
                            DanmakuSettingRow(
                                label = "显示字幕",
                                value = if (ui.subtitleEnabled) "开" else "关",
                                focusRequester = subtitleFirstFocus,
                                modifier = Modifier.focusProperties { up = sectionTabFocus[1] },
                                onClick = { vm.toggleSubtitle() },
                            )
                            DanmakuSettingRow(
                                label = "字幕轨道",
                                value = ui.currentSubtitle?.displayName ?: "未选择",
                                choices = ui.availableSubtitles.map { track ->
                                    DuoChoiceOption(
                                        label = track.displayName,
                                        selected = track.id == ui.currentSubtitle?.id,
                                    )
                                },
                                onChoice = { index ->
                                    ui.availableSubtitles.getOrNull(index)?.let(vm::selectSubtitle)
                                },
                            )
                            DanmakuSettingRow(
                                label = "字号",
                                value = subtitleSizeLabel(ui.subtitleTextSizeSp),
                                choices = subtitleTextSizeOptions.map { value ->
                                    DuoChoiceOption(
                                        label = subtitleSizeLabel(value),
                                        selected = kotlin.math.abs(
                                            value - ui.subtitleTextSizeSp
                                        ) < 0.01f,
                                    )
                                },
                                onChoice = { index ->
                                    vm.setSubtitleTextSize(subtitleTextSizeOptions[index])
                                },
                            )
                            DanmakuSettingRow(
                                label = "背景",
                                value = subtitleBackgroundLabel(ui.subtitleBackgroundAlpha),
                                choices = subtitleBackgroundOptions.map { value ->
                                    DuoChoiceOption(
                                        label = subtitleBackgroundLabel(value),
                                        selected = kotlin.math.abs(
                                            value - ui.subtitleBackgroundAlpha
                                        ) < 0.01f,
                                    )
                                },
                                onChoice = { index ->
                                    vm.setSubtitleBackgroundAlpha(
                                        subtitleBackgroundOptions[index]
                                    )
                                },
                            )
                            DanmakuSettingRow(
                                label = "位置",
                                value = subtitlePositionLabel(ui.subtitleBottomPaddingDp),
                                choices = subtitleBottomPaddingOptions.map { value ->
                                    DuoChoiceOption(
                                        label = subtitlePositionLabel(value),
                                        selected = value == ui.subtitleBottomPaddingDp,
                                    )
                                },
                                onChoice = { index ->
                                    vm.setSubtitleBottomPadding(
                                        subtitleBottomPaddingOptions[index]
                                    )
                                },
                                modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                            )
                        }
                    } else if (settingsSection == 2) {
                        if (ui.availableAudioTracks.isEmpty()) {
                            Text(
                                text = "当前内容不支持切换音轨",
                                color = DuoTextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            )
                        } else {
                            ui.availableAudioTracks.forEachIndexed { index, track ->
                                val vipLocked = track.vipOnly && ui.isVip == false
                                DanmakuSettingRow(
                                    label = track.label,
                                    value = when {
                                        track.id == ui.currentAudio?.id -> "使用中"
                                        !track.supported -> "设备不支持"
                                        else -> ""
                                    },
                                    vip = track.vipOnly,
                                    focusRequester = if (index == 0) audioFirstFocus else null,
                                    modifier = Modifier.focusProperties {
                                        if (index == 0) up = sectionTabFocus[2]
                                        if (index == ui.availableAudioTracks.lastIndex) {
                                            down = FocusRequester.Cancel
                                        }
                                    },
                                    onClick = {
                                        when {
                                            !track.supported -> toast("此设备无法解码${track.label}音轨")
                                            vipLocked -> session.openOverlay(DuoOverlay.VIP_GUIDE)
                                            else -> vm.selectAudio(track)
                                        }
                                    },
                                )
                            }
                        }
                    } else {
                        DanmakuSettingRow(
                            label = "自动连播",
                            value = if (AppSettings.autoPlayNext) "开" else "关",
                            focusRequester = playFirstFocus,
                            modifier = Modifier.focusProperties { up = sectionTabFocus[3] },
                            onClick = {
                                AppSettings.autoPlayNext = !AppSettings.autoPlayNext
                            },
                        )
                        DanmakuSettingRow(
                            label = "跳过片头",
                            value = if (AppSettings.skipOpening) "开" else "关",
                            onClick = {
                                AppSettings.skipOpening = !AppSettings.skipOpening
                            },
                        )
                        DanmakuSettingRow(
                            label = "跳过片尾",
                            value = if (AppSettings.skipEnding) "开" else "关",
                            onClick = {
                                AppSettings.skipEnding = !AppSettings.skipEnding
                            },
                        )
                        DanmakuSettingRow(
                            label = "睡眠定时",
                            value = sleepTimerLabel(sleepRemainingMs),
                            choices = sleepTimerOptions.map { minutes ->
                                DuoChoiceOption(
                                    label = if (minutes == 0) "关闭" else "$minutes 分钟",
                                    selected = minutes == sleepMinutes,
                                )
                            },
                            onChoice = { index ->
                                val minutes = sleepTimerOptions[index]
                                sleepMinutes = minutes
                                sleepDeadlineMs = if (minutes == 0) {
                                    0L
                                } else {
                                    System.currentTimeMillis() + minutes * 60_000L
                                }
                                toast(
                                    if (minutes == 0) "已关闭睡眠定时"
                                    else "睡眠定时 $minutes 分钟"
                                )
                            },
                            modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                        )
                    }
                    }
                }
            }
        }
        DuoChoiceHost(settingsChoice, hudStyle = singleScreen && singleFullscreen)
        }
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.DANMAKU_SEND,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        DanmakuSendOverlay(
            text = danmakuDraft,
            sending = danmakuSending,
            error = danmakuSendError,
            positionMs = playback.positionMs,
            loggedIn = BilibiliApi.loginCookies.isNotBlank(),
            mode = danmakuMode,
            color = danmakuColor,
            hudStyle = singleScreen && singleFullscreen,
            onMode = { danmakuMode = it },
            onColor = { danmakuColor = it },
            onText = { danmakuDraft = it },
            onSend = { submitDanmaku() },
            onCancel = {
                session.closeOverlay()
                keyboard?.hide()
            },
        )
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.COMMENT_SEND,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        CommentSendOverlay(
            title = commentReplyTarget?.let { "回复 @${it.member.uname}" } ?: "写评论",
            text = commentDraft,
            sending = commentSending,
            error = commentSendError,
            loggedIn = BilibiliApi.loginCookies.isNotBlank(),
            hudStyle = singleScreen && singleFullscreen,
            onText = { commentDraft = it },
            onSend = { submitComment() },
            onCancel = {
                session.closeOverlay()
                keyboard?.hide()
            },
        )
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.COMMENT_DELETE,
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        CommentDeleteOverlay(
            userName = commentDeleteTarget?.member?.uname.orEmpty(),
            deleting = commentDeleting,
            error = commentDeleteError,
            hudStyle = singleScreen && singleFullscreen,
            onConfirm = { confirmDeleteComment() },
            onCancel = { session.closeOverlay() },
        )
    }

    AnimatedVisibility(
        visible = overlay == DuoOverlay.IMAGE && viewerPictures.isNotEmpty(),
        enter = EnterTransition.None,
        exit = fadeOut(tween(cn.xfangfang.biliduo.ui.duo.DuoMotion.SCRIM_MS)),
    ) {
        CommentImageViewerOverlay(
            pictures = viewerPictures,
            initialIndex = viewerStartIndex,
            onClose = { session.closeOverlay() },
        )
    }
}

@Composable
private fun IntroTab(
    uiState: PlayerUiState,
    isPgc: Boolean,
    isFollowed: Boolean?,
    followBusy: Boolean,
    isFavorited: Boolean?,
    favBusy: Boolean,
    isLiked: Boolean?,
    likeBusy: Boolean,
    isCoined: Boolean,
    coinBusy: Boolean,
    likeCount: Long,
    coinCount: Long,
    favCount: Long,
    onFollow: () -> Unit,
    onLike: () -> Unit,
    onCoin: () -> Unit,
    onFavorite: () -> Unit,
    likeFocus: FocusRequester,
    coinFocus: FocusRequester,
    favoriteFocus: FocusRequester,
    watchLaterBusy: Boolean,
    onWatchLater: () -> Unit,
    onShare: () -> Unit,
    watchLaterFocus: FocusRequester,
    shareFocus: FocusRequester,
    downloadFocus: FocusRequester,
    pgcFollowed: Boolean?,
    pgcFollowBusy: Boolean,
    onPgcFollow: () -> Unit,
    pgcFollowFocus: FocusRequester,
    onDownload: () -> Unit,
    onPlay: () -> Unit,
    singleScreen: Boolean = false,
    onUploaderClick: () -> Unit = {},
    upFocus: FocusRequester,
    uploaderFocus: FocusRequester,
    followFocus: FocusRequester,
) {
    val info = uiState.videoInfo
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (info == null) {
            Text(
                text = uiState.title.ifBlank { if (isPgc) "番剧" else "本地视频" },
                color = DuoTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isPgc) {
                    "该番剧暂无可播放剧集"
                } else {
                    "本地下载播放 · 暂无在线简介"
                },
                color = DuoTextSecondary,
                fontSize = 11.sp,
            )
            if (!isPgc) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onPlay) { Text("播放 / 暂停", color = DuoPink) }
            }
        } else {
            Row(verticalAlignment = Alignment.Top) {
            if (!singleScreen) {
                AsyncImage(
                    model = fixPic(info.pic),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(112.dp)
                        .height(63.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(DuoSurfaceHigh),
                )
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = info.title,
                    color = DuoTextPrimary,
                    fontSize = if (singleScreen) 14.sp else 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatText("▶ ${formatCount(info.stat.view)}")
                    Spacer(Modifier.width(8.dp))
                    StatText("👍 ${formatCount(likeCount)}")
                    Spacer(Modifier.width(8.dp))
                    StatText("币 ${formatCount(coinCount)}")
                    Spacer(Modifier.width(8.dp))
                    StatText("⭐ ${formatCount(favCount)}")
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (isPgc) {
                        "${info.tname.ifBlank { "番剧" }} · 共 ${uiState.pages.size} 集"
                    } else {
                        "${formatDate(info.pubdate)} · ${info.tname.ifBlank { "视频" }}"
                    },
                    color = DuoTextSecondary,
                    fontSize = 9.sp,
                )
                if (info.isUpowerExclusive) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "充电专属视频 · 需为 UP 主充电后观看",
                        color = DuoPink,
                        fontSize = 9.5.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (!isPgc) {
            // UP card with the follow button on the right.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DuoSurface)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(uploaderFocus)
                        .focusProperties {
                            up = upFocus
                            right = followFocus
                        }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                false
                            } else when (event.key) {
                                Key.DirectionUp -> {
                                    runCatching { upFocus.requestFocus() }
                                    true
                                }
                                Key.DirectionRight -> {
                                    runCatching { followFocus.requestFocus() }
                                    true
                                }
                                else -> false
                            }
                        }
                        .duoFocusRing(RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .duoClickable(onClick = onUploaderClick)
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = fixPic(info.owner.face),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(DuoSurfaceHigh),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = info.owner.name,
                            color = DuoTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "UP 主 · mid ${info.owner.mid} · 空间 ›",
                            color = DuoTextSecondary,
                            fontSize = 9.sp,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                ConsoleChip(
                    text = when {
                        followBusy -> "处理中…"
                        isFollowed == true -> "已关注"
                        isFollowed == false -> "关注"
                        else -> "关注"
                    },
                    active = isFollowed == true,
                    onClick = onFollow,
                    modifier = Modifier
                        .focusRequester(followFocus)
                        .focusProperties {
                            up = upFocus
                            left = uploaderFocus
                        }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                false
                            } else when (event.key) {
                                Key.DirectionUp -> {
                                    runCatching { upFocus.requestFocus() }
                                    true
                                }
                                Key.DirectionLeft -> {
                                    runCatching { uploaderFocus.requestFocus() }
                                    true
                                }
                                else -> false
                            }
                        },
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionPill(
                    icon = Icons.Filled.ThumbUp,
                    text = when {
                        likeBusy -> "处理中"
                        isLiked == true -> "已点赞"
                        else -> "点赞"
                    },
                    active = isLiked == true,
                    onClick = onLike,
                    focusRequester = likeFocus,
                    modifier = Modifier.focusProperties {
                        down = if (singleScreen) FocusRequester.Cancel else watchLaterFocus
                    },
                )
                ActionPill(
                    icon = Icons.Filled.MonetizationOn,
                    text = when {
                        coinBusy -> "处理中"
                        isCoined -> "已投币"
                        else -> "投币"
                    },
                    active = isCoined,
                    onClick = onCoin,
                    focusRequester = coinFocus,
                    modifier = Modifier.focusProperties {
                        down = if (singleScreen) FocusRequester.Cancel else shareFocus
                    },
                )
                ActionPill(
                    icon = if (isFavorited == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    text = when {
                        favBusy -> "处理中"
                        isFavorited == true -> "已收藏"
                        else -> "收藏"
                    },
                    active = isFavorited == true,
                    onClick = onFavorite,
                    focusRequester = favoriteFocus,
                    modifier = Modifier.focusProperties {
                        down = if (singleScreen) FocusRequester.Cancel else shareFocus
                    },
                )
                if (!singleScreen) {
                    ActionPill(
                        icon = Icons.Filled.FileDownload,
                        text = "下载",
                        active = false,
                        onClick = onDownload,
                        focusRequester = downloadFocus,
                        modifier = Modifier.focusProperties { down = shareFocus },
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        if (!singleScreen) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isPgc) {
                    ActionPill(
                        icon = if (pgcFollowed == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        text = when {
                            pgcFollowBusy -> "处理中"
                            pgcFollowed == true -> "已追番"
                            else -> "追番"
                        },
                        active = pgcFollowed == true,
                        onClick = onPgcFollow,
                        focusRequester = pgcFollowFocus,
                        modifier = Modifier.focusProperties {
                            up = upFocus
                            right = watchLaterFocus
                            down = FocusRequester.Cancel
                        },
                    )
                }
                ActionPill(
                    icon = Icons.Outlined.WatchLater,
                    text = if (watchLaterBusy) "处理中" else "稍后再看",
                    active = false,
                    onClick = onWatchLater,
                    focusRequester = watchLaterFocus,
                    modifier = Modifier.focusProperties {
                        up = if (isPgc) upFocus else likeFocus
                        left = if (isPgc) pgcFollowFocus else FocusRequester.Cancel
                        right = shareFocus
                        down = FocusRequester.Cancel
                    },
                )
                ActionPill(
                    icon = Icons.Outlined.Share,
                    text = "分享",
                    active = false,
                    onClick = onShare,
                    focusRequester = shareFocus,
                    modifier = Modifier.focusProperties {
                        up = if (isPgc) upFocus else coinFocus
                        left = watchLaterFocus
                        down = FocusRequester.Cancel
                    },
                )
            }
        } else if (isPgc) {
            // Single-screen: watch later/share live in the slide-out menu.
            ActionPill(
                icon = if (pgcFollowed == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                text = when {
                    pgcFollowBusy -> "处理中"
                    pgcFollowed == true -> "已追番"
                    else -> "追番"
                },
                active = pgcFollowed == true,
                onClick = onPgcFollow,
                focusRequester = pgcFollowFocus,
                modifier = Modifier.focusProperties {
                    up = upFocus
                    right = FocusRequester.Cancel
                    down = FocusRequester.Cancel
                },
            )
        }

        Spacer(Modifier.height(8.dp))
        Text("简介", color = DuoTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(3.dp))
        Text(
            text = info.desc.ifBlank { "暂无简介" },
            color = DuoTextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        if (!isPgc) {
            Spacer(Modifier.height(6.dp))
            Text("BV ${info.bvid}", color = DuoTextSecondary, fontSize = 9.sp)
        }
        }
    }
}

@Composable
private fun CommentsTab(
    comments: List<CommentItem>,
    loading: Boolean,
    ended: Boolean,
    error: String?,
    sortMode: Int,
    likeState: Map<Long, Boolean>,
    likeDelta: Map<Long, Int>,
    dislikeState: Map<Long, Boolean>,
    expandedReplies: Set<Long>,
    repliesByRoot: Map<Long, List<CommentItem>>,
    repliesLoading: Set<Long>,
    repliesError: Map<Long, String>,
    onSort: (Int) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onLike: (CommentItem) -> Unit,
    onDislike: (CommentItem) -> Unit,
    onToggleReplies: (CommentItem) -> Unit,
    onLoadMoreReplies: (CommentItem) -> Unit,
    expandedComments: Set<Long>,
    onToggleCommentBody: (CommentItem) -> Unit,
    onOpenImages: (List<CommentPicture>, Int, FocusRequester) -> Unit,
    selfMid: Long?,
    composeFocus: FocusRequester,
    onCompose: () -> Unit,
    onReply: (CommentItem) -> Unit,
    onReplyToReply: (CommentItem, CommentItem) -> Unit,
    onDelete: (CommentItem) -> Unit,
    onAuthorClick: (Long) -> Unit,
    hotSortFocus: FocusRequester,
    latestSortFocus: FocusRequester,
) {
    val listState = rememberLazyListState()
    val loadMoreFocus = remember { FocusRequester() }
    val loadMoreAnchorFocus = remember { FocusRequester() }
    var loadMoreAnchorRpid by remember { mutableStateOf<Long?>(null) }
    var loadMoreAnchorIndex by remember { mutableIntStateOf(-1) }
    var loadMorePreviousCount by remember { mutableIntStateOf(0) }
    var loadMorePending by remember { mutableStateOf(false) }
    var loadMoreEpoch by remember { mutableLongStateOf(-1L) }

    fun requestLoadMore() {
        if (loadMorePending) return
        // After the new page arrives, focus lands on the comment that was
        // last before the footer, not on the moved footer (which briefly
        // disappears behind the spinner and used to drop the ring entirely).
        loadMoreAnchorRpid = comments.lastOrNull()?.rpid
        loadMoreAnchorIndex = comments.lastIndex
        loadMorePreviousCount = comments.size
        loadMoreEpoch = DuoFocusController.interactionEpoch()
        loadMorePending = true
        onLoadMore()
    }

    LaunchedEffect(loadMoreAnchorRpid) {
        if (loadMoreAnchorRpid == null) return@LaunchedEffect
        // Move the ring to the previous last comment before the footer
        // becomes a spinner, so the load does not blank the focus entirely.
        val epoch = if (loadMoreEpoch >= 0L) loadMoreEpoch else DuoFocusController.interactionEpoch()
        requestDuoFocusWhenReady(
            loadMoreAnchorFocus,
            epoch,
            allowRailLocked = true,
            maxFrames = 4,
        )
    }

    LaunchedEffect(loading, comments.size, loadMorePending) {
        if (!loadMorePending) return@LaunchedEffect
        if (loading) return@LaunchedEffect
        val epoch = if (loadMoreEpoch >= 0L) loadMoreEpoch else DuoFocusController.interactionEpoch()
        val added = comments.size > loadMorePreviousCount
        val anchor = loadMoreAnchorRpid
        if (added && anchor != null && comments.any { it.rpid == anchor }) {
            var focused = requestDuoFocusWhenReady(
                loadMoreAnchorFocus,
                epoch,
                allowRailLocked = true,
            )
            if (!focused && loadMoreAnchorIndex in comments.indices) {
                runCatching { listState.scrollToItem(loadMoreAnchorIndex) }
                focused = requestDuoFocusWhenReady(
                    loadMoreAnchorFocus,
                    epoch,
                    allowRailLocked = true,
                    maxFrames = 4,
                )
            }
            if (!focused) {
                requestDuoFocusWhenReady(loadMoreFocus, epoch, allowRailLocked = true)
            }
        } else {
            // No new rows (failure, duplicates, or the end of the list):
            // keep the ring on the footer instead of losing it.
            requestDuoFocusWhenReady(loadMoreFocus, epoch, allowRailLocked = true)
        }
        loadMorePending = false
        loadMoreEpoch = -1L
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp)
                .height(30.dp)
                .focusRequester(composeFocus)
                .duoFocusRing(RoundedCornerShape(7.dp))
                .clip(RoundedCornerShape(7.dp))
                .background(DuoSurfaceHigh)
                .duoClickable(onClick = onCompose)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text("写评论…", color = DuoTextTertiary, fontSize = 10.sp)
        }
        val sortRects = remember { mutableStateMapOf<Int, Rect>() }
        var sortOrigin by remember { mutableStateOf(Offset.Zero) }
        val sortIndex = if (sortMode == 3) 0 else 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (sortMode == 3) "按热度排序" else "按时间排序",
                color = DuoTextTertiary,
                fontSize = 10.sp,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .onGloballyPositioned { sortOrigin = it.positionInRoot() }
            ) {
                Row(
                    modifier = Modifier.height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    CommentSortChip(
                        text = "热门",
                        selected = sortMode == 3,
                        onClick = { onSort(3) },
                        modifier = Modifier
                            .focusRequester(hotSortFocus)
                            .onGloballyPositioned { sortRects[0] = it.boundsInRoot() },
                    )
                    CommentSortChip(
                        text = "最新",
                        selected = sortMode == 2,
                        onClick = { onSort(2) },
                        modifier = Modifier
                            .focusRequester(latestSortFocus)
                            .onGloballyPositioned { sortRects[1] = it.boundsInRoot() },
                    )
                }
                DuoSlidingIndicator(
                    bounds = sortRects[sortIndex],
                    containerOrigin = sortOrigin,
                    color = DuoPink,
                    modifier = Modifier.align(Alignment.TopStart),
                    height = 2.dp,
                    horizontalInset = 0.dp,
                    bottomInset = 0.dp,
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                error != null && comments.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(error, color = DuoTheme.colors.error, fontSize = 11.sp)
                        Text(
                            text = "重试",
                            color = DuoPink,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .duoFocusRing(RoundedCornerShape(6.dp))
                                .clip(RoundedCornerShape(6.dp))
                                .duoClickable(onClick = onRetry)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                comments.isEmpty() && loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DuoPink, modifier = Modifier.size(24.dp))
                    }
                }
                comments.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("暂无评论", color = DuoTextSecondary, fontSize = 11.sp)
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
                    ) {
                        itemsIndexed(comments, key = { _, comment -> comment.rpid }) { index, comment ->
                            CommentRow(
                                comment = comment,
                                upTarget = if (index == 0) hotSortFocus else null,
                                liked = likeState[comment.rpid] ?: (comment.action == 1),
                                likeDelta = likeDelta[comment.rpid] ?: 0,
                                disliked = dislikeState[comment.rpid] ?: (comment.action == 2),
                                replyLikeState = likeState,
                                replyLikeDelta = likeDelta,
                                replyDislikeState = dislikeState,
                                expanded = comment.rpid in expandedReplies,
                                replies = repliesByRoot[comment.rpid].orEmpty(),
                                repliesLoading = comment.rpid in repliesLoading,
                                repliesError = repliesError[comment.rpid],
                                onLike = { onLike(comment) },
                                onDislike = { onDislike(comment) },
                                onToggleReplies = { onToggleReplies(comment) },
                                onLoadMoreReplies = { onLoadMoreReplies(comment) },
                                bodyExpanded = comment.rpid in expandedComments,
                                onToggleBody = { onToggleCommentBody(comment) },
                                onLikeReply = onLike,
                                onDislikeReply = onDislike,
                                onOpenImages = onOpenImages,
                                selfMid = selfMid,
                                onReply = { onReply(comment) },
                                canDelete = selfMid != null && comment.member.mid == selfMid,
                                onDelete = { onDelete(comment) },
                                onReplyReply = { reply -> onReplyToReply(comment, reply) },
                                onDeleteReply = { reply -> onDelete(reply) },
                                onAuthorClick = onAuthorClick,
                                rowFocusRequester = if (comment.rpid == loadMoreAnchorRpid) {
                                    loadMoreAnchorFocus
                                } else {
                                    null
                                },
                            )
                        }
                        item {
                            if (loading) {
                                Box(
                                    Modifier.fillMaxWidth().padding(8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = DuoPink,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            } else if (!ended) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .focusRequester(loadMoreFocus)
                                        .duoFocusRing(RoundedCornerShape(6.dp))
                                        .clip(RoundedCornerShape(6.dp))
                                        .focusProperties {
                                            down = FocusRequester.Cancel
                                        }
                                        .duoClickable(onClick = { requestLoadMore() })
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("加载更多", color = DuoPink, fontSize = 11.sp)
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .focusRequester(loadMoreFocus)
                                        .duoFocusRing(RoundedCornerShape(6.dp))
                                        .clip(RoundedCornerShape(6.dp))
                                        .focusProperties {
                                            down = FocusRequester.Cancel
                                        }
                                        .duoClickable(onClick = {})
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "没有更多评论了",
                                        color = DuoTextTertiary,
                                        fontSize = 9.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentSortChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pressSource = remember { MutableInteractionSource() }
    val chipText by animateColorAsState(
        targetValue = if (selected) DuoPink else DuoTextSecondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "commentSortChipText",
    )
    Column(
        modifier = modifier
            .height(32.dp)
            .duoFocusRing(RoundedCornerShape(4.dp))
            .duoPressEffect(pressSource)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(
            text = text,
            color = chipText,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun CommentRow(
    comment: CommentItem,
    liked: Boolean,
    likeDelta: Int,
    disliked: Boolean,
    replyLikeState: Map<Long, Boolean>,
    replyLikeDelta: Map<Long, Int>,
    replyDislikeState: Map<Long, Boolean>,
    expanded: Boolean,
    replies: List<CommentItem>,
    repliesLoading: Boolean,
    repliesError: String?,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onToggleReplies: () -> Unit,
    onLoadMoreReplies: () -> Unit,
    bodyExpanded: Boolean,
    onToggleBody: () -> Unit,
    upTarget: FocusRequester? = null,
    rowFocusRequester: FocusRequester? = null,
    onLikeReply: (CommentItem) -> Unit,
    onDislikeReply: (CommentItem) -> Unit,
    onOpenImages: (List<CommentPicture>, Int, FocusRequester) -> Unit,
    selfMid: Long?,
    onReply: () -> Unit,
    canDelete: Boolean,
    onDelete: () -> Unit,
    onReplyReply: (CommentItem) -> Unit,
    onDeleteReply: (CommentItem) -> Unit,
    onAuthorClick: (Long) -> Unit,
) {
    val fallbackAvatarFocus = remember { FocusRequester() }
    val avatarFocus = rowFocusRequester ?: fallbackAvatarFocus
    val bodyToggleFocus = remember { FocusRequester() }
    val bodyToggleScope = rememberCoroutineScope()
    var avatarFocused by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .focusRequester(avatarFocus)
                    .focusProperties { if (upTarget != null) up = upTarget }
                    .onFocusChanged { avatarFocused = it.isFocused }
                    .duoClickable { onAuthorClick(comment.member.mid) },
            ) {
                AsyncImage(
                    model = fixPic(comment.member.avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        // 6dp clearance keeps the ring inside the focus
                        // target, so bring-into-view cannot clip it at the
                        // top of the comment list.
                        .padding(6.dp)
                        .duoFocusRing(CircleShape, focused = avatarFocused)
                        .clip(CircleShape)
                        .background(DuoSurfaceHigh),
                )
            }
            Spacer(Modifier.width(2.dp))
            Column(Modifier.weight(1f).padding(top = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.member.uname,
                        color = DuoTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = " · ${formatRelativeTime(comment.ctime)}",
                        color = DuoTextTertiary,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(3.dp))
                // Detect real overflow after layout instead of guessing from
                // character count: wide glyphs and explicit line breaks can
                // exceed three lines even when the string is short.
                var bodyCanExpand by remember(comment.rpid, comment.content.message) {
                    mutableStateOf(false)
                }
                Text(
                    text = comment.content.message,
                    color = DuoTextPrimary,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    maxLines = if (bodyExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { layout ->
                        if (!bodyExpanded && layout.hasVisualOverflow) bodyCanExpand = true
                    },
                )
                if (bodyCanExpand) {
                    Text(
                        text = if (bodyExpanded) "收起" else "展开全文",
                        color = DuoPink,
                        fontSize = 9.5.sp,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .focusRequester(bodyToggleFocus)
                            .duoFocusRing(RoundedCornerShape(3.dp))
                            .clip(RoundedCornerShape(3.dp))
                            .focusProperties {
                                // Up from the link goes to the comment avatar;
                                // only the first comment's avatar jumps to the
                                // sort chip, keeping the ring in the right pane.
                                if (upTarget != null) up = avatarFocus
                            }
                            .duoClickable {
                                onToggleBody()
                                // Expanding moves this link down with the
                                // longer body. Put the ring back on it once the
                                // new layout is in place.
                                bodyToggleScope.launch {
                                    requestDuoFocusWhenReady(
                                        bodyToggleFocus,
                                        DuoFocusController.interactionEpoch(),
                                        allowRailLocked = true,
                                    )
                                }
                            }
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                    )
                }
                comment.content.pictures?.takeIf { it.isNotEmpty() }?.let { pictures ->
                    CommentPicturesRow(pictures = pictures, onOpenImages = onOpenImages)
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CommentAction(
                        text = formatCount((comment.like + likeDelta).coerceAtLeast(0).toLong()),
                        icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                        active = liked,
                        onClick = onLike,
                    )
                    CommentAction(
                        text = if (disliked) "已踩" else "踩",
                        icon = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                        active = disliked,
                        onClick = onDislike,
                    )
                    CommentAction(text = "回复", onClick = onReply)
                    if (canDelete) {
                        CommentAction(text = "删除", onClick = onDelete)
                    }
                    if (comment.rcount > 0) {
                        CommentAction(
                            text = if (expanded) {
                                "收起 ${formatCount(comment.rcount.toLong())}"
                            } else {
                                "回复 ${formatCount(comment.rcount.toLong())}"
                            },
                            onClick = onToggleReplies,
                        )
                    }
                }
            }
        }

        if (expanded) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp, bottom = 4.dp),
            ) {
                when {
                    repliesLoading && replies.isEmpty() -> {
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = DuoPink,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("加载回复…", color = DuoTextTertiary, fontSize = 9.sp)
                        }
                    }
                    repliesError != null && replies.isEmpty() -> {
                        Text(
                            text = repliesError,
                            color = DuoTheme.colors.error,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(vertical = 5.dp),
                        )
                    }
                    replies.isEmpty() -> {
                        Text(
                            text = "暂无回复",
                            color = DuoTextTertiary,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(vertical = 5.dp),
                        )
                    }
                    else -> {
                        replies.forEach { reply ->
                            ReplyRow(
                                reply = reply,
                                liked = replyLikeState[reply.rpid] ?: (reply.action == 1),
                                likeDelta = replyLikeDelta[reply.rpid] ?: 0,
                                disliked = replyDislikeState[reply.rpid] ?: (reply.action == 2),
                                onLike = { onLikeReply(reply) },
                                onDislike = { onDislikeReply(reply) },
                                onOpenImages = onOpenImages,
                                onReply = { onReplyReply(reply) },
                                canDelete = selfMid != null && reply.member.mid == selfMid,
                                onDelete = { onDeleteReply(reply) },
                            )
                        }
                        if (comment.rcount > replies.size) {
                            if (repliesLoading) {
                                Row(
                                    modifier = Modifier.padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(
                                        color = DuoPink,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("加载更多回复…", color = DuoTextTertiary, fontSize = 9.sp)
                                }
                            } else {
                                Text(
                                    text = "查看更多回复 (${comment.rcount - replies.size})",
                                    color = DuoPink,
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .padding(vertical = 3.dp)
                                        .duoFocusRing(RoundedCornerShape(3.dp))
                                        .clip(RoundedCornerShape(3.dp))
                                        .duoClickable(onClick = onLoadMoreReplies)
                                        .padding(horizontal = 3.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (repliesError != null && replies.isNotEmpty()) {
                            Text(
                                text = repliesError,
                                color = DuoTheme.colors.error,
                                fontSize = 8.5.sp,
                                modifier = Modifier.padding(vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(DuoDivider))
    }
}

@Composable
private fun ReplyRow(
    reply: CommentItem,
    liked: Boolean,
    likeDelta: Int,
    disliked: Boolean,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onOpenImages: (List<CommentPicture>, Int, FocusRequester) -> Unit,
    onReply: () -> Unit,
    canDelete: Boolean,
    onDelete: () -> Unit,
) {
    val toggleFocus = remember { FocusRequester() }
    val toggleScope = rememberCoroutineScope()
    var expanded by remember(reply.rpid, reply.content.message) { mutableStateOf(false) }
    var canExpand by remember(reply.rpid, reply.content.message) { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        AsyncImage(
            model = fixPic(reply.member.avatar),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(24.dp).clip(CircleShape).background(DuoSurfaceHigh),
        )
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = reply.member.uname,
                    color = DuoTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = " · ${formatRelativeTime(reply.ctime)}",
                    color = DuoTextTertiary,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = reply.content.message,
                color = DuoTextPrimary,
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout ->
                    if (!expanded && layout.hasVisualOverflow) canExpand = true
                },
            )
            if (canExpand) {
                Text(
                    text = if (expanded) "收起" else "展开全文",
                    color = DuoPink,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .focusRequester(toggleFocus)
                        .duoFocusRing(RoundedCornerShape(3.dp))
                        .clip(RoundedCornerShape(3.dp))
                        .duoClickable {
                            expanded = !expanded
                            // Keep the ring on the link after the reply grows
                            // or shrinks. The same 80ms settle is used by the
                            // root comment toggle.
                            toggleScope.launch {
                                requestDuoFocusWhenReady(
                                    toggleFocus,
                                    DuoFocusController.interactionEpoch(),
                                    allowRailLocked = true,
                                )
                            }
                        }
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                )
            }
            reply.content.pictures?.takeIf { it.isNotEmpty() }?.let { pictures ->
                CommentPicturesRow(pictures = pictures, onOpenImages = onOpenImages)
            }
            Spacer(Modifier.height(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CommentAction(
                    text = formatCount((reply.like + likeDelta).coerceAtLeast(0).toLong()),
                    icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    active = liked,
                    onClick = onLike,
                )
                CommentAction(
                    text = if (disliked) "已踩" else "踩",
                    icon = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    active = disliked,
                    onClick = onDislike,
                )
                CommentAction(text = "回复", onClick = onReply)
                if (canDelete) {
                    CommentAction(text = "删除", onClick = onDelete)
                }
            }
        }
    }
}

@Composable
private fun CommentAction(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .duoFocusRing(RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .duoClickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) DuoPink else DuoTextTertiary,
                modifier = Modifier.size(11.dp),
            )
            Spacer(Modifier.width(3.dp))
        }
        Text(
            text = text,
            color = if (active) DuoPink else DuoTextTertiary,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun RelatedTab(
    items: List<UserVideoItem>,
    loading: Boolean,
    onPlay: (UserVideoItem) -> Unit,
) {
    when {
        items.isEmpty() && loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DuoPink, modifier = Modifier.size(24.dp))
            }
        }
        items.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("暂无推荐", color = DuoTextSecondary, fontSize = 11.sp)
            }
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
            ) {
                itemsIndexed(items, key = { _, item -> item.bvid }) { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusProperties {
                                if (index == items.lastIndex) down = FocusRequester.Cancel
                            }
                            .duoFocusRing(RoundedCornerShape(6.dp))
                            .duoClickable { onPlay(item) }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = fixPic(item.pic),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(92.dp)
                                .height(52.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(DuoSurfaceHigh),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = DuoTextPrimary,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${item.author} · ${formatCount(item.playCount)}播放",
                                color = DuoTextSecondary,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (item.duration.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text(item.duration, color = DuoTextSecondary, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartsTab(
    pages: List<VideoPage>,
    isPgc: Boolean,
    currentCid: Long?,
    onSelect: (VideoPage) -> Unit,
) {
    if (pages.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (isPgc) "暂无剧集" else "暂无分P", color = DuoTextSecondary, fontSize = 11.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
        ) {
            itemsIndexed(pages, key = { _, page -> page.cid }) { index, page ->
                val selected = page.cid == currentCid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusProperties {
                            if (index == pages.lastIndex) down = FocusRequester.Cancel
                        }
                        .duoFocusRing(RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) DuoPink.copy(alpha = 0.14f) else Color.Transparent)
                        .duoClickable { onSelect(page) }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isPgc) "第 ${page.page} 集" else "P${page.page}",
                        color = if (selected) DuoPink else DuoTextSecondary,
                        fontSize = 10.sp,
                        modifier = Modifier.width(if (isPgc) 48.dp else 30.dp),
                    )
                    Text(
                        text = page.part.ifBlank { "第 ${page.page} 话" },
                        color = if (selected) DuoTheme.colors.pinkInk else DuoTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val badge = page.badge.orEmpty()
                    if (badge.isNotBlank()) {
                        Text(
                            text = badge,
                            color = DuoPink,
                            fontSize = 8.sp,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(DuoPink.copy(alpha = 0.14f))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                    if (page.duration > 0) {
                        Text(
                            text = formatTime(page.duration * 1000L),
                            color = DuoTextSecondary,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonTab(
    episodes: List<SeasonEpisodeUi>,
    currentBvid: String,
    currentCid: Long,
    firstFocus: FocusRequester,
    tabFocus: FocusRequester,
    onPlay: (SeasonEpisodeUi) -> Unit,
) {
    if (episodes.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂无合集", color = DuoTextSecondary, fontSize = 11.sp)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
    ) {
        episodes.forEachIndexed { index, episode ->
            val previousSection = episodes.getOrNull(index - 1)?.sectionTitle.orEmpty()
            if (index == 0 || episode.sectionTitle != previousSection) {
                item(key = "season_header_${index}_${episode.sectionTitle}") {
                    Text(
                        text = episode.sectionTitle.ifBlank { "合集" },
                        color = DuoTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                }
            }
            item(key = "season_${episode.bvid}_${episode.cid}_$index") {
                var focused by remember { mutableStateOf(false) }
                val current = episode.bvid == currentBvid &&
                    (currentCid <= 0L || episode.cid == currentCid)
                // Same card shape as the 推荐 tab: cover + title + meta line,
                // with the 1/2/3 order kept as a corner badge on the cover.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (index == 0) Modifier.focusRequester(firstFocus) else Modifier
                        )
                        .onFocusChanged { focused = it.isFocused }
                        .focusProperties {
                            if (index == 0) up = tabFocus
                            if (index == episodes.lastIndex) down = FocusRequester.Cancel
                        }
                        .duoFocusRing(RoundedCornerShape(6.dp), focused = focused)
                        .duoClickable { onPlay(episode) }
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(92.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(DuoSurfaceHigh),
                    ) {
                        AsyncImage(
                            model = fixPic(episode.cover),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            text = "${index + 1}",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(4.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = episode.title,
                            color = if (current) DuoTheme.colors.pinkInk else DuoTextPrimary,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (current) {
                                Text(
                                    text = "播放中",
                                    color = DuoPink,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(DuoPink.copy(alpha = 0.14f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = if (episode.viewCount > 0) {
                                    "${formatCount(episode.viewCount)}播放"
                                } else {
                                    ""
                                },
                                color = DuoTextSecondary,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (episode.durationSeconds > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = formatTime(episode.durationSeconds * 1000L),
                            color = DuoTextSecondary,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentPicturesRow(
    pictures: List<CommentPicture>,
    onOpenImages: (List<CommentPicture>, Int, FocusRequester) -> Unit,
) {
    val focusRequesters = remember(pictures) {
        List(pictures.size) { FocusRequester() }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp),
        // The focus ring extends ~5.75dp outside each thumbnail; 12dp keeps
        // neighbouring rings (and images) from visually overlapping.
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        pictures.take(3).forEachIndexed { index, picture ->
            val ratio = if (picture.imgWidth > 0 && picture.imgHeight > 0) {
                (picture.imgWidth.toFloat() / picture.imgHeight)
                    .coerceIn(0.65f, 1.8f)
            } else {
                1f
            }
            val imageHeight = 64.dp
            val imageWidth = (imageHeight * ratio).coerceIn(42.dp, 96.dp)
            AsyncImage(
                model = fixPic(picture.imgSrc),
                contentDescription = "评论图片 ${index + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(imageWidth)
                    .height(imageHeight)
                    .focusRequester(focusRequesters[index])
                    .duoFocusRing(RoundedCornerShape(4.dp))
                    .clip(RoundedCornerShape(4.dp))
                    .background(DuoSurfaceHigh)
                    .duoClickable {
                        onOpenImages(pictures, index, focusRequesters[index])
                    },
            )
        }
    }
}

@Composable
private fun CommentImageViewerOverlay(
    pictures: List<CommentPicture>,
    initialIndex: Int,
    onClose: () -> Unit,
) {
    var index by remember(pictures) {
        mutableIntStateOf(initialIndex.coerceIn(0, pictures.lastIndex.coerceAtLeast(0)))
    }
    val gamepadStyle by GamepadStyleStore.style.collectAsState()
    val zoom = rememberImageZoomState()
    LaunchedEffect(index) { zoom.reset() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(pictures) {
        requestDuoFocusWhenReady(
            focus,
            DuoFocusController.interactionEpoch(),
            allowRailLocked = true,
        )
    }
    fun step(delta: Int) {
        if (pictures.size > 1) index = (index + delta + pictures.size) % pictures.size
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .focusRequester(focus)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    false
                } else {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            step(-1)
                            true
                        }
                        Key.DirectionRight -> {
                            step(1)
                            true
                        }
                        Key.ButtonL2 -> {
                            zoom.zoomBy(1f / 1.25f)
                            true
                        }
                        Key.ButtonR2 -> {
                            zoom.zoomBy(1.25f)
                            true
                        }
                        // The viewer is modal: keep D-pad focus from leaking
                        // onto the console controls behind it.
                        Key.DirectionUp, Key.DirectionDown, Key.DirectionCenter -> true
                        else -> false
                    }
                }
            },
    ) {
        DuoZoomableImage(
            model = fullCommentImage(pictures.getOrNull(index)?.imgSrc.orEmpty()),
            contentDescription = null,
            state = zoom,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 40.dp, end = 40.dp, top = 44.dp, bottom = 44.dp),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${index + 1} / ${pictures.size}",
                color = DuoTextSecondary,
                fontSize = 11.sp,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "关闭",
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        if (pictures.size > 1) {
            Text(
                text = "‹",
                color = Color.White,
                fontSize = 30.sp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp)
                    .clickable { step(-1) },
            )
            Text(
                text = "›",
                color = Color.White,
                fontSize = 30.sp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .clickable { step(1) },
            )
        }
        Text(
            text = "方向键切换 · R2/L2 缩放 · 左摇杆/拖动移动 · 双指缩放 · " +
                "${gamepadStyle.backLabel} 关闭",
            color = DuoTextTertiary,
            fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
        )
    }
}

private fun fullCommentImage(url: String): String =
    fixPic(url).substringBefore("@")

@Composable
private fun DanmakuInputField(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onIme: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val fieldState = rememberDuoTextFieldState(initiallyEditing = true)
    val focusManager = LocalFocusManager.current
    DuoTextFieldGate(
        state = fieldState,
        focusRequester = focusRequester,
        modifier = Modifier.fillMaxWidth(),
    ) { editing, gateFocused, fieldModifier ->
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = editing,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .then(fieldModifier)
                .then(if (editing) Modifier.duoTextFieldNavigation() else Modifier)
                .onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> {
                            focusManager.moveFocus(FocusDirection.Down)
                            true
                        }
                        Key.DirectionUp -> {
                            focusManager.moveFocus(FocusDirection.Up)
                            true
                        }
                        else -> false
                    }
                }
                .clip(RoundedCornerShape(8.dp))
                .background(DuoSurfaceHigh)
                .border(
                    width = 1.dp,
                    color = if (focused || gateFocused) DuoPink else DuoDivider,
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            textStyle = TextStyle(color = DuoTextPrimary, fontSize = 12.sp),
            cursorBrush = SolidColor(DuoPink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onIme() }),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth()) {
                    if (value.isEmpty()) {
                        Text("发一条友善的弹幕…", color = DuoTextTertiary, fontSize = 12.sp)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun CommentSendOverlay(
    title: String,
    text: String,
    sending: Boolean,
    error: String?,
    loggedIn: Boolean,
    hudStyle: Boolean = false,
    onText: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    val fieldFocus = remember { FocusRequester() }
    val fieldState = rememberDuoTextFieldState(initiallyEditing = true)
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        runCatching { fieldFocus.requestFocus() }
        delay(80L)
        DuoImeState.onShown()
        keyboard?.show()
    }
    val length = text.trim().length
    val valid = validateComment(text) == null
    OverlayCard(title = title, onDismiss = onCancel, hudStyle = hudStyle) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = "评论会公开显示在当前视频下",
                color = DuoTextTertiary,
                fontSize = 9.sp,
            )
            Spacer(Modifier.height(8.dp))
            DuoTextFieldGate(
                state = fieldState,
                focusRequester = fieldFocus,
                modifier = Modifier.fillMaxWidth().heightIn(min = 92.dp),
            ) { editing, gateFocused, fieldModifier ->
                OutlinedTextField(
                    value = text,
                    onValueChange = onText,
                    enabled = editing,
                    textStyle = TextStyle(color = DuoTextPrimary, fontSize = 12.sp),
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DuoSurfaceHigh,
                        unfocusedContainerColor = DuoSurfaceHigh,
                        disabledContainerColor = DuoSurfaceHigh,
                        focusedBorderColor = DuoPink,
                        unfocusedBorderColor = DuoDivider,
                        disabledBorderColor = if (gateFocused) DuoPink else DuoDivider,
                        cursorColor = DuoPink,
                        focusedTextColor = DuoTextPrimary,
                        unfocusedTextColor = DuoTextPrimary,
                        disabledTextColor = DuoTextPrimary,
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(fieldModifier)
                        .then(if (editing) Modifier.duoTextFieldNavigation() else Modifier),
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$length/$COMMENT_MAX_LENGTH",
                    color = if (length > COMMENT_MAX_LENGTH) DuoPink else DuoTextTertiary,
                    fontSize = 9.sp,
                )
                Spacer(Modifier.weight(1f))
                if (sending) Text("发布中…", color = DuoPink, fontSize = 9.sp)
            }
            if (!loggedIn) {
                Spacer(Modifier.height(6.dp))
                Text("请先登录后再发表评论", color = DuoPink, fontSize = 10.sp)
            }
            if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(error, color = DuoPink, fontSize = 10.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuoPillButton(
                    text = "取消",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                )
                DuoPillButton(
                    text = if (sending) "发布中…" else "发布",
                    onClick = onSend,
                    modifier = Modifier.weight(1f),
                    primary = loggedIn && valid && !sending,
                    enabled = loggedIn && valid && !sending,
                )
            }
        }
    }
}

@Composable
private fun CommentDeleteOverlay(
    userName: String,
    deleting: Boolean,
    error: String?,
    hudStyle: Boolean = false,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { cancelFocus.requestFocus() } }
    OverlayCard(title = "删除评论", onDismiss = onCancel, hudStyle = hudStyle) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = if (userName.isBlank()) {
                    "确定删除这条评论？删除后无法恢复。"
                } else {
                    "确定删除 @$userName 的这条评论？删除后无法恢复。"
                },
                color = DuoTextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(error, color = DuoPink, fontSize = 10.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuoPillButton(
                    text = "取消",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).focusRequester(cancelFocus),
                )
                DuoPillButton(
                    text = if (deleting) "删除中…" else "删除",
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    primary = !deleting,
                    enabled = !deleting,
                )
            }
        }
    }
}

@Composable
private fun DanmakuSendOverlay(
    text: String,
    sending: Boolean,
    error: String?,
    positionMs: Long,
    loggedIn: Boolean,
    mode: Int,
    color: Long,
    hudStyle: Boolean = false,
    onMode: (Int) -> Unit,
    onColor: (Long) -> Unit,
    onText: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    val fieldFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        runCatching { fieldFocus.requestFocus() }
        delay(80L)
        DuoImeState.onShown()
        keyboard?.show()
    }
    val length = danmakuLength(text.trim())
    OverlayCard(title = "发送弹幕", onDismiss = onCancel, hudStyle = hudStyle) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = "发送在 ${formatTime(positionMs)} · ${danmakuModeLabel(mode)}弹幕",
                color = DuoTextTertiary,
                fontSize = 9.sp,
            )
            Spacer(Modifier.height(8.dp))
            DanmakuInputField(
                value = text,
                onValueChange = onText,
                focusRequester = fieldFocus,
                onIme = { keyboard?.show() },
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$length/$DANMAKU_MAX_LENGTH",
                    color = if (length > DANMAKU_MAX_LENGTH) DuoPink else DuoTextTertiary,
                    fontSize = 9.sp,
                )
                Spacer(Modifier.weight(1f))
                if (sending) {
                    Text("发送中…", color = DuoPink, fontSize = 9.sp)
                }
            }
            if (!loggedIn) {
                Spacer(Modifier.height(6.dp))
                Text("请先登录后再发送弹幕", color = DuoPink, fontSize = 10.sp)
            }
            if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(error, color = DuoPink, fontSize = 10.sp)
            }
            Spacer(Modifier.height(6.dp))
            DanmakuPositionRow(mode = mode, onMode = onMode)
            DanmakuColorRow(color = color, onColor = onColor)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuoPillButton(
                    text = "取消",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                )
                DuoPillButton(
                    text = if (sending) "发送中…" else "发送",
                    onClick = onSend,
                    modifier = Modifier.weight(1f),
                    primary = loggedIn && !sending && length in 1..DANMAKU_MAX_LENGTH,
                    enabled = loggedIn && !sending && length in 1..DANMAKU_MAX_LENGTH,
                )
            }
        }
    }
}

@Composable
private fun OverlayCard(
    title: String,
    onDismiss: () -> Unit,
    closeFocus: FocusRequester? = null,
    hudStyle: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = cn.xfangfang.biliduo.ui.duo.rememberDuoReduceMotion()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = if (reduceMotion) 0 else cn.xfangfang.biliduo.ui.duo.DuoMotion.DIALOG_MS,
            easing = androidx.compose.animation.core.FastOutSlowInEasing,
        ),
        label = "overlayEnter",
    )
    CompositionLocalProvider(LocalHudOverlay provides hudStyle) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (if (hudStyle) 0.42f else 0.72f) * progress))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(380.dp)
                .heightIn(max = 440.dp)
                .graphicsLayer {
                    alpha = progress
                    scaleX = 0.96f + 0.04f * progress
                    scaleY = 0.96f + 0.04f * progress
                }
                .clip(RoundedCornerShape(10.dp))
                .background(DuoSurface)
                .clickable { /* consume */ }
                .focusGroup()
                .then(modifier)
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = DuoTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "关闭",
                    color = DuoTextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .then(
                            if (closeFocus != null) Modifier.focusRequester(closeFocus) else Modifier
                        )
                        .duoFocusRing(RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .duoClickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
    }
}

@Composable
private fun DownloadQualityChip(
    label: String,
    selected: Boolean,
    focusRequester: FocusRequester?,
    vip: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(32.dp)
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
            )
            .duoFocusRing(RoundedCornerShape(7.dp))
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) DuoPink.copy(alpha = 0.14f) else DuoSurfaceHigh)
            .border(
                width = 1.dp,
                color = if (selected) DuoPink.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(7.dp),
            )
            .duoClickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = if (selected) DuoPink else DuoTextPrimary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (vip) {
            Spacer(Modifier.width(4.dp))
            DuoVipBadge(compact = true)
        }
        if (selected) {
            Text("✓", color = DuoPink, fontSize = 11.sp)
        }
    }
}

@Composable
private fun OverlayRow(
    label: String,
    selected: Boolean,
    vip: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocus: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pressSource = remember { MutableInteractionSource() }
    val rowBg by animateColorAsState(
        targetValue = if (selected) DuoPink.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "overlayRowBg",
    )
    val rowText by animateColorAsState(
        targetValue = if (selected) DuoPink else DuoTextPrimary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "overlayRowText",
    )
    Row(
        modifier = Modifier
            .then(modifier)
            .fillMaxWidth()
            .duoFocusRing(RoundedCornerShape(6.dp))
            .duoPressEffect(pressSource)
            .clip(RoundedCornerShape(6.dp))
            .background(rowBg)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { if (it.isFocused) onFocus?.invoke() }
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = rowText,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        if (vip) {
            DuoVipBadge()
            Spacer(Modifier.width(6.dp))
        }
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = DuoPink, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun TransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pressSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(40.dp)
            .duoFocusRing(CircleShape)
            .duoPressEffect(pressSource, enabled)
            .clip(CircleShape)
            .background(DuoSurfaceHigh)
            .duoClickable(enabled = enabled, interactionSource = pressSource, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) DuoTextPrimary else DuoTheme.colors.tertiary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun SettingsSectionTab(
    text: String,
    selected: Boolean,
    focusRequester: FocusRequester,
    downFocus: FocusRequester,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onKeyEvent: (androidx.compose.ui.input.key.KeyEvent) -> Boolean,
) {
    val pressSource = remember { MutableInteractionSource() }
    val tabText by animateColorAsState(
        targetValue = if (selected) DuoPink else DuoTextSecondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "settingsTabText",
    )
    val tabLine by animateColorAsState(
        targetValue = if (selected) DuoPink else Color.Transparent,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "settingsTabLine",
    )
    val tabLineScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1f else 0.35f,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "settingsTabLineScale",
    )
    Column(
        modifier = modifier
            .focusRequester(focusRequester)
            .focusProperties { down = downFocus }
            .onPreviewKeyEvent(onKeyEvent)
            .duoFocusRing(RoundedCornerShape(4.dp))
            .duoPressEffect(pressSource)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            color = tabText,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
        Spacer(Modifier.height(5.dp))
    }
}

@Composable
private fun ConsoleChip(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    val pressSource = remember { MutableInteractionSource() }
    val chipBg by animateColorAsState(
        targetValue = if (active) DuoPink.copy(alpha = 0.14f) else DuoSurfaceHigh,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "consoleChipBg",
    )
    val chipBorder by animateColorAsState(
        targetValue = if (active) DuoPink else Color.Transparent,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "consoleChipBorder",
    )
    val chipText by animateColorAsState(
        targetValue = if (active) DuoPink else DuoTextSecondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "consoleChipText",
    )
    Box(
        modifier = modifier
            .height(26.dp)
            .duoFocusRing(shape)
            .duoPressEffect(pressSource)
            .clip(shape)
            .background(chipBg)
            .border(1.dp, chipBorder, shape)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = chipText,
            fontSize = 9.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun ConsoleIconChip(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    val pressSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(26.dp)
            .duoFocusRing(shape)
            .duoPressEffect(pressSource)
            .clip(shape)
            .background(DuoSurfaceHigh)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = DuoTextSecondary,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun DanmakuFilterTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    focusRequester: FocusRequester,
    onDone: () -> Unit,
) {
    val fieldState = rememberDuoTextFieldState(initiallyEditing = true)
    DuoTextFieldGate(
        state = fieldState,
        focusRequester = focusRequester,
        modifier = Modifier.fillMaxWidth(),
    ) { editing, gateFocused, fieldModifier ->
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = editing,
            label = { Text(label, fontSize = 11.sp) },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = DuoTextPrimary,
                fontSize = 12.sp,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = DuoTextPrimary,
                unfocusedTextColor = DuoTextPrimary,
                disabledTextColor = DuoTextPrimary,
                focusedContainerColor = DuoSurfaceHigh,
                unfocusedContainerColor = DuoSurfaceHigh,
                disabledContainerColor = DuoSurfaceHigh,
                focusedBorderColor = DuoPink,
                unfocusedBorderColor = DuoDivider,
                disabledBorderColor = if (gateFocused) DuoPink else DuoDivider,
                focusedLabelColor = DuoPink,
                unfocusedLabelColor = DuoTextSecondary,
                disabledLabelColor = if (gateFocused) DuoPink else DuoTextSecondary,
                cursorColor = DuoPink,
            ),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(fieldModifier)
                .then(if (editing) Modifier.duoTextFieldNavigation() else Modifier),
        )
    }
}

@Composable
private fun DanmakuAuthorRow(
    author: DanmakuAuthorUi,
    focusRequester: FocusRequester?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .duoFocusRing(RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .duoClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = if (author.blocked) "已屏蔽 · 用户 …${author.shortId}" else "用户 …${author.shortId}",
                color = if (author.blocked) DuoPink else DuoTextPrimary,
                fontSize = 12.sp,
            )
            Text(
                text = when {
                    author.sample.isNotBlank() -> "「${author.sample}」"
                    author.count == 0 -> "不在当前弹幕中"
                    else -> "共 ${author.count} 条弹幕"
                },
                color = DuoTextTertiary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        Text(
            text = if (author.blocked) "恢复" else "屏蔽",
            color = if (author.blocked) DuoPink else DuoTextSecondary,
            fontSize = 11.sp,
        )
    }
}

@Composable
internal fun DanmakuSettingRow(
    label: String,
    value: String,
    vip: Boolean = false,
    choices: List<DuoChoiceOption>? = null,
    onChoice: ((Int) -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val localRowFocus = remember { FocusRequester() }
    val rowFocus = focusRequester ?: localRowFocus
    val choiceController = LocalDuoChoiceController.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .duoFocusRing(RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier.focusRequester(localRowFocus)
                }
            )
            .duoClickable {
                if (choices != null && onChoice != null && choiceController != null) {
                    choiceController.show(
                        DuoChoiceRequest(
                            title = label,
                            options = choices,
                            returnFocus = rowFocus,
                            onSelect = onChoice,
                        )
                    )
                } else {
                    onClick?.invoke()
                }
            }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = DuoTextPrimary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        if (vip) {
            DuoVipBadge()
            Spacer(Modifier.width(6.dp))
        }
        Text(text = value, color = DuoPink, fontSize = 12.sp)
    }
}

private val danmakuOpacityOptions = listOf(0.3f, 0.5f, 0.7f, 0.9f, 1f)
private val danmakuSpeedOptions = listOf(0.7f, 1f, 1.4f, 1.8f)
private val danmakuTextSizeOptions = listOf(13f, 16f, 20f, 24f)
private val danmakuAreaOptions = listOf(0.3f, 0.55f, 0.8f, 1f)
private val danmakuMaxOnScreenOptions = listOf(0, 30, 60, 100)
private val subtitleTextSizeOptions = listOf(18f, 22f, 26f, 30f)
private val subtitleBackgroundOptions = listOf(0f, 0.35f, 0.55f, 0.8f)
private val subtitleBottomPaddingOptions = listOf(32, 58, 90)
private val sleepTimerOptions = listOf(0, 15, 30, 45, 60, 90)

private fun sleepTimerLabel(remainingMs: Long): String = when {
    remainingMs <= 0L -> "关闭"
    else -> {
        val remaining = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        "剩余 $remaining 分钟"
    }
}

private fun danmakuShieldLevelLabel(level: Int): String =
    if (level <= 0) "不过滤" else "等级 $level"

private data class DanmakuAuthorUi(
    val uidHash: String,
    val sample: String,
    val count: Int,
    val blocked: Boolean,
) {
    /** The hash is already one-way; show its tail so authors stay distinguishable. */
    val shortId: String get() = uidHash.takeLast(4)
}

/**
 * Builds the author list for the user-block page. Authors with current danmaku
 * come first; hashes blocked in earlier videos stay listed so they can be restored.
 */
private fun buildDanmakuAuthorList(
    items: List<DanmakuItem>,
    blockedHashes: Set<String>,
    limit: Int = 60,
): List<DanmakuAuthorUi> {
    val grouped = LinkedHashMap<String, MutableList<DanmakuItem>>()
    for (item in items) {
        if (item.uidHash.isBlank()) continue
        grouped.getOrPut(item.uidHash) { mutableListOf() }.add(item)
    }
    val active = grouped.entries
        .map { (hash, list) ->
            DanmakuAuthorUi(hash, list.first().text.take(24), list.size, hash in blockedHashes)
        }
        .sortedByDescending { it.count }
        .take(limit)
    val missing = blockedHashes
        .filter { it !in grouped }
        .map { DanmakuAuthorUi(it, "", 0, true) }
        .sortedBy { it.shortId }
    return active + missing
}

private fun danmakuFilterSummary(
    shieldLevel: Int,
    showScroll: Boolean,
    showTop: Boolean,
    showBottom: Boolean,
    hasRegex: Boolean,
): String {
    val parts = buildList {
        if (shieldLevel > 0) add("等级 $shieldLevel")
        if (!showScroll || !showTop || !showBottom) add("类型")
        if (hasRegex) add("正则")
    }
    return if (parts.isEmpty()) "未设置" else parts.joinToString(" · ")
}

@Composable
private fun OverlayActionButton(
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .duoFocusRing(RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(if (primary) DuoPink else DuoSurfaceHigh)
            .duoClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (primary) DuoTheme.colors.onPink else DuoTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun danmakuMaxOnScreenLabel(value: Int): String =
    if (value <= 0) "不限" else value.toString()

private fun danmakuSpeedLabel(value: Float): String = when {
    value <= 0.8f -> "0.7×"
    value <= 1.2f -> "1.0×"
    value <= 1.6f -> "1.4×"
    else -> "1.8×"
}

private fun danmakuSizeLabel(value: Float): String = when {
    value <= 14f -> "小"
    value <= 18f -> "标准"
    value <= 22f -> "大"
    else -> "特大"
}

private fun danmakuAreaLabel(value: Float): String = when {
    value <= 0.4f -> "1/4"
    value <= 0.65f -> "1/2"
    value <= 0.9f -> "3/4"
    else -> "全屏"
}

private fun subtitleSizeLabel(value: Float): String = when {
    value <= 19f -> "小"
    value <= 23f -> "标准"
    value <= 27f -> "大"
    else -> "特大"
}

private fun subtitleBackgroundLabel(value: Float): String = when {
    value <= 0.01f -> "无"
    value <= 0.4f -> "淡"
    value <= 0.6f -> "标准"
    else -> "深"
}

private fun subtitlePositionLabel(value: Int): String = when {
    value <= 40 -> "靠下"
    value <= 70 -> "标准"
    else -> "靠上"
}

@Composable
private fun ConsoleTab(
    text: String,
    count: Long? = null,
    selected: Boolean,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val pressSource = remember { MutableInteractionSource() }
    val tabText by animateColorAsState(
        targetValue = if (selected) DuoTextPrimary else DuoTextSecondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "consoleTabText",
    )
    val tabLine by animateColorAsState(
        targetValue = if (selected) DuoPink else Color.Transparent,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "consoleTabLine",
    )
    val tabLineScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1f else 0.35f,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "consoleTabLineScale",
    )
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(IntrinsicSize.Max)
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier
                }
            )
            .duoFocusRing(RoundedCornerShape(4.dp))
            .duoPressEffect(pressSource)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = text,
                color = tabText,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
            if (count != null && count > 0) {
                Text(
                    text = formatCount(count),
                    color = DuoTextTertiary,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(start = 3.dp, bottom = 1.dp),
                )
            }
        }
        Spacer(Modifier.height(7.5.dp))
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val pressSource = remember { MutableInteractionSource() }
    val pillBg by animateColorAsState(
        targetValue = if (active) DuoPink.copy(alpha = 0.16f) else DuoSurfaceHigh,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "actionPillBg",
    )
    val pillColor by animateColorAsState(
        targetValue = if (active) DuoPink else DuoTextSecondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "actionPillColor",
    )
    Row(
        modifier = modifier
            .height(28.dp)
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
            )
            .duoFocusRing(RoundedCornerShape(50))
            .duoPressEffect(pressSource)
            .clip(RoundedCornerShape(50))
            .background(pillBg)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = pillColor,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(text, color = pillColor, fontSize = 10.sp)
    }
}

@Composable
private fun StatText(text: String) {
    Text(text = text, color = DuoTextSecondary, fontSize = 9.sp)
}

private fun nextDanmakuMode(mode: Int): Int = when (mode) {
    1 -> 5
    5 -> 4
    else -> 1
}

private fun danmakuModeLabel(mode: Int): String = when (mode) {
    5 -> "顶部"
    4 -> "底部"
    else -> "滚动"
}

private val danmakuSendColors = listOf(
    0xFFFFFFL, 0xFB7299L, 0xFFD700L, 0x66CCFFL, 0x7BDD7BL, 0xB18CFFL,
)

@Composable
private fun DanmakuColorRow(color: Long, onColor: (Long) -> Unit) {
    DanmakuOptionRow(label = "颜色") {
        danmakuSendColors.forEach { value ->
            val selected = value == color
            val checkColor = if (value == 0xFFFFFFL || value == 0xFFD700L ||
                value == 0x66CCFFL || value == 0x7BDD7BL
            ) {
                Color.Black
            } else {
                Color.White
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .duoFocusRing(CircleShape)
                    .clip(CircleShape)
                    // The send API stores RGB; add the opaque alpha for
                    // Compose or every swatch renders transparent.
                    .background(Color((0xFF000000L or value).toInt()))
                    .duoClickable { onColor(value) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Text(
                        text = "✓",
                        color = checkColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private val danmakuPositionOptions = listOf(1 to "滚动", 5 to "顶部", 4 to "底部")

@Composable
private fun DanmakuPositionRow(mode: Int, onMode: (Int) -> Unit) {
    DanmakuOptionRow(label = "位置") {
        danmakuPositionOptions.forEach { (value, label) ->
            val selected = mode == value
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .duoFocusRing(RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) DuoPink.copy(alpha = 0.16f) else DuoSurfaceHigh
                    )
                    .border(
                        width = 1.dp,
                        color = if (selected) DuoPink else Color.Transparent,
                        shape = RoundedCornerShape(50),
                    )
                    .duoClickable { onMode(value) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) DuoPink else DuoTextSecondary,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

/** Shared label/option layout so 位置 and 颜色 line up on the same grid. */
@Composable
private fun DanmakuOptionRow(
    label: String,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = DuoTextPrimary,
            fontSize = 12.sp,
            modifier = Modifier.width(44.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val hours = total / 3600L
    val minutes = (total % 3600L) / 60L
    val seconds = total % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

private fun formatCount(value: Long): String = when {
    value >= 100_000_000L -> "%.1f亿".format(value / 100_000_000.0)
    value >= 10_000L -> "%.1f万".format(value / 10_000.0)
    else -> value.toString()
}

private fun formatSpeed(speed: Float): String {
    val text = "%.2f".format(speed).trimEnd('0').trimEnd('.')
    return if ('.' in text) "${text}×" else "$text.0×"
}

private fun shortQualityLabel(label: String): String {
    val short = label
        .replace("高清", "")
        .replace("超清", "")
        .replace("流畅", "")
        .replace(" ", "")
        .trim()
    return short.ifBlank { label }
}

private fun formatRelativeTime(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    val diff = (System.currentTimeMillis() / 1000L - epochSeconds).coerceAtLeast(0L)
    return when {
        diff < 60L -> "刚刚"
        diff < 3600L -> "${diff / 60L}分钟前"
        diff < 86_400L -> "${diff / 3600L}小时前"
        diff < 2_592_000L -> "${diff / 86_400L}天前"
        else -> formatDate(epochSeconds)
    }
}

private fun formatDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        .format(java.util.Date(epochSeconds * 1000L))
}

/** Current window brightness, falling back to the system slider value. */
