package cn.xfangfang.biliduo.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.ui.PlayerView
import cn.xfangfang.biliduo.BilibiliApp
import cn.xfangfang.biliduo.BuildConfig
import cn.xfangfang.biliduo.data.api.BilibiliApi
import cn.xfangfang.biliduo.data.local.AppSettings
import cn.xfangfang.biliduo.data.local.WifiMonitor
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Two stalls inside this window count as sustained network trouble. */
private const val REBUFFER_WINDOW_MS = 30_000L
private const val REBUFFER_TRIGGER_COUNT = 2
/** Don't step down twice in a row while the new source is still settling. */
private const val AUTO_DOWNGRADE_COOLDOWN_MS = 60_000L
/** Ignore buffering right after a source/page/quality change. */
private const val REBUFFER_GRACE_AFTER_SOURCE_MS = 8_000L
/** A manual seek can buffer on the new GOP without the network being bad. */
private const val SEEK_REBUFFER_GRACE_MS = 4_000L

/**
 * The only ExoPlayer owner in the app.
 *
 * The top screen renders [player] through a PlayerView with `useController=false`;
 * the bottom console sends transport commands here. The controller reacts to
 * [PlayerViewModel.uiState] (play URL / page / quality changes) but never loads
 * metadata itself.
 */
class PlayerController(
    context: Context,
    private val viewModel: PlayerViewModel,
    private val scope: CoroutineScope,
) {
    data class State(
        val isActive: Boolean = false,
        val isPlaying: Boolean = false,
        val isBuffering: Boolean = false,
        val playbackState: Int = Player.STATE_IDLE,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val bufferedMs: Long = 0L,
        val speed: Float = 1f,
        /** Non-null while a gamepad/touch speed boost is active. */
        val boostSpeed: Float? = null,
        /** -1 = holding rewind, +1 = holding fast-forward, 0 = idle. */
        val seekDir: Int = 0,
        val volume: Float = 1f,
        /** Milliseconds behind the live edge; 0 for VOD or before the live window is ready. */
        val liveOffsetMs: Long = 0L,
        val error: String? = null,
        val ended: Boolean = false,
        val hasRenderedFrame: Boolean = false,
    )

    private val appContext = context.applicationContext
    private val dataSourceFactory = DefaultDataSource.Factory(
        appContext,
        OkHttpDataSource.Factory(BilibiliApi.httpClient),
    )

    private val liveFastDataSourceFactory: DefaultDataSource.Factory by lazy {
        val fastClient = BilibiliApi.httpClient.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
        DefaultDataSource.Factory(
            appContext,
            OkHttpDataSource.Factory(fastClient),
        )
    }

    val player: ExoPlayer = ExoPlayer.Builder(appContext)
        .setLoadControl(
            // ExoPlayer's default waits for 2.5s of media before the first
            // frame. On the Duo's WiFi that reads as a long black screen, so
            // start after 0.5s and rebuffer after 1.2s; keep a generous
            // forward buffer for normal playback.
            //
            // The back buffer is what makes L2/R2 rewind usable: without it
            // every PREVIOUS_SYNC keyframe seek re-downloads the GOP from the
            // CDN, which looked like repeated "loading" freezes. Retaining
            // from keyframes lets ExoPlayer reuse already loaded samples.
            // Keep 60s forward + 45s back so the media3 default ~125MB video
            // allocator is not forced to trim aggressively.
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    15_000,
                    60_000,
                    500,
                    1_200,
                )
                .setBackBuffer(45_000, true)
                .build()
        )
        // Ask Android for audio focus as a movie player. Without this the app
        // kept playing over calls/notifications/other media and only handled
        // headphone unplug (setHandleAudioBecomingNoisy). ExoPlayer pauses for
        // transient losses and ducks where the platform requests it.
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
        .build().apply {
        playWhenReady = false
        repeatMode = Player.REPEAT_MODE_OFF
        setHandleAudioBecomingNoisy(true)
        addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (BuildConfig.DEBUG) {
                    Log.d(BilibiliApp.TAG, "PlayerController: state=${stateName(state)}")
                }
                if (state == Player.STATE_ENDED) {
                    handleEnded()
                } else if (state == Player.STATE_BUFFERING) {
                    maybeHandleRebuffer()
                }
                syncState()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (BuildConfig.DEBUG) {
                    Log.d(BilibiliApp.TAG, "PlayerController: isPlaying=$isPlaying")
                }
                if (!isPlaying) reportNow()
                syncState()
            }

            override fun onPlayerError(error: PlaybackException) {
                // Bilibili's HLS live window is very short. ExoPlayer often
                // reports BehindLiveWindow on slow starts or CDN stalls.
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW &&
                    viewModel.uiState.value.isLive
                ) {
                    val now = SystemClock.elapsedRealtime()
                    if (_state.value.hasRenderedFrame && now - lastLiveRecoveryAt > 5_000L) {
                        lastLiveRecoveryAt = now
                        _state.update {
                            it.copy(error = null, isBuffering = true, isPlaying = false)
                        }
                        if (BuildConfig.DEBUG) {
                            Log.d(BilibiliApp.TAG, "PlayerController: live behind window, seeking to live edge")
                        }
                        this@apply.seekToDefaultPosition()
                        this@apply.prepare()
                        this@apply.playWhenReady = true
                        return
                    }
                    if (tryAdvanceLiveCandidate(error)) return
                    if (now - lastLiveRecoveryAt > 5_000L) {
                        lastLiveRecoveryAt = now
                        lastUrl = null
                        lastAudioUrl = null
                        lastCid = null
                        _state.update {
                            it.copy(error = null, isBuffering = true, isPlaying = false)
                        }
                        if (BuildConfig.DEBUG) {
                            Log.d(BilibiliApp.TAG, "PlayerController: live behind window, refreshing")
                        }
                        viewModel.refreshLive()
                        return
                    }
                }
                if (viewModel.uiState.value.isLive && tryAdvanceLiveCandidate(error)) return
                val currentQn = viewModel.uiState.value.currentQuality?.quality ?: 0
                if (maybeRetrySource(error)) return
                if (!qualityFallbackAttempted && currentQn >= 120 &&
                    viewModel.fallbackFromUnsupportedQuality()
                ) {
                    qualityFallbackAttempted = true
                    Log.w(
                        BilibiliApp.TAG,
                        "PlayerController: quality $currentQn failed, falling back",
                    )
                    return
                }
                Log.e(BilibiliApp.TAG, "PlayerController: error=${error.message}", error)
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        error = error.message ?: "播放出错",
                    )
                }
            }

            override fun onRenderedFirstFrame() {
                // ExoPlayer resets its "first frame" flag on every seek, so
                // this fires again for each scrub step. Bump the sequence
                // before updating the bar: [seekStepAndAwaitFrame] releases
                // only after the frame is really on screen.
                frameSeq.value = frameSeq.value + 1L
                awaitingSeekFrame = false
                // The retry succeeded; the next failure starts from the primary
                // URL again instead of staying on a backup edge.
                sourceRetryCount = 0
                _state.update { it.copy(hasRenderedFrame = true) }
                syncState()
            }
        })
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    /** Incremented on every rendered "first frame after seek". */
    private val frameSeq = MutableStateFlow(0L)

    /** True between a scrub seek and the frame it produces. */
    private var awaitingSeekFrame = false

    /** True while L2/R2 is held and the player is in paused sync-point seek mode. */
    private var scrubActive = false

    /** Whether playback should resume when the scrub ends. */
    private var resumeAfterScrub = false

    private var enabled = false
    private var released = false

    /** PlayerView currently rendering [player]; used for the screenshot action. */
    private var videoViewRef: java.lang.ref.WeakReference<View>? = null
    private var lastUrl: String? = null
    private var lastAudioUrl: String? = null
    private var lastCid: Long? = null
    private var lastLiveRoomId: Long = 0L
    private var lastLiveQn: Int = 0
    private var pendingSeekMs: Long? = null
    private var activeAid: Long = 0L
    private var activeCid: Long? = null
    private var pausedByWifi = false
    private var handlingEnded = false
    private var lastSkipKey: String? = null
    private var lastSkipAt = 0L
    private var lastScrubAt = 0L
    private var lastLiveRecoveryAt = 0L
    private var qualityFallbackAttempted = false
    private var sourceRetryCount = 0
    /** Force one media-source rebuild even if the refreshed URL is unchanged. */
    private var forceSourceRebuild = false
    private var lastSourceErrorAt = 0L
    private var sourceRetryJob: Job? = null

    /** Consecutive mid-playback stalls, used by the optional auto downgrade. */
    private var rebufferCount = 0
    private var lastRebufferAt = 0L
    private var lastAutoDowngradeAt = 0L
    private var ignoreRebufferUntil = 0L

    init {
        scope.launch {
            viewModel.uiState.collect { uiState ->
                if (!enabled) return@collect
                handleUiState(uiState)
            }
        }
        scope.launch {
            while (true) {
                if (enabled && _state.value.isActive) syncState()
                delay(250L)
            }
        }
        scope.launch {
            while (true) {
                delay(30_000L)
                if (enabled && player.isPlaying) reportNow()
            }
        }
        scope.launch {
            WifiMonitor.wifiLost.collect {
                if (!enabled || !AppSettings.wifiOnlyPlayback) return@collect
                val ui = viewModel.uiState.value
                if ((ui.videoInfo == null && !ui.isLive) || !player.playWhenReady) return@collect
                pausedByWifi = true
                reportNow()
                player.pause()
            }
        }
        scope.launch {
            WifiMonitor.wifiRestored.collect {
                if (!enabled || !pausedByWifi) return@collect
                pausedByWifi = false
                player.play()
            }
        }
    }

    /**
     * Enable only when the second screen is actually hosting the console.
     * In single-screen fallback the legacy PlayerScreen owns playback itself.
     */
    fun setEnabled(value: Boolean) {
        if (released || enabled == value) return
        enabled = value
        if (!value) {
            stop()
        } else {
            handleUiState(viewModel.uiState.value)
        }
    }

    fun togglePlay() {
        if (released) return
        when {
            _state.value.ended -> {
                player.seekTo(0L)
                _state.update { it.copy(ended = false) }
                player.play()
            }
            player.isPlaying -> player.pause()
            else -> {
                if (_state.value.error != null) retry() else player.play()
            }
        }
    }

    fun play() {
        if (released) return
        if (_state.value.ended) {
            player.seekTo(0L)
            _state.update { it.copy(ended = false) }
        }
        if (_state.value.error != null) retry() else player.play()
    }

    fun pause() {
        if (!released) player.pause()
    }

    fun seekTo(positionMs: Long) {
        if (released) return
        val duration = player.duration
        val max = if (duration == C.TIME_UNSET || duration <= 0L) Long.MAX_VALUE else duration
        val target = positionMs.coerceIn(0L, max)
        player.seekTo(target)
        // A user seek often buffers on the new GOP; don't count that as a
        // weak-network stall.
        ignoreRebufferUntil = maxOf(
            ignoreRebufferUntil,
            SystemClock.elapsedRealtime() + SEEK_REBUFFER_GRACE_MS,
        )
        syncState()
    }

    fun seekBy(deltaMs: Long) {
        if (released) return
        seekTo(player.currentPosition + deltaMs)
    }

    /**
     * Starts an L2/R2 hold scrub.
     *
     * Plays the role of mpv's fast-seek / VLC fast-seek / Telegram's
     * `CLOSEST_SYNC`: while holding, pause playback and seek to sync points
     * instead of exact positions. A playing player has to rebuffer after every
     * seek before it can show a frame; a paused player renders the target
     * keyframe immediately. Forward uses [SeekParameters.NEXT_SYNC] and rewind
     * [SeekParameters.PREVIOUS_SYNC] so each step always moves in the held
     * direction, even when keyframes are sparse.
     */
    fun beginSeekScrub(direction: Int) {
        if (released) return
        val params = if (direction < 0) {
            SeekParameters.PREVIOUS_SYNC
        } else {
            SeekParameters.NEXT_SYNC
        }
        if (scrubActive) {
            // Switching L2 <-> R2 without releasing: only the direction of the
            // next seeks changes; keep the original resume decision.
            player.setSeekParameters(params)
            return
        }
        scrubActive = true
        resumeAfterScrub = player.playWhenReady
        if (player.playWhenReady) player.pause()
        player.setSeekParameters(params)
    }

    /** Ends the scrub, restores exact seeking and resumes if it was playing. */
    fun endSeekScrub() {
        if (!scrubActive) return
        scrubActive = false
        player.setSeekParameters(SeekParameters.EXACT)
        val shouldResume = resumeAfterScrub
        resumeAfterScrub = false
        if (shouldResume) player.play()
    }

    /**
     * One step of the L2/R2 hold scrub: seek [deltaMs] and suspend until
     * ExoPlayer has actually rendered a frame at the new position (or
     * [timeoutMs] passes). The scrub session runs paused with sync-point seeks
     * (see [beginSeekScrub]), so the frame is normally ready in a few frames
     * instead of waiting for a playback rebuffer.
     *
     * While waiting, [syncState] keeps the reported position at the last
     * rendered frame, so the picture and the progress bar advance together.
     *
     * @return false when the target did not move (already at 0/end).
     */
    suspend fun seekStepAndAwaitFrame(deltaMs: Long, timeoutMs: Long = 900L): Boolean {
        if (released) return false
        val duration = player.duration
        val max = if (duration == C.TIME_UNSET || duration <= 0L) Long.MAX_VALUE else duration
        val from = player.currentPosition.coerceAtLeast(0L)
        val target = (from + deltaMs).coerceIn(0L, max)
        if (target == from) return false
        lastScrubAt = SystemClock.elapsedRealtime()
        val before = frameSeq.value
        awaitingSeekFrame = true
        return try {
            player.seekTo(target)
            // A slow/failed render must not stop the hold; just fall back to
            // the old timed pacing for this step.
            withTimeoutOrNull(timeoutMs) {
                frameSeq.first { it > before }
            }
            // Sync-point seeking can clamp to the same keyframe near the end
            // (no later sync point exists). Report no movement so the hold
            // stops instead of spinning on one frame until key-up.
            val actual = player.currentPosition.coerceAtLeast(0L)
            when {
                deltaMs > 0L -> actual > from
                deltaMs < 0L -> actual < from
                else -> true
            }
        } finally {
            awaitingSeekFrame = false
            syncState()
        }
    }

    fun setSpeed(speed: Float) {
        if (released) return
        player.setPlaybackSpeed(speed)
        _state.update { it.copy(speed = speed) }
    }

    /**
     * Marks an active fast-forward boost for the video overlay hint. The
     * actual playback speed is applied through [setSpeed]; this only drives
     * the "快进 2x" badge so the top screen and the single-screen video share it.
     */
    fun setBoostSpeed(speed: Float?) {
        if (released) return
        val next = speed?.takeIf { kotlin.math.abs(it - 1f) > 0.01f }
        if (_state.value.boostSpeed != next) {
            _state.update { it.copy(boostSpeed = next) }
        }
    }

    /** Drives the "快退中 / 快进中" badge while a trigger is held. */
    fun setSeekHint(direction: Int) {
        if (released) return
        val next = direction.coerceIn(-1, 1)
        if (_state.value.seekDir != next) {
            _state.update { it.copy(seekDir = next) }
        }
    }

    fun attachVideoView(view: View?) {
        videoViewRef = view?.let { java.lang.ref.WeakReference(it) }
    }

    /**
     * Captures the current video surface without danmaku/subtitles. Must be
     * called on the main thread: PixelCopy requires it.
     */
    suspend fun captureVideoFrame(): Bitmap? {
        if (released) return null
        val playerView = videoViewRef?.get() as? PlayerView ?: return null
        if (!playerView.isAttachedToWindow) return null
        val surface = playerView.videoSurfaceView ?: return null
        if (surface.width <= 0 || surface.height <= 0) return null
        if (surface is TextureView) {
            return surface.bitmap
        }
        if (surface !is SurfaceView) return null
        if (!surface.holder.surface.isValid) return null
        return suspendCancellableCoroutine { continuation ->
            val bitmap = Bitmap.createBitmap(
                surface.width,
                surface.height,
                Bitmap.Config.ARGB_8888,
            )
            PixelCopy.request(
                surface,
                bitmap,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        continuation.resume(bitmap)
                    } else {
                        bitmap.recycle()
                        continuation.resume(null)
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        }
    }

    fun setVolume(volume: Float) {
        if (released) return
        val v = volume.coerceIn(0f, 1f)
        player.volume = v
        _state.update { it.copy(volume = v) }
    }

    fun previousPage() = shiftPage(-1)

    fun nextPage() = shiftPage(+1)

    private fun shiftPage(delta: Int) {
        if (released) return
        reportNow()
        val ui = viewModel.uiState.value
        val index = ui.pages.indexOfFirst { it.cid == ui.currentPage?.cid }
        if (index < 0) return
        val target = ui.pages.getOrNull(index + delta) ?: return
        viewModel.selectPage(target)
    }

    fun retry() {
        if (released) return
        sourceRetryJob?.cancel()
        sourceRetryJob = null
        sourceRetryCount = 0
        _state.update { it.copy(error = null, isBuffering = true) }
        val ui = viewModel.uiState.value
        if (ui.isLive) {
            // A live URL is short-lived; fetch a fresh play URL instead of
            // reusing the expired one.
            viewModel.refreshLive()
            return
        }
        if (ui.videoInfo != null || ui.videoUrl == null) {
            // Online: fetch a fresh play URL (CDN URLs expire). Local with no
            // URL is also handled by reloadCurrent's no-op path.
            viewModel.reloadCurrent()
        } else {
            // Local/unknown source: re-prepare the same URL.
            lastUrl = null
            lastAudioUrl = null
            handleUiState(ui)
        }
    }

    /** Called from Activity.onStop: pause, but keep the media session for return. */
    fun onHostStop() {
        if (released) return
        // Backgrounding must not resurrect a scrub: drop the resume intent
        // before the console's ON_STOP clearHoldBoosts() calls endSeekScrub().
        scrubActive = false
        resumeAfterScrub = false
        player.setSeekParameters(SeekParameters.EXACT)
        if (player.playWhenReady || player.isPlaying) {
            reportNow()
            player.pause()
        }
    }

    /** Leave the player: report progress and clear the top surface. */
    fun stop() {
        if (released) return
        reportNow()
        // Leaving while a trigger is held must not leave the next video paused
        // with sync-point seeks (the composable scope may cancel the hold job
        // before it calls endSeekScrub).
        scrubActive = false
        resumeAfterScrub = false
        awaitingSeekFrame = false
        player.setSeekParameters(SeekParameters.EXACT)
        player.stop()
        player.clearMediaItems()
        sourceRetryJob?.cancel()
        sourceRetryJob = null
        sourceRetryCount = 0
        lastUrl = null
        lastAudioUrl = null
        lastCid = null
        lastLiveRoomId = 0L
        lastLiveQn = 0
        lastLiveRecoveryAt = 0L
        pendingSeekMs = null
        activeAid = 0L
        activeCid = null
        handlingEnded = false
        _state.value = State()
    }

    fun release() {
        if (released) return
        stop()
        released = true
        player.release()
    }

    /** Debug/test hook: keep playback from touching the account's watch history. */
    fun setProgressReportingEnabled(enabled: Boolean) {
        progressReportingEnabled = enabled
    }

    private var progressReportingEnabled = true

    /** Report the current position immediately (used before page/quality changes). */
    fun reportNow() {
        if (released || !progressReportingEnabled) return
        val aid = activeAid
        val cid = activeCid ?: return
        if (aid == 0L) return
        val position = player.currentPosition
        if (position <= 0L) return
        val positionSec = (position / 1000L).coerceAtLeast(1L)
        val durationSec = (player.duration.coerceAtLeast(0L) / 1000L)
        viewModel.reportProgress(aid, cid, positionSec, durationSec)
    }

    private fun handleUiState(uiState: PlayerUiState) {
        if (released) return
        if (uiState.error != null) {
            _state.update {
                it.copy(
                    error = uiState.error,
                    isPlaying = false,
                    isBuffering = false,
                )
            }
            return
        }

        val url = uiState.videoUrl
        if (url == null) {
            // A new online video starts with a cleared state; stop the old one.
            // Page/quality changes keep videoInfo and only clear the URL briefly.
            if (uiState.isLoading && uiState.videoInfo == null && uiState.localAid == 0L) {
                stopInternal()
            }
            return
        }

        val cid = uiState.currentPage?.cid
        val audioUrl = uiState.dashAudio?.getUrl()
        if (!forceSourceRebuild &&
            url == lastUrl && cid == lastCid && audioUrl == lastAudioUrl
        ) {
            return
        }

        val firstPrepare = lastCid == null
        val pageChanged = lastCid != null && cid != null && cid != lastCid
        val targetPosition = when {
            firstPrepare || pageChanged -> uiState.resumePositionMs
            else -> player.currentPosition
        }
        // Opening a video starts playback; a quality change keeps the current
        // paused/playing state, and a part change follows the previous intent.
        val shouldPlay = firstPrepare || player.playWhenReady || player.isPlaying

        activeAid = uiState.videoInfo?.aid ?: uiState.localAid
        activeCid = cid
        val liveSessionChanged = uiState.isLive &&
            (uiState.liveRoomId != lastLiveRoomId || uiState.liveQn != lastLiveQn)
        if (uiState.isLive) {
            if (liveSessionChanged) {
                qualityFallbackAttempted = false
                sourceRetryCount = 0
                lastLiveRecoveryAt = 0L
            }
            _state.update { it.copy(hasRenderedFrame = false) }
        } else if (firstPrepare || pageChanged) {
            qualityFallbackAttempted = false
            sourceRetryCount = 0
            // Show the top-screen preview/poster again until the new source
            // renders, instead of leaving the previous video's last frame up.
            _state.update { it.copy(hasRenderedFrame = false) }
        }
        lastUrl = url
        lastAudioUrl = audioUrl
        lastCid = cid
        forceSourceRebuild = false
        lastLiveRoomId = if (uiState.isLive) uiState.liveRoomId else 0L
        lastLiveQn = if (uiState.isLive) uiState.liveQn else 0
        pausedByWifi = false
        handlingEnded = false
        pendingSeekMs = targetPosition.takeIf { it > 0L }
        // A source change (start, part, quality) always buffers. Don't let
        // that setup window count as a network stall.
        ignoreRebufferUntil = SystemClock.elapsedRealtime() + REBUFFER_GRACE_AFTER_SOURCE_MS
        rebufferCount = 0

        if (BuildConfig.DEBUG) {
            Log.d(
                BilibiliApp.TAG,
                "PlayerController: prepare url=${url.take(80)}... isDash=${uiState.isDash} " +
                    "cid=$cid target=$targetPosition first=$firstPrepare pageChanged=$pageChanged",
            )
        }

        player.setMediaSource(buildMediaSource(uiState))
        player.prepare()
        player.playWhenReady = shouldPlay
        _state.update {
            it.copy(
                isActive = true,
                error = null,
                ended = false,
            )
        }
        syncState()
    }

    @OptIn(UnstableApi::class)
    private fun buildMediaSource(uiState: PlayerUiState): MediaSource {
        val url = uiState.videoUrl.orEmpty()
        if (uiState.isLive) {
            val hasFallback = uiState.hasNextLiveCandidate
            val liveFactory = if (hasFallback) liveFastDataSourceFactory else dataSourceFactory
            val loadErrorPolicy = LiveLoadErrorHandlingPolicy(
                hasFallback = hasFallback,
                hasRenderedFrame = { _state.value.hasRenderedFrame },
            )
            return if (url.contains(".m3u8", ignoreCase = true)) {
                HlsMediaSource.Factory(liveFactory)
                    // fMP4/TS streams can prepare from the multivariant
                    // playlist instead of downloading every variant first.
                    .setAllowChunklessPreparation(true)
                    .setLoadErrorHandlingPolicy(loadErrorPolicy)
                    .createMediaSource(MediaItem.fromUri(url))
            } else {
                // Some lines only expose FLV, or fail over to FLV from HLS.
                ProgressiveMediaSource.Factory(liveFactory)
                    .setLoadErrorHandlingPolicy(loadErrorPolicy)
                    .createMediaSource(MediaItem.fromUri(url))
            }
        }
        return buildDashOrProgressiveMediaSource(
            uiState = uiState,
            dataSourceFactory = dataSourceFactory,
            urlOffset = sourceRetryCount,
        )
    }

    private fun tryAdvanceLiveCandidate(error: PlaybackException): Boolean {
        if (!viewModel.uiState.value.isLive) return false
        if (!viewModel.advanceLiveCandidate()) return false
        sourceRetryJob?.cancel()
        sourceRetryJob = null
        Log.w(
            BilibiliApp.TAG,
            "PlayerController: switching live candidate after error code=${error.errorCode}",
        )
        _state.update { it.copy(error = null, isBuffering = true, isPlaying = false) }
        return true
    }

    /**
     * Transient CDN/network failures used to leave the console on "Source
     * error" until the user left and re-entered the video. Refresh the stream
     * automatically, preserving the current position, and only surface an
     * error after two consecutive failures.
     */
    private fun maybeRetrySource(error: PlaybackException): Boolean {
        if (!isTransientSourceError(error)) return false
        val state = viewModel.uiState.value
        if (state.videoUrl == null) return false
        val now = SystemClock.elapsedRealtime()
        if (now - lastSourceErrorAt > 30_000L) sourceRetryCount = 0
        lastSourceErrorAt = now
        if (sourceRetryCount >= 3) return false
        sourceRetryCount++
        Log.w(
            BilibiliApp.TAG,
            "PlayerController: source error, retry $sourceRetryCount/3 " +
                "live=${state.isLive} code=${error.errorCode}",
        )
        _state.update { it.copy(error = null, isBuffering = true, isPlaying = false) }
        forceSourceRebuild = true
        sourceRetryJob?.cancel()
        sourceRetryJob = scope.launch {
            // Back off a little further each time so a short WiFi/CDN flap can
            // recover without leaving the user on a permanent error screen.
            delay(700L * sourceRetryCount)
            val current = viewModel.uiState.value
            when {
                current.isLive || current.isPgc || current.videoInfo != null -> {
                    viewModel.retryCurrentPlayback()
                }
                // Local/downloaded media has no URL to refresh.
                else -> player.prepare()
            }
        }
        return true
    }

    private fun isTransientSourceError(error: PlaybackException): Boolean {
        if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) return false
        if (error.errorCode == PlaybackException.ERROR_CODE_TIMEOUT) return true
        // IO errors are 2000..2999, parsing errors 3000..3999.
        if (error.errorCode in 2000..3999) return true
        var cause: Throwable? = error.cause
        var depth = 0
        while (cause != null && depth < 6) {
            if (cause is IOException) return true
            cause = cause.cause
            depth++
        }
        return false
    }

    private fun handleEnded() {
        if (released || handlingEnded) return
        if (viewModel.uiState.value.isLive) {
            // A live HLS window can report ENDED when the CDN rotates; do not
            // advance pages or mark it as a finished VOD.
            _state.update { it.copy(ended = false, isPlaying = false) }
            return
        }
        handlingEnded = true
        reportNow()
        val ui = viewModel.uiState.value
        if (ui.isPreview) {
            // A preview cut is not a real episode end: stop and let the console
            // show the membership guide instead of auto-playing the next episode.
            _state.update { it.copy(ended = true, isPlaying = false) }
            handlingEnded = false
            return
        }
        val index = ui.pages.indexOfFirst { it.cid == ui.currentPage?.cid }
        val next = if (index in 0 until ui.pages.size - 1) ui.pages[index + 1] else null
        if (next != null && AppSettings.autoPlayNext) {
            if (BuildConfig.DEBUG) {
                Log.d(BilibiliApp.TAG, "PlayerController: ended, next page=${next.page}")
            }
            viewModel.selectPage(next)
        } else {
            _state.update { it.copy(ended = true, isPlaying = false) }
        }
        handlingEnded = false
    }

    private fun stopInternal() {
        reportNow()
        player.stop()
        player.clearMediaItems()
        sourceRetryJob?.cancel()
        sourceRetryJob = null
        sourceRetryCount = 0
        lastUrl = null
        lastAudioUrl = null
        lastCid = null
        lastLiveRoomId = 0L
        lastLiveQn = 0
        lastLiveRecoveryAt = 0L
        pendingSeekMs = null
        activeAid = 0L
        activeCid = null
        _state.value = State()
    }

    /**
     * Optional weak-network policy: after two stalls inside 30s, drop one
     * ordinary quality tier and show a notice. Scrubbing, seek rebuffers and
     * the initial source setup are excluded.
     */
    private fun maybeHandleRebuffer() {
        val now = SystemClock.elapsedRealtime()
        val ui = viewModel.uiState.value
        if (!AppSettings.autoDowngradeQuality) return
        if (ui.isLive || ui.isPreview || ui.isLoading) return
        if (scrubActive || awaitingSeekFrame) return
        if (!player.playWhenReady) return
        if (!_state.value.hasRenderedFrame) return
        if (now < ignoreRebufferUntil) return
        rebufferCount = if (now - lastRebufferAt <= REBUFFER_WINDOW_MS) {
            rebufferCount + 1
        } else {
            1
        }
        lastRebufferAt = now
        if (rebufferCount < REBUFFER_TRIGGER_COUNT) return
        if (now - lastAutoDowngradeAt < AUTO_DOWNGRADE_COOLDOWN_MS) return
        if (viewModel.autoDowngradeQuality()) {
            lastAutoDowngradeAt = now
            ignoreRebufferUntil = now + REBUFFER_GRACE_AFTER_SOURCE_MS
            Log.w(BilibiliApp.TAG, "PlayerController: rebuffering, auto quality downgrade")
        }
        rebufferCount = 0
    }

    private fun syncState() {
        if (released) return
        val duration = player.duration.let { if (it == C.TIME_UNSET) 0L else it.coerceAtLeast(0L) }
        val buffered = player.bufferedPosition.coerceAtLeast(0L)
        val liveOffset = player.currentLiveOffset
            .takeIf { it != C.TIME_UNSET && it > 0L }
            ?: 0L
        val pending = pendingSeekMs
        if (pending != null && player.playbackState == Player.STATE_READY) {
            player.seekTo(pending)
            pendingSeekMs = null
        }
        // During an L2/R2 scrub, currentPosition already reports the newest
        // seek target while the surface still shows the previous frame. Keep
        // the bar on the last rendered frame so both advance together.
        val position = if (awaitingSeekFrame) {
            _state.value.positionMs
        } else {
            player.currentPosition.coerceAtLeast(0L).also { maybeAutoSkip(it) }
        }
        _state.update {
            it.copy(
                isPlaying = player.isPlaying,
                // Each paused sync-point seek briefly enters STATE_BUFFERING.
                // Reporting that while a scrub is active made the console's
                // play button flash its spinner on every step, which read as
                // "loading" stutter. The scrub's own frame/position gating is
                // the visible progress indicator.
                isBuffering = !scrubActive &&
                    player.playbackState == Player.STATE_BUFFERING,
                playbackState = player.playbackState,
                positionMs = position,
                durationMs = duration,
                bufferedMs = buffered,
                speed = player.playbackParameters.speed,
                volume = player.volume,
                liveOffsetMs = liveOffset,
            )
        }
        // Warm the next part well before auto-play reaches the end. Only while
        // actually playing, so a paused tail does not keep refetching.
        if (player.isPlaying) viewModel.maybePrefetchNext(position, duration)
    }

    /**
     * Uploader/PGC opening and ending markers. Skip only while actually
     * playing, and remember the last target so a seek cannot loop inside the
     * same window.
     */
    private fun maybeAutoSkip(positionMs: Long) {
        val ui = viewModel.uiState.value
        if (ui.isLive || ui.isPreview || ui.currentPage == null || ui.skipRanges.isEmpty()) return
        // Never fight the L2/R2 scrub: the hold is seeking through the same
        // window on purpose and must not be yanked to the skip target.
        if (SystemClock.elapsedRealtime() - lastScrubAt < 1_500L) return
        if (!player.isPlaying) return
        val range = ui.skipRanges.firstOrNull { skip ->
            val enabled = when (skip.kind) {
                1 -> AppSettings.skipOpening
                2 -> AppSettings.skipEnding
                else -> false
            }
            enabled && positionMs >= skip.startMs && positionMs < skip.endMs - SKIP_EDGE_MS
        }
        if (range == null) {
            lastSkipKey = null
            return
        }
        val key = "${ui.currentPage?.cid}:${range.kind}:${range.startMs}:${range.endMs}"
        val now = SystemClock.elapsedRealtime()
        if (key == lastSkipKey && now - lastSkipAt < 3_000L) return
        lastSkipKey = key
        lastSkipAt = now
        if (BuildConfig.DEBUG) {
            Log.d(
                BilibiliApp.TAG,
                "PlayerController: skip kind=${range.kind} ${positionMs}ms -> ${range.endMs}ms",
            )
        }
        player.seekTo(range.endMs)
        _state.update { it.copy(ended = false) }
    }

    private fun stateName(state: Int): String = when (state) {
        Player.STATE_IDLE -> "IDLE"
        Player.STATE_BUFFERING -> "BUFFERING"
        Player.STATE_READY -> "READY"
        Player.STATE_ENDED -> "ENDED"
        else -> "UNKNOWN"
    }

    @OptIn(UnstableApi::class)
    private class LiveLoadErrorHandlingPolicy(
        private val hasFallback: Boolean,
        private val hasRenderedFrame: () -> Boolean,
    ) : DefaultLoadErrorHandlingPolicy() {
        override fun getMinimumLoadableRetryCount(dataType: Int): Int {
            if (!hasFallback) return super.getMinimumLoadableRetryCount(dataType)
            if (!hasRenderedFrame()) return 0
            return if (dataType == C.DATA_TYPE_MANIFEST) 1 else 2
        }

        override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
            if (hasFallback && !hasRenderedFrame()) return C.TIME_UNSET
            return super.getRetryDelayMsFor(loadErrorInfo)
        }
    }

    private companion object {
        const val SKIP_EDGE_MS = 500L
    }
}
