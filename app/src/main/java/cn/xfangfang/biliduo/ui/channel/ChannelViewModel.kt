package cn.xfangfang.biliduo.ui.channel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.xfangfang.biliduo.BilibiliApp
import cn.xfangfang.biliduo.data.api.BilibiliApi
import cn.xfangfang.biliduo.data.model.DynamicCardUi
import cn.xfangfang.biliduo.data.model.SeasonArchiveItem
import cn.xfangfang.biliduo.data.model.SeasonMeta
import cn.xfangfang.biliduo.data.model.SeasonSummary
import cn.xfangfang.biliduo.data.model.SpaceAccInfo
import cn.xfangfang.biliduo.data.model.UserCardData
import cn.xfangfang.biliduo.data.model.UserSpacePage
import cn.xfangfang.biliduo.data.model.UserVideoItem
import cn.xfangfang.biliduo.data.model.toCardUi
import cn.xfangfang.biliduo.data.repository.BilibiliRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

enum class ChannelViewMode { VIDEOS, SEASONS, SEASON_DETAIL, SEARCH }

data class ChannelUiState(
    val mid: Long = 0,
    val videos: List<UserVideoItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val currentPage: Int = 1,
    val hasMore: Boolean = true,
    val pageFailed: Boolean = false,
    val searching: Boolean = false,
    val loadingMore: Boolean = false,
    val spaceAccInfo: SpaceAccInfo? = null,
    val userCard: UserCardData? = null,
    val moments: List<DynamicCardUi> = emptyList(),
    val isLoggedIn: Boolean = false,
    val isFollowed: Boolean = false,
    val isTogglingFollow: Boolean = false,
    val followStatusLoading: Boolean = false,
    val viewMode: ChannelViewMode = ChannelViewMode.VIDEOS,
    val seasons: List<SeasonSummary> = emptyList(),
    val seasonVideos: List<SeasonArchiveItem> = emptyList(),
    val seasonMeta: SeasonMeta? = null,
    val isLoadingSeasons: Boolean = false,
    val isLoadingSeason: Boolean = false,
    val seasonError: String? = null,
    val searchKeyword: String = "",
    val searchVideos: List<UserVideoItem> = emptyList(),
    val searchSeasons: List<SeasonSummary> = emptyList(),
    val preSearchMode: ChannelViewMode = ChannelViewMode.VIDEOS
)

class ChannelViewModel(
    private val repository: BilibiliRepository = BilibiliRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChannelUiState())
    val uiState: StateFlow<ChannelUiState> = _uiState.asStateFlow()

    private var detailJob: Job? = null
    private var searchJob: Job? = null
    private var lastSeason: Pair<Long, String?>? = null

    fun retrySeason() {
        when (_uiState.value.viewMode) {
            ChannelViewMode.SEASONS -> loadSeasons()
            ChannelViewMode.SEASON_DETAIL -> lastSeason?.let { openSeason(it.first, it.second) }
            else -> Unit
        }
    }

    fun retry() {
        val mid = _uiState.value.mid
        if (mid == 0L) return
        _uiState.value = _uiState.value.copy(mid = 0L)
        load(mid)
    }

    fun load(mid: Long) {
        if (mid == _uiState.value.mid) return
        viewModelScope.coroutineContext.cancelChildren()
        lastSeason = null
        val isLoggedIn = BilibiliApi.loginCookies.isNotEmpty()
        Log.d(BilibiliApp.TAG, "ChannelVM: load mid=$mid isLoggedIn=$isLoggedIn")
        viewModelScope.launch {
            _uiState.value = ChannelUiState(
                mid = mid,
                isLoading = true,
                isLoggedIn = isLoggedIn,
                followStatusLoading = isLoggedIn
            )
            repository.getUserVideos(mid).also { ensureActive() }
                .onSuccess { (videos, page) ->
                    Log.d(BilibiliApp.TAG, "ChannelVM: loaded ${videos.size} videos")
                    val defaultInfo = videos.firstOrNull()?.let { video ->
                        SpaceAccInfo(
                            mid = video.mid,
                            name = video.author,
                            face = "",
                            sign = "",
                            attribute = 0
                        )
                    }
                    _uiState.value = _uiState.value.copy(
                        mid = mid,
                        videos = videos,
                        spaceAccInfo = defaultInfo,
                        isLoading = false,
                        currentPage = 1,
                        hasMore = page?.let { it.pn * it.ps < it.count } ?: false,
                        isLoggedIn = isLoggedIn
                    )
                }
                .onFailure { e ->
                    Log.e(BilibiliApp.TAG, "ChannelVM: load failed", e)
                    _uiState.value = _uiState.value.copy(error = e.message ?: "加载失败", isLoading = false)
                }
            // The profile and collections remain accessible even when videos fail.
            loadSpaceInfo(mid)
        }
    }

    private suspend fun loadSpaceInfo(mid: Long) {
        repository.getUserCard(mid).also { currentCoroutineContext().ensureActive() }
            .onSuccess { card ->
                val info = card.card?.let {
                    SpaceAccInfo(mid = it.mid, name = it.name, face = it.face, sign = it.sign, attribute = 0)
                }
                _uiState.value = _uiState.value.copy(
                    spaceAccInfo = info ?: _uiState.value.spaceAccInfo,
                    userCard = card,
                    isFollowed = card.following,
                    followStatusLoading = false
                )
            }
            .onFailure {
                Log.e(BilibiliApp.TAG, "ChannelVM: loadSpaceInfo failed", it)
            }
        repository.getDynamicSpaceFeed(mid).also { currentCoroutineContext().ensureActive() }
            .onSuccess { feed ->
                _uiState.value = _uiState.value.copy(
                    moments = feed.items.orEmpty()
                        .mapNotNull { it.toCardUi() }
                        .take(3)
                )
            }
            .onFailure {
                Log.d(BilibiliApp.TAG, "ChannelVM: load space dynamics failed: ${it.message}")
            }
        withContext(NonCancellable) {
            repository.checkRelation(mid)
        }.also { currentCoroutineContext().ensureActive() }
            .onSuccess { followed ->
                _uiState.value = _uiState.value.copy(
                    isFollowed = followed,
                    followStatusLoading = false
                )
            }
            .onFailure { e ->
                Log.e(BilibiliApp.TAG, "ChannelVM: checkRelation also failed", e)
                _uiState.value = _uiState.value.copy(followStatusLoading = false)
            }
    }

    fun toggleFollow() {
        val state = _uiState.value
        if (state.isTogglingFollow) return
        _uiState.value = state.copy(isTogglingFollow = true)
        viewModelScope.launch {
            val act = if (state.isFollowed) 2 else 1
            repository.modifyRelation(fid = state.mid, act = act).also { ensureActive() }
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        isFollowed = !state.isFollowed,
                        isTogglingFollow = false
                    )
                }
                .onFailure { e ->
                    Log.e(BilibiliApp.TAG, "ChannelVM: toggleFollow failed", e)
                    _uiState.value = _uiState.value.copy(isTogglingFollow = false)
                }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.error != null || state.loadingMore || !state.hasMore) return
        val nextPage = state.currentPage + 1
        viewModelScope.launch {
            _uiState.value = state.copy(loadingMore = true, pageFailed = false)
            repository.getUserVideos(state.mid, page = nextPage).also { ensureActive() }
                .onSuccess { (videos, page) ->
                    _uiState.value = _uiState.value.copy(
                        videos = (_uiState.value.videos + videos).distinctBy { it.bvid },
                        currentPage = nextPage,
                        hasMore = page?.let { it.pn * it.ps < it.count } ?: false,
                        loadingMore = false
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(loadingMore = false, pageFailed = true)
                }
        }
    }

    fun switchMode(mode: ChannelViewMode) {
        if (mode == _uiState.value.viewMode) return
        if (mode == ChannelViewMode.SEASONS &&
            _uiState.value.seasons.isEmpty() &&
            !_uiState.value.isLoadingSeasons
        ) {
            loadSeasons()
        }
        _uiState.value = _uiState.value.copy(viewMode = mode, seasonError = null)
    }

    private fun loadSeasons() {
        if (_uiState.value.isLoadingSeasons) return
        val mid = _uiState.value.mid
        _uiState.value = _uiState.value.copy(isLoadingSeasons = true, seasonError = null)
        viewModelScope.launch {
            val allSeasons = mutableListOf<SeasonSummary>()
            var page = 1
            var hasMore = true
            while (hasMore) {
                val result = repository.getSpaceSeasons(mid, page).also { ensureActive() }
                if (result.isFailure) {
                    _uiState.value = _uiState.value.copy(
                        isLoadingSeasons = false,
                        seasonError = result.exceptionOrNull()?.message ?: "加载失败"
                    )
                    return@launch
                }
                val seasons = result.getOrNull()?.itemsLists?.seasonsList ?: emptyList()
                allSeasons.addAll(seasons)
                hasMore = seasons.size >= 20
                page++
            }
            _uiState.value = _uiState.value.copy(seasons = allSeasons, isLoadingSeasons = false)
        }
    }

    fun openSeason(seasonId: Long, firstBvid: String? = null) {
        if (_uiState.value.isLoadingSeason && lastSeason?.first == seasonId) return
        detailJob?.cancel()
        lastSeason = seasonId to firstBvid
        val mid = _uiState.value.mid
        _uiState.value = _uiState.value.copy(
            viewMode = ChannelViewMode.SEASON_DETAIL,
            seasonVideos = emptyList(),
            seasonMeta = null,
            isLoadingSeason = true,
            seasonError = null
        )
        detailJob = viewModelScope.launch {
            if (!firstBvid.isNullOrBlank()) {
                repository.getSeasonArchivesViaView(firstBvid).also { ensureActive() }
                    .onSuccess { (videos, meta) ->
                        _uiState.value = _uiState.value.copy(
                            seasonVideos = videos,
                            seasonMeta = meta,
                            isLoadingSeason = false
                        )
                    }
                    .onFailure { e ->
                        _uiState.value = _uiState.value.copy(isLoadingSeason = false, seasonError = e.message ?: "加载失败")
                    }
            } else {
                repository.getSeasonArchives(mid, seasonId).also { ensureActive() }
                    .onSuccess { data ->
                        _uiState.value = _uiState.value.copy(
                            seasonVideos = data.archives ?: emptyList(),
                            seasonMeta = data.meta,
                            isLoadingSeason = false
                        )
                    }
                    .onFailure { e ->
                        _uiState.value = _uiState.value.copy(isLoadingSeason = false, seasonError = e.message ?: "加载失败")
                    }
            }
        }
    }

    fun backFromSeason() {
        detailJob?.cancel()
        _uiState.value = _uiState.value.copy(viewMode = ChannelViewMode.SEASONS, isLoadingSeason = false, seasonError = null)
    }

    fun search(keyword: String) {
        val kw = keyword.trim()
        if (kw.isBlank()) return
        val mid = _uiState.value.mid
        val pre = if (_uiState.value.viewMode == ChannelViewMode.SEARCH) {
            _uiState.value.preSearchMode
        } else {
            _uiState.value.viewMode
        }
        _uiState.value = _uiState.value.copy(
            viewMode = ChannelViewMode.SEARCH,
            searchKeyword = kw,
            preSearchMode = pre,
            searching = true
        )
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val vidResult = repository.searchChannelVideos(mid, kw).also { ensureActive() }
            val seasons = if (_uiState.value.seasons.isEmpty()) {
                repository.getSpaceSeasons(mid).also { ensureActive() }.getOrNull()?.itemsLists?.seasonsList ?: emptyList()
            } else {
                _uiState.value.seasons
            }
            val matchedSeasons = seasons.filter {
                it.meta?.name?.contains(kw, ignoreCase = true) == true
            }
            vidResult.onSuccess { (videos, _) ->
                _uiState.value = _uiState.value.copy(
                    searchVideos = videos,
                    searchSeasons = matchedSeasons,
                    searching = false
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(
                    searchVideos = emptyList(),
                    searchSeasons = matchedSeasons,
                    searching = false
                )
            }
        }
    }

    fun clearSearch() {
        if (_uiState.value.viewMode != ChannelViewMode.SEARCH) return
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            viewMode = _uiState.value.preSearchMode,
            searching = false,
            searchKeyword = "",
            searchVideos = emptyList(),
            searchSeasons = emptyList()
        )
    }
}
