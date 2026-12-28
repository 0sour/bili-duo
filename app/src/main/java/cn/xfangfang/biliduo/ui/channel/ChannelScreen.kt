package cn.xfangfang.biliduo.ui.channel

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import cn.xfangfang.biliduo.ui.duo.rememberDuoReduceMotion
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import cn.xfangfang.biliduo.data.model.SeasonArchiveItem
import cn.xfangfang.biliduo.data.model.SeasonSummary
import cn.xfangfang.biliduo.data.model.SpaceAccInfo
import cn.xfangfang.biliduo.data.model.UserCardData
import cn.xfangfang.biliduo.data.model.UserVideoItem
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.ui.common.DuoConfirmOverlay
import cn.xfangfang.biliduo.ui.common.DuoIconAction
import cn.xfangfang.biliduo.ui.common.DuoPageHeader
import cn.xfangfang.biliduo.ui.common.DuoPalette
import cn.xfangfang.biliduo.ui.common.DuoPillButton
import cn.xfangfang.biliduo.ui.common.DuoSearchField
import cn.xfangfang.biliduo.ui.common.ScrollToTopFab
import cn.xfangfang.biliduo.ui.duo.requestPageFocus
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoPageFocusGate
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.duoPressEffect
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.duo.restoreDuoPageFocusLater
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.duo.duoTabCycling
import cn.xfangfang.biliduo.ui.detail.FollowAction
import cn.xfangfang.biliduo.ui.top.TopAmbientUi
import cn.xfangfang.biliduo.ui.top.TopGlyph
import cn.xfangfang.biliduo.ui.top.TopPersonUi
import cn.xfangfang.biliduo.ui.top.TopPreviewUi
import cn.xfangfang.biliduo.ui.detail.followActionForClick
import cn.xfangfang.biliduo.ui.detail.followButtonLabel
import cn.xfangfang.biliduo.ui.common.VideoCard
import cn.xfangfang.biliduo.ui.common.VideoCardSpec
import cn.xfangfang.biliduo.util.fixPic
import cn.xfangfang.biliduo.util.formatCount
import cn.xfangfang.biliduo.util.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateMapOf
import cn.xfangfang.biliduo.ui.duo.DuoSlidingIndicator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelScreen(
    mid: Long,
    onBack: () -> Unit,
    onVideoClick: (bvid: String) -> Unit,
    onVideoFocused: (TopPreviewUi) -> Unit = {},
    onTopPerson: (TopPersonUi) -> Unit = {},
    onFocusCleared: () -> Unit = {},
    onTopAmbient: (TopAmbientUi) -> Unit = {},
    session: DuoSessionViewModel? = null,
    viewModel: ChannelViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var isSearching by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showUnfollowConfirm by remember { mutableStateOf(false) }
    var profileFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val searchActionFocus = remember { FocusRequester() }
    val followFocus = remember { FocusRequester() }
    val firstVideoFocus = remember { FocusRequester() }
    val firstSeasonFocus = remember { FocusRequester() }
    val modeFocusers = remember { List(2) { FocusRequester() } }
    var focusContentOnModeShortcut by remember { mutableStateOf(false) }
    var modeShortcutEpoch by remember { mutableLongStateOf(-1L) }
    val initialVideoEpoch = remember { DuoFocusController.interactionEpoch() }
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val inSeason = uiState.viewMode == ChannelViewMode.SEASON_DETAIL
    val inSearch = isSearching || uiState.viewMode == ChannelViewMode.SEARCH
    RegisterDuoPrimaryFocus(
        "channel_primary",
        when (uiState.viewMode) {
            ChannelViewMode.SEASONS -> if (uiState.seasons.isNotEmpty()) firstSeasonFocus else modeFocusers[1]
            ChannelViewMode.VIDEOS -> if (uiState.videos.isNotEmpty()) firstVideoFocus else modeFocusers[0]
            else -> focusRequester
        },
    )

    fun channelPerson(): TopPersonUi = buildChannelPersonUi(
        mid = mid,
        info = uiState.spaceAccInfo,
        card = uiState.userCard,
        videos = uiState.videos,
        moments = uiState.moments,
    )

    LaunchedEffect(
        uiState.spaceAccInfo?.name,
        uiState.userCard?.follower,
        uiState.userCard?.archive_count,
        uiState.videos.size,
        uiState.moments.size,
        profileFocused,
    ) {
        if (profileFocused) onTopPerson(channelPerson())
    }

    fun closeUnfollowConfirm() {
        showUnfollowConfirm = false
        restoreDuoPageFocusLater(followFocus, scope)
    }

    LaunchedEffect(showUnfollowConfirm, inSeason, inSearch) {
        when {
            showUnfollowConfirm -> session?.setBackInterceptor {
                closeUnfollowConfirm()
                true
            }
            inSearch -> session?.setBackInterceptor {
                keyboardController?.hide()
                isSearching = false
                viewModel.clearSearch()
                true
            }
            inSeason -> session?.setBackInterceptor {
                viewModel.backFromSeason()
                true
            }
            else -> session?.setBackInterceptor(null)
        }
    }
    DisposableEffect(session) {
        onDispose { session?.setBackInterceptor(null) }
    }

    LaunchedEffect(mid) {
        viewModel.load(mid)
    }

    LaunchedEffect(isSearching) {
        if (isSearching) {
            searchQuery = ""
            // C: keep focus on the header search icon, not the input.
            requestDuoFocusWhenReady(searchActionFocus, DuoFocusController.interactionEpoch())
        }
    }

    DisposableEffect(Unit) {
        onDispose { onFocusCleared() }
    }

    // Initial load focuses the first video. L1/R1 tab switches move into the
    // list of the selected tab; direct chip activation keeps the chip ring.
    var videoKey by rememberSaveable(mid) { mutableStateOf<String?>(null) }
    var seasonKey by rememberSaveable(mid) { mutableStateOf<String?>(null) }
    var detailKey by rememberSaveable(mid) { mutableStateOf<String?>(null) }
    val lastFocusedChannelKey = when (uiState.viewMode) {
        ChannelViewMode.VIDEOS -> videoKey
        ChannelViewMode.SEASONS -> seasonKey
        ChannelViewMode.SEASON_DETAIL -> detailKey
        else -> null
    }
    var initialVideoFocusDone by remember { mutableStateOf(lastFocusedChannelKey != null) }
    LaunchedEffect(
        uiState.viewMode,
        uiState.isLoading,
        uiState.isLoadingSeasons,
        uiState.videos.size,
        uiState.seasons.size,
        focusContentOnModeShortcut,
    ) {
        if (focusContentOnModeShortcut) {
            if (uiState.isLoading || uiState.isLoadingSeasons) return@LaunchedEffect
            val target = when (uiState.viewMode) {
                ChannelViewMode.VIDEOS -> {
                    if (uiState.videos.isNotEmpty()) firstVideoFocus else modeFocusers[0]
                }
                ChannelViewMode.SEASONS -> {
                    if (uiState.seasons.isNotEmpty()) firstSeasonFocus else modeFocusers[1]
                }
                else -> return@LaunchedEffect
            }
            val epoch = if (modeShortcutEpoch >= 0L) {
                modeShortcutEpoch
            } else {
                DuoFocusController.interactionEpoch()
            }
            if (lastFocusedChannelKey == null) requestDuoFocusWhenReady(target, epoch)
            focusContentOnModeShortcut = false
            modeShortcutEpoch = -1L
            return@LaunchedEffect
        }
        if (!initialVideoFocusDone && uiState.viewMode == ChannelViewMode.VIDEOS &&
            !uiState.isLoading && uiState.videos.isNotEmpty()
        ) {
            requestDuoFocusWhenReady(firstVideoFocus, initialVideoEpoch)
            initialVideoFocusDone = true
        }
    }

    LaunchedEffect(uiState.spaceAccInfo?.name) {
        val name = uiState.spaceAccInfo?.name?.takeIf { it.isNotBlank() }
        onTopAmbient(
            TopAmbientUi(
                eyebrow = "SPACE / UP 主空间",
                title = name ?: "UP 主空间",
                subtitle = "下屏浏览视频与合集；确认键播放，返回键返回。",
                hint = "上屏只读 · 焦点视频显示预览",
                glyph = TopGlyph.PERSON,
            )
        )
    }

    BackHandler(enabled = inSeason || inSearch) {
        when {
            inSearch -> {
                isSearching = false
                viewModel.clearSearch()
            }
            inSeason -> viewModel.backFromSeason()
        }
    }
    BackHandler(showUnfollowConfirm) { closeUnfollowConfirm() }

    // L1/R1 mirror the 视频/合集 chips. Both directions toggle: with two tabs
    // there is no meaningful "further left/right" direction.
    val tabShortcut = if (
        uiState.viewMode == ChannelViewMode.VIDEOS || uiState.viewMode == ChannelViewMode.SEASONS
    ) {
        val other = if (uiState.viewMode == ChannelViewMode.SEASONS) {
            ChannelViewMode.VIDEOS
        } else {
            ChannelViewMode.SEASONS
        }
        Modifier.duoTabCycling(
            onPreviousTab = {
                modeShortcutEpoch = DuoFocusController.interactionEpoch()
                focusContentOnModeShortcut = true
                initialVideoFocusDone = true
                viewModel.switchMode(other)
            },
            onNextTab = {
                modeShortcutEpoch = DuoFocusController.interactionEpoch()
                focusContentOnModeShortcut = true
                initialVideoFocusDone = true
                viewModel.switchMode(other)
            },
        )
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DuoPalette.Bg)
            .then(tabShortcut),
    ) {
        DuoPageHeader(
            title = when {
                inSeason -> uiState.seasonMeta?.name ?: "合集"
                uiState.viewMode == ChannelViewMode.SEARCH -> "搜索结果"
                else -> "UP 主空间"
            },
            onBack = {
                when {
                    inSearch -> {
                        isSearching = false
                        viewModel.clearSearch()
                    }
                    inSeason -> viewModel.backFromSeason()
                    else -> onBack()
                }
            },
            actions = {
                if (!inSeason) {
                    DuoIconAction(
                        icon = if (isSearching) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (isSearching) "取消搜索" else "搜索",
                        tint = if (isSearching) DuoPalette.Pink else DuoPalette.Text,
                        modifier = Modifier.focusRequester(searchActionFocus),
                        onClick = {
                            if (isSearching) {
                                isSearching = false
                                if (uiState.viewMode == ChannelViewMode.SEARCH) {
                                    viewModel.clearSearch()
                                }
                            } else {
                                isSearching = true
                            }
                        },
                    )
                }
            },
        )
        if (isSearching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuoSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "搜索 UP 主视频 / 合集",
                    focusRequester = focusRequester,
                    modifier = Modifier.weight(1f),
                    onSubmit = {
                        if (searchQuery.isNotBlank()) {
                            isSearching = false
                            keyboardController?.hide()
                            viewModel.search(searchQuery.trim())
                        }
                    },
                    onClear = { searchQuery = "" },
                )
            }
        }

        val videosState = androidx.compose.runtime.key(mid) { rememberLazyListState() }
        val seasonsState = androidx.compose.runtime.key(mid) { rememberLazyListState() }
        val listState = when (uiState.viewMode) {
            ChannelViewMode.VIDEOS -> videosState
            ChannelViewMode.SEASONS -> seasonsState
            else -> androidx.compose.runtime.key(uiState.viewMode, uiState.searchKeyword) { rememberLazyListState() }
        }
        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
            ChannelBody(
                uiState = uiState,
                onVideoClick = onVideoClick,
                onRetry = { viewModel.retry() },
                onVideoFocused = { video ->
                    onVideoFocused(
                        TopPreviewUi(
                            bvid = video.bvid,
                            title = video.title,
                            coverUrl = video.pic,
                            ownerName = video.author.ifBlank { uiState.spaceAccInfo?.name.orEmpty() },
                            playCount = video.playCount,
                            danmakuCount = video.danmakuCount,
                            pubdate = video.pubdate,
                            duration = video.duration,
                            eyebrow = "● 空间视频 · 即将播放",
                            ownerLabel = "UP 主",
                        )
                    )
                },
                onProfileFocused = { focused ->
                    profileFocused = focused
                    if (focused) onTopPerson(channelPerson())
                },
                onSeasonClick = { seasonId, firstBvid ->
                    detailKey = null
                    viewModel.openSeason(seasonId, firstBvid)
                },
                onSwitchMode = { mode ->
                    initialVideoFocusDone = true
                    focusContentOnModeShortcut = false
                    viewModel.switchMode(mode)
                },
                onLoadMore = { viewModel.loadMore() },
                onToggleFollow = {
                    when (followActionForClick(uiState.isFollowed)) {
                        FollowAction.Follow -> viewModel.toggleFollow()
                        FollowAction.ConfirmUnfollow -> showUnfollowConfirm = true
                    }
                },
                followFocus = followFocus,
                firstVideoFocus = firstVideoFocus,
                firstSeasonFocus = firstSeasonFocus,
                modeFocusRequesters = modeFocusers,
                listState = listState,
                savedFocusKey = lastFocusedChannelKey,
                onFocusKey = {
                    when {
                        it.startsWith("video:") -> videoKey = it
                        it.startsWith("detail:") -> detailKey = it
                        else -> seasonKey = it
                    }
                },
                onRetrySeason = viewModel::retrySeason,
                modifier = Modifier.fillMaxSize()
            )
            ScrollToTopFab(listState = listState)
        }
    }

    if (showUnfollowConfirm) {
        val upName = uiState.spaceAccInfo?.name ?: ""
        DuoConfirmOverlay(
            title = "取消关注",
            message = "确定取消关注「$upName」？",
            confirmText = "确定",
            danger = true,
            onConfirm = {
                closeUnfollowConfirm()
                viewModel.toggleFollow()
            },
            onCancel = { closeUnfollowConfirm() },
            session = session,
        )
    }
}

@Composable
internal fun ChannelBody(
    uiState: ChannelUiState,
    onVideoClick: (bvid: String) -> Unit,
    onRetry: () -> Unit = {},
    onRetrySeason: () -> Unit = {},
    onVideoFocused: (UserVideoItem) -> Unit = {},
    onProfileFocused: (Boolean) -> Unit = {},
    onSeasonClick: (seasonId: Long, firstBvid: String?) -> Unit,
    onSwitchMode: (ChannelViewMode) -> Unit,
    onLoadMore: () -> Unit,
    onToggleFollow: () -> Unit,
    followFocus: FocusRequester? = null,
    firstVideoFocus: FocusRequester? = null,
    firstSeasonFocus: FocusRequester? = null,
    modeFocusRequesters: List<FocusRequester> = emptyList(),
    listState: LazyListState,
    savedFocusKey: String? = null,
    onFocusKey: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val itemFocuses = remember { mutableMapOf<String, FocusRequester>() }
    fun channelItemFocus(key: String): FocusRequester = itemFocuses.getOrPut(key) { FocusRequester() }
    var restoredSavedFocus by remember(listState) { mutableStateOf(savedFocusKey == null) }
    LaunchedEffect(
        uiState.viewMode,
        uiState.isLoading,
        uiState.isLoadingSeasons,
        uiState.videos.size,
        uiState.seasons.size,
        savedFocusKey,
        uiState.seasonVideos.size,
    ) {
        val key = savedFocusKey ?: return@LaunchedEffect
        if (restoredSavedFocus || DuoPageFocusGate.railLocked) return@LaunchedEffect
        if (uiState.viewMode == ChannelViewMode.SEASON_DETAIL && key.startsWith("detail:")) {
            val index = uiState.seasonVideos.indexOfFirst { "detail:" + it.bvid == key }
            if (index < 0) return@LaunchedEffect
            restoredSavedFocus = true
            val epoch = DuoFocusController.interactionEpoch()
            withFrameNanos { }
            if (epoch != DuoFocusController.interactionEpoch()) return@LaunchedEffect
            if (listState.layoutInfo.visibleItemsInfo.none { it.key == key.removePrefix("detail:") }) {
                listState.scrollToItem(index + 1)
            }
            requestDuoFocusWhenReady(channelItemFocus(key), epoch, maxFrames = 6)
            return@LaunchedEffect
        }
        val isVideo = key.startsWith("video:") &&
            uiState.viewMode == ChannelViewMode.VIDEOS &&
            !uiState.isLoading && uiState.videos.isNotEmpty()
        val isSeason = key.startsWith("season:") &&
            uiState.viewMode == ChannelViewMode.SEASONS &&
            !uiState.isLoadingSeasons && uiState.seasons.isNotEmpty()
        if (!isVideo && !isSeason) return@LaunchedEffect
        val index = if (isVideo) {
            uiState.videos.indexOfFirst { "video:${it.bvid}" == key }
        } else {
            uiState.seasons.indexOfFirst {
                "season:${it.meta?.seasonId ?: it.hashCode()}" == key
            }
        }
        restoredSavedFocus = true
        val lastIndex = if (isVideo) uiState.videos.lastIndex else uiState.seasons.lastIndex
        val restoreIndex = if (index >= 0) index else (listState.firstVisibleItemIndex - 1).coerceIn(0, lastIndex)
        if (restoreIndex > 0) {
            val restoreKey = when {
                index >= 0 -> key
                isVideo -> "video:" + uiState.videos[restoreIndex].bvid
                else -> uiState.seasons[restoreIndex].let { "season:" + (it.meta?.seasonId ?: it.hashCode()) }
            }
            val epoch = DuoFocusController.interactionEpoch()
            androidx.compose.runtime.withFrameNanos { }
            if (epoch != DuoFocusController.interactionEpoch()) return@LaunchedEffect
            val row = restoreIndex + 1 // section title precedes the rows
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == row }) {
                listState.scrollToItem(row)
            }
            requestDuoFocusWhenReady(channelItemFocus(restoreKey), epoch, maxFrames = 6)
        } else {
            val fallback = if (isVideo) firstVideoFocus else firstSeasonFocus
            if (fallback != null) {
                requestDuoFocusWhenReady(
                    fallback,
                    DuoFocusController.interactionEpoch(),
                    allowRailLocked = true,
                )
            }
        }
    }
    val nearBottom by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
    }

    LaunchedEffect(nearBottom, uiState.pageFailed, uiState.isLoading, uiState.hasMore, uiState.loadingMore, uiState.viewMode) {
        if (uiState.pageFailed || uiState.isLoading || uiState.videos.isEmpty()) return@LaunchedEffect
        if (uiState.viewMode == ChannelViewMode.VIDEOS && nearBottom && uiState.hasMore && !uiState.loadingMore) {
            delay(500)
            if (uiState.hasMore && !uiState.loadingMore) {
                onLoadMore()
            }
        }
    }

    val seasonsSelected = uiState.viewMode == ChannelViewMode.SEASONS ||
            uiState.viewMode == ChannelViewMode.SEASON_DETAIL

    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.spaceAccInfo?.name?.isNotBlank() == true) {
            val compact by remember(listState) {
                derivedStateOf { listState.firstVisibleItemIndex > 0 }
            }
            UpProfileCard(
                compact = compact,
                mid = uiState.mid,
                spaceAccInfo = uiState.spaceAccInfo,
                userCard = uiState.userCard,
                isLoggedIn = uiState.isLoggedIn,
                isFollowed = uiState.isFollowed,
                isTogglingFollow = uiState.isTogglingFollow,
                followStatusLoading = uiState.followStatusLoading,
                onToggleFollow = onToggleFollow,
                followFocus = followFocus,
                onFocusChanged = onProfileFocused,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp),
            )
        }

        if (uiState.viewMode == ChannelViewMode.VIDEOS || uiState.viewMode == ChannelViewMode.SEASONS) {
            Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                ChannelModeTabs(
                    videosSelected = !seasonsSelected,
                    videoCount = uiState.userCard?.archive_count?.takeIf { it > 0 }
                        ?: uiState.videos.size,
                    seasonCount = uiState.seasons.size.takeIf { uiState.seasons.isNotEmpty() },
                    focusRequesters = modeFocusRequesters,
                    onSelectVideos = { onSwitchMode(ChannelViewMode.VIDEOS) },
                    onSelectSeasons = { onSwitchMode(ChannelViewMode.SEASONS) },
                )
            }
        }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().weight(1f),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (uiState.viewMode) {
            ChannelViewMode.VIDEOS -> {
                when {
                    uiState.isLoading && uiState.videos.isEmpty() -> {
                        item(key = "vloading") {
                            Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(26.dp))
                            }
                        }
                    }
                    uiState.error != null && uiState.videos.isEmpty() -> {
                        item(key = "verror") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "视频加载失败",
                                    color = DuoPalette.Text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = uiState.error,
                                    color = DuoPalette.Tertiary,
                                    fontSize = 10.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "重试",
                                    color = DuoPalette.Pink,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .duoFocusRing(RoundedCornerShape(6.dp))
                                        .clip(RoundedCornerShape(6.dp))
                                        .duoClickable(onClick = onRetry)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    uiState.videos.isEmpty() -> {
                        item(key = "vempty") {
                            Text(
                                text = "该 UP 主暂无视频",
                                color = DuoPalette.Tertiary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 32.dp),
                            )
                        }
                    }
                    else -> {
                        item(key = "vheader") {
                            ChannelSectionHeader(
                                title = "视频",
                                meta = "共 ${uiState.userCard?.archive_count?.takeIf { it > 0 } ?: uiState.videos.size} 个",
                            )
                        }
                        itemsIndexed(uiState.videos, key = { _, video -> video.bvid }) { index, video ->
                            val itemKey = "video:${video.bvid}"
                            ChannelVideoCard(
                                video = video,
                                onClick = { onVideoClick(video.bvid) },
                                onFocus = {
                                    onFocusKey(itemKey)
                                    onVideoFocused(video)
                                },
                                focusRequester = if (index == 0) firstVideoFocus else channelItemFocus(itemKey),
                            )
                        }
                        item(key = "vbottom") {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                when {
                                    uiState.loadingMore -> CircularProgressIndicator(
                                        Modifier.size(24.dp),
                                        color = DuoPalette.Pink,
                                        strokeWidth = 2.dp,
                                    )
                                    uiState.hasMore -> TextButton(
                                        onClick = onLoadMore,
                                        modifier = Modifier.duoFocusRing(RoundedCornerShape(6.dp)),
                                    ) {
                                        Text(if (uiState.pageFailed) "加载失败 · 重试" else "加载更多", color = DuoPalette.Secondary, fontSize = 11.sp)
                                    }
                                    else -> Text(
                                        text = "已全部加载",
                                        color = DuoPalette.Tertiary,
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ChannelViewMode.SEASONS -> {
                if (uiState.isLoadingSeasons) {
                    item(key = "sloading") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), color = DuoPalette.Pink, strokeWidth = 2.dp)
                        }
                    }
                } else if (uiState.seasonError != null) {
                    item(key = "serror") {
                        TextButton(
                            onClick = onRetrySeason,
                            modifier = Modifier.duoFocusRing(RoundedCornerShape(6.dp)),
                        ) {
                            Text("合集加载失败 · 重试", color = DuoPalette.Pink)
                        }
                    }
                } else if (uiState.seasons.isEmpty()) {
                    item(key = "sempty") {
                        Text(
                            text = "该 UP 主暂无合集",
                            color = DuoPalette.Tertiary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    }
                } else {
                    item(key = "sheader") {
                        ChannelSectionHeader(title = "合集", meta = "共 ${uiState.seasons.size} 个")
                    }
                    itemsIndexed(
                        items = uiState.seasons,
                        key = { _, season -> season.meta?.seasonId ?: season.hashCode() },
                    ) { index, season ->
                        val itemKey = "season:${season.meta?.seasonId ?: season.hashCode()}"
                        SeasonCard(
                            season = season,
                            focusRequester = if (index == 0) firstSeasonFocus else channelItemFocus(itemKey),
                            onFocus = { onFocusKey(itemKey) },
                            onClick = {
                                season.meta?.seasonId?.let { id ->
                                    onSeasonClick(id, season.archives?.firstOrNull()?.bvid)
                                }
                            },
                        )
                    }
                }
            }

            ChannelViewMode.SEASON_DETAIL -> {
                if (uiState.isLoadingSeason) {
                    item(key = "sdloading") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), color = DuoPalette.Pink, strokeWidth = 2.dp)
                        }
                    }
                } else if (uiState.seasonError != null) {
                    item(key = "sderror") {
                        TextButton(
                            onClick = onRetrySeason,
                            modifier = Modifier.duoFocusRing(RoundedCornerShape(6.dp)),
                        ) {
                            Text("合集加载失败 · 重试", color = DuoPalette.Pink)
                        }
                    }
                } else if (uiState.seasonVideos.isEmpty()) {
                    item(key = "sdempty") {
                        Text(
                            text = "该合集暂无视频",
                            color = DuoPalette.Tertiary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    }
                } else {
                    item(key = "sdheader") {
                        ChannelSectionHeader(
                            title = "选集",
                            meta = "共 ${uiState.seasonMeta?.total ?: uiState.seasonVideos.size} 个视频",
                        )
                    }
                    items(uiState.seasonVideos, key = { it.bvid }) { item ->
                        val key = "detail:" + item.bvid
                        SeasonVideoRow(
                            item = item,
                            focusRequester = channelItemFocus(key),
                            onFocus = { onFocusKey(key) },
                            onClick = {
                                onFocusKey(key)
                                onVideoClick(item.bvid)
                            },
                        )
                    }
                }
            }

            ChannelViewMode.SEARCH -> {
                if (uiState.searching) {
                    item(key = "schloading") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), color = DuoPalette.Pink, strokeWidth = 2.dp)
                        }
                    }
                } else {
                    if (uiState.searchSeasons.isNotEmpty()) {
                        item(key = "sch_s_header") {
                            ChannelSectionHeader(
                                title = "合集",
                                meta = "${uiState.searchSeasons.size} 个",
                            )
                        }
                        items(uiState.searchSeasons, key = { "s_${it.meta?.seasonId ?: it.hashCode()}" }) { season ->
                            SeasonCard(season = season, onClick = {
                                season.meta?.seasonId?.let { id ->
                                    onSeasonClick(id, season.archives?.firstOrNull()?.bvid)
                                }
                            })
                        }
                    }
                    if (uiState.searchVideos.isNotEmpty()) {
                        item(key = "sch_v_header") {
                            ChannelSectionHeader(
                                title = "视频",
                                meta = "${uiState.searchVideos.size} 个",
                            )
                        }
                        items(uiState.searchVideos, key = { "v_${it.bvid}" }) { video ->
                            ChannelVideoCard(
                                video = video,
                                onClick = { onVideoClick(video.bvid) },
                                onFocus = { onVideoFocused(video) },
                            )
                        }
                    }
                    if (uiState.searchSeasons.isEmpty() && uiState.searchVideos.isEmpty()) {
                        item(key = "schempty") {
                            Text(
                                text = "未找到相关内容",
                                color = DuoPalette.Tertiary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ChannelSectionHeader(title: String, meta: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = DuoPalette.Text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = meta,
            color = DuoPalette.Tertiary,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun ChannelModeTabs(
    videosSelected: Boolean,
    videoCount: Int?,
    seasonCount: Int?,
    onSelectVideos: () -> Unit,
    onSelectSeasons: () -> Unit,
    focusRequesters: List<FocusRequester> = emptyList(),
) {
    val rects = remember { mutableStateMapOf<Int, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val selectedIndex = if (videosSelected) 0 else 1
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .onGloballyPositioned { origin = it.positionInRoot() }
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChannelModeTab(
                label = "视频",
                count = videoCount,
                selected = videosSelected,
                focusRequester = focusRequesters.getOrNull(0),
                modifier = Modifier.onGloballyPositioned { rects[0] = it.boundsInRoot() },
                onClick = onSelectVideos,
            )
            Spacer(Modifier.width(22.dp))
            ChannelModeTab(
                label = "合集",
                count = seasonCount,
                selected = !videosSelected,
                focusRequester = focusRequesters.getOrNull(1),
                modifier = Modifier.onGloballyPositioned { rects[1] = it.boundsInRoot() },
                onClick = onSelectSeasons,
            )
            Spacer(Modifier.weight(1f))
            Text(text = "L1 / R1 切换", color = DuoPalette.Tertiary, fontSize = 9.sp)
        }
        DuoSlidingIndicator(
            bounds = rects[selectedIndex],
            containerOrigin = origin,
            color = DuoPalette.Pink,
            modifier = Modifier.align(Alignment.TopStart),
            height = 2.dp,
            bottomInset = 0.dp,
        )
    }
}

@Composable
private fun ChannelModeTab(
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    val pressSource = remember { MutableInteractionSource() }
    val tabText by animateColorAsState(
        targetValue = if (selected) DuoPalette.Pink else DuoPalette.Secondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "channelTabText",
    )
    Row(
        modifier = modifier
            .height(34.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .duoFocusRing(RoundedCornerShape(6.dp))
            .duoPressEffect(pressSource)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = tabText,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
        if (count != null && count > 0) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = count.toString(),
                color = if (selected) DuoPalette.Pink.copy(alpha = 0.8f) else DuoPalette.Tertiary,
                fontSize = 9.sp,
            )
        }
    }
}

@Composable
internal fun UpProfileCard(
    compact: Boolean = false,
    mid: Long,
    spaceAccInfo: SpaceAccInfo,
    userCard: UserCardData?,
    isLoggedIn: Boolean = false,
    isFollowed: Boolean = false,
    isTogglingFollow: Boolean = false,
    followStatusLoading: Boolean = false,
    onToggleFollow: () -> Unit = {},
    followFocus: FocusRequester? = null,
    onFocusChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val fans = userCard?.follower ?: 0
    val archiveCount = userCard?.archive_count?.takeIf { it > 0 }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .duoFocusRing(RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(DuoPalette.Surface)
            .onFocusChanged { onFocusChanged(it.hasFocus) }
            .focusable()
            .animateContentSize(tween(if (rememberDuoReduceMotion()) 0 else DuoMotion.COLLAPSE_MS))
            .padding(horizontal = 14.dp, vertical = if (compact) 4.dp else 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(if (compact) 28.dp else 64.dp)
                    .clip(CircleShape)
                    .background(DuoPalette.SurfaceHigh)
                    .border(1.5.dp, DuoPalette.Pink.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (spaceAccInfo.face.isNotBlank()) {
                    AsyncImage(
                        model = fixPic(spaceAccInfo.face),
                        contentDescription = spaceAccInfo.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                } else {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = spaceAccInfo.name,
                        modifier = Modifier.size(30.dp),
                        tint = DuoPalette.Secondary,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = spaceAccInfo.name,
                        color = DuoPalette.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "UP 主",
                        color = DuoPalette.Pink,
                        fontSize = 8.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(DuoPalette.Pink.copy(alpha = 0.12f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                    if (isFollowed) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "已关注",
                            color = DuoPalette.Secondary,
                            fontSize = 8.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(DuoPalette.SurfaceHigh)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
                if (!compact) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "UID $mid",
                        color = DuoPalette.Tertiary,
                        fontSize = 9.sp,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = spaceAccInfo.sign.ifBlank { "这个 UP 主还没有填写签名。" },
                        color = DuoPalette.Secondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isLoggedIn) {
                Spacer(Modifier.width(10.dp))
                DuoPillButton(
                    text = if (followStatusLoading) "…" else followButtonLabel(isFollowed),
                    primary = !isFollowed,
                    enabled = !isTogglingFollow && !followStatusLoading,
                    focusRequester = followFocus,
                    onClick = onToggleFollow,
                )
            }
        }
        if (compact) return@Column
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProfileStat(value = formatCount(fans.toLong()), label = "粉丝")
            Spacer(Modifier.width(18.dp))
            Box(Modifier.width(1.dp).height(24.dp).background(DuoPalette.Outline))
            Spacer(Modifier.width(18.dp))
            ProfileStat(
                value = archiveCount?.let { formatCount(it.toLong()) } ?: "—",
                label = "视频",
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "选中资料卡 · 上屏动态/视频",
                color = DuoPalette.Tertiary,
                fontSize = 8.sp,
            )
        }
    }
}

@Composable
private fun ProfileStat(value: String, label: String) {
    Column {
        Text(
            text = value,
            color = DuoPalette.Text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            color = DuoPalette.Tertiary,
            fontSize = 8.sp,
        )
    }
}

@Composable
internal fun SeasonCard(
    season: SeasonSummary,
    focusRequester: FocusRequester? = null,
    onFocus: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val meta = season.meta
    val pressSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .duoFocusRing(RoundedCornerShape(10.dp))
            .duoPressEffect(pressSource)
            .clip(RoundedCornerShape(10.dp))
            .onFocusChanged { if (it.isFocused) onFocus?.invoke() }
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 112.dp, height = 63.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(DuoPalette.SurfaceHigh),
        ) {
            AsyncImage(
                model = fixPic(meta?.cover ?: ""),
                contentDescription = meta?.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = meta?.name ?: "合集",
                color = DuoPalette.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "共 ${meta?.total ?: 0} 个视频",
                color = DuoPalette.Tertiary,
                fontSize = 9.sp,
            )
        }
    }
}

@Composable
internal fun SeasonVideoRow(
    item: SeasonArchiveItem,
    focusRequester: FocusRequester,
    onFocus: () -> Unit,
    onClick: () -> Unit,
) {
    ChannelVideoRow(
        focusRequester = focusRequester,
        onFocus = onFocus,
        bvid = item.bvid,
        coverUrl = item.pic,
        title = item.title,
        playCount = item.stat?.view ?: 0,
        durationText = formatDuration(item.duration),
        pubdate = item.pubdate,
        onClick = onClick,
    )
}
