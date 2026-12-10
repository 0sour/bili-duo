package cn.xfangfang.biliduo.ui.player

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import cn.xfangfang.biliduo.data.model.DanmakuItem
import master.flame.danmaku.controller.DrawHandler
import master.flame.danmaku.controller.IDanmakuView
import master.flame.danmaku.danmaku.model.AbsDanmakuSync
import master.flame.danmaku.danmaku.model.BaseDanmaku
import master.flame.danmaku.danmaku.model.DanmakuTimer
import master.flame.danmaku.danmaku.model.Duration
import master.flame.danmaku.danmaku.model.IDanmakus
import master.flame.danmaku.danmaku.model.IDisplayer
import master.flame.danmaku.danmaku.model.android.AndroidDisplayer
import master.flame.danmaku.danmaku.model.android.DanmakuContext
import master.flame.danmaku.danmaku.model.android.DanmakuFactory
import master.flame.danmaku.danmaku.model.android.Danmakus
import master.flame.danmaku.danmaku.parser.BaseDanmakuParser
import master.flame.danmaku.ui.widget.DanmakuView as DfmView
import kotlin.math.abs

/**
 * DFM media-clock multiplier. A paused player reports 0 so a queued START or
 * a stale rendering loop cannot advance danmaku while video is frozen.
 */
internal fun danmakuClockSpeed(isPlaying: Boolean, playbackSpeed: Float): Float {
    if (!isPlaying) return 0f
    return playbackSpeed.coerceIn(0.1f, 8f)
}

/**
 * Timeline differences below this are invisible for danmaku (sub-second) and
 * seeking for them would only re-lay out the running danmaku.
 */
private const val DANMAKU_ALIGN_TOLERANCE_MS = 600L

/** Resume is only worth a seek when the frozen dfm timer is this far off. */
private const val DANMAKU_RESUME_TOLERANCE_MS = 400L

/**
 * Whether DFM's timeline is visibly away from the player position. Used when
 * the view becomes visible again: the player may have kept running while the
 * window was hidden, and resuming DFM from its frozen pause position would
 * replay the batch that was on screen when it was hidden.
 */
internal fun shouldRealignDanmaku(
    playerPositionMs: Long,
    dfmTimeMs: Long,
): Boolean = abs(playerPositionMs - dfmTimeMs) > DANMAKU_ALIGN_TOLERANCE_MS

/**
 * Video danmaku powered by DanmakuFlameMaster.
 *
 * The app still owns XML parsing, filtering and preferences; DFM only allocates
 * lanes and draws. Critical rules:
 *  - `setCallback` must happen before `prepare`; `start` must wait for the
 *    `prepared()` callback. Calling start() earlier wipes DFM's PREPARE retry.
 *  - `seekTo` removes DFM's update/resume messages; always follow it with
 *    `resume()` or `pause()`.
 *  - Every BaseDanmaku needs a non-null timer, flags, and a unique index.
 *  - ExoPlayer may only be read on the main thread; DFM's sync runs on its own
 *    handler thread, so a main-thread sampler publishes a volatile snapshot.
 *
 * A new instance is expected for every video/engine/list change; TopScreen
 * keys by cid, engine, list identity and layout-affecting settings.
 */
class DfmDanmakuView(context: Context) : FrameLayout(context) {

    /** Danmaku are display-only here: never steal gestures from the chrome. */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean = false


    private val mainHandler = Handler(Looper.getMainLooper())

    private var dfm: DfmView? = null
    private var config: DanmakuContext? = null
    private var areaDisplayer: AreaAndroidDisplayer? = null
    private var prepared = false
    private var preparing = false
    private var attached = false
    private var viewHeight = 0
    private var generation = 0

    private var pending: Binding? = null

    private var observedPlayer: Player? = null
    private var playerListener: Player.Listener? = null
    private var sampler: Runnable? = null
    private var sync: PlayerSync? = null

    private var appliedPlayer: Player? = null
    private var appliedSource: List<DanmakuItem>? = null
    private var appliedRenderKey: RenderKey? = null

    /** Player position when the DFM clock was paused; -1 when playing. */
    private var pausedPlayerPositionMs = -1L

    /** True when the layer was paused because its window became invisible. */
    private var pausedByVisibility = false

    /**
     * Set when the player timeline jumped while DFM was frozen. ExoPlayer can
     * report `isPlaying=false` before `onPositionDiscontinuity` during a seek
     * (the seek itself rebuffers). Recording the pause position at that moment
     * would capture the *new* position, so the next resume saw a zero delta and
     * skipped the realign, leaving danmaku on the old timeline. This flag makes
     * the next start seek unconditionally.
     */
    private var timelineDirty = false

    init {
        setBackgroundColor(Color.TRANSPARENT)
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun bind(
        player: Player?,
        items: List<DanmakuItem>,
        opacity: Float = 0.9f,
        speed: Float = 1f,
        textSizeSp: Float = 16f,
        area: Float = 1f,
        stroke: Boolean = true,
        blockedWords: Set<String> = emptySet(),
        blockedRegex: String = "",
        shieldLevel: Int = 0,
        showScroll: Boolean = true,
        showTop: Boolean = true,
        showBottom: Boolean = true,
        blockedUidHashes: Set<String> = emptySet(),
        maxOnScreen: Int = 0,
        allowOverlap: Boolean = false,
    ) {
        val nextOpacity = opacity.coerceIn(0.2f, 1f)
        val nextSpeed = speed.coerceIn(0.5f, 2f)
        val nextSize = textSizeSp.coerceIn(12f, 24f)
        val nextArea = area.coerceIn(0.25f, 1f)
        val nextMax = maxOnScreen.coerceIn(0, 200)
        val renderKey = RenderKey(
            textSizeSp = nextSize,
            area = nextArea,
            stroke = stroke,
            blockedWords = blockedWords.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            blockedRegex = blockedRegex.trim(),
            shieldLevel = shieldLevel.coerceIn(0, 10),
            showScroll = showScroll,
            showTop = showTop,
            showBottom = showBottom,
            blockedUidHashes = blockedUidHashes.filter { it.isNotBlank() }.toSet(),
        )

        val needsRebuild = !prepared ||
            player !== appliedPlayer ||
            items !== appliedSource ||
            renderKey != appliedRenderKey
        appliedPlayer = player
        appliedSource = items
        appliedRenderKey = renderKey

        val binding = Binding(
            player = player,
            items = items,
            opacity = nextOpacity,
            speed = nextSpeed,
            textSizeSp = nextSize,
            area = nextArea,
            stroke = stroke,
            maxOnScreen = nextMax,
            allowOverlap = allowOverlap,
            renderKey = renderKey,
        )
        pending = binding
        areaDisplayer?.area = nextArea

        if (!needsRebuild) {
            applyLiveSettings(binding)
            return
        }

        if (!attached) return
        if (!prepared) {
            if (!preparing) prepare(binding)
            return
        }
        // List/layout changes are handled by recreating this view in TopScreen
        // (DFM's prepare is one-shot). Only live appearance changes remain here.
        applyLiveSettings(binding)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        ensureDfm()
        pending?.let { if (!prepared && !preparing) prepare(it) }
    }

    override fun onDetachedFromWindow() {
        attached = false
        generation++
        stopPlayerSync()
        detachPlayer()
        dfm?.release()
        dfm?.let { removeView(it) }
        dfm = null
        config = null
        areaDisplayer = null
        prepared = false
        preparing = false
        pausedPlayerPositionMs = -1L
        pausedByVisibility = false
        timelineDirty = false
        // Keep `pending` and the applied identities: a Compose AndroidView can
        // be detached and re-attached without running update() again (window
        // visibility changes, host swaps). onAttachedFromWindow must be able to
        // rebuild DFM from the last binding; clearing it made danmaku disappear
        // until the user toggled the layer off/on.
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (h > 0) viewHeight = h
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (!prepared) return
        val player = observedPlayer
        val view = dfm
        if (player != null) updateSyncSnapshot(player)
        if (visibility == View.VISIBLE) {
            if (player?.isPlaying == true && view != null) {
                // Only realign when this layer itself was paused by the window
                // going away. The player may have kept running meanwhile, and
                // resuming from DFM's frozen pause position would replay the
                // batch that was on screen when it was hidden. Do not seek on
                // every VISIBLE callback: if playback was never paused, DFM's
                // clock is already authoritative.
                if (pausedByVisibility &&
                    shouldRealignDanmaku(
                        player.currentPosition.coerceAtLeast(0L),
                        view.getTimerCurrentTime(),
                    )
                ) {
                    seekDfm(view, player.currentPosition.coerceAtLeast(0L))
                }
                pausedByVisibility = false
                view.resume()
            } else if (player != null) {
                pausedByVisibility = false
                view?.pause()
            }
        } else {
            if (player?.isPlaying == true) pausedByVisibility = true
            view?.pause()
        }
    }

    private fun ensureDfm(): DfmView {
        dfm?.let { return it }
        val view = DfmView(context)
        view.isClickable = false
        view.isFocusable = false
        view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        view.setDrawingThreadType(IDanmakuView.THREAD_TYPE_HIGH_PRIORITY)
        // Do not bake glyph bitmaps. DFM renders a cached bitmap with the
        // alpha value captured when the cache was built; changing opacity
        // later leaves old items at the previous alpha while new items use the
        // current one, which looks like 70%/100% flicker. Drawing text every
        // frame keeps the live paint alpha authoritative.
        view.enableDanmakuDrawingCache(false)
        addView(
            view,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )
        dfm = view
        return view
    }

    private fun prepare(binding: Binding) {
        if (prepared || preparing) return
        val player = binding.player ?: return
        val view = ensureDfm()
        preparePlayer(player)

        val playerSync = PlayerSync().also {
            it.update(
                player.currentPosition.coerceAtLeast(0L),
                player.isPlaying,
                player.playbackParameters.speed,
            )
        }
        sync = playerSync

        val areaView = AreaAndroidDisplayer(binding.area)
        val context = DanmakuContext.create()
        // DFM recomputes the shared scroll duration from the current viewport
        // on every size change (notifyDispSizeChanged -> createDanmaku).
        // During the first seconds the viewport can change while the window /
        // insets settle; a shrinking REAL_DANMAKU_DURATION then culls already
        // running danmaku mid-screen. Pin the factory's viewport to the size
        // used by this instance so the scroll duration stays stable; the
        // per-frame position math still uses the live displayer width.
        context.mDanmakuFactory = PinnedViewportFactory(
            view.width.coerceAtLeast(1),
            view.height.coerceAtLeast(1),
        )
        context.mDisplayer = areaView
        context.setDuplicateMergingEnabled(false)
        context.setDanmakuTransparency(binding.opacity)
        context.setMaximumVisibleSizeInScreen(binding.maxOnScreen)
        context.setDanmakuMargin((resources.displayMetrics.density * 6f).toInt())
        context.setDanmakuSync(playerSync)
        // Pre-calibrate to ~8 s at 1x; DFM computes its real base duration from
        // the viewport when the parser creates the first item.
        context.setScrollSpeedFactor(0.88f / binding.speed)
        applyOverlapPolicy(context, binding.allowOverlap)
        applyTextStyle(context, binding.textSizeSp, binding.stroke)
        areaDisplayer = areaView
        config = context

        preparing = true
        val prepareGeneration = generation
        view.setCallback(object : DrawHandler.Callback {
            override fun prepared() {
                mainHandler.post {
                    if (!attached || generation != prepareGeneration) return@post
                    onPrepared(binding)
                }
            }

            override fun updateTimer(timer: DanmakuTimer) = Unit

            override fun danmakuShown(danmaku: BaseDanmaku) = Unit

            override fun drawingFinished() = Unit
        })
        // Do not call start() here. DFM re-posts PREPARE until onLayout has run;
        // start() removes those messages and leaves the view permanently empty.
        view.prepare(ListParser(binding, ::currentViewHeight), context)
        startPlayerSync(player, playerSync)
    }

    private fun onPrepared(binding: Binding) {
        val view = dfm ?: return
        val player = observedPlayer ?: return
        prepared = true
        preparing = false

        // The viewport is now known; calibrate the scroll duration.
        applySpeed(binding.speed)
        applyTextStyle(config, binding.textSizeSp, binding.stroke)
        view.show()
        // The player may have started/seeked while DFM was preparing; publish
        // its current state before rendering the first frame.
        updateSyncSnapshot(player)
        val position = player.currentPosition.coerceAtLeast(0L)
        pausedPlayerPositionMs = -1L
        pausedByVisibility = false
        timelineDirty = false
        view.start(position)
        if (!player.isPlaying) pauseIfPaused(player, view)
        applyLiveSettings(binding)
    }

    /**
     * A freshly prepared view is paused again after [DfmView.start]. DFM's
     * start/seek/resume messages are asynchronous; a pause queued immediately
     * after can still be preceded by a late START when the view is toggled
     * while the player is paused, which made danmaku scroll without video.
     * Repeat the pause shortly after so the last state wins.
     */
    private fun pauseIfPaused(player: Player, view: DfmView) {
        if (player.isPlaying) return
        view.pause()
        mainHandler.postDelayed({
            if (attached && prepared && !player.isPlaying) view.pause()
        }, 120L)
    }

    private fun applyLiveSettings(binding: Binding) {
        if (!prepared) return
        val context = config ?: return
        val view = dfm ?: return
        context.setDanmakuTransparency(binding.opacity)
        context.setMaximumVisibleSizeInScreen(binding.maxOnScreen)
        applyOverlapPolicy(context, binding.allowOverlap)
        applyTextStyle(context, binding.textSizeSp, binding.stroke)
        applySpeed(binding.speed)
        view.forceRender()
    }

    private fun applySpeed(speed: Float) {
        val context = config ?: return
        context.setScrollSpeedFactor(
            danmakuScrollSpeedFactor(speed, context.mDanmakuFactory.REAL_DANMAKU_DURATION),
        )
    }

    private fun applyOverlapPolicy(context: DanmakuContext, allowOverlap: Boolean) {
        val prevent = !allowOverlap
        context.preventOverlapping(
            mapOf(
                BaseDanmaku.TYPE_SCROLL_RL to prevent,
                BaseDanmaku.TYPE_SCROLL_LR to prevent,
                BaseDanmaku.TYPE_FIX_TOP to prevent,
                BaseDanmaku.TYPE_FIX_BOTTOM to prevent,
            ),
        )
    }

    private fun applyTextStyle(
        context: DanmakuContext?,
        textSizeSp: Float,
        stroke: Boolean,
    ) {
        context ?: return
        // currentViewHeight() can be 1 during the first prepare() layout; use a
        // floor so the stroke never becomes sub-pixel/invisible. onPrepared()
        // recalculates it once the real viewport is known.
        val base = danmakuBaseTextPx(currentViewHeight(), textSizeSp).coerceAtLeast(18f)
        context.setDanmakuBold(true)
        // Do not call setMarginTop(): it collapses the custom area displayer
        // to a single row. The displayer already uses the full view height.
        if (stroke) {
            context.setDanmakuStyle(
                IDisplayer.DANMAKU_STYLE_STROKEN,
                (base * 0.08f).coerceAtLeast(1.5f),
            )
        } else {
            context.setDanmakuStyle(IDisplayer.DANMAKU_STYLE_NONE)
        }
    }

    private fun preparePlayer(player: Player) {
        if (observedPlayer === player && playerListener != null) return
        detachPlayer()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                // Publish the new playing state BEFORE telling DFM to resume.
                // DrawHandler.draw() runs on its own thread; keep the explicit
                // pause/resume below authoritative.
                updateSyncSnapshot(player)
                if (!prepared) return
                val view = dfm ?: return
                if (isPlaying) {
                    val position = player.currentPosition.coerceAtLeast(0L)
                    // Only realign when the position changed while DFM's clock
                    // was frozen (paused progress-bar seek, L2/R2 scrub), or
                    // when the frozen timer itself is visibly away from the
                    // player (a missed seek event). An ordinary pause/resume
                    // keeps both close; seeking then re-lays out the running
                    // window and looks like a jump.
                    val pausedAt = pausedPlayerPositionMs
                    val dfmTime = view.getTimerCurrentTime()
                    if (timelineDirty ||
                        (pausedAt >= 0L && abs(position - pausedAt) > 250L) ||
                        abs(position - dfmTime) > DANMAKU_RESUME_TOLERANCE_MS
                    ) {
                        seekDfm(view, position)
                    }
                    timelineDirty = false
                    pausedPlayerPositionMs = -1L
                    view.resume()
                } else {
                    pausedPlayerPositionMs = player.currentPosition.coerceAtLeast(0L)
                    view.pause()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                // Same ordering as above: snapshot first, then seek/resume.
                sync?.update(
                    newPosition.positionMs.coerceAtLeast(0L),
                    player.isPlaying,
                    player.playbackParameters.speed,
                )
                if (!prepared) return
                val view = dfm ?: return
                if (!player.isPlaying) {
                    // L2/R2 scrub, a paused progress-bar seek or the buffering
                    // phase of a single-screen swipe: do not restart DFM for
                    // every intermediate position, but remember that the
                    // timeline jumped. The next play MUST realign even when
                    // isPlaying=false was reported after the seek (which makes
                    // the paused-position delta look like zero).
                    timelineDirty = true
                    view.pause()
                    return
                }
                seekDfm(view, newPosition.positionMs)
                timelineDirty = false
                pausedPlayerPositionMs = -1L
                view.resume()
            }

            override fun onPlaybackParametersChanged(
                playbackParameters: PlaybackParameters,
            ) {
                updateSyncSnapshot(player)
            }
        }
        observedPlayer = player
        playerListener = listener
        player.addListener(listener)
    }

    /** Publish the player clock immediately; DFM reads it from another thread. */
    private fun updateSyncSnapshot(player: Player) {
        sync?.update(
            player.currentPosition.coerceAtLeast(0L),
            player.isPlaying,
            player.playbackParameters.speed,
        )
    }

    /**
     * Explicitly restart DFM's timeline at [position]. This clears the running
     * window, so callers only do it for real jumps or a frozen-clock mismatch.
     */
    private fun seekDfm(view: DfmView, position: Long) {
        view.seekTo(position.coerceAtLeast(0L))
    }

    private fun detachPlayer() {
        val player = observedPlayer
        val listener = playerListener
        if (player != null && listener != null) player.removeListener(listener)
        observedPlayer = null
        playerListener = null
    }

    private fun startPlayerSync(player: Player, playerSync: PlayerSync) {
        stopSampler()
        sync = playerSync
        val runnable = object : Runnable {
            override fun run() {
                playerSync.update(
                    player.currentPosition.coerceAtLeast(0L),
                    player.isPlaying,
                    player.playbackParameters.speed,
                )
                mainHandler.postDelayed(this, 30L)
            }
        }
        sampler = runnable
        mainHandler.post(runnable)
    }

    private fun stopPlayerSync() {
        stopSampler()
        sync = null
    }

    private fun stopSampler() {
        sampler?.let { mainHandler.removeCallbacks(it) }
        sampler = null
    }

    private fun currentViewHeight(): Int =
        dfm?.height?.takeIf { it > 0 }
            ?: viewHeight.takeIf { it > 0 }
            ?: height.takeIf { it > 0 }
            ?: 1

    private data class RenderKey(
        val textSizeSp: Float,
        val area: Float,
        val stroke: Boolean,
        val blockedWords: Set<String>,
        val blockedRegex: String,
        val shieldLevel: Int,
        val showScroll: Boolean,
        val showTop: Boolean,
        val showBottom: Boolean,
        val blockedUidHashes: Set<String>,
    )

    /**
     * Keeps DFM's viewport-dependent scroll duration fixed for this view.
     *
     * [DanmakuFactory.notifyDispSizeChanged] creates a throwaway danmaku on
     * every layout change, which updates the shared `MAX_Duration_Scroll_Danmaku`
     * value. If the viewport shrinks after playback starts, every running
     * danmaku suddenly gets a shorter lifetime and is culled mid-screen. Pinning
     * the factory viewport makes that recomputation a no-op; positions still use
     * the live displayer width.
     */
    private class PinnedViewportFactory(
        private val pinnedWidth: Int,
        private val pinnedHeight: Int,
    ) : DanmakuFactory() {
        override fun updateViewportState(
            viewportWidth: Float,
            viewportHeight: Float,
            viewportSizeFactor: Float,
        ): Boolean = super.updateViewportState(
            pinnedWidth.toFloat().coerceAtLeast(1f),
            pinnedHeight.toFloat().coerceAtLeast(1f),
            viewportSizeFactor,
        )
    }

    private data class Binding(
        val player: Player?,
        val items: List<DanmakuItem>,
        val opacity: Float,
        val speed: Float,
        val textSizeSp: Float,
        val area: Float,
        val stroke: Boolean,
        val maxOnScreen: Int,
        val allowOverlap: Boolean,
        val renderKey: RenderKey,
    )

    /** Runs on DFM's parser thread; filtering/mapping stays off the main thread. */
    private class ListParser(
        private val binding: Binding,
        private val viewHeightProvider: () -> Int,
    ) : BaseDanmakuParser() {
        override fun parse(): IDanmakus {
            val context = mContext ?: return Danmakus()
            val height = viewHeightProvider()
            val specs = mapDanmakuItems(
                items = binding.items,
                viewHeightPx = height,
                textSizeSp = binding.textSizeSp,
                blockedWords = binding.renderKey.blockedWords,
                blockedRegex = binding.renderKey.blockedRegex,
                shieldLevel = binding.renderKey.shieldLevel,
                showScroll = binding.renderKey.showScroll,
                showTop = binding.renderKey.showTop,
                showBottom = binding.renderKey.showBottom,
                blockedUidHashes = binding.renderKey.blockedUidHashes,
            )
            val result = Danmakus()
            for (spec in specs) {
                val danmaku = buildDanmaku(spec, context) ?: continue
                // DFM's isTimeOut() returns true for a null timer and would
                // silently drop the whole list.
                danmaku.setTimer(mTimer)
                result.addItem(danmaku)
            }
            return result
        }
    }

    private class PlayerSync : AbsDanmakuSync() {
        @Volatile private var position = 0L
        @Volatile private var playing = false
        @Volatile private var speed = 1f

        fun update(positionMs: Long, isPlaying: Boolean, playbackSpeed: Float) {
            position = positionMs
            playing = isPlaying
            speed = playbackSpeed.coerceIn(0.1f, 8f)
        }

        override fun getUptimeMillis(): Long = position.coerceAtLeast(0L)

        override fun getSyncState(): Int =
            if (playing) SYNC_STATE_PLAYING else SYNC_STATE_HALT

        // The video clock advances at the player's speed; DFM's timer scales
        // its advance by this value so scrolling matches 2x/3x/4x. While the
        // player is paused (or buffering) report 0 so a missed PAUSE message
        // cannot keep the danmaku clock running on its own.
        override fun getPlaybackSpeed(): Float = danmakuClockSpeed(playing, speed)

        // DFM is paused/resumed explicitly by the player listener and by
        // onWindowVisibilityChanged. Do NOT let DrawHandler.draw() derive
        // pause/resume from the sampled snapshot: it runs on DFM's thread and
        // can observe a one-frame-stale HALT right after resume, pausing the
        // view again and leaving danmaku frozen until toggled.
        override fun isSyncPlayingState(): Boolean = false

        // Do not let DFM auto-sync against the player position. Each sync
        // calls DrawTask.requestSync(), which adds the offset to every running
        // item's timeOffset; repeated syncs (or one large early sync) push
        // items into the future and make them vanish in mid-screen. The
        // DrawHandler already owns a speed-scaled media clock anchored on
        // seek/resume/speed changes, and explicit seeks go through
        // onPositionDiscontinuity -> seekTo(), so the position-based sync is
        // redundant. Keep a huge threshold so draw() never triggers it.
        override fun getThresholdTimeMills(): Long = 60_000L
    }

    private class AreaAndroidDisplayer(
        initialArea: Float,
    ) : AndroidDisplayer() {
        @Volatile
        var area: Float = initialArea.coerceIn(0.25f, 1f)

        override fun getHeight(): Int {
            return (super.getHeight() * area.coerceIn(0.25f, 1f))
                .toInt()
                .coerceAtLeast(1)
        }
    }
}

private fun buildDanmaku(
    spec: DfmDanmakuSpec,
    config: DanmakuContext,
): BaseDanmaku? {
    val type = when (spec.type) {
        DfmDanmakuType.SCROLL_RL -> BaseDanmaku.TYPE_SCROLL_RL
        DfmDanmakuType.SCROLL_LR -> BaseDanmaku.TYPE_SCROLL_LR
        DfmDanmakuType.FIX_TOP -> BaseDanmaku.TYPE_FIX_TOP
        DfmDanmakuType.FIX_BOTTOM -> BaseDanmaku.TYPE_FIX_BOTTOM
    }
    val danmaku = config.mDanmakuFactory.createDanmaku(type, config) ?: return null
    danmaku.text = spec.text
    danmaku.setTime(spec.timeMs)
    danmaku.textSize = spec.textSizePx
    danmaku.textColor = spec.textColor
    danmaku.textShadowColor = spec.shadowColor
    danmaku.userHash = spec.userHash.orEmpty()
    danmaku.index = spec.index
    // priority > 0 makes DFM skip every filter/overlap limit; weight is already
    // applied by the app-side filter.
    danmaku.priority = 0
    danmaku.isLive = false
    danmaku.flags = config.mGlobalFlagValues
    spec.fixedDurationMs?.let { danmaku.setDuration(Duration(it)) }
    return danmaku
}
