@file:OptIn(ExperimentalComposeUiApi::class)

package cn.xfangfang.biliduo.ui.home

import android.widget.Toast
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import cn.xfangfang.biliduo.data.model.HomeTab
import cn.xfangfang.biliduo.data.local.GamepadStyleStore
import cn.xfangfang.biliduo.data.model.HomeVideoItem
import cn.xfangfang.biliduo.data.model.LiveAreaGroup
import cn.xfangfang.biliduo.data.model.LiveFollowedAnchor
import cn.xfangfang.biliduo.data.model.LiveRoomItem
import cn.xfangfang.biliduo.data.model.LiveSubArea
import cn.xfangfang.biliduo.data.model.PgcSeasonItem
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import cn.xfangfang.biliduo.ui.common.DuoPalette
import cn.xfangfang.biliduo.ui.duo.requestPageFocus
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoPageFocusGate
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.duo.GridFocusNavigator
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.duoPressEffect
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabContent
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabColumn
import cn.xfangfang.biliduo.ui.duo.duoShimmer
import cn.xfangfang.biliduo.ui.duo.rememberDuoShimmerProgress
import cn.xfangfang.biliduo.ui.duo.duoGridVertical
import cn.xfangfang.biliduo.ui.duo.duoTabCycling
import cn.xfangfang.biliduo.ui.duo.rememberGridFocusNavigator
import cn.xfangfang.biliduo.ui.top.TopAmbientUi
import cn.xfangfang.biliduo.ui.top.TopGlyph
import cn.xfangfang.biliduo.ui.top.TopPreviewUi
import cn.xfangfang.biliduo.util.fixPic
import cn.xfangfang.biliduo.util.formatCount
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateMapOf
import cn.xfangfang.biliduo.ui.duo.DuoSlidingIndicator
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import cn.xfangfang.biliduo.ui.duo.DuoFilterLeadIcon
import cn.xfangfang.biliduo.ui.duo.DuoFilterRailSurface
import androidx.compose.ui.layout.onSizeChanged

private val HomeBg: Color @Composable get() = DuoTheme.colors.bg
private val HomeCardBg: Color @Composable get() = DuoTheme.colors.surface1
private val HomeText: Color @Composable get() = DuoTheme.colors.text
private val HomeSecondary: Color @Composable get() = DuoTheme.colors.secondary
private val HomePink: Color @Composable get() = DuoTheme.colors.pinkInk

// The ring is drawn outside the card, so list focus scrolling must leave this
// much transparent space inside the focus target. Otherwise bring-into-view
// aligns the card itself to the viewport edge and clips the ring.
private val CardFocusClearance = 7.dp

/** Direct tab activation keeps the tab ring; L1/R1 moves into the content. */
private enum class TabFocusTarget { TAB, CONTENT }

/**
 * Where focus goes after a refresh finishes. Y/refresh-key keeps the card the
 * user was on; activating the header refresh button moves to the first card.
 */
private enum class RefreshFocusMode { NONE, FIRST_CARD }

@Composable
fun HomeScreen(
    onVideoClick: (String) -> Unit,
    onPgcClick: (Long) -> Unit = {},
    onPgcIndexClick: (Int) -> Unit = {},
    onPgcTimelineClick: () -> Unit = {},
    onLiveClick: (Long) -> Unit = {},
    onVideoFocused: (TopPreviewUi) -> Unit = {},
    onFocusCleared: () -> Unit = {},
    onTopAmbient: (TopAmbientUi) -> Unit = {},
    session: DuoSessionViewModel? = null,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val gamepadStyle by GamepadStyleStore.style.collectAsState()
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val pgcGridState = rememberLazyGridState()
    val firstFocus = remember { FocusRequester() }
    val videoNavigator = rememberGridFocusNavigator(3, gridState, firstFocus)
    val liveNavigator = rememberGridFocusNavigator(2, gridState, firstFocus)
    val pgcNavigator = rememberGridFocusNavigator(4, pgcGridState, firstFocus)
    var lastTabName by rememberSaveable { mutableStateOf<String?>(null) }
    var lastFocusedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var refreshFocusMode by remember { mutableStateOf(RefreshFocusMode.NONE) }
    var refreshHadLoading by remember { mutableStateOf(false) }
    var focusedRecommendItem by remember { mutableStateOf<HomeVideoItem?>(null) }
    var dislikeTarget by remember { mutableStateOf<HomeVideoItem?>(null) }
    var dislikeOriginIndex by remember { mutableIntStateOf(-1) }
    var pendingDislikeFocus by remember { mutableStateOf<Int?>(null) }
    val tabFocuses = remember { List(HomeTab.entries.size) { FocusRequester() } }
    val refreshFocus = remember { FocusRequester() }
    val indexFocus = remember { FocusRequester() }
    val timelineFocus = remember { FocusRequester() }
    val areaFocus = remember { FocusRequester() }
    val followedFocus = remember { FocusRequester() }
    val followedFocusers = remember(state.liveFollowed) {
        List(state.liveFollowed.size) { index ->
            if (index == 0) followedFocus else FocusRequester()
        }
    }
    val subAreaFocus = remember { FocusRequester() }
    val areaFocusers = remember(state.liveAreas) {
        List(state.liveAreas.size) { FocusRequester() }
    }
    val subAreaFocusers = remember(state.liveAreaId, state.liveAreas) {
        val count = state.liveAreas.firstOrNull { it.id == state.liveAreaId }
            ?.subAreas?.size ?: 0
        List(count) { FocusRequester() }
    }
    val entryEpoch = remember { DuoFocusController.interactionEpoch() }
    var pendingAreaFocus by remember { mutableStateOf(false) }
    var pendingAreaEpoch by remember { mutableLongStateOf(-1L) }
    val rankingFocusers = remember(homeRankingAreas.size) {
        List(homeRankingAreas.size) { FocusRequester() }
    }
    var pendingRankingFocus by remember { mutableStateOf(false) }
    var pendingRankingEpoch by remember { mutableLongStateOf(-1L) }

    LaunchedEffect(state.rankingRid, pendingRankingFocus) {
        if (!pendingRankingFocus) return@LaunchedEffect
        val epoch = if (pendingRankingEpoch >= 0L) {
            pendingRankingEpoch
        } else {
            entryEpoch
        }
        val index = homeRankingAreas.indexOfFirst { it.rid == state.rankingRid }
        requestDuoFocusWhenReady(rankingFocusers.getOrNull(index), epoch)
        pendingRankingFocus = false
        pendingRankingEpoch = -1L
    }

    LaunchedEffect(state.liveAreaId, pendingAreaFocus) {
        if (!pendingAreaFocus) return@LaunchedEffect
        val epoch = if (pendingAreaEpoch >= 0L) {
            pendingAreaEpoch
        } else {
            entryEpoch
        }
        val target = if (state.liveAreaId == 0) {
            areaFocus
        } else {
            val index = state.liveAreas.indexOfFirst { it.id == state.liveAreaId }
            areaFocusers.getOrNull(index)
        }
        requestDuoFocusWhenReady(target, epoch)
        pendingAreaFocus = false
        pendingAreaEpoch = -1L
    }
    var tabFocusTarget by remember { mutableStateOf<TabFocusTarget?>(TabFocusTarget.CONTENT) }
    var pendingTabEpoch by remember { mutableLongStateOf(-1L) }
    var refreshEpoch by remember { mutableLongStateOf(-1L) }
    var pendingDislikeEpoch by remember { mutableLongStateOf(-1L) }
    val isPgc = state.tab.isPgc
    val isLive = state.tab.isLive
    val itemsEmpty = when {
        isLive -> state.liveItems.isEmpty()
        isPgc -> state.pgcItems.isEmpty()
        else -> state.items.isEmpty()
    }
    val firstKey = when {
        isLive -> state.liveItems.firstOrNull()?.roomId
        isPgc -> state.pgcItems.firstOrNull()?.seasonId
        else -> state.items.firstOrNull()?.bvid
    }

    // The rail's Right key and async loads use this explicit primary target.
    RegisterDuoPrimaryFocus("home_primary", if (itemsEmpty) refreshFocus else firstFocus)

    LaunchedEffect(state.tab) {
        onTopAmbient(homeTabAmbient(state.tab))
        if (lastTabName != state.tab.name) {
            val changed = lastTabName != null
            lastTabName = state.tab.name
            if (changed) {
                lastFocusedKey = null
                focusedRecommendItem = null
                runCatching { gridState.scrollToItem(0) }
                runCatching { pgcGridState.scrollToItem(0) }
            }
        }
    }
    LaunchedEffect(itemsEmpty, state.isLoading, state.error) {
        if (itemsEmpty && !state.isLoading) {
            onTopAmbient(homeEmptyAmbient(state.tab, state.error))
        }
    }

    LaunchedEffect(state.tab, firstKey, state.liveFollowed.size, itemsEmpty, tabFocusTarget) {
        if (itemsEmpty || tabFocusTarget != TabFocusTarget.CONTENT) return@LaunchedEffect
        if (DuoPageFocusGate.railLocked) {
            // The rail still owns focus; pressing Right will call the
            // explicitly registered primary instead of geometry search.
            tabFocusTarget = null
            pendingTabEpoch = -1L
            return@LaunchedEffect
        }
        val epoch = if (pendingTabEpoch >= 0L) {
            pendingTabEpoch
        } else {
            entryEpoch
        }
        val savedKey = lastFocusedKey
        val savedIndex = when {
            isLive -> savedKey?.removePrefix("live:")?.toLongOrNull()?.let { id ->
                state.liveItems.indexOfFirst { it.roomId == id }
            } ?: -1
            isPgc -> savedKey?.removePrefix("pgc:")?.toLongOrNull()?.let { id ->
                state.pgcItems.indexOfFirst { it.seasonId == id }
            } ?: -1
            else -> savedKey?.removePrefix("video:")?.let { bvid ->
                state.items.indexOfFirst { it.bvid == bvid }
            } ?: -1
        }
        val followedIndex = if (isLive && savedKey?.startsWith("followed:") == true) {
            val parts = savedKey.split(':', limit = 3)
            val uid = parts.getOrNull(1)?.toLongOrNull()
            val roomId = parts.getOrNull(2)?.toLongOrNull()
            state.liveFollowed.indexOfFirst { it.uid == uid && it.roomId == roomId }
        } else {
            -1
        }
        when {
            followedIndex >= 0 -> {
                requestDuoFocusWhenReady(followedFocusers.getOrNull(followedIndex), epoch)
            }
            savedIndex > 0 && isLive -> liveNavigator.focus(savedIndex, state.liveItems.size)
            savedIndex > 0 && isPgc -> pgcNavigator.focus(savedIndex, state.pgcItems.size)
            savedIndex > 0 -> videoNavigator.focus(savedIndex, state.items.size)
            else -> requestDuoFocusWhenReady(firstFocus, epoch)
        }
        pendingTabEpoch = -1L
        tabFocusTarget = null
    }
    LaunchedEffect(state.tab, tabFocusTarget, state.isLoading) {
        // A directly activated tab owns focus. Keep the marker through the
        // async load, then drop it so later pagination/refreshes do not pull
        // focus into content. Frame-based fallback avoids a fixed 220ms wait.
        if (tabFocusTarget != TabFocusTarget.TAB) return@LaunchedEffect
        if (state.isLoading) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        if (tabFocusTarget == TabFocusTarget.TAB && !state.isLoading) {
            tabFocusTarget = null
        }
    }

    // A refresh replaces the whole feed. Return to the top and put the ring on
    // the first card once the new list is in place; keep neither the old
    // scroll offset nor the refresh button.
    LaunchedEffect(state.isLoading, refreshFocusMode) {
        if (refreshFocusMode == RefreshFocusMode.NONE) return@LaunchedEffect
        if (state.isLoading) {
            refreshHadLoading = true
            return@LaunchedEffect
        }
        if (!refreshHadLoading) return@LaunchedEffect
        val epoch = if (refreshEpoch >= 0L) {
            refreshEpoch
        } else {
            entryEpoch
        }
        // Requesting focus on an off-screen first card used to fail silently,
        // leaving the old scroll offset and no ring. Reset the active grid to
        // the top first, then focus the first row once it composes.
        runCatching {
            if (isPgc) pgcGridState.scrollToItem(0) else gridState.scrollToItem(0)
        }
        val hasItems = when {
            isLive -> state.liveItems.isNotEmpty()
            isPgc -> state.pgcItems.isNotEmpty()
            else -> state.items.isNotEmpty()
        }
        if (hasItems) requestDuoFocusWhenReady(firstFocus, epoch)
        refreshHadLoading = false
        refreshFocusMode = RefreshFocusMode.NONE
        refreshEpoch = -1L
    }

    // SELECT on a focused recommend card opens "not interested". The hint only
    // appears while a card actually owns focus.
    DisposableEffect(session, state.tab, focusedRecommendItem?.bvid, dislikeTarget, gamepadStyle) {
        when {
            session == null -> Unit
            dislikeTarget != null ->
                session.setHintOverride(
                    "${gamepadStyle.confirmLabel} 选择理由 · ${gamepadStyle.backLabel} 取消"
                )
            state.tab == HomeTab.RECOMMEND && focusedRecommendItem != null ->
                session.setHintOverride(
                    "SELECT 不感兴趣 · ${gamepadStyle.actionLabel} 刷新 · L1/R1 切标签"
                )
            else -> session.setHintOverride(null)
        }
        onDispose { session?.setHintOverride(null) }
    }

    DisposableEffect(session, dislikeTarget) {
        if (session != null && dislikeTarget != null) {
            session.setBackInterceptor {
                dislikeTarget = null
                pendingDislikeEpoch = DuoFocusController.interactionEpoch()
                pendingDislikeFocus = dislikeOriginIndex
                true
            }
        }
        onDispose { session?.setBackInterceptor(null) }
    }

    LaunchedEffect(pendingDislikeFocus, state.items) {
        val index = pendingDislikeFocus ?: return@LaunchedEffect
        if (state.isLoading) return@LaunchedEffect
        val epoch = if (pendingDislikeEpoch >= 0L) {
            pendingDislikeEpoch
        } else {
            entryEpoch
        }
        val target = index.coerceAtMost(state.items.lastIndex)
        if (target > 0) {
            videoNavigator.focus(target, state.items.size)
        } else {
            requestDuoFocusWhenReady(firstFocus, epoch)
        }
        pendingDislikeFocus = null
        pendingDislikeEpoch = -1L
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 4 && state.hasMore &&
                !state.isLoadingMore && !state.isLoading
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    // The sub-area and followed-anchor rows are tall. Collapse them as soon as
    // the room grid leaves the top, and expand again when it returns, so more
    // than two rooms fit while browsing.
    val liveRowsExpanded by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset <= 24
        }
    }

    val cyclePreviousArea: (() -> Unit)? = when {
        isLive -> {
            {
                viewModel.cycleLiveArea(-1)
                pendingAreaEpoch = DuoFocusController.interactionEpoch()
                pendingAreaFocus = true
            }
        }
        state.tab == HomeTab.RANKING -> {
            {
                viewModel.cycleRankingArea(-1)
                pendingRankingEpoch = DuoFocusController.interactionEpoch()
                pendingRankingFocus = true
            }
        }
        else -> null
    }
    val cycleNextArea: (() -> Unit)? = when {
        isLive -> {
            {
                viewModel.cycleLiveArea(1)
                pendingAreaEpoch = DuoFocusController.interactionEpoch()
                pendingAreaFocus = true
            }
        }
        state.tab == HomeTab.RANKING -> {
            {
                viewModel.cycleRankingArea(1)
                pendingRankingEpoch = DuoFocusController.interactionEpoch()
                pendingRankingFocus = true
            }
        }
        else -> null
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBg)
            .duoTabCycling(
                onPreviousTab = {
                    pendingTabEpoch = DuoFocusController.interactionEpoch()
                    tabFocusTarget = TabFocusTarget.CONTENT
                    viewModel.cycleTab(-1)
                },
                onNextTab = {
                    pendingTabEpoch = DuoFocusController.interactionEpoch()
                    tabFocusTarget = TabFocusTarget.CONTENT
                    viewModel.cycleTab(1)
                },
                onPreviousSection = cyclePreviousArea,
                onNextSection = cycleNextArea,
            )
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val keyCode = event.nativeKeyEvent.keyCode
                if (event.nativeKeyEvent.repeatCount == 0 &&
                    (keyCode == android.view.KeyEvent.KEYCODE_BUTTON_SELECT ||
                        keyCode == android.view.KeyEvent.KEYCODE_MENU) &&
                    state.tab == HomeTab.RECOMMEND
                ) {
                    val item = focusedRecommendItem
                    if (item != null) {
                        dislikeOriginIndex = state.items.indexOfFirst { it.bvid == item.bvid }
                        dislikeTarget = item
                        true
                    } else {
                        false
                    }
                } else if (event.key == Key.X || event.key == Key.ButtonX) {
                    // Refresh returns to the first row / first card. Do not
                    // keep the old scroll offset or park on the refresh button.
                    refreshEpoch = DuoFocusController.interactionEpoch()
                    refreshFocusMode = RefreshFocusMode.FIRST_CARD
                    refreshHadLoading = false
                    viewModel.refresh()
                    true
                } else {
                    false
                }
            },
    ) {
        HomeHeader(
            selected = state.tab,
            onSelect = { tab ->
                // A/click on the tab itself leaves the indicator on that tab.
                tabFocusTarget = TabFocusTarget.TAB
                tabFocuses.getOrNull(HomeTab.entries.indexOf(tab))
                    ?.let { runCatching { it.requestPageFocus() } }
                viewModel.selectTab(tab)
            },
            tabFocusRequesters = tabFocuses,
            onRefresh = {
                // Activating the header button: after the new feed lands, the
                // ring goes to the first card instead of staying on the button.
                refreshEpoch = DuoFocusController.interactionEpoch()
                refreshFocusMode = RefreshFocusMode.FIRST_CARD
                refreshHadLoading = false
                viewModel.refresh()
            },
            isRefreshing = state.isLoading,
            refreshFocus = refreshFocus,
            indexFocus = indexFocus,
            timelineFocus = timelineFocus,
            onTimeline = if (state.tab.isPgc) onPgcTimelineClick else null,
            onIndex = if (state.tab.isPgc) {
                {
                    onPgcIndexClick(if (state.tab == HomeTab.ANIME) 0 else 1)
                }
            } else {
                null
            },
            downFocus = if (itemsEmpty) null else firstFocus,
        )

        if (state.tab == HomeTab.RANKING) {
            RankingAreaRow(
                selectedRid = state.rankingRid,
                focusRequesters = rankingFocusers,
                onSelect = viewModel::selectRankingArea,
            )
        }

        DuoAnimatedTabContent(
            tabKey = state.tab to state.rankingRid,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
        when {
            !isLive && state.isLoading && itemsEmpty -> {
                HomeSkeletonGrid()
            }
            !isLive && state.error != null && itemsEmpty -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(state.error ?: "加载失败", color = DuoPalette.Error, fontSize = 12.sp)
                    Text(
                        text = "重试",
                        color = HomePink,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .duoFocusRing(RoundedCornerShape(6.dp))
                            .clip(RoundedCornerShape(6.dp))
                            .duoClickable(onClick = viewModel::refresh)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            !isLive && itemsEmpty -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无内容", color = HomeSecondary, fontSize = 12.sp)
                }
            }
            isLive -> {
                LiveSection(
                    rooms = state.liveItems,
                    followed = state.liveFollowed,
                    areas = state.liveAreas,
                    subAreas = state.liveAreas
                        .firstOrNull { it.id == state.liveAreaId }
                        ?.subAreas
                        .orEmpty(),
                    selectedAreaId = state.liveAreaId,
                    selectedSubAreaId = state.liveSubAreaId,
                    showSecondaryRows = liveRowsExpanded,
                    gridState = gridState,
                    navigator = liveNavigator,
                    firstFocus = firstFocus,
                    areaFocus = areaFocus,
                    followedFocus = followedFocus,
                    followedFocusRequesters = followedFocusers,
                    subAreaFocus = subAreaFocus,
                    areaFocusRequesters = areaFocusers,
                    subAreaFocusRequesters = subAreaFocusers,
                    isLoadingMore = state.isLoadingMore,
                    isLoading = state.isLoading,
                    error = state.error,
                    onRetry = viewModel::refresh,
                    onAreaSelected = viewModel::selectLiveArea,
                    onSubAreaSelected = viewModel::selectLiveSubArea,
                    onFocused = { room ->
                        lastFocusedKey = "live:${room.roomId}"
                        onVideoFocused(room.toTopPreview())
                    },
                    onFocusCleared = onFocusCleared,
                    onClick = { room ->
                        lastFocusedKey = "live:${room.roomId}"
                        onLiveClick(room.roomId)
                    },
                    onFollowedClick = { anchor ->
                        lastFocusedKey = "followed:${anchor.uid}:${anchor.roomId}"
                        onLiveClick(anchor.roomId)
                    },
                )
            }
            isPgc -> {
                PgcSeasonGrid(
                    items = state.pgcItems,
                    gridState = pgcGridState,
                    navigator = pgcNavigator,
                    firstFocus = firstFocus,
                    onFocused = { season ->
                        lastFocusedKey = "pgc:${season.seasonId}"
                        onVideoFocused(season.toTopPreview(state.tab))
                    },
                    onFocusCleared = onFocusCleared,
                    onClick = { season ->
                        lastFocusedKey = "pgc:${season.seasonId}"
                        onPgcClick(season.seasonId)
                    },
                )
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = gridState,
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 0.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(state.items, key = { _, item -> item.bvid }) { index, item ->
                        HomeVideoCard(
                            item = item,
                            modifier = Modifier.duoGridVertical(index, state.items.size, videoNavigator),
                            focusRequester = if (index == 0) firstFocus else videoNavigator.requester(index),
                            onFocusChanged = { focused ->
                                if (focused) {
                                    lastFocusedKey = "video:${item.bvid}"
                                    focusedRecommendItem = item
                                    onVideoFocused(item.toTopPreview())
                                } else {
                                    if (focusedRecommendItem?.bvid == item.bvid) {
                                        focusedRecommendItem = null
                                    }
                                    onFocusCleared()
                                }
                            },
                            onClick = {
                                lastFocusedKey = "video:${item.bvid}"
                                onVideoClick(item.bvid)
                            },
                        )
                    }
                    if (state.isLoadingMore) {
                        item(span = { GridItemSpan(3) }) {
                            Box(
                                Modifier.fillMaxWidth().padding(10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = HomePink,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        }

        dislikeTarget?.let { target ->
            HomeDislikeOverlay(
                item = target,
                onCancel = {
                    dislikeTarget = null
                    pendingDislikeEpoch = DuoFocusController.interactionEpoch()
                    pendingDislikeFocus = dislikeOriginIndex
                },
                onConfirm = { reasonId ->
                    val actionEpoch = DuoFocusController.interactionEpoch()
                    viewModel.dislikeRecommend(target, reasonId) { ok, message ->
                        if (ok) {
                            dislikeTarget = null
                            if (focusedRecommendItem?.bvid == target.bvid) {
                                focusedRecommendItem = null
                            }
                            pendingDislikeEpoch = actionEpoch
                            pendingDislikeFocus = dislikeOriginIndex
                            Toast.makeText(context, "已标记不感兴趣", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, message ?: "操作失败", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun HomeDislikeOverlay(
    item: HomeVideoItem,
    onCancel: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    val gamepadStyle by GamepadStyleStore.style.collectAsState()
    LaunchedEffect(item.bvid) {
        requestDuoFocusWhenReady(
            requester = firstFocus,
            sinceEpoch = DuoFocusController.interactionEpoch(),
            allowRailLocked = true,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .focusable(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(HomeCardBg)
                .border(1.dp, HomePink.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(18.dp),
        ) {
            Text(
                text = "不感兴趣",
                color = HomeText,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.title,
                color = HomeSecondary,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            DislikeReasonRow(
                text = "内容不感兴趣",
                focusRequester = firstFocus,
                topEdge = true,
                onClick = { onConfirm(1) },
            )
            Spacer(Modifier.height(8.dp))
            DislikeReasonRow(
                text = "不想看此 UP 主",
                onClick = { onConfirm(4) },
            )
            Spacer(Modifier.height(8.dp))
            DislikeReasonRow(
                text = "取消",
                bottomEdge = true,
                onClick = onCancel,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "${gamepadStyle.confirmLabel} 选择 · ${gamepadStyle.backLabel} 取消",
                color = HomeSecondary,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun DislikeReasonRow(
    text: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    topEdge: Boolean = false,
    bottomEdge: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
                if (topEdge) up = FocusRequester.Cancel
                if (bottomEdge) down = FocusRequester.Cancel
            }
            .duoFocusRing(RoundedCornerShape(7.dp))
            .clip(RoundedCornerShape(7.dp))
            .background(if (focused) HomePink.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (focused) HomePink.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(7.dp),
            )
            .onFocusChanged { focused = it.isFocused }
            .duoClickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, color = HomeText, fontSize = 13.sp)
    }
}

@Composable
private fun RankingAreaRow(
    selectedRid: Int,
    focusRequesters: List<FocusRequester>,
    onSelect: (Int) -> Unit,
) {
    val rects = remember { mutableStateMapOf<Int, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val selectedIndex = homeRankingAreas.indexOfFirst { it.rid == selectedRid }.coerceAtLeast(0)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        DuoFilterRailSurface(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.align(Alignment.CenterStart).width(24.dp).height(34.dp),
                contentAlignment = Alignment.Center,
            ) { DuoFilterLeadIcon() }
            Box(
                modifier = Modifier
                    .padding(start = 24.dp)
                    .fillMaxSize()
                    .onGloballyPositioned { origin = it.positionInRoot() }
            ) {
                DuoSlidingIndicator(
                    bounds = rects[selectedIndex],
                    containerOrigin = origin,
                    color = HomePink.copy(alpha = 0.15f),
                    modifier = Modifier.align(Alignment.TopStart),
                    height = 24.dp,
                    shape = RoundedCornerShape(50),
                    borderColor = HomePink.copy(alpha = 0.28f),
                    borderWidth = 1.dp,
                )
                Row(
                    modifier = Modifier.height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    homeRankingAreas.forEachIndexed { index, area ->
                        val selected = area.rid == selectedRid
                        val pressSource = remember { MutableInteractionSource() }
                        val chipText by animateColorAsState(
                            targetValue = if (selected) HomePink else HomeSecondary,
                            animationSpec = tween(DuoMotion.STATE_MS),
                            label = "rankingChipText",
                        )
                        Box(
                            modifier = Modifier
                                .height(24.dp)
                                .then(
                                    if (index < focusRequesters.size) Modifier.focusRequester(focusRequesters[index]) else Modifier
                                )
                                .onGloballyPositioned { rects[index] = it.boundsInRoot() }
                                .duoFocusRing(RoundedCornerShape(50))
                                .duoPressEffect(pressSource)
                                .duoClickable(enabled = true, interactionSource = pressSource) { onSelect(area.rid) }
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = area.label,
                                color = chipText,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    selected: HomeTab,
    onSelect: (HomeTab) -> Unit,
    tabFocusRequesters: List<FocusRequester>,
    onRefresh: () -> Unit,
    isRefreshing: Boolean,
    refreshFocus: FocusRequester,
    indexFocus: FocusRequester,
    timelineFocus: FocusRequester,
    onTimeline: (() -> Unit)?,
    onIndex: (() -> Unit)?,
    downFocus: FocusRequester?,
) {
    val tabRects = remember { mutableStateMapOf<Int, Rect>() }
    var tabOrigin by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxWidth().height(54.dp).onGloballyPositioned { tabOrigin = it.positionInRoot() }) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, top = 6.dp, end = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeTab.entries.forEachIndexed { index, tab ->
            HomeTabItem(
                text = tab.label,
                selected = tab == selected,
                modifier = Modifier.onGloballyPositioned { tabRects[index] = it.boundsInRoot() },
                focusRequester = tabFocusRequesters.getOrNull(index),
                onClick = { onSelect(tab) },
            )
            Spacer(Modifier.width(16.dp))
        }
        Spacer(Modifier.weight(1f))
        if (onTimeline != null) {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .focusRequester(timelineFocus)
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .then(
                        if (downFocus != null) {
                            Modifier.focusProperties { down = downFocus }
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(HomeCardBg)
                    .duoClickable(onClick = onTimeline)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("时间表", color = HomeSecondary, fontSize = 11.sp)
            }
            Spacer(Modifier.width(6.dp))
        }
        if (onIndex != null) {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .focusRequester(indexFocus)
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .then(
                        if (downFocus != null) {
                            Modifier.focusProperties { down = downFocus }
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(HomeCardBg)
                    .duoClickable(onClick = onIndex)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("索引", color = HomeSecondary, fontSize = 11.sp)
            }
            Spacer(Modifier.width(6.dp))
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .focusRequester(refreshFocus)
                .duoFocusRing(CircleShape)
                .then(
                    if (downFocus != null) {
                        Modifier.focusProperties { down = downFocus }
                    } else {
                        Modifier
                    }
                )
                .clip(CircleShape)
                .duoClickable(onClick = onRefresh),
            contentAlignment = Alignment.Center,
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    color = HomePink,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "刷新",
                    tint = HomeSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
    DuoSlidingIndicator(
        bounds = tabRects[HomeTab.entries.indexOf(selected)],
        containerOrigin = tabOrigin,
        color = HomePink,
        modifier = Modifier.align(Alignment.TopStart),
        height = 2.dp,
        horizontalInset = 4.dp,
    )
    }
}

@Composable
private fun HomeTabItem(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
) {
    val pressSource = remember { MutableInteractionSource() }
    val textColor by animateColorAsState(
        targetValue = if (selected) HomePink else HomeSecondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "homeTabText",
    )
    val indicatorColor by animateColorAsState(
        targetValue = if (selected) HomePink else Color.Transparent,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "homeTabIndicator",
    )
    val indicatorScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1f else 0.5f,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "homeTabIndicatorScale",
    )
    Column(
        modifier = modifier
            .height(42.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .duoFocusRing(RoundedCornerShape(4.dp))
            .duoPressEffect(pressSource)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

@Composable
private fun HomeSkeletonGrid() {
    val shimmer = rememberDuoShimmerProgress()
    val base = HomeCardBg
    val highlight = HomeSecondary.copy(alpha = 0.16f)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(3) {
                    Column(Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .duoShimmer(shimmer, RoundedCornerShape(6.dp), base, highlight),
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier
                                .fillMaxWidth(0.92f)
                                .height(10.dp)
                                .duoShimmer(shimmer, RoundedCornerShape(3.dp), base, highlight),
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            Modifier
                                .fillMaxWidth(0.55f)
                                .height(8.dp)
                                .duoShimmer(shimmer, RoundedCornerShape(3.dp), base, highlight),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSection(
    rooms: List<LiveRoomItem>,
    followed: List<LiveFollowedAnchor>,
    areas: List<LiveAreaGroup>,
    subAreas: List<LiveSubArea>,
    selectedAreaId: Int,
    selectedSubAreaId: Int,
    showSecondaryRows: Boolean,
    gridState: LazyGridState,
    navigator: GridFocusNavigator,
    firstFocus: FocusRequester,
    areaFocus: FocusRequester,
    followedFocus: FocusRequester,
    followedFocusRequesters: List<FocusRequester> = emptyList(),
    subAreaFocus: FocusRequester,
    areaFocusRequesters: List<FocusRequester> = emptyList(),
    subAreaFocusRequesters: List<FocusRequester> = emptyList(),
    isLoadingMore: Boolean,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onAreaSelected: (Int) -> Unit,
    onSubAreaSelected: (Int) -> Unit,
    onFocused: (LiveRoomItem) -> Unit,
    onFocusCleared: () -> Unit,
    onClick: (LiveRoomItem) -> Unit,
    onFollowedClick: (LiveFollowedAnchor) -> Unit,
) {
    // LazyRow focus groups do not hand D-pad focus to a neighbouring LazyRow
    // reliably; bridge the rows explicitly so every filter/avatar stays
    // reachable. Visual order: parent chips -> sub-area chips -> followed -> grid.
    val areaDownFocus = when {
        !showSecondaryRows -> firstFocus
        subAreas.isNotEmpty() -> subAreaFocus
        followed.isNotEmpty() -> followedFocus
        else -> firstFocus
    }
    val subAreaDownFocus = if (followed.isNotEmpty()) followedFocus else firstFocus
    val gridUpFocus = when {
        !showSecondaryRows -> areaFocus
        followed.isNotEmpty() -> followedFocus
        subAreas.isNotEmpty() -> subAreaFocus
        else -> areaFocus
    }
    var secondaryRowFocused by remember { mutableStateOf(false) }
    // If touch scrolling collapsed the rows while one of their chips owned
    // focus, hand focus back to the always-visible parent row; otherwise the
    // removed focus node would leave the gamepad without a target.
    LaunchedEffect(showSecondaryRows) {
        if (!showSecondaryRows && secondaryRowFocused) {
            runCatching { areaFocus.requestPageFocus() }
        }
    }
    // Primary areas are text tabs with a sliding underline; the selected tab
    // is brought into view when L2/R2 cycles. Secondary sub-areas live in a
    // rounded capsule rail with a sliding selection pill.
    val areaScrollState = rememberScrollState()
    var areaOrigin by remember { mutableStateOf(Offset.Zero) }
    val areaRects = remember { mutableStateMapOf<Int, Rect>() }
    val areaLocalRects = remember { mutableStateMapOf<Int, Rect>() }
    var areaViewportWidth by remember { mutableStateOf(0) }
    val selectedAreaIndex = if (selectedAreaId == 0) {
        0
    } else {
        areas.indexOfFirst { it.id == selectedAreaId }.let { if (it >= 0) it + 1 else 0 }
    }
    val edgeMarginPx = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() }
    LaunchedEffect(selectedAreaIndex, areas.size, areaViewportWidth, areaLocalRects[selectedAreaIndex]) {
        val rect = areaLocalRects[selectedAreaIndex] ?: return@LaunchedEffect
        if (areaViewportWidth <= 0) return@LaunchedEffect
        val current = areaScrollState.value.toFloat()
        val target = when {
            rect.left - edgeMarginPx < current -> (rect.left - edgeMarginPx).coerceAtLeast(0f)
            rect.right + edgeMarginPx > current + areaViewportWidth ->
                rect.right + edgeMarginPx - areaViewportWidth
            else -> current
        }
        if (target != current) {
            runCatching { areaScrollState.animateScrollTo(target.toInt()) }
        }
    }
    val subAreaScrollState = rememberScrollState()
    var subAreaOrigin by remember { mutableStateOf(Offset.Zero) }
    val subAreaRects = remember { mutableStateMapOf<Int, Rect>() }
    val subAreaLocalRects = remember { mutableStateMapOf<Int, Rect>() }
    var subAreaViewportWidth by remember { mutableStateOf(0) }
    val selectedSubAreaIndex = if (selectedSubAreaId == 0) {
        0
    } else {
        subAreas.indexOfFirst { it.id.toIntOrNull() == selectedSubAreaId }
            .let { if (it >= 0) it + 1 else 0 }
    }
    LaunchedEffect(selectedSubAreaIndex, subAreas.size, subAreaViewportWidth, subAreaLocalRects[selectedSubAreaIndex]) {
        val rect = subAreaLocalRects[selectedSubAreaIndex] ?: return@LaunchedEffect
        if (subAreaViewportWidth <= 0) return@LaunchedEffect
        val current = subAreaScrollState.value.toFloat()
        val target = when {
            rect.left - edgeMarginPx < current -> (rect.left - edgeMarginPx).coerceAtLeast(0f)
            rect.right + edgeMarginPx > current + subAreaViewportWidth ->
                rect.right + edgeMarginPx - subAreaViewportWidth
            else -> current
        }
        if (target != current) {
            runCatching { subAreaScrollState.animateScrollTo(target.toInt()) }
        }
    }
    // Keep the grid at the top when the area changes; the old cards stay
    // visible until the new response replaces them. Returning from a player
    // must not reset the restored position.
    var lastAreaKey by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(selectedAreaId, selectedSubAreaId) {
        val key = "$selectedAreaId:$selectedSubAreaId"
        if (lastAreaKey != null && lastAreaKey != key) {
            gridState.scrollToItem(0)
        }
        lastAreaKey = key
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(42.dp)) {
            Box(Modifier.fillMaxSize().onSizeChanged { areaViewportWidth = it.width }.horizontalScroll(areaScrollState)) {
                Row(
                    modifier = Modifier
                        .height(42.dp)
                        .onGloballyPositioned { areaOrigin = it.positionInRoot() }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    LivePrimaryTab(
                        text = "推荐",
                        selected = selectedAreaId == 0,
                        focusRequester = areaFocus,
                        downFocusRequester = areaDownFocus,
                        modifier = Modifier.onGloballyPositioned {
                            areaRects[0] = it.boundsInRoot()
                            areaLocalRects[0] = it.boundsInParent()
                        },
                        onClick = { onAreaSelected(0) },
                    )
                    areas.forEachIndexed { index, area ->
                        val tabIndex = index + 1
                        LivePrimaryTab(
                            text = area.name,
                            selected = selectedAreaId == area.id,
                            focusRequester = areaFocusRequesters.getOrNull(index),
                            downFocusRequester = areaDownFocus,
                            modifier = Modifier.onGloballyPositioned {
                                areaRects[tabIndex] = it.boundsInRoot()
                                areaLocalRects[tabIndex] = it.boundsInParent()
                            },
                            onClick = { onAreaSelected(area.id) },
                        )
                    }
                }
                DuoSlidingIndicator(
                    bounds = areaRects[selectedAreaIndex],
                    containerOrigin = areaOrigin,
                    color = HomePink,
                    modifier = Modifier.align(Alignment.TopStart),
                    height = 2.dp,
                    bottomInset = 0.dp,
                )
            }
        }
        AnimatedVisibility(
            visible = showSecondaryRows,
            enter = expandVertically(tween(160)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .onFocusChanged { secondaryRowFocused = it.hasFocus }
            ) {
                if (subAreas.isNotEmpty()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        DuoFilterRailSurface(Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .width(24.dp)
                                    .height(34.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                DuoFilterLeadIcon()
                            }
                            Box(
                                modifier = Modifier
                                    .padding(start = 24.dp)
                                    .fillMaxSize()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .onSizeChanged { subAreaViewportWidth = it.width }
                                        .horizontalScroll(subAreaScrollState)
                                ) {
                                    DuoSlidingIndicator(
                                        bounds = subAreaRects[selectedSubAreaIndex],
                                        containerOrigin = subAreaOrigin,
                                        color = HomePink.copy(alpha = 0.15f),
                                        modifier = Modifier.align(Alignment.TopStart),
                                        height = 24.dp,
                                        horizontalInset = 0.dp,
                                        bottomInset = 0.dp,
                                        shape = RoundedCornerShape(50),
                                        borderColor = HomePink.copy(alpha = 0.28f),
                                        borderWidth = 1.dp,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .height(34.dp)
                                            .onGloballyPositioned { subAreaOrigin = it.positionInRoot() },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        LiveSubAreaChip(
                                            text = "全部",
                                            selected = selectedSubAreaId == 0,
                                            focusRequester = subAreaFocus,
                                            upFocusRequester = areaFocus,
                                            downFocusRequester = subAreaDownFocus,
                                            modifier = Modifier.onGloballyPositioned {
                                                subAreaRects[0] = it.boundsInRoot()
                                                subAreaLocalRects[0] = it.boundsInParent()
                                            },
                                            onClick = { onSubAreaSelected(0) },
                                        )
                                        subAreas.forEachIndexed { index, area ->
                                            val areaId = area.id.toIntOrNull() ?: 0
                                            val subIndex = index + 1
                                            LiveSubAreaChip(
                                                text = area.name,
                                                selected = selectedSubAreaId == areaId,
                                                focusRequester = subAreaFocusRequesters.getOrNull(index),
                                                upFocusRequester = areaFocus,
                                                downFocusRequester = subAreaDownFocus,
                                                modifier = Modifier.onGloballyPositioned {
                                                    subAreaRects[subIndex] = it.boundsInRoot()
                                                    subAreaLocalRects[subIndex] = it.boundsInParent()
                                                },
                                                onClick = { onSubAreaSelected(areaId) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (followed.isNotEmpty()) {
                    LiveFollowedRow(
                        followed = followed,
                        focusers = followedFocusRequesters,
                        upFocusRequester = if (subAreas.isNotEmpty()) subAreaFocus else areaFocus,
                        downFocusRequester = firstFocus,
                        onClick = onFollowedClick,
                    )
                }
            }
        }
        if (isLoading && rooms.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = HomePink,
            )
        }
        DuoAnimatedTabContent(
            tabKey = "$selectedAreaId:$selectedSubAreaId",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 0.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (rooms.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Box(
                        Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isLoading -> CircularProgressIndicator(
                                color = HomePink,
                                modifier = Modifier.size(24.dp),
                            )
                            error != null -> Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(error, color = DuoPalette.Error, fontSize = 11.sp)
                                Text(
                                    text = "重试",
                                    color = HomePink,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .duoFocusRing(RoundedCornerShape(6.dp))
                                        .clip(RoundedCornerShape(6.dp))
                                        .duoClickable(onClick = onRetry)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                            else -> Text("暂无直播", color = HomeSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
            itemsIndexed(rooms, key = { _, room -> room.roomId }) { index, room ->
                LiveRoomCard(
                    room = room,
                    modifier = Modifier.duoGridVertical(index, rooms.size, navigator),
                    focusRequester = if (index == 0) firstFocus else navigator.requester(index),
                    // Let the grid's top row jump into the filter rows instead
                    // of skipping straight to the header tabs.
                    upFocusRequester = gridUpFocus.takeIf { index < 2 },
                    onFocusChanged = { focused ->
                        if (focused) onFocused(room) else onFocusCleared()
                    },
                    onClick = { onClick(room) },
                )
            }
            if (isLoadingMore) {
                item(span = { GridItemSpan(2) }) {
                    Box(
                        Modifier.fillMaxWidth().padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = HomePink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun LivePrimaryTab(
    text: String,
    selected: Boolean,
    focusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pressSource = remember { MutableInteractionSource() }
    val tabText by animateColorAsState(
        targetValue = if (selected) HomePink else HomeSecondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "livePrimaryText",
    )
    Box(
        modifier = modifier
            .height(34.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (downFocusRequester != null) {
                    Modifier.focusProperties { down = downFocusRequester }
                } else {
                    Modifier
                }
            )
            .duoFocusRing(RoundedCornerShape(6.dp))
            .duoPressEffect(pressSource)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = tabText,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun LiveSubAreaChip(
    text: String,
    selected: Boolean,
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pressSource = remember { MutableInteractionSource() }
    val chipText by animateColorAsState(
        targetValue = if (selected) HomePink else HomeSecondary,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "liveSubAreaText",
    )
    Box(
        modifier = modifier
            .height(24.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (upFocusRequester != null || downFocusRequester != null) {
                    Modifier.focusProperties {
                        if (upFocusRequester != null) up = upFocusRequester
                        if (downFocusRequester != null) down = downFocusRequester
                    }
                } else {
                    Modifier
                }
            )
            .duoFocusRing(RoundedCornerShape(50))
            .duoPressEffect(pressSource)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = chipText,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun LiveFollowedRow(
    followed: List<LiveFollowedAnchor>,
    focusers: List<FocusRequester>,
    upFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onClick: (LiveFollowedAnchor) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "关注的主播",
                color = HomeSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${followed.size} 人正在直播",
                color = HomePink,
                fontSize = 9.sp,
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            // The focus ring is drawn outside the avatar cell; 7dp keeps its
            // top/bottom edge inside the LazyRow clip.
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(followed, key = { _, anchor -> anchor.uid }) { index, anchor ->
                Column(
                    modifier = Modifier
                        .width(58.dp)
                        .then(
                            focusers.getOrNull(index)?.let { Modifier.focusRequester(it) } ?: Modifier
                        )
                        .focusProperties {
                            up = upFocusRequester
                            down = downFocusRequester
                        }
                        .duoFocusRing(RoundedCornerShape(8.dp))
                        .duoClickable { onClick(anchor) }
                        .padding(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(38.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(HomeCardBg)
                                .border(1.5.dp, HomePink, CircleShape),
                        ) {
                            if (anchor.face.isNotBlank()) {
                                AsyncImage(
                                    model = fixPic(anchor.face),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(HomePink)
                                .border(1.5.dp, HomeBg, CircleShape),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = anchor.uname,
                        color = HomeSecondary,
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveRoomCard(
    room: LiveRoomItem,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester?,
    upFocusRequester: FocusRequester?,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val area = listOf(room.parentName, room.areaName)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" · ")
    var focused by remember { mutableStateOf(false) }
    val pressSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (upFocusRequester != null) {
                    Modifier.focusProperties { up = upFocusRequester }
                } else {
                    Modifier
                }
            )
            .onFocusChanged {
                focused = it.isFocused
                onFocusChanged(it.hasFocus)
            }
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(vertical = CardFocusClearance),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .duoFocusRing(shape, focused = focused)
                .duoPressEffect(pressSource)
                .clip(shape)
                .background(HomeCardBg)
                .then(if (DuoTheme.colors.isDark) Modifier else Modifier.border(1.dp, DuoTheme.colors.outline, shape)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(HomeCardBg),
            ) {
                if (room.displayCover.isNotBlank()) {
                    AsyncImage(
                        model = fixPic(room.displayCover),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(HomePink)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "直播中",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (room.online > 0) {
                    Text(
                        text = "${formatCount(room.online)} 人气",
                        color = Color.White,
                        fontSize = 9.sp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            Column(Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
                Text(
                    text = room.title,
                    color = HomeText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp,
                )
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(HomeCardBg),
                    ) {
                        if (room.face.isNotBlank()) {
                            AsyncImage(
                                model = fixPic(room.face),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = room.uname,
                        color = HomeSecondary,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (area.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = area,
                            color = HomeSecondary.copy(alpha = 0.7f),
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PgcSeasonGrid(
    items: List<PgcSeasonItem>,
    gridState: LazyGridState,
    navigator: GridFocusNavigator,
    firstFocus: FocusRequester,
    onFocused: (PgcSeasonItem) -> Unit,
    onFocusCleared: () -> Unit,
    onClick: (PgcSeasonItem) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        state = gridState,
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 0.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(items, key = { _, item -> item.seasonId }) { index, season ->
            PgcSeasonCard(
                season = season,
                modifier = Modifier.duoGridVertical(index, items.size, navigator),
                focusRequester = if (index == 0) firstFocus else navigator.requester(index),
                onFocusChanged = { focused ->
                    if (focused) onFocused(season) else onFocusCleared()
                },
                onClick = { onClick(season) },
            )
        }
    }
}

@Composable
private fun PgcSeasonCard(
    season: PgcSeasonItem,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester?,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val pressSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                onFocusChanged(it.hasFocus)
            }
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(vertical = CardFocusClearance),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .duoFocusRing(RoundedCornerShape(6.dp), focused = focused)
                .duoPressEffect(pressSource)
                .then(
                    if (DuoTheme.colors.isDark) Modifier.padding(2.dp)
                    else Modifier
                        .background(HomeCardBg, RoundedCornerShape(6.dp))
                        .border(1.dp, DuoTheme.colors.outline, RoundedCornerShape(6.dp))
                        .padding(5.dp)
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(HomeCardBg),
            ) {
                AsyncImage(
                    model = fixPic(season.cover),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (season.badge.isNotBlank()) {
                    Text(
                        text = season.badge,
                        color = Color.White,
                        fontSize = 8.sp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(HomePink.copy(alpha = 0.9f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
                if (season.rating.isNotBlank()) {
                    Text(
                        text = season.rating,
                        color = DuoPalette.Error,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = season.title,
                color = HomeText,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (season.indexShow.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = season.indexShow,
                    color = HomeSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun HomeTab.topGlyph(): TopGlyph = when (this) {
    HomeTab.LIVE -> TopGlyph.LIVE
    HomeTab.RECOMMEND -> TopGlyph.HOME
    HomeTab.POPULAR -> TopGlyph.TRENDING
    HomeTab.RANKING -> TopGlyph.RANKING
    HomeTab.ANIME -> TopGlyph.BANGUMI
    HomeTab.MOVIE -> TopGlyph.MOVIE
}

private fun HomeTab.topAccent(): Long = when (this) {
    HomeTab.LIVE -> 0xFFFB7299
    HomeTab.RECOMMEND -> 0xFFFB7299
    HomeTab.POPULAR -> 0xFFFFB35C
    HomeTab.RANKING -> 0xFFFB7299
    HomeTab.ANIME -> 0xFFB18CFF
    HomeTab.MOVIE -> 0xFF00A1D6
}

private fun homeTabAmbient(tab: HomeTab): TopAmbientUi = TopAmbientUi(
    eyebrow = "HOME / ${tab.label}",
    title = when (tab) {
        HomeTab.LIVE -> "正在直播。"
        HomeTab.RECOMMEND -> "为你推荐。"
        HomeTab.POPULAR -> "此刻正在热门。"
        HomeTab.RANKING -> "今天什么最火。"
        HomeTab.ANIME -> "番剧时间。"
        HomeTab.MOVIE -> "影视精选。"
    },
    subtitle = when (tab) {
        HomeTab.LIVE -> "聚焦直播间，上屏会展示封面、主播与实时人气；按 B 直接进入直播。"
        HomeTab.RECOMMEND -> "下屏滑动浏览，焦点停在卡片上，上屏立刻展示封面、简介与 UP 主。"
        HomeTab.POPULAR -> "全站热度最高的视频，按热度持续更新。"
        HomeTab.RANKING -> "每日排行榜，从全站到分区，一屏看完。"
        HomeTab.ANIME -> "追番、补剧；聚焦海报，上屏展示竖版封面与评分。"
        HomeTab.MOVIE -> "电影、纪录片与国创，聚焦即可预览。"
    },
    glyph = tab.topGlyph(),
    accent = tab.topAccent(),
)

private fun homeEmptyAmbient(tab: HomeTab, error: String?): TopAmbientUi = TopAmbientUi(
    eyebrow = "HOME / ${tab.label}",
    title = if (error != null) "加载失败。" else "这个频道暂时没有内容。",
    subtitle = if (error != null) {
        "下屏重试；网络恢复后上屏会继续更新。"
    } else {
        "换一个 tab，或稍后再回来看看。"
    },
    glyph = tab.topGlyph(),
    accent = tab.topAccent(),
)

private fun PgcSeasonItem.toTopPreview(tab: HomeTab): TopPreviewUi = TopPreviewUi(
    bvid = "",
    title = title,
    coverUrl = fixPic(cover),
    ownerName = "哔哩哔哩${tab.label}",
    ownerLabel = if (tab.isPgc) "番剧 / 影视" else "UP 主",
    description = listOfNotNull(
        rating.takeIf { it.isNotBlank() },
        badge.takeIf { it.isNotBlank() },
        indexShow.takeIf { it.isNotBlank() },
    ).joinToString(" · "),
    category = tab.label,
    coverFit = true,
)

@Composable
private fun HomeVideoCard(
    item: HomeVideoItem,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester?,
    onFocusChanged: (Boolean) -> Unit = {},
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val pressSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                onFocusChanged(it.hasFocus)
            }
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(vertical = CardFocusClearance),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .duoFocusRing(RoundedCornerShape(6.dp), focused = focused)
                .duoPressEffect(pressSource)
                .then(
                    if (DuoTheme.colors.isDark) Modifier.padding(2.dp)
                    else Modifier
                        .background(HomeCardBg, RoundedCornerShape(6.dp))
                        .border(1.dp, DuoTheme.colors.outline, RoundedCornerShape(6.dp))
                        .padding(5.dp)
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(HomeCardBg),
            ) {
                AsyncImage(
                    model = fixPic(item.pic),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (item.duration > 0) {
                    Text(
                        text = formatDuration(item.duration),
                        color = Color.White,
                        fontSize = 9.sp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.title,
                color = HomeText,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    item.owner?.name?.takeIf { it.isNotBlank() }?.let { append(it) }
                    val views = item.stat?.view ?: 0L
                    if (views > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${formatCount(views)}播放")
                    }
                    item.reason?.content?.takeIf { it.isNotBlank() }?.let {
                        if (isNotEmpty()) append(" · ")
                        append(it)
                    }
                },
                color = HomeSecondary,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun HomeVideoItem.toTopPreview(): TopPreviewUi = TopPreviewUi(
    bvid = bvid,
    title = title,
    coverUrl = pic,
    ownerName = owner?.name.orEmpty(),
    ownerFace = owner?.face.orEmpty(),
    playCount = stat?.view ?: 0L,
    danmakuCount = stat?.danmaku ?: 0L,
    pubdate = pubdate,
    duration = if (duration > 0) formatDuration(duration) else "",
)

private fun LiveRoomItem.toTopPreview(): TopPreviewUi {
    val area = listOf(parentName, areaName)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" · ")
    return TopPreviewUi(
        // Live rooms have no bvid; the top-screen host shows this seed as-is
        // instead of trying to fetch UGC detail.
        bvid = "",
        title = title,
        coverUrl = fixPic(displayCover),
        ownerName = uname,
        ownerFace = face,
        category = area,
        description = listOf("正在直播", area)
            .filter { it.isNotBlank() }
            .joinToString(" · "),
        eyebrow = "● 直播中 · 即将进入",
        metaLine = buildString {
            if (online > 0) append("${formatCount(online)} 人气")
            if (area.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(area)
            }
        },
        ownerLabel = "主播",
        actionHint = "进入直播间",
    )
}

private fun formatDuration(seconds: Long): String {
    val total = seconds.coerceAtLeast(0L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
