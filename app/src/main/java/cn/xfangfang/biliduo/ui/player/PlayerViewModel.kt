package cn.xfangfang.biliduo.ui.player

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.xfangfang.biliduo.BilibiliApp
import cn.xfangfang.biliduo.data.api.BilibiliApi
import cn.xfangfang.biliduo.data.local.AppSettings
import cn.xfangfang.biliduo.data.local.DanmakuPreference
import cn.xfangfang.biliduo.data.local.DanmakuPreferenceManager
import cn.xfangfang.biliduo.data.local.PendingReportLogic
import cn.xfangfang.biliduo.data.local.PendingReportManager
import cn.xfangfang.biliduo.data.local.PlaybackProgressManager
import cn.xfangfang.biliduo.data.local.QueueAction
import cn.xfangfang.biliduo.data.local.SubtitleStylePreference
import cn.xfangfang.biliduo.data.local.VideoPreference
import cn.xfangfang.biliduo.data.local.VideoPreferenceManager
import cn.xfangfang.biliduo.data.model.*
import cn.xfangfang.biliduo.data.download.DownloadManager
import cn.xfangfang.biliduo.data.repository.BilibiliRepository
import cn.xfangfang.biliduo.data.repository.PlaybackMeta
import com.google.gson.Gson
import java.io.File
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class PlaybackSource { ONLINE, LOCAL }

/** Cap the wait for player/v2 so a slow metadata call never blocks playback. */
private const val META_WAIT_MS = 350L
/** Danmaku XML can be several MB; let the first video segment win. */
private const val DANMAKU_DEFER_MS = 900L
/** /nav is only needed to lock VIP qualities; it need not run per video. */
private const val VIP_CACHE_MS = 5 * 60_000L

data class PlayerUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val videoUrl: String? = null,
    val videoInfo: VideoInfo? = null,
    val currentPage: VideoPage? = null,
    val pages: List<VideoPage> = emptyList(),
    val title: String = "",
    /** Canonical share link for the current video/episode; empty when unknown. */
    val shareUrl: String = "",
    val resumePositionMs: Long = 0L,
    val availableQualities: List<QualityOption> = emptyList(),
    val currentQuality: QualityOption? = null,
    val availableAudioTracks: List<AudioTrackOption> = emptyList(),
    val currentAudio: AudioTrackOption? = null,
    /** Set when 4K/HDR decode fails and playback falls back to a lower tier. */
    val qualityFallbackNotice: String? = null,
    val dashVideo: DashStream? = null,
    val dashAudio: DashStream? = null,
    val dashDurationMs: Long = 0L,
    val dashMinBufferTimeSec: Double = 1.5,
    val isDash: Boolean = false,
    val localFiles: Map<Long, String> = emptyMap(),
    val localAid: Long = 0L,
    val availableSubtitles: List<SubtitleTrack> = emptyList(),
    val currentSubtitle: SubtitleTrack? = null,
    val subtitleCues: List<SubtitleCue> = emptyList(),
    val subtitleEnabled: Boolean = false,
    val subtitleOffsetX: Float = 0f,
    val subtitleOffsetY: Float = 0f,
    val subtitleTextSizeSp: Float = SubtitleStylePreference.DEFAULT_TEXT_SIZE_SP,
    val subtitleBackgroundAlpha: Float = SubtitleStylePreference.DEFAULT_BACKGROUND_ALPHA,
    val subtitleBottomPaddingDp: Int = SubtitleStylePreference.DEFAULT_BOTTOM_PADDING_DP,
    val danmaku: List<DanmakuItem> = emptyList(),
    val danmakuEnabled: Boolean = true,
    val danmakuOpacity: Float = 0.9f,
    val danmakuSpeed: Float = 1f,
    val danmakuTextSize: Float = 16f,
    val danmakuArea: Float = 1f,
    /** True draws a dark outline around each video danmaku; false is plain fill. */
    val danmakuStroke: Boolean = true,
    /** False drops overflow when all DFM lanes are full. */
    val danmakuAllowOverlap: Boolean = false,
    val danmakuBlockedWords: Set<String> = emptySet(),
    val danmakuBlockedRegex: String = "",
    /** Official-style shield level 0–10; keeps weight >= level (0 = off). */
    val danmakuShieldLevel: Int = 0,
    val danmakuShowScroll: Boolean = true,
    val danmakuShowTop: Boolean = true,
    val danmakuShowBottom: Boolean = true,
    /** Per-author hash from the danmaku XML; never a real uid. */
    val danmakuBlockedUidHashes: Set<String> = emptySet(),
    /** 0 = unlimited. */
    val danmakuMaxOnScreen: Int = 0,
    /** Live danmaku has its own appearance; no blocked-word/max settings. */
    val liveDanmakuEnabled: Boolean = true,
    val liveDanmakuOpacity: Float = 0.9f,
    val liveDanmakuSpeed: Float = 1f,
    val liveDanmakuTextSize: Float = 16f,
    val liveDanmakuArea: Float = 1f,
    val isPgc: Boolean = false,
    /** null = still checking; false for logged-out or non-VIP. */
    val isVip: Boolean? = null,
    val isPreview: Boolean = false,
    val previewToast: String = "",
    val isLive: Boolean = false,
    val liveRoomId: Long = 0L,
    val liveDetail: LiveRoomDetail? = null,
    val liveQualities: List<QualityOption> = emptyList(),
    val liveQn: Int = 10000,
    val liveCandidateUrls: List<String> = emptyList(),
    val liveCandidateIndex: Int = 0,
    /** Opening/ending windows for the current page; empty when unmarked. */
    val skipRanges: List<PlaybackSkipRange> = emptyList(),
) {
    val hasNextLiveCandidate: Boolean
        get() = isLive && liveCandidateIndex + 1 < liveCandidateUrls.size
}

class PlayerViewModel(
    private val repository: BilibiliRepository = BilibiliRepository(),
    private val playbackProgressManager: PlaybackProgressManager = PlaybackProgressManager(
        BilibiliApp.instance.getSharedPreferences("bili_prefs", Context.MODE_PRIVATE)
    ),
    private val videoPreferenceManager: VideoPreferenceManager = VideoPreferenceManager(
        BilibiliApp.instance.getSharedPreferences("bili_prefs", Context.MODE_PRIVATE)
    ),
    private val danmakuPreferenceManager: DanmakuPreferenceManager = DanmakuPreferenceManager(
        BilibiliApp.instance.getSharedPreferences("bili_prefs", Context.MODE_PRIVATE)
    ),
    private val pendingReportManager: PendingReportManager = PendingReportManager(
        BilibiliApp.instance.getSharedPreferences("bili_prefs", Context.MODE_PRIVATE)
    )
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()
    private var videoDefaults = videoPreferenceManager.load()

    private var cachedDashData: DashData? = null
    private var vipJob: Job? = null
    private var lastVipStatus: Boolean? = null
    private var lastVipFetchAt: Long = 0L
    private var loadJob: Job? = null
    private var playUrlJob: Job? = null
    private var danmakuJob: Job? = null
    private var danmakuScheduleJob: Job? = null
    /** cid whose danmaku has already been requested; avoids refetch on retry. */
    private var danmakuCid: Long? = null
    private var liveJob: Job? = null
    /** player/wbi/v2 result shared by subtitles and cloud resume. */
    private var metaJob: Deferred<Result<PlaybackMeta>>? = null
    private val pgcEpisodeByCid = mutableMapOf<Long, PgcEpisode>()

    /** Danmaku XML for the next part, fetched shortly before auto-play. */
    private val prefetchedDanmaku = mutableMapOf<Long, List<DanmakuItem>>()
    private var prefetchKey: String? = null
    private var prefetchJob: Job? = null

    /** At most one automatic network downgrade per part/video. */
    private var autoDowngradeDone = false

    init {
        val saved = danmakuPreferenceManager.load()
        _uiState.value = _uiState.value.copy(
            danmakuEnabled = saved.enabled,
            danmakuOpacity = saved.opacity,
            danmakuSpeed = saved.speed,
            danmakuTextSize = saved.textSizeSp,
            danmakuArea = saved.area,
            danmakuStroke = saved.stroke,
            danmakuAllowOverlap = saved.allowOverlap,
            danmakuBlockedWords = saved.blockedWords,
            danmakuBlockedRegex = saved.blockedRegex,
            danmakuShieldLevel = saved.shieldLevel,
            danmakuShowScroll = saved.showScroll,
            danmakuShowTop = saved.showTop,
            danmakuShowBottom = saved.showBottom,
            danmakuBlockedUidHashes = saved.blockedUidHashes,
            danmakuMaxOnScreen = saved.maxOnScreen,
            liveDanmakuEnabled = saved.liveEnabled,
            liveDanmakuOpacity = saved.liveOpacity,
            liveDanmakuSpeed = saved.liveSpeed,
            liveDanmakuTextSize = saved.liveTextSizeSp,
            liveDanmakuArea = saved.liveArea,
            subtitleEnabled = videoDefaults.subtitleEnabled,
            subtitleTextSizeSp = videoDefaults.subtitleTextSizeSp,
            subtitleBackgroundAlpha = videoDefaults.subtitleBackgroundAlpha,
            subtitleBottomPaddingDp = videoDefaults.subtitleBottomPaddingDp,
        )
        viewModelScope.launch { repository.flushPendingReports(pendingReportManager) }
    }

    /** Re-read the Settings defaults; called when a new video is opened. */
    private fun applyVideoDefaults() {
        videoDefaults = videoPreferenceManager.load()
        _uiState.value = _uiState.value.copy(
            subtitleEnabled = videoDefaults.subtitleEnabled,
            subtitleTextSizeSp = videoDefaults.subtitleTextSizeSp,
            subtitleBackgroundAlpha = videoDefaults.subtitleBackgroundAlpha,
            subtitleBottomPaddingDp = videoDefaults.subtitleBottomPaddingDp,
            currentSubtitle = null,
            subtitleCues = emptyList(),
            subtitleOffsetX = 0f,
            subtitleOffsetY = 0f,
        )
    }

    /** A freshly created session state must carry the Settings defaults. */
    private fun PlayerUiState.withVideoDefaults(): PlayerUiState = copy(
        subtitleEnabled = videoDefaults.subtitleEnabled,
        subtitleTextSizeSp = videoDefaults.subtitleTextSizeSp,
        subtitleBackgroundAlpha = videoDefaults.subtitleBackgroundAlpha,
        subtitleBottomPaddingDp = videoDefaults.subtitleBottomPaddingDp,
    )

    private fun fetchVipStatus() {
        if (BilibiliApi.loginCookies.isBlank()) {
            _uiState.value = _uiState.value.copy(isVip = false)
            return
        }
        if (vipJob?.isActive == true) return
        val cached = lastVipStatus
        val now = System.currentTimeMillis()
        if (cached != null && now - lastVipFetchAt < VIP_CACHE_MS) {
            _uiState.value = _uiState.value.copy(isVip = cached)
            return
        }
        vipJob = viewModelScope.launch {
            repository.getNavInfo()
                .onSuccess { nav ->
                    lastVipStatus = nav.vipStatus == 1
                    lastVipFetchAt = System.currentTimeMillis()
                    _uiState.value = _uiState.value.copy(isVip = nav.vipStatus == 1)
                }
                .onFailure {
                    // Keep null on a transient failure: locking qualities for a
                    // VIP because /nav failed would be worse than letting the
                    // play-url call reject an unavailable stream.
                }
        }
    }

    fun load(bvid: String, cid: Long? = null, source: PlaybackSource = PlaybackSource.ONLINE) {
        Log.d(BilibiliApp.TAG, "PlayerVM: load bvid=$bvid cid=$cid source=$source")
        loadJob?.cancel()
        playUrlJob?.cancel()
        metaJob?.cancel()
        metaJob = null
        danmakuJob?.cancel()
        danmakuScheduleJob?.cancel()
        danmakuCid = null
        prefetchJob?.cancel()
        prefetchJob = null
        prefetchKey = null
        prefetchedDanmaku.clear()
        autoDowngradeDone = false
        liveJob?.cancel()
        cachedDashData = null
        loadJob = viewModelScope.launch {
            applyVideoDefaults()
            if (source == PlaybackSource.LOCAL) {
                // 下载会话：只查「已完成」的下载记录，离线可活；不碰网络
                val completed = DownloadManager.getInstance(BilibiliApp.instance)
                    .getDownloads()
                    .filter { it.bvid == bvid && it.status == DownloadInfo.STATUS_COMPLETED }
                    .sortedBy { it.page }
                if (completed.isEmpty()) {
                    _uiState.value = PlayerUiState(isLoading = false, error = "未找到本地下载")
                    return@launch
                }
                val pages = completed.map { VideoPage(cid = it.cid, page = it.page, part = it.part, duration = 0) }
                val current = completed.find { it.cid == cid } ?: completed.first()
                val currentPage = pages.find { it.cid == current.cid } ?: pages.first()
                val localFiles = completed.associate { it.cid to it.filePath }

                // Local subtitles live in private storage for SAF downloads
                // and next to the mp4 for legacy private-directory downloads.
                val (subTracks, subCuesMap) = loadLocalSubtitleTracks(
                    subtitleUris = current.subtitleUris,
                    videoPath = current.filePath,
                )
                val localDanmaku = loadLocalDanmaku(current.danmakuUri)

                val aid = current.aid
                val resumeMs = (playbackProgressManager.load(aid, current.cid) ?: 0L) * 1000L

                val enabled = videoDefaults.subtitleEnabled && subTracks.isNotEmpty()
                val currentSub = if (enabled) subTracks.firstOrNull() else null
                val cues = currentSub?.let { subCuesMap[it.lan] } ?: emptyList()
                Log.d(BilibiliApp.TAG, "LOCAL load: aid=$aid cid=${current.cid} resumeMs=$resumeMs subtitleEnabled=$enabled")

                _uiState.value = withCurrentDanmakuSettings(
                    PlayerUiState(
                        isLoading = false,
                        videoUrl = localVideoUrl(current.filePath),
                        pages = pages,
                        currentPage = currentPage,
                        title = completed.first().title,
                        shareUrl = "https://www.bilibili.com/video/$bvid",
                        isDash = false,
                        localFiles = localFiles,
                        localAid = aid,
                        availableSubtitles = subTracks,
                        currentSubtitle = currentSub,
                        subtitleCues = cues,
                        subtitleEnabled = enabled,
                        subtitleOffsetX = 0f,
                        subtitleOffsetY = 0f,
                        subtitleTextSizeSp = videoDefaults.subtitleTextSizeSp,
                        subtitleBackgroundAlpha = videoDefaults.subtitleBackgroundAlpha,
                        subtitleBottomPaddingDp = videoDefaults.subtitleBottomPaddingDp,
                        resumePositionMs = resumeMs,
                        danmaku = localDanmaku,
                    )
                )
                Log.d(BilibiliApp.TAG, "LOCAL load result: enabled=$enabled currentSub=${currentSub?.lan} subtitleEnabled=$enabled subTracks=${subTracks.size}")
                if (subTracks.isNotEmpty()) {
                    Log.d(BilibiliApp.TAG, "Local subtitles loaded: ${subTracks.size} tracks")
                }
                return@launch
            }

            // 在线会话：纯联网，localFiles 留空（不混本地文件）
            _uiState.value = withCurrentDanmakuSettings(
                PlayerUiState(isLoading = true).withVideoDefaults()
            )
            fetchVipStatus()

            repository.getVideoInfo(bvid)
                .onSuccess { info ->
                val pages = info.pages?.ifEmpty {
                    listOf(VideoPage(info.cid, 1, "", info.pages?.firstOrNull()?.duration ?: 0))
                } ?: listOf(VideoPage(info.cid, 1, "", 0))

                val firstPage = pages.first()

                val lastPageCid = playbackProgressManager.lastCid(info.aid)
                val startPage = cid?.let { pages.find { p -> p.cid == cid } }
                    ?: lastPageCid?.let { pages.find { p -> p.cid == it } }
                    ?: firstPage

                val resumeMs = (playbackProgressManager.load(info.aid, startPage.cid) ?: 0L) * 1000L

                _uiState.value = _uiState.value.copy(
                    videoInfo = info,
                    pages = pages,
                    currentPage = startPage,
                    title = info.title,
                    shareUrl = "https://www.bilibili.com/video/${info.bvid}",
                    resumePositionMs = resumeMs,
                    localFiles = emptyMap()
                )
                Log.d(BilibiliApp.TAG, "PlayerVM: resume aid=${info.aid} -> pageCid=${startPage.cid} resumeMs=${resumeMs}")
                loadPlaybackMeta(info.aid, startPage.cid)
                loadPlayUrlDash(bvid, startPage.cid)
            }
            .onFailure { e ->
                Log.e(BilibiliApp.TAG, "PlayerVM: load failed", e)
                _uiState.value = withCurrentDanmakuSettings(
                    PlayerUiState(isLoading = false, error = e.message ?: "加载失败")
                )
            }
        }
    }

    /**
     * Enter a live room. Metadata and play URL are fetched separately so a
     * quality change can reuse the cached room info and keep the old stream
     * visible until the new URL is ready.
     */
    fun loadLive(roomId: Long, qn: Int = 10000, refreshDetail: Boolean = true) {
        if (roomId <= 0L) return
        Log.d(BilibiliApp.TAG, "PlayerVM: loadLive roomId=$roomId qn=$qn refreshDetail=$refreshDetail")
        loadJob?.cancel()
        playUrlJob?.cancel()
        metaJob?.cancel()
        metaJob = null
        danmakuJob?.cancel()
        danmakuScheduleJob?.cancel()
        liveJob?.cancel()
        cachedDashData = null
        pgcEpisodeByCid.clear()

        val current = _uiState.value
        val cachedDetail = current.liveDetail?.takeIf { it.roomId == roomId }
        val sameRoom = cachedDetail != null && current.isLive
        _uiState.value = withCurrentDanmakuSettings(
            PlayerUiState(
                isLoading = true,
                isLive = true,
                liveRoomId = roomId,
                title = cachedDetail?.title.orEmpty(),
                // Keep the current frame while switching quality in the same room.
                videoUrl = current.videoUrl.takeIf { sameRoom },
                liveDetail = cachedDetail,
                liveQualities = current.liveQualities.takeIf { sameRoom }.orEmpty(),
                currentQuality = current.currentQuality.takeIf { sameRoom },
                liveQn = qn,
            )
        )

        liveJob = viewModelScope.launch {
            val cached = if (!refreshDetail) cachedDetail else null
            // Room detail (title/anchor/cover) and the play URL are independent.
            // Start both together and let the video URL update the surface as
            // soon as it arrives; the room card fills in separately.
            val detailDeferred = if (cached == null) {
                async { repository.getLiveRoomDetail(roomId) }
            } else {
                null
            }
            if (detailDeferred != null) {
                launch {
                    detailDeferred.await().onSuccess { detail ->
                        if (_uiState.value.liveRoomId == roomId) {
                            _uiState.value = _uiState.value.copy(
                                liveDetail = detail,
                                title = detail.title.ifBlank { _uiState.value.title },
                            )
                        }
                    }
                }
            }

            repository.getLivePlayUrl(roomId, qn)
                .onSuccess { play ->
                    if (_uiState.value.liveRoomId != roomId) return@onSuccess
                    val detail = _uiState.value.liveDetail ?: cached
                    val candidates = play.candidateUrls.ifEmpty {
                        listOfNotNull(play.url.takeIf { it.isNotBlank() })
                    }
                    val activeUrl = candidates.firstOrNull() ?: play.url
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = null,
                        isLive = true,
                        videoUrl = activeUrl,
                        videoInfo = null,
                        currentPage = null,
                        pages = emptyList(),
                        title = detail?.title.orEmpty().ifBlank { "直播间" },
                        liveDetail = detail,
                        liveQualities = play.qualities,
                        currentQuality = play.currentQuality,
                        liveQn = play.currentQuality?.quality ?: qn,
                        liveCandidateUrls = candidates,
                        liveCandidateIndex = 0,
                        isDash = false,
                        availableSubtitles = emptyList(),
                        currentSubtitle = null,
                        subtitleCues = emptyList(),
                        subtitleEnabled = false,
                        danmaku = emptyList(),
                        resumePositionMs = 0L,
                    )
                }
                .onFailure { error ->
                    if (_uiState.value.liveRoomId != roomId) return@onFailure
                    // The room card may explain an offline/ended room better
                    // than the play-url error. This only runs on failure, so it
                    // no longer delays startup.
                    val detail = cached
                        ?: detailDeferred?.await()?.getOrNull()
                        ?: _uiState.value.liveDetail
                    failLive(error.message ?: "直播地址加载失败", detail)
                }
        }
    }

    fun selectLiveQuality(qn: Int) {
        val state = _uiState.value
        val detail = state.liveDetail ?: return
        if (state.liveQn == qn && state.videoUrl != null) return
        loadLive(detail.roomId, qn, refreshDetail = false)
    }

    /** Reload metadata and play URL (retry button / stream error). */
    fun refreshLive() {
        val state = _uiState.value
        val roomId = state.liveRoomId.takeIf { it > 0L }
            ?: state.liveDetail?.roomId
            ?: return
        loadLive(roomId, state.liveQn, refreshDetail = true)
    }

    /** Switch immediately to the next live fallback candidate URL if one remains. */
    fun advanceLiveCandidate(): Boolean {
        val state = _uiState.value
        if (!state.isLive) return false
        val nextIndex = state.liveCandidateIndex + 1
        val nextUrl = state.liveCandidateUrls.getOrNull(nextIndex) ?: return false
        Log.w(
            BilibiliApp.TAG,
            "PlayerVM: live candidate fallback ${nextIndex + 1}/${state.liveCandidateUrls.size}",
        )
        _uiState.value = state.copy(
            isLoading = false,
            error = null,
            videoUrl = nextUrl,
            liveCandidateIndex = nextIndex,
        )
        return true
    }

    /** Poll viewer count / live status without touching playback. */
    fun refreshLiveDetail() {
        val roomId = _uiState.value.liveRoomId.takeIf { it > 0L }
            ?: _uiState.value.liveDetail?.roomId
            ?: return
        viewModelScope.launch {
            repository.getLiveRoomDetail(roomId).onSuccess { detail ->
                if (_uiState.value.isLive && _uiState.value.liveRoomId == roomId) {
                    _uiState.value = _uiState.value.copy(
                        liveDetail = detail,
                        title = detail.title.ifBlank { _uiState.value.title },
                    )
                }
            }
        }
    }

    private fun failLive(message: String, detail: LiveRoomDetail?) {
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            error = message,
            liveDetail = detail ?: _uiState.value.liveDetail,
        )
    }

    fun loadPgc(seasonId: Long, startEpId: Long? = null) {
        Log.d(BilibiliApp.TAG, "PlayerVM: loadPgc seasonId=$seasonId startEp=$startEpId")
        loadJob?.cancel()
        playUrlJob?.cancel()
        metaJob?.cancel()
        metaJob = null
        danmakuJob?.cancel()
        danmakuScheduleJob?.cancel()
        danmakuCid = null
        prefetchJob?.cancel()
        prefetchJob = null
        prefetchKey = null
        prefetchedDanmaku.clear()
        autoDowngradeDone = false
        liveJob?.cancel()
        cachedDashData = null
        pgcEpisodeByCid.clear()
        applyVideoDefaults()
        _uiState.value = withCurrentDanmakuSettings(
            PlayerUiState(isLoading = true, isPgc = true).withVideoDefaults()
        )
        fetchVipStatus()
        loadJob = viewModelScope.launch {
            repository.getPgcSeason(seasonId)
                .onSuccess { detail ->
                    val episodes = detail.episodes.orEmpty().filter { it.cid > 0 }
                    if (episodes.isEmpty()) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            title = detail.title,
                            error = "该番剧暂无可播放剧集（可能尚未开播或需要大会员）",
                        )
                        return@onSuccess
                    }
                    episodes.forEach { pgcEpisodeByCid[it.cid] = it }
                    val pages = episodes.mapIndexed { index, ep ->
                        VideoPage(
                            cid = ep.cid,
                            page = index + 1,
                            part = ep.longTitle.ifBlank { ep.title },
                            duration = ep.duration / 1000L,
                            badge = ep.badge,
                        )
                    }
                    val episode = startEpId?.let { id -> episodes.find { it.epId == id } }
                        ?: episodes.first()
                    val page = pages.find { it.cid == episode.cid } ?: pages.first()
                    val resumeMs = (playbackProgressManager.load(episode.aid, episode.cid) ?: 0L) * 1000L
                    _uiState.value = withCurrentDanmakuSettings(
                        PlayerUiState(
                            isLoading = true,
                            isPgc = true,
                            videoInfo = buildPgcVideoInfo(detail, episode),
                            pages = pages,
                            currentPage = page,
                            title = detail.title.ifBlank { episode.longTitle },
                            shareUrl = "https://www.bilibili.com/bangumi/play/ep${episode.epId}",
                            resumePositionMs = resumeMs,
                            skipRanges = episode.skip.toPlaybackSkipRanges(),
                        ).withVideoDefaults()
                    )
                    loadPlaybackMeta(episode.aid, episode.cid, applySubtitles = false)
                    loadPgcPlayUrl(episode)
                }
                .onFailure { e ->
                    Log.e(BilibiliApp.TAG, "PlayerVM: loadPgc failed", e)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message ?: "番剧加载失败",
                    )
                }
        }
    }

    private fun buildPgcVideoInfo(detail: PgcSeasonDetail, episode: PgcEpisode): VideoInfo {
        val owner = detail.upInfo
        val stat = detail.stat
        return VideoInfo(
            bvid = episode.bvid,
            aid = episode.aid,
            title = detail.title,
            pic = detail.cover,
            desc = detail.evaluate,
            owner = VideoOwner(
                mid = owner?.mid ?: 0,
                name = owner?.uname.orEmpty(),
                face = owner?.avatar.orEmpty(),
            ),
            stat = VideoStat(
                view = stat?.views ?: 0,
                like = stat?.likes ?: 0,
                favorite = stat?.favorites ?: 0,
                danmaku = stat?.danmakus ?: 0,
                reply = stat?.reply ?: 0,
            ),
            cid = episode.cid,
            tname = if (detail.type == 2) "影视" else "番剧",
        )
    }

    private fun loadPgcPlayUrl(episode: PgcEpisode, forceRefresh: Boolean = false) {
        playUrlJob?.cancel()
        playUrlJob = viewModelScope.launch {
            val pendingMeta = metaJob
            val playUrlDeferred = async {
                repository.getPgcPlayUrl(episode.epId, episode.cid, forceRefresh)
            }
            // Local progress already wins over the cloud position; waiting for
            // player/wbi in that case only delays the first frame.
            val meta = if (_uiState.value.resumePositionMs > 0L) {
                null
            } else {
                pendingMeta?.let { withTimeoutOrNull(META_WAIT_MS) { it.await() } }?.getOrNull()
            }
            playUrlDeferred.await()
                .onSuccess { playUrlInfo ->
                    if (_uiState.value.currentPage?.cid != episode.cid) return@onSuccess
                    applyCloudResume(meta?.lastPlayTimeMs ?: 0L, episode.cid, episode.duration)
                    applyPlayUrlData(playUrlInfo)
                }
                .onFailure { e ->
                    Log.e(BilibiliApp.TAG, "PlayerVM: loadPgcPlayUrl failed", e)
                    val message = e.message ?: "番剧播放链接加载失败"
                    val episodeBadge = episode.badge.orEmpty()
                    val badgeHint = if (
                        episodeBadge.contains("会员") && !message.contains("大会员")
                    ) {
                        "；该集为${episodeBadge}专享，请确认大会员状态"
                    } else {
                        ""
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = message + badgeHint,
                    )
                }
        }
    }

    fun selectPage(page: VideoPage) {
        // A new part gets its own rebuffer budget; keep prefetched danmaku
        // because it may belong to a different cid in the same video.
        autoDowngradeDone = false
        prefetchJob?.cancel()
        prefetchJob = null
        prefetchKey = null
        if (_uiState.value.isPgc) {
            val episode = pgcEpisodeByCid[page.cid] ?: return
            applyVideoDefaults()
            val info = _uiState.value.videoInfo
            val resumeMs = (playbackProgressManager.load(episode.aid, page.cid) ?: 0L) * 1000L
            _uiState.value = _uiState.value.copy(
                currentPage = page,
                resumePositionMs = resumeMs,
                isLoading = true,
                videoUrl = null,
                isPreview = false,
                previewToast = "",
                danmaku = emptyList(),
                shareUrl = "https://www.bilibili.com/bangumi/play/ep${episode.epId}",
                skipRanges = episode.skip.toPlaybackSkipRanges(),
                videoInfo = info?.copy(
                    bvid = episode.bvid,
                    aid = episode.aid,
                    cid = episode.cid,
                ),
            )
            playUrlJob?.cancel()
            loadPlaybackMeta(episode.aid, page.cid, applySubtitles = false)
            loadPgcPlayUrl(episode)
            return
        }
        // 本地已下载的分 P：直接切本地文件，不联网
        val localPath = _uiState.value.localFiles[page.cid]
        if (localPath != null) {
            Log.d(BilibiliApp.TAG, "PlayerVM: selectPage local page=${page.page} cid=${page.cid}")
            val downloadInfo = DownloadManager.getInstance(BilibiliApp.instance)
                .getDownloads()
                .find { it.cid == page.cid && it.status == DownloadInfo.STATUS_COMPLETED }
            val (subTracks, subCuesMap) = loadLocalSubtitleTracks(
                subtitleUris = downloadInfo?.subtitleUris,
                videoPath = localPath,
            )
            val aid = downloadInfo?.aid ?: _uiState.value.localAid
            val resumeMs = (playbackProgressManager.load(aid, page.cid) ?: 0L) * 1000L

            val enabled = _uiState.value.subtitleEnabled && subTracks.isNotEmpty()
            val currentSub = if (enabled) subTracks.firstOrNull() else null
            val cues = currentSub?.let { subCuesMap[it.lan] } ?: emptyList()
            Log.d(BilibiliApp.TAG, "selectPage LOCAL: aid=$aid cid=${page.cid} resumeMs=$resumeMs subtitleEnabled=$enabled")

            _uiState.value = _uiState.value.copy(
                currentPage = page,
                videoUrl = localVideoUrl(localPath),
                isDash = false,
                isLoading = false,
                resumePositionMs = resumeMs,
                localAid = aid,
                availableSubtitles = subTracks,
                currentSubtitle = currentSub,
                subtitleCues = cues,
                subtitleEnabled = enabled,
                subtitleOffsetX = 0f,
                subtitleOffsetY = 0f,
                danmaku = emptyList(),
                skipRanges = emptyList(),
            )
            loadLocalDanmakuAsync(downloadInfo?.danmakuUri)
            Log.d(BilibiliApp.TAG, "selectPage LOCAL result: enabled=$enabled currentSub=${currentSub?.lan} subtitleEnabled=$enabled subTracks=${subTracks.size}")
            return
        }

        val info = _uiState.value.videoInfo ?: return
        val bvid = info.bvid
        Log.d(BilibiliApp.TAG, "PlayerVM: selectPage page=${page.page} cid=${page.cid} part=${page.part}")

        // Resume this page's own progress (never inherit the previous page's position).
        val resumeMs = (playbackProgressManager.load(info.aid, page.cid) ?: 0L) * 1000L

        _uiState.value = _uiState.value.copy(
            currentPage = page,
            resumePositionMs = resumeMs,
            isLoading = true,
            videoUrl = null,
            danmaku = emptyList(),
            skipRanges = emptyList(),
        )
        playUrlJob?.cancel()
        loadPlaybackMeta(info.aid, page.cid)
        loadPlayUrlDash(bvid, page.cid)
    }

    /**
     * Warm the next part shortly before it auto-plays. The play URL call is
     * shared with the repository's short-lived cache; the danmaku XML is kept
     * here so the new part shows its opening danmaku without waiting for the
     * usual deferred fetch.
     */
    fun maybePrefetchNext(positionMs: Long, durationMs: Long) {
        val state = _uiState.value
        if (state.isLive || state.isPreview || state.isLoading) return
        // Local downloads already have every part on disk.
        if (state.localFiles.isNotEmpty() || state.videoInfo == null) return
        if (!AppSettings.autoPlayNext) return
        if (!shouldPrefetchNext(positionMs, durationMs)) return
        val pages = state.pages
        val index = pages.indexOfFirst { it.cid == state.currentPage?.cid }
        if (index < 0 || index >= pages.lastIndex) return
        val next = pages[index + 1]
        val key = "${state.isPgc}:${state.currentPage?.cid}->${next.cid}"
        if (prefetchKey == key) return
        prefetchKey = key
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (state.isPgc) {
                        val episode = pgcEpisodeByCid[next.cid] ?: return@withContext
                        repository.getPgcPlayUrl(episode.epId, next.cid)
                    } else {
                        val bvid = state.videoInfo?.bvid ?: return@withContext
                        repository.getPlayUrlDash(bvid, next.cid)
                    }
                    val items = repository.getDanmaku(next.cid).getOrNull()
                    // Only cache a non-empty list. A transient empty body
                    // would otherwise suppress the normal retry path when the
                    // next part starts.
                    if (!items.isNullOrEmpty()) {
                        synchronized(prefetchedDanmaku) {
                            prefetchedDanmaku[next.cid] = items
                        }
                        Log.d(
                            BilibiliApp.TAG,
                            "PlayerVM: prefetched next cid=${next.cid} danmaku=${items.size}",
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(BilibiliApp.TAG, "PlayerVM: prefetch next failed cid=${next.cid}", e)
            }
        }
    }

    /** Clear the current session when leaving the player. */
    fun reset() {
        loadJob?.cancel()
        playUrlJob?.cancel()
        metaJob?.cancel()
        metaJob = null
        danmakuJob?.cancel()
        danmakuScheduleJob?.cancel()
        danmakuCid = null
        prefetchJob?.cancel()
        prefetchJob = null
        prefetchKey = null
        prefetchedDanmaku.clear()
        autoDowngradeDone = false
        liveJob?.cancel()
        cachedDashData = null
        pgcEpisodeByCid.clear()
        _uiState.value = withCurrentDanmakuSettings(PlayerUiState(isLoading = false))
    }

    /**
     * Rebuilding [PlayerUiState] on load/reset must not wipe the user's global
     * danmaku appearance (and enabled) preference.
     */
    private fun localVideoUrl(path: String): String =
        if (path.startsWith("content://")) path else "file://$path"

    private fun loadLocalSubtitleTracks(
        subtitleUris: List<String>?,
        videoPath: String,
    ): Pair<List<SubtitleTrack>, Map<String, List<SubtitleCue>>> {
        val tracks = mutableListOf<SubtitleTrack>()
        val cues = mutableMapOf<String, List<SubtitleCue>>()
        val files = mutableListOf<File>()
        if (!subtitleUris.isNullOrEmpty()) {
            files += subtitleUris.map { File(it) }
        } else if (!videoPath.startsWith("content://")) {
            val videoFile = File(videoPath)
            val baseName = videoFile.nameWithoutExtension
            videoFile.parentFile?.listFiles()
                ?.filter { it.name.startsWith("${baseName}_") && it.name.endsWith(".json") }
                ?.let { files += it }
        }
        for (f in files) {
            if (!f.exists()) continue
            try {
                val body = Gson().fromJson(f.readText(), SubtitleBody::class.java)
                val name = f.name.removeSuffix(".json")
                val lang = name.substringAfterLast('_')
                if (lang.isBlank()) continue
                tracks += SubtitleTrack(
                    id = lang.hashCode().toLong(),
                    lan = lang,
                    lanDoc = lang,
                    subtitleUrl = f.absolutePath,
                    type = 0,
                    aiStatus = 0,
                )
                cues[lang] = body.body
            } catch (e: Exception) {
                Log.w(BilibiliApp.TAG, "Local subtitle parse failed: ${f.name}: ${e.message}")
            }
        }
        return tracks to cues
    }

    private suspend fun loadLocalDanmaku(path: String?): List<DanmakuItem> {
        if (path.isNullOrBlank()) return emptyList()
        return withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) emptyList() else repository.parseDanmakuXmlText(file.readText())
            }.getOrElse {
                Log.w(BilibiliApp.TAG, "Local danmaku parse failed: ${it.message}")
                emptyList()
            }
        }
    }

    private fun loadLocalDanmakuAsync(path: String?) {
        danmakuJob?.cancel()
        if (path.isNullOrBlank()) return
        danmakuJob = viewModelScope.launch {
            val items = loadLocalDanmaku(path)
            if (items.isNotEmpty()) {
                _uiState.value = _uiState.value.copy(danmaku = items)
            }
        }
    }

    private fun withCurrentDanmakuSettings(state: PlayerUiState): PlayerUiState {
        val current = _uiState.value
        return state.copy(
            danmakuEnabled = current.danmakuEnabled,
            danmakuOpacity = current.danmakuOpacity,
            danmakuSpeed = current.danmakuSpeed,
            danmakuTextSize = current.danmakuTextSize,
            danmakuArea = current.danmakuArea,
            danmakuStroke = current.danmakuStroke,
            danmakuAllowOverlap = current.danmakuAllowOverlap,
            danmakuBlockedWords = current.danmakuBlockedWords,
            danmakuBlockedRegex = current.danmakuBlockedRegex,
            danmakuShieldLevel = current.danmakuShieldLevel,
            danmakuShowScroll = current.danmakuShowScroll,
            danmakuShowTop = current.danmakuShowTop,
            danmakuShowBottom = current.danmakuShowBottom,
            danmakuBlockedUidHashes = current.danmakuBlockedUidHashes,
            danmakuMaxOnScreen = current.danmakuMaxOnScreen,
            liveDanmakuEnabled = current.liveDanmakuEnabled,
            liveDanmakuOpacity = current.liveDanmakuOpacity,
            liveDanmakuSpeed = current.liveDanmakuSpeed,
            liveDanmakuTextSize = current.liveDanmakuTextSize,
            liveDanmakuArea = current.liveDanmakuArea,
        )
    }

    fun toggleDanmaku() {
        setDanmakuEnabled(!_uiState.value.danmakuEnabled)
    }

    fun setDanmakuEnabled(enabled: Boolean) {
        updateDanmakuState { it.copy(danmakuEnabled = enabled) }
        // Re-enabling the switch is the most discoverable manual recovery when
        // a previous XML fetch failed; schedule a fresh load for the current
        // page instead of leaving an empty layer until the quality changes.
        if (enabled && _uiState.value.danmaku.isEmpty()) {
            scheduleDanmaku(_uiState.value.currentPage?.cid)
        }
    }

    fun setDanmakuOpacity(value: Float) {
        updateDanmakuState { it.copy(danmakuOpacity = value.coerceIn(0.2f, 1f)) }
    }

    fun setDanmakuSpeed(value: Float) {
        updateDanmakuState { it.copy(danmakuSpeed = value.coerceIn(0.5f, 2f)) }
    }

    fun setDanmakuTextSize(value: Float) {
        updateDanmakuState { it.copy(danmakuTextSize = value.coerceIn(12f, 24f)) }
    }

    fun setDanmakuArea(value: Float) {
        updateDanmakuState { it.copy(danmakuArea = value.coerceIn(0.25f, 1f)) }
    }

    fun setDanmakuStroke(value: Boolean) {
        updateDanmakuState { it.copy(danmakuStroke = value) }
    }

    fun setDanmakuAllowOverlap(value: Boolean) {
        updateDanmakuState { it.copy(danmakuAllowOverlap = value) }
    }

    fun setDanmakuBlockedWords(words: Set<String>) {
        val sanitized = words.map { it.trim() }.filter { it.isNotEmpty() }.take(50).toSet()
        updateDanmakuState { it.copy(danmakuBlockedWords = sanitized) }
    }

    fun setDanmakuBlockedRegex(raw: String) {
        updateDanmakuState { it.copy(danmakuBlockedRegex = raw.take(500)) }
    }

    fun setDanmakuShieldLevel(value: Int) {
        updateDanmakuState { it.copy(danmakuShieldLevel = value.coerceIn(0, 10)) }
    }

    fun setDanmakuShowScroll(enabled: Boolean) {
        updateDanmakuState { it.copy(danmakuShowScroll = enabled) }
    }

    fun setDanmakuShowTop(enabled: Boolean) {
        updateDanmakuState { it.copy(danmakuShowTop = enabled) }
    }

    fun setDanmakuShowBottom(enabled: Boolean) {
        updateDanmakuState { it.copy(danmakuShowBottom = enabled) }
    }

    fun toggleDanmakuBlockedUid(uidHash: String) {
        val hash = uidHash.trim()
        if (hash.isEmpty()) return
        val current = _uiState.value.danmakuBlockedUidHashes
        val next = if (hash in current) current - hash else current + hash
        updateDanmakuState { it.copy(danmakuBlockedUidHashes = next.take(200).toSet()) }
    }

    fun setDanmakuMaxOnScreen(value: Int) {
        updateDanmakuState { it.copy(danmakuMaxOnScreen = value.coerceIn(0, 200)) }
    }

    fun toggleLiveDanmaku() {
        setLiveDanmakuEnabled(!_uiState.value.liveDanmakuEnabled)
    }

    fun setLiveDanmakuEnabled(enabled: Boolean) {
        updateLiveDanmakuState { it.copy(liveDanmakuEnabled = enabled) }
    }

    fun setLiveDanmakuOpacity(value: Float) {
        updateLiveDanmakuState { it.copy(liveDanmakuOpacity = value.coerceIn(0.2f, 1f)) }
    }

    fun setLiveDanmakuSpeed(value: Float) {
        updateLiveDanmakuState { it.copy(liveDanmakuSpeed = value.coerceIn(0.5f, 2f)) }
    }

    fun setLiveDanmakuTextSize(value: Float) {
        updateLiveDanmakuState { it.copy(liveDanmakuTextSize = value.coerceIn(12f, 24f)) }
    }

    fun setLiveDanmakuArea(value: Float) {
        updateLiveDanmakuState { it.copy(liveDanmakuArea = value.coerceIn(0.25f, 1f)) }
    }

    private fun updateDanmakuState(transform: (PlayerUiState) -> PlayerUiState) {
        val next = transform(_uiState.value)
        _uiState.value = next
        saveDanmakuState(next)
    }

    private fun updateLiveDanmakuState(transform: (PlayerUiState) -> PlayerUiState) {
        val next = transform(_uiState.value)
        _uiState.value = next
        saveDanmakuState(next)
    }

    private fun saveDanmakuState(state: PlayerUiState) {
        danmakuPreferenceManager.save(
            DanmakuPreference(
                enabled = state.danmakuEnabled,
                opacity = state.danmakuOpacity,
                speed = state.danmakuSpeed,
                textSizeSp = state.danmakuTextSize,
                area = state.danmakuArea,
                stroke = state.danmakuStroke,
                allowOverlap = state.danmakuAllowOverlap,
                blockedWords = state.danmakuBlockedWords,
                blockedRegex = state.danmakuBlockedRegex,
                shieldLevel = state.danmakuShieldLevel,
                showScroll = state.danmakuShowScroll,
                showTop = state.danmakuShowTop,
                showBottom = state.danmakuShowBottom,
                blockedUidHashes = state.danmakuBlockedUidHashes,
                maxOnScreen = state.danmakuMaxOnScreen,
                liveEnabled = state.liveDanmakuEnabled,
                liveOpacity = state.liveDanmakuOpacity,
                liveSpeed = state.liveDanmakuSpeed,
                liveTextSizeSp = state.liveDanmakuTextSize,
                liveArea = state.liveDanmakuArea,
            )
        )
    }

    private fun loadDanmaku(cid: Long, clearFirst: Boolean = true) {
        danmakuJob?.cancel()
        // Prefetched XML is already parsed and must win over the normal fetch.
        // Consume it only when this cid is still the current page; a stale
        // call must not clear the page the user has already moved to.
        val prefetched = synchronized(prefetchedDanmaku) { prefetchedDanmaku[cid] }
        if (prefetched != null) {
            if (_uiState.value.currentPage?.cid == cid) {
                synchronized(prefetchedDanmaku) { prefetchedDanmaku.remove(cid) }
                danmakuCid = cid
                Log.i(BilibiliApp.TAG, "danmaku from prefetch cid=$cid size=${prefetched.size}")
                _uiState.value = _uiState.value.copy(danmaku = prefetched)
            }
            return
        }
        // A quality switch reloads the same cid. Keep the current list on
        // screen until the new one arrives; clearing it tore down the DFM view
        // and made all running danmaku disappear for a moment after start.
        val keepCurrent = danmakuCid == cid && _uiState.value.danmaku.isNotEmpty()
        danmakuCid = cid
        if (clearFirst && !keepCurrent) {
            _uiState.value = _uiState.value.copy(danmaku = emptyList())
        }
        danmakuJob = viewModelScope.launch {
            val firstResult = repository.getDanmaku(cid)
            var items = firstResult.getOrNull()
            // A successful empty body means the video really has no danmaku;
            // don't burn retries or refetch it on every first frame.
            val genuinelyEmpty = firstResult.isSuccess && items != null && items.isEmpty()
            // The XML endpoint occasionally answers with a transient error or
            // an empty body from one CDN node. Retry twice with a longer gap:
            // rapid video switching can leave the dm CDN briefly rate-limited,
            // and a single 1.2s retry usually lands inside the same window.
            if (!genuinelyEmpty && items.isNullOrEmpty() &&
                _uiState.value.currentPage?.cid == cid
            ) {
                delay(1_200L)
                if (_uiState.value.currentPage?.cid == cid) {
                    items = repository.getDanmaku(cid).getOrNull()
                }
            }
            if (!genuinelyEmpty && items.isNullOrEmpty() &&
                _uiState.value.currentPage?.cid == cid
            ) {
                delay(3_500L)
                if (_uiState.value.currentPage?.cid == cid) {
                    items = repository.getDanmaku(cid).getOrNull()
                }
            }
            if (!items.isNullOrEmpty() && _uiState.value.currentPage?.cid == cid) {
                Log.i(BilibiliApp.TAG, "danmaku loaded cid=$cid size=${items.size}")
                _uiState.value = _uiState.value.copy(danmaku = items)
            } else if (!genuinelyEmpty && danmakuCid == cid) {
                // Allow a later schedule (quality change, re-enabling danmaku)
                // to retry instead of treating this cid as already loaded.
                danmakuCid = null
            }
        }
    }

    /**
     * Last-resort recovery for an empty danmaku layer. Some entry paths can
     * finish loading the media without scheduling the XML fetch (or the
     * schedule is lost while switching videos); call this when playback is
     * actually active so the current cid is always attempted once.
     */
    fun ensureDanmakuLoaded() {
        val state = _uiState.value
        val cid = state.currentPage?.cid ?: return
        if (cid <= 0L) return
        if (state.danmaku.isNotEmpty()) return
        if (danmakuCid == cid) return
        if (danmakuJob?.isActive == true || danmakuScheduleJob?.isActive == true) return
        scheduleDanmaku(cid)
    }

    /** Re-fetch danmaku after sending, keeping the current list until the new one arrives. */
    fun refreshDanmaku() {
        val cid = _uiState.value.currentPage?.cid ?: return
        if (cid > 0L) loadDanmaku(cid, clearFirst = false)
    }

    /** Reload the current page's play URL without losing the video/page info. */
    fun reloadCurrent() {
        val bvid = _uiState.value.videoInfo?.bvid ?: return
        val cid = _uiState.value.currentPage?.cid ?: return
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            error = null,
            videoUrl = null
        )
        playUrlJob?.cancel()
        loadPlayUrlDash(bvid, cid, forceRefresh = true)
    }

    /**
     * Re-fetch the current stream after a transient source/CDN error.
     * UGC/PGC keep the current page and playback position; live returns to the
     * live edge. Local files have no URL to refresh and are handled by the
     * player controller's re-prepare path.
     */
    fun retryCurrentPlayback() {
        val state = _uiState.value
        when {
            state.isLive -> refreshLive()
            state.isPgc -> {
                val cid = state.currentPage?.cid ?: return
                val episode = pgcEpisodeByCid[cid] ?: return
                _uiState.value = state.copy(
                    isLoading = true,
                    error = null,
                    videoUrl = null,
                )
                playUrlJob?.cancel()
                loadPgcPlayUrl(episode, forceRefresh = true)
            }
            state.videoInfo?.bvid?.isNotBlank() == true -> reloadCurrent()
        }
    }

    fun selectQuality(quality: QualityOption) {
        // A deliberate pick resets the one-shot automatic network downgrade,
        // so a later sustained stall may step down again.
        if (applyQuality(quality)) autoDowngradeDone = false
    }

    private fun applyQuality(quality: QualityOption): Boolean {
        if (quality.quality == _uiState.value.currentQuality?.quality) return false
        if (quality.vipOnly && _uiState.value.isVip == false) return false
        Log.d(BilibiliApp.TAG, "PlayerVM: selectQuality qn=${quality.quality} desc=${quality.description}")

        val dash = cachedDashData ?: return false
        val videoStream = pickVideoStream(dash.video, quality.quality) ?: return false
        val audio = _uiState.value.currentAudio
            ?: _uiState.value.availableAudioTracks.firstOrNull()

        val url = videoStream.getUrl()
        _uiState.value = _uiState.value.copy(
            currentQuality = quality,
            videoUrl = url,
            dashVideo = videoStream,
            dashAudio = audio?.stream,
            currentAudio = audio,
            isDash = true
        )
        return true
    }

    /**
     * Sustained rebuffering: step down one ordinary network tier and tell the
     * user. Runs at most once per part; choosing a quality manually re-arms it.
     */
    fun autoDowngradeQuality(): Boolean {
        if (!AppSettings.autoDowngradeQuality) return false
        if (autoDowngradeDone) return false
        val state = _uiState.value
        if (state.isLive || state.isPreview) return false
        val current = state.currentQuality ?: return false
        val next = nextNetworkQuality(
            qualities = state.availableQualities,
            currentQn = current.quality,
            isVip = state.isVip,
        ) ?: return false
        autoDowngradeDone = true
        if (!applyQuality(next)) return false
        _uiState.value = _uiState.value.copy(
            qualityFallbackNotice = "网络不稳定，已自动降到 ${next.description}",
        )
        return true
    }

    fun selectAudio(track: AudioTrackOption) {
        if (!track.supported) {
            Log.w(BilibiliApp.TAG, "PlayerVM: audio track ${track.id} is unsupported on this device")
            return
        }
        if (track.id == _uiState.value.currentAudio?.id) return
        if (track.vipOnly && _uiState.value.isVip == false) return
        Log.d(BilibiliApp.TAG, "PlayerVM: selectAudio id=${track.id} label=${track.label}")
        _uiState.value = _uiState.value.copy(
            currentAudio = track,
            dashAudio = track.stream,
        )
    }

    /**
     * 4K/HDR may be advertised but undecodable on the target device. Step down
     * once to the highest non-4K/HDR tier the account can play.
     */
    fun fallbackFromUnsupportedQuality(): Boolean {
        val state = _uiState.value
        val current = state.currentQuality ?: return false
        if (current.quality < 120) return false
        val next = state.availableQualities
            .filter { it.quality <= 116 && it.quality < current.quality }
            .filter { !it.vipOnly || state.isVip != false }
            .maxByOrNull { it.quality } ?: return false
        applyQuality(next)
        val changed = _uiState.value.currentQuality?.quality != current.quality
        if (changed) {
            _uiState.value = _uiState.value.copy(
                qualityFallbackNotice = "无法解码 ${current.description}，已降到 ${next.description}",
            )
        }
        return changed
    }
    fun clearQualityFallbackNotice() {
        if (_uiState.value.qualityFallbackNotice != null) {
            _uiState.value = _uiState.value.copy(qualityFallbackNotice = null)
        }
    }

    fun reportProgress(aid: Long, cid: Long, progress: Long, duration: Long = 0L) {
        val loggedIn = BilibiliApi.loginCookies.isNotBlank()
        if (loggedIn) {
            val mid = BilibiliApi.parseSelfMid() ?: 0L
            viewModelScope.launch {
                // NonCancellable: exit-time reports must survive viewModelScope cancellation.
                val result = withContext(NonCancellable) {
                    repository.reportProgress(aid, cid, progress)
                }
                when (PendingReportLogic.queueAction(loggedIn = true, reportSuccess = result.isSuccess)) {
                    QueueAction.REMOVE -> pendingReportManager.remove(aid, cid, mid)
                    QueueAction.ADD -> pendingReportManager.add(aid, cid, progress, mid)
                    QueueAction.NONE -> {}
                }
            }
        }
        if (duration > 0) {
            playbackProgressManager.save(aid, cid, progress, duration)
            _uiState.value.videoInfo?.takeIf { it.aid == aid }?.let {
                cn.xfangfang.biliduo.data.local.ChannelWatchMarks.save(it.bvid, progress, duration)
            }
        }
    }

    private fun loadPlayUrlDash(bvid: String, cid: Long, forceRefresh: Boolean = false) {
        playUrlJob = viewModelScope.launch {
            // Metadata and play URL run in parallel; metadata only delays the
            // start when it answers within META_WAIT_MS.
            val pendingMeta = metaJob
            val playUrlDeferred = async { repository.getPlayUrlDash(bvid, cid, forceRefresh) }
            // Local progress already wins over the cloud position; waiting for
            // player/wbi in that case only delays the first frame.
            val meta = if (_uiState.value.resumePositionMs > 0L) {
                null
            } else {
                pendingMeta?.let { withTimeoutOrNull(META_WAIT_MS) { it.await() } }?.getOrNull()
            }
            playUrlDeferred.await()
                .onSuccess { playUrlInfo ->
                    Log.d(BilibiliApp.TAG, "PlayerVM: dash loaded, accept=${playUrlInfo.accept_quality}")
                    val durationMs = (_uiState.value.currentPage?.duration ?: 0L) * 1000L
                    applyCloudResume(meta?.lastPlayTimeMs ?: 0L, cid, durationMs)
                    applyPlayUrlData(playUrlInfo)
                }
                .onFailure { e ->
                    Log.e(BilibiliApp.TAG, "PlayerVM: loadPlayUrlDash failed", e)
                    val message = e.message ?: "加载播放链接失败"
                    val hint = if (_uiState.value.videoInfo?.isUpowerExclusive == true &&
                        !message.contains("充电")
                    ) {
                        "；该视频为充电专属，请先为 UP 主充电"
                    } else {
                        ""
                    }
                    _uiState.value = _uiState.value.copy(isLoading = false, error = message + hint)
                }
        }
    }

    private fun applyPlayUrlData(playUrlInfo: PlayUrlInfo) {
        val dash = playUrlInfo.dash
        if (dash != null) {
            cachedDashData = dash

            val qualities = buildQualityList(playUrlInfo, dash, _uiState.value.isPgc)
            val defaultQuality = pickDefaultQuality(
                qualities = qualities,
                preferredQn = videoDefaults.quality,
                isVip = _uiState.value.isVip,
            )
            val audioTracks = buildAudioTracks(dash)
            val defaultAudio = pickDefaultAudio(
                tracks = audioTracks,
                preferredId = videoDefaults.audioQuality,
                isVip = _uiState.value.isVip,
            )

            val videoStream = defaultQuality?.let { pickVideoStream(dash.video, it.quality) }
            val audioStream = defaultAudio?.stream

            val videoUrl = videoStream?.getUrl()
            val dashDurationMs = playUrlInfo.timelength.takeIf { it > 0L }
                ?: (dash.duration * 1000L).takeIf { it > 0L }
                ?: ((_uiState.value.currentPage?.duration ?: 0L) * 1000L)
            val dashMinBufferTimeSec = dash.minBufferTime.takeIf { it > 0.0 } ?: 1.5

            _uiState.value = _uiState.value.copy(
                videoUrl = videoUrl,
                availableQualities = qualities,
                currentQuality = defaultQuality,
                availableAudioTracks = audioTracks,
                currentAudio = defaultAudio,
                dashVideo = videoStream,
                dashAudio = audioStream,
                dashDurationMs = dashDurationMs,
                dashMinBufferTimeSec = dashMinBufferTimeSec,
                isDash = true,
                isLoading = false,
                isPreview = playUrlInfo.isPreview == 1,
                previewToast = playUrlInfo.previewToast.orEmpty(),
            )
            Log.d(BilibiliApp.TAG, "PlayerVM: default quality=${defaultQuality?.description}")
        } else {
            val url = playUrlInfo.durl?.firstOrNull()?.url
            if (url != null) {
                _uiState.value = _uiState.value.copy(
                    videoUrl = url,
                    isDash = false,
                    isLoading = false,
                    isPreview = playUrlInfo.isPreview == 1,
                    previewToast = playUrlInfo.previewToast.orEmpty(),
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "无法获取播放链接"
                )
            }
        }
        scheduleDanmaku(_uiState.value.currentPage?.cid)
    }

    /**
     * Danmaku is not needed for the first frame. Loading its XML immediately
     * competes with the video/audio segments, so wait until playback has had a
     * chance to start. Quality changes and retries keep the existing list.
     */
    private fun scheduleDanmaku(cid: Long?) {
        if (cid == null || cid <= 0L) return
        // Keep the current list on quality changes/retries of the same cid, but
        // never skip a new page just because the previous page had danmaku.
        if (danmakuCid == cid && _uiState.value.danmaku.isNotEmpty()) return
        danmakuScheduleJob?.cancel()
        danmakuScheduleJob = viewModelScope.launch {
            // A prefetched list is already in memory; show it immediately.
            val cached = synchronized(prefetchedDanmaku) {
                prefetchedDanmaku.containsKey(cid)
            }
            if (!cached) delay(DANMAKU_DEFER_MS)
            if (_uiState.value.currentPage?.cid == cid) loadDanmaku(cid)
        }
    }

    private fun buildQualityList(
        playUrlInfo: PlayUrlInfo,
        dash: DashData?,
        isPgc: Boolean,
    ): List<QualityOption> {
        val acceptQuality = playUrlInfo.accept_quality ?: return emptyList()
        val acceptDesc = playUrlInfo.accept_description ?: return emptyList()

        val all = acceptQuality.zip(acceptDesc).map { (q, desc) ->
            QualityOption(
                quality = q,
                description = desc,
                // UGC keeps 1080P free; 1080P+ and above need大会员. PGC
                // commonly locks 1080P as well.
                vipOnly = q >= 112 || (isPgc && q >= 80),
            )
        }
        // accept_quality 是账号/接口允许的画质，但 DASH 实际返回的 video 轨道
        // 可能更少（未登录、版权或编码不支持）。只保留有轨道的档位，避免
        // 默认选中 1080P+ 却实际播放 480P、chip 仍显示高画质。
        val availableIds = dash?.video?.map { it.id }?.toSet().orEmpty()
        if (availableIds.isEmpty()) return all
        return all.filter { it.quality in availableIds }.ifEmpty { all }
    }

    private fun pickVideoStream(videos: List<DashStream>?, targetQuality: Int): DashStream? {
        if (videos.isNullOrEmpty()) return null

        val matching = videos.filter { it.id == targetQuality }
        if (matching.isNotEmpty()) {
            return matching.minByOrNull { it.bandwidth } ?: matching.first()
        }

        val lower = videos.filter { it.id < targetQuality }
        if (lower.isNotEmpty()) {
            return lower.maxByOrNull { it.id } ?: lower.first()
        }

        return videos.minByOrNull { it.id }
    }

    private fun buildAudioTracks(dash: DashData): List<AudioTrackOption> {
        val byId = linkedMapOf<Int, DashStream>()
        dash.audio?.forEach { stream ->
            if (stream.id > 0) byId.putIfAbsent(stream.id, stream)
        }
        dash.dolby?.audio?.forEach { stream ->
            byId.putIfAbsent(30250, stream)
        }
        dash.flac?.audio?.let { stream ->
            byId.putIfAbsent(30251, stream)
        }
        val order = listOf(30251, 30250, 30280, 30232, 30216)
        val tracks = order.mapNotNull { id ->
            byId[id]?.let { stream ->
                AudioTrackOption(
                    id = id,
                    label = audioTrackLabel(id),
                    stream = stream,
                    vipOnly = id == 30251 || id == 30250,
                    supported = AudioCapabilities.supports(id, stream),
                )
            }
        }.toMutableList()
        byId.keys.filter { it !in order }.sortedDescending().forEach { id ->
            val stream = byId.getValue(id)
            tracks += AudioTrackOption(
                id = id,
                label = audioTrackLabel(id),
                stream = stream,
                supported = AudioCapabilities.supports(id, stream),
            )
        }
        return tracks
    }

    private fun audioTrackLabel(id: Int): String = when (id) {
        30251 -> "无损"
        30250 -> "杜比"
        30280 -> "192K"
        30232 -> "132K"
        30216 -> "64K"
        else -> "音轨 $id"
    }

    /**
     * Fetches player/v2 once for both subtitles and cloud resume. The play URL
     * job awaits the same deferred (bounded by [META_WAIT_MS]), so a cloud
     * position is known before the media source is prepared.
     */
    private fun loadPlaybackMeta(aid: Long, cid: Long, applySubtitles: Boolean = true) {
        metaJob?.cancel()
        metaJob = null
        if (aid <= 0L) return
        // PGC only needs cloud progress; guests have nothing to resume.
        if (!applySubtitles && BilibiliApi.loginCookies.isBlank()) return
        val job = viewModelScope.async { repository.getPlaybackMeta(aid, cid) }
        metaJob = job
        if (!applySubtitles) return
        viewModelScope.launch {
            val meta = job.await()
                .onFailure { e -> Log.e(BilibiliApp.TAG, "loadPlaybackMeta failed", e) }
                .getOrNull() ?: return@launch
            if (_uiState.value.currentPage?.cid != cid) return@launch
            applySubtitleTracks(aid, cid, meta.subtitleTracks)
            _uiState.value = _uiState.value.copy(
                skipRanges = meta.viewPoints.toPlaybackSkipRanges(),
            )
        }
    }

    private fun applyCloudResume(cloudMs: Long, cid: Long, durationMs: Long) {
        val state = _uiState.value
        if (state.currentPage?.cid != cid) return
        val position = pickResumePosition(state.resumePositionMs, cloudMs, durationMs)
        if (position == state.resumePositionMs) return
        Log.d(BilibiliApp.TAG, "PlayerVM: cloud resume cid=$cid position=$position")
        _uiState.value = state.copy(resumePositionMs = position)
    }

    private fun applySubtitleTracks(aid: Long, cid: Long, tracks: List<SubtitleTrack>) {
        Log.d(BilibiliApp.TAG, "loadSubtitles: aid=$aid cid=$cid ${tracks.size} tracks")
        val sortedTracks = tracks.sortedWith(
            compareBy<SubtitleTrack> { it.type }.thenBy { it.lan }
        )
        _uiState.value = _uiState.value.copy(availableSubtitles = sortedTracks)

        // Track/style are current-video only. On a new video the switch was
        // initialised from Settings; on a page switch keep the user's choice.
        if (_uiState.value.subtitleEnabled) {
            val currentLan = _uiState.value.currentSubtitle?.lan
            val next = sortedTracks.firstOrNull { it.lan == currentLan }
                ?: sortedTracks.firstOrNull()
            next?.let { selectSubtitle(it) }
        }
    }

    fun selectSubtitle(track: SubtitleTrack?) {
        val aid = _uiState.value.videoInfo?.aid ?: _uiState.value.localAid ?: 0L
        val cid = _uiState.value.currentPage?.cid ?: return
        Log.d(BilibiliApp.TAG, "selectSubtitle: track=${track?.lan} aid=$aid cid=$cid isLocal=${_uiState.value.videoInfo==null}")

        if (track == null) {
            _uiState.value = _uiState.value.copy(
                currentSubtitle = null,
                subtitleCues = emptyList(),
                subtitleEnabled = false
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            currentSubtitle = track,
            subtitleEnabled = true
        )

        viewModelScope.launch {
            try {
                val body = if (track.subtitleUrl.startsWith("/")) {
                    // Local file
                    val file = java.io.File(track.subtitleUrl)
                    if (file.exists()) {
                        com.google.gson.Gson().fromJson(file.readText(), SubtitleBody::class.java)
                    } else null
                } else {
                    repository.getSubtitleContent(track.subtitleUrl).getOrNull()
                }
                if (body != null) {
                    Log.d(BilibiliApp.TAG, "selectSubtitle: ${body.body.size} cues")
                    _uiState.value = _uiState.value.copy(subtitleCues = body.body)
                }
            } catch (e: Exception) {
                Log.e(BilibiliApp.TAG, "selectSubtitle failed", e)
            }
        }
    }

    fun toggleSubtitle() {
        val aid = _uiState.value.videoInfo?.aid ?: _uiState.value.localAid ?: return
        val cid = _uiState.value.currentPage?.cid ?: return
        val current = _uiState.value.currentSubtitle
        val enabled = _uiState.value.subtitleEnabled

        if (current == null) {
            val firstTrack = _uiState.value.availableSubtitles.firstOrNull()
            if (firstTrack != null) {
                selectSubtitle(firstTrack)
            }
        } else {
            val newEnabled = !enabled
            Log.d(BilibiliApp.TAG, "toggleSubtitle: aid=$aid cid=$cid current=${current.lan} enabled=$enabled -> newEnabled=$newEnabled")
            _uiState.value = _uiState.value.copy(subtitleEnabled = newEnabled)
        }
    }

    fun updateSubtitlePosition(offsetX: Float, offsetY: Float) {
        val aid = _uiState.value.videoInfo?.aid ?: _uiState.value.localAid
        val cid = _uiState.value.currentPage?.cid
        Log.d(BilibiliApp.TAG, "updateSubtitlePosition: aid=$aid cid=$cid offX=$offsetX offY=$offsetY")
        _uiState.value = _uiState.value.copy(
            subtitleOffsetX = offsetX,
            subtitleOffsetY = offsetY
        )
    }

    fun setSubtitleTextSize(textSizeSp: Float) {
        _uiState.value = _uiState.value.copy(subtitleTextSizeSp = textSizeSp)
    }

    fun setSubtitleBackgroundAlpha(alpha: Float) {
        _uiState.value = _uiState.value.copy(subtitleBackgroundAlpha = alpha)
    }

    fun setSubtitleBottomPadding(bottomPaddingDp: Int) {
        _uiState.value = _uiState.value.copy(subtitleBottomPaddingDp = bottomPaddingDp)
    }
}
