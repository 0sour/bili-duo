package cn.xfangfang.biliduo.ui.search

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoPageFocusGate
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.duoPressEffect
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabContent
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabColumn
import cn.xfangfang.biliduo.ui.duo.duoTabCycling
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import cn.xfangfang.biliduo.data.model.SearchArticleItem
import cn.xfangfang.biliduo.data.model.SearchLiveItem
import cn.xfangfang.biliduo.data.model.SearchPgcItem
import cn.xfangfang.biliduo.data.model.SearchUserItem
import cn.xfangfang.biliduo.data.model.SearchVideoItem
import cn.xfangfang.biliduo.data.model.seasonKey
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.DuoTextFieldGate
import cn.xfangfang.biliduo.ui.duo.duoTextFieldNavigation
import cn.xfangfang.biliduo.ui.duo.rememberDuoTextFieldState
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.top.TopAmbientUi
import cn.xfangfang.biliduo.ui.top.TopGlyph
import cn.xfangfang.biliduo.ui.top.TopPersonStat
import cn.xfangfang.biliduo.ui.top.TopPersonUi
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
import cn.xfangfang.biliduo.ui.duo.DuoFilterRailSurface
import cn.xfangfang.biliduo.ui.duo.DuoFilterLeadIcon

private val SearchBg: Color @Composable get() = DuoTheme.colors.bg
private val SearchFieldBg: Color @Composable get() = DuoTheme.colors.surface3
private val SearchCardBg: Color @Composable get() = DuoTheme.colors.surface1
private val SearchText: Color @Composable get() = DuoTheme.colors.text
private val SearchSecondary: Color @Composable get() = DuoTheme.colors.secondary
private val SearchPink: Color @Composable get() = DuoTheme.colors.pinkInk

@Composable
fun SearchScreen(
    onVideoClick: (String) -> Unit,
    onUserClick: (Long) -> Unit = {},
    onPgcClick: (Long) -> Unit = {},
    onArticleClick: (Long) -> Unit = {},
    onLiveClick: (Long) -> Unit = {},
    onBack: () -> Unit = {},
    onVideoFocused: (TopPreviewUi) -> Unit = {},
    onUserFocused: (TopPersonUi) -> Unit = {},
    onFocusCleared: () -> Unit = {},
    onTopAmbient: (TopAmbientUi) -> Unit = {},
    viewModel: SearchViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val searchFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    val firstResultFocus = remember { FocusRequester() }
    val retryFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var searchFocused by remember { mutableStateOf(false) }
    var chipOwnsFocus by remember { mutableStateOf(false) }
    var pendingSearchEpoch by remember { mutableLongStateOf(-1L) }
    var pendingTypeFocus by remember { mutableStateOf(false) }
    var pendingTypeEpoch by remember { mutableLongStateOf(-1L) }
    var pendingSortFocus by remember { mutableStateOf(false) }
    var pendingSortEpoch by remember { mutableLongStateOf(-1L) }
    val editingQuery = state.query.isNotBlank() && state.query.trim() != state.submittedQuery
    val showSuggestions = editingQuery && state.suggestions.isNotEmpty()
    var lastResultKey by rememberSaveable { mutableStateOf<String?>(null) }
    val resultFocuses = remember { mutableMapOf<String, FocusRequester>() }
    fun resultFocus(key: String): FocusRequester = resultFocuses.getOrPut(key) { FocusRequester() }
    fun resultKeyAt(index: Int): String? = when (state.searchType) {
        SearchType.VIDEO -> state.results.getOrNull(index)?.let { "v:${it.bvid}" }
        SearchType.USER -> state.users.getOrNull(index)?.let { "u:${it.mid}" }
        SearchType.BANGUMI, SearchType.MOVIE -> state.pgc.getOrNull(index)?.let { "p:${it.seasonKey}" }
        SearchType.ARTICLE -> state.articles.getOrNull(index)?.let { "a:${it.id}" }
        SearchType.LIVE -> state.liveRooms.getOrNull(index)?.let { "l:${it.roomId}" }
    }
    val hasResultItems = when (state.searchType) {
        SearchType.USER -> state.users.isNotEmpty()
        SearchType.BANGUMI, SearchType.MOVIE -> state.pgc.isNotEmpty()
        SearchType.ARTICLE -> state.articles.isNotEmpty()
        SearchType.LIVE -> state.liveRooms.isNotEmpty()
        else -> state.results.isNotEmpty()
    }
    val primaryTarget = when {
        state.hasSearched && hasResultItems -> firstResultFocus
        state.hasSearched && state.error != null && !state.isLoading -> retryFocus
        else -> backFocus
    }
    RegisterDuoPrimaryFocus("search_primary", primaryTarget)

    fun armResultFocus() {
        chipOwnsFocus = false
        lastResultKey = null
        pendingSearchEpoch = DuoFocusController.interactionEpoch()
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = info.totalItemsCount
            total > 0 && lastVisible >= total - 3 && state.hasMore &&
                !state.isLoadingMore && state.moreError == null
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    LaunchedEffect(
        state.hasSearched,
        state.searchType,
        state.query,
        state.results.size,
        state.users.size,
        state.pgc.size,
        state.articles.size,
        state.liveRooms.size,
        state.isLoading,
        state.error,
        searchFocused,
        editingQuery,
        state.suggestions.size,
    ) {
        val hasItems = when (state.searchType) {
            SearchType.USER -> state.users.isNotEmpty()
            SearchType.BANGUMI, SearchType.MOVIE -> state.pgc.isNotEmpty()
            SearchType.ARTICLE -> state.articles.isNotEmpty()
            SearchType.LIVE -> state.liveRooms.isNotEmpty()
            else -> state.results.isNotEmpty()
        }
        when {
            editingQuery -> onTopAmbient(
                TopAmbientUi(
                    eyebrow = "SEARCH / 搜索",
                    title = "正在输入「${state.query.trim()}」。",
                    subtitle = "下屏选择搜索建议，B 直接搜索；上屏只展示结果预览。",
                    glyph = TopGlyph.SEARCH,
                )
            )
            !state.hasSearched || !hasItems || state.isLoading || searchFocused ->
                onTopAmbient(searchAmbient(state, searchFocused))
        }
    }

    LaunchedEffect(
        state.hasSearched,
        state.searchType,
        state.isLoading,
        state.error,
        state.results.firstOrNull()?.bvid,
        state.users.firstOrNull()?.mid,
        state.pgc.firstOrNull()?.seasonKey,
        state.articles.firstOrNull()?.id,
        state.liveRooms.firstOrNull()?.roomId,
        searchFocused,
    ) {
        if (state.isLoading || searchFocused || chipOwnsFocus) return@LaunchedEffect
        if (DuoPageFocusGate.railLocked) return@LaunchedEffect
        val epoch = if (pendingSearchEpoch >= 0L) {
            pendingSearchEpoch
        } else {
            DuoFocusController.interactionEpoch()
        }
        if (state.hasSearched && hasResultItems) {
            val savedKey = lastResultKey
            val savedIndex = if (savedKey != null && !DuoPageFocusGate.railLocked) {
                when (state.searchType) {
                    SearchType.VIDEO -> state.results.indexOfFirst { "v:${it.bvid}" == savedKey }
                    SearchType.USER -> state.users.indexOfFirst { "u:${it.mid}" == savedKey }
                    SearchType.BANGUMI, SearchType.MOVIE ->
                        state.pgc.indexOfFirst { "p:${it.seasonKey}" == savedKey }
                    SearchType.ARTICLE -> state.articles.indexOfFirst { "a:${it.id}" == savedKey }
                    SearchType.LIVE -> state.liveRooms.indexOfFirst { "l:${it.roomId}" == savedKey }
                }
            } else {
                -1
            }
            val target = if (savedIndex > 0) resultFocus(savedKey!!) else firstResultFocus
            if (savedIndex > 0) runCatching { listState.scrollToItem(savedIndex) }
            requestDuoFocusWhenReady(target, epoch, maxFrames = 4)
        } else {
            val target = when {
                state.hasSearched && state.error != null -> retryFocus
                // C: entering the page focuses the back button, not the input.
                else -> backFocus
            }
            requestDuoFocusWhenReady(target, epoch)
        }
        pendingSearchEpoch = -1L
    }

    val typeFocusers = remember { List(SearchType.values().size) { FocusRequester() } }
    LaunchedEffect(state.searchType, pendingTypeFocus) {
        if (!pendingTypeFocus) return@LaunchedEffect
        val epoch = if (pendingTypeEpoch >= 0L) {
            pendingTypeEpoch
        } else {
            DuoFocusController.interactionEpoch()
        }
        requestDuoFocusWhenReady(typeFocusers[state.searchType.ordinal], epoch)
        pendingTypeFocus = false
        pendingTypeEpoch = -1L
    }
    val sortFocusers = remember { List(SearchSort.options.size) { FocusRequester() } }

    LaunchedEffect(state.sortBy, pendingSortFocus) {
        if (!pendingSortFocus) return@LaunchedEffect
        val epoch = if (pendingSortEpoch >= 0L) {
            pendingSortEpoch
        } else {
            DuoFocusController.interactionEpoch()
        }
        val index = SearchSort.options.indexOfFirst { it.value == state.sortBy.value }
        requestDuoFocusWhenReady(sortFocusers.getOrNull(index), epoch)
        pendingSortFocus = false
        pendingSortEpoch = -1L
    }

    val submitSearch: () -> Unit = {
        armResultFocus()
        viewModel.search()
        focusManager.clearFocus()
        keyboard?.hide()
        Unit
    }

    val sortKeyModifier = if (!searchFocused && state.hasSearched) {
        val types = SearchType.values()
        val typeIndex = types.indexOf(state.searchType)
        Modifier.duoTabCycling(
            onPreviousTab = {
                chipOwnsFocus = true
                pendingTypeEpoch = DuoFocusController.interactionEpoch()
                pendingTypeFocus = true
                viewModel.setSearchType(types[(typeIndex - 1 + types.size) % types.size])
            },
            onNextTab = {
                chipOwnsFocus = true
                pendingTypeEpoch = DuoFocusController.interactionEpoch()
                pendingTypeFocus = true
                viewModel.setSearchType(types[(typeIndex + 1) % types.size])
            },
            onPreviousSection = if (state.searchType == SearchType.VIDEO) {
                {
                    chipOwnsFocus = true
                    pendingSortEpoch = DuoFocusController.interactionEpoch()
                    pendingSortFocus = true
                    viewModel.prevSort()
                }
            } else {
                null
            },
            onNextSection = if (state.searchType == SearchType.VIDEO) {
                {
                    chipOwnsFocus = true
                    pendingSortEpoch = DuoFocusController.interactionEpoch()
                    pendingSortFocus = true
                    viewModel.nextSort()
                }
            } else {
                null
            },
        )
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SearchBg)
            .then(sortKeyModifier)
    ) {
        SearchHeader(
            query = state.query,
            onQueryChange = viewModel::onQueryChange,
            onClear = {
                viewModel.clearResults()
                chipOwnsFocus = true
                val epoch = DuoFocusController.interactionEpoch()
                DuoFocusController.requestIfUninterrupted(searchFocus, epoch)
                Unit
            },
            onSubmit = submitSearch,
            onBack = onBack,
            searchFocus = searchFocus,
            backFocus = backFocus,
            onFocusChanged = { searchFocused = it },
        )

        if (showSuggestions) {
            SearchSuggestions(
                suggestions = state.suggestions,
                onPick = { keyword ->
                    armResultFocus()
                    focusManager.clearFocus()
                    keyboard?.hide()
                    viewModel.searchSuggestion(keyword)
                },
            )
        } else if (!state.hasSearched) {
            SearchInitialContent(
                history = state.searchHistory,
                hotSearches = state.hotSearches,
                onHistoryClick = {
                    armResultFocus()
                    focusManager.clearFocus()
                    keyboard?.hide()
                    viewModel.searchFromHistory(it)
                },
                onHistoryDelete = viewModel::removeFromHistory,
                onClearHistory = viewModel::clearHistory,
                onHotClick = {
                    armResultFocus()
                    focusManager.clearFocus()
                    keyboard?.hide()
                    viewModel.searchHot(it)
                },
            )
        } else {
            SearchTypeRow(
                selected = state.searchType,
                onSelect = { type ->
                    chipOwnsFocus = true
                    viewModel.setSearchType(type)
                },
                focusRequesters = typeFocusers,
            )
            // Keep the sort row mounted while a new sort loads. If it is
            // removed with the result list, the L2/R2 focus request has no
            // target and the ring falls back to the first result.
            if (state.searchType == SearchType.VIDEO) {
                SortRow(
                    selected = state.sortBy,
                    onSelect = { option ->
                        chipOwnsFocus = true
                        viewModel.setSortBy(option)
                    },
                    focusRequesters = sortFocusers,
                )
            }
            val hasItems = hasResultItems
            DuoAnimatedTabContent(
                tabKey = state.searchType to state.sortBy,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
            when {
                state.isLoading && !hasItems -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SearchPink)
                    }
                }

                state.error != null && !hasItems -> {
                    SearchMessage(
                        text = "加载失败：${state.error}",
                        action = "重试",
                        onAction = submitSearch,
                        focusRequester = retryFocus,
                    )
                }

                !hasItems -> {
                    SearchMessage(
                        text = when (state.searchType) {
                            SearchType.USER -> "没有找到相关用户"
                            SearchType.BANGUMI -> "没有找到相关番剧"
                            SearchType.MOVIE -> "没有找到相关影视"
                            SearchType.ARTICLE -> "没有找到相关专栏"
                            SearchType.LIVE -> "没有找到相关直播"
                            else -> "没有找到相关视频"
                        }
                    )
                }

                state.searchType == SearchType.USER -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        itemsIndexed(
                            items = state.users,
                            key = { _, item -> item.mid },
                        ) { index, item ->
                            val itemKey = "u:${item.mid}"
                            SearchUserRow(
                                item = item,
                                onClick = { onUserClick(item.mid) },
                                focusRequester = if (index == 0) firstResultFocus else resultFocus(itemKey),
                                onFocusChanged = { focused ->
                                    if (focused) {
                                        lastResultKey = itemKey
                                        onUserFocused(item.toTopPerson())
                                    } else {
                                        onFocusCleared()
                                    }
                                },
                            )
                        }
                        item {
                            SearchListFooter(
                                isLoadingMore = state.isLoadingMore,
                                hasMore = state.hasMore,
                                moreError = state.moreError,
                                onRetry = viewModel::retryLoadMore,
                            )
                        }
                    }
                }

                state.searchType == SearchType.BANGUMI || state.searchType == SearchType.MOVIE -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        itemsIndexed(
                            items = state.pgc,
                            key = { _, item -> item.seasonKey },
                        ) { index, item ->
                            val itemKey = "p:${item.seasonKey}"
                            SearchPgcRow(
                                item = item,
                                onClick = {
                                    if (item.seasonKey > 0) onPgcClick(item.seasonKey)
                                },
                                focusRequester = if (index == 0) firstResultFocus else resultFocus(itemKey),
                                onFocusChanged = { focused ->
                                    if (focused) {
                                        lastResultKey = itemKey
                                        onVideoFocused(item.toTopPreview())
                                    } else {
                                        onFocusCleared()
                                    }
                                },
                            )
                        }
                        item {
                            SearchListFooter(
                                isLoadingMore = state.isLoadingMore,
                                hasMore = state.hasMore,
                                moreError = state.moreError,
                                onRetry = viewModel::retryLoadMore,
                            )
                        }
                    }
                }

                state.searchType == SearchType.ARTICLE -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        itemsIndexed(
                            items = state.articles,
                            key = { _, item -> item.id },
                        ) { index, item ->
                            val itemKey = "a:${item.id}"
                            SearchArticleRow(
                                item = item,
                                onClick = { onArticleClick(item.id) },
                                focusRequester = if (index == 0) firstResultFocus else resultFocus(itemKey),
                                onFocusChanged = { focused ->
                                    if (focused) {
                                        lastResultKey = itemKey
                                        onVideoFocused(item.toTopPreview())
                                    } else {
                                        onFocusCleared()
                                    }
                                },
                            )
                        }
                        item {
                            SearchListFooter(
                                isLoadingMore = state.isLoadingMore,
                                hasMore = state.hasMore,
                                moreError = state.moreError,
                                onRetry = viewModel::retryLoadMore,
                            )
                        }
                    }
                }

                state.searchType == SearchType.LIVE -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        itemsIndexed(
                            items = state.liveRooms,
                            key = { _, item -> item.roomId },
                        ) { index, item ->
                            val itemKey = "l:${item.roomId}"
                            SearchLiveRow(
                                item = item,
                                onClick = { onLiveClick(item.roomId) },
                                focusRequester = if (index == 0) firstResultFocus else resultFocus(itemKey),
                                onFocusChanged = { focused ->
                                    if (focused) {
                                        lastResultKey = itemKey
                                        onVideoFocused(item.toTopPreview())
                                    } else {
                                        onFocusCleared()
                                    }
                                },
                            )
                        }
                        item {
                            SearchListFooter(
                                isLoadingMore = state.isLoadingMore,
                                hasMore = state.hasMore,
                                moreError = state.moreError,
                                onRetry = viewModel::retryLoadMore,
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        itemsIndexed(
                            items = state.results,
                            key = { _, item -> item.bvid },
                        ) { index, item ->
                            val itemKey = "v:${item.bvid}"
                            SearchResultRow(
                                item = item,
                                onClick = { onVideoClick(item.bvid) },
                                focusRequester = if (index == 0) firstResultFocus else resultFocus(itemKey),
                                onFocusChanged = { focused ->
                                    if (focused) {
                                        lastResultKey = itemKey
                                        onVideoFocused(item.toTopPreview())
                                    } else {
                                        onFocusCleared()
                                    }
                                },
                            )
                        }
                        item {
                            SearchListFooter(
                                isLoadingMore = state.isLoadingMore,
                                hasMore = state.hasMore,
                                moreError = state.moreError,
                                onRetry = viewModel::retryLoadMore,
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
private fun SearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    searchFocus: FocusRequester,
    backFocus: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val fieldState = rememberDuoTextFieldState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .focusRequester(backFocus)
                .duoFocusRing(CircleShape)
                .clip(CircleShape)
                .duoClickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Text("‹", color = SearchText, fontSize = 28.sp, lineHeight = 28.sp)
        }
        Spacer(Modifier.width(6.dp))
        DuoTextFieldGate(
            state = fieldState,
            focusRequester = searchFocus,
            modifier = Modifier.weight(1f).height(44.dp),
            onGateFocusChanged = { onFocusChanged(it) },
        ) { editing, gateFocused, fieldModifier ->
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                enabled = editing,
                modifier = Modifier
                    .fillMaxSize()
                    .then(fieldModifier)
                    .then(if (editing) Modifier.duoTextFieldNavigation() else Modifier)
                    .onFocusChanged {
                        focused = it.isFocused
                        onFocusChanged(it.isFocused || gateFocused)
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(SearchFieldBg)
                    .border(
                        width = 1.dp,
                        color = if (focused || gateFocused) SearchPink else Color.Transparent,
                        shape = RoundedCornerShape(22.dp),
                    ),
            textStyle = TextStyle(color = SearchText, fontSize = 14.sp),
            singleLine = true,
            cursorBrush = SolidColor(SearchPink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "搜索视频、UP 主…",
                                color = SearchSecondary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                    if (query.isNotEmpty() && editing) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .duoFocusRing(CircleShape)
                                .clip(CircleShape)
                                .duoClickable(onClick = onClear),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "清除",
                                tint = SearchSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            },
            )
        }
    }
}

@Composable
private fun SearchSuggestions(
    suggestions: List<String>,
    onPick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
    ) {
        item(key = "suggest_header") {
            SectionHeader(title = "搜索建议")
        }
        items(suggestions, key = { "suggest_$it" }) { keyword ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .duoClickable { onPick(keyword) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = SearchSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = keyword,
                    color = SearchText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchInitialContent(
    history: List<String>,
    hotSearches: List<String>,
    onHistoryClick: (String) -> Unit,
    onHistoryDelete: (String) -> Unit,
    onClearHistory: () -> Unit,
    onHotClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
    ) {
        item(key = "history_header") {
            SectionHeader(
                title = "搜索历史",
                action = "清空",
                actionEnabled = history.isNotEmpty(),
                onAction = onClearHistory,
            )
        }
        if (history.isEmpty()) {
            item(key = "history_empty") {
                Text(
                    text = "暂无搜索历史",
                    color = SearchSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 10.dp),
                )
            }
        } else {
            items(history, key = { "history_$it" }) { keyword ->
                HistoryRow(
                    keyword = keyword,
                    onClick = { onHistoryClick(keyword) },
                    onDelete = { onHistoryDelete(keyword) },
                )
            }
        }

        item(key = "hot_header") {
            Spacer(Modifier.height(10.dp))
            SectionHeader(title = "热门搜索")
        }
        item(key = "hot_chips") {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                hotSearches.take(6).forEach { keyword ->
                    HotChip(keyword = keyword, onClick = { onHotClick(keyword) })
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String? = null,
    actionEnabled: Boolean = true,
    onAction: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = SearchText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.weight(1f))
        if (action != null) {
            Box(
                modifier = Modifier
                    .duoFocusRing(RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .duoClickable(enabled = actionEnabled, onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text(
                    text = action,
                    color = if (actionEnabled) SearchSecondary else SearchSecondary.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun HistoryRow(
    keyword: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .duoFocusRing(RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .duoClickable(onClick = onClick)
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = keyword,
            color = SearchText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .duoFocusRing(CircleShape)
                .clip(CircleShape)
                .duoClickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "删除",
                tint = SearchSecondary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun HotChip(
    keyword: String,
    onClick: () -> Unit,
) {
    Text(
        text = keyword,
        color = SearchText,
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .widthIn(max = 220.dp)
            .duoFocusRing(RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(SearchFieldBg)
            .duoClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    )
}

@Composable
private fun SearchTypeRow(
    selected: SearchType,
    onSelect: (SearchType) -> Unit,
    focusRequesters: List<FocusRequester> = emptyList(),
    onChipFocusChanged: (Boolean) -> Unit = {},
) {
    val rects = remember { mutableStateMapOf<Int, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val types = SearchType.values()
    val selectedIndex = types.indexOf(selected).coerceAtLeast(0)
    Box(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .onGloballyPositioned { origin = it.positionInRoot() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            types.forEachIndexed { index, type ->
                val isSelected = type == selected
                val pressSource = remember { MutableInteractionSource() }
                val chipText by animateColorAsState(
                    targetValue = if (isSelected) SearchPink else SearchSecondary,
                    animationSpec = tween(DuoMotion.STATE_MS),
                    label = "searchTypeText",
                )
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .then(if (index < focusRequesters.size) Modifier.focusRequester(focusRequesters[index]) else Modifier)
                        .onGloballyPositioned { rects[index] = it.boundsInRoot() }
                        .onFocusChanged { onChipFocusChanged(it.isFocused) }
                        .duoFocusRing(RoundedCornerShape(6.dp))
                        .duoPressEffect(pressSource)
                        .duoClickable(enabled = true, interactionSource = pressSource) { onSelect(type) }
                        .padding(horizontal = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = type.label,
                        color = chipText,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(18.dp))
            }
        }
        DuoSlidingIndicator(
            bounds = rects[selectedIndex],
            containerOrigin = origin,
            color = SearchPink,
            modifier = Modifier.align(Alignment.TopStart),
            height = 2.dp,
            bottomInset = 0.dp,
        )
    }
}

@Composable
private fun SortRow(
    selected: SearchSortOption,
    onSelect: (SearchSortOption) -> Unit,
    focusRequesters: List<FocusRequester> = emptyList(),
    onChipFocusChanged: (Boolean) -> Unit = {},
) {
    val rects = remember { mutableStateMapOf<Int, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val options = SearchSort.options
    val selectedIndex = options.indexOfFirst { it.value == selected.value }.coerceAtLeast(0)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        DuoFilterRailSurface(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.align(Alignment.CenterStart).width(24.dp).height(34.dp),
                contentAlignment = Alignment.Center,
            ) { DuoFilterLeadIcon(sort = true) }
            Box(
                modifier = Modifier
                    .padding(start = 24.dp)
                    .fillMaxSize()
                    .onGloballyPositioned { origin = it.positionInRoot() }
            ) {
                DuoSlidingIndicator(
                    bounds = rects[selectedIndex],
                    containerOrigin = origin,
                    color = SearchPink.copy(alpha = 0.15f),
                    modifier = Modifier.align(Alignment.TopStart),
                    height = 24.dp,
                    shape = RoundedCornerShape(50),
                    borderColor = SearchPink.copy(alpha = 0.28f),
                    borderWidth = 1.dp,
                )
                Row(
                    modifier = Modifier.height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    options.forEachIndexed { index, option ->
                        val isSelected = option.value == selected.value
                        val pressSource = remember { MutableInteractionSource() }
                        val sortText by animateColorAsState(
                            targetValue = if (isSelected) SearchPink else SearchSecondary,
                            animationSpec = tween(DuoMotion.STATE_MS),
                            label = "sortText",
                        )
                        Box(
                            modifier = Modifier
                                .height(24.dp)
                                .then(if (index < focusRequesters.size) Modifier.focusRequester(focusRequesters[index]) else Modifier)
                                .onFocusChanged { onChipFocusChanged(it.isFocused) }
                                .onGloballyPositioned { rects[index] = it.boundsInRoot() }
                                .duoFocusRing(RoundedCornerShape(50))
                                .duoPressEffect(pressSource)
                                .duoClickable(enabled = true, interactionSource = pressSource) { onSelect(option) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = option.label,
                                color = sortText,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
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
private fun SearchResultRow(
    item: SearchVideoItem,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier
                }
            )
            .onFocusChanged {
                focused = it.hasFocus
                onFocusChanged(it.hasFocus)
            }
            .duoClickable(onClick = onClick)
            // Inside the focus target on purpose: Compose's bring-into-view
            // otherwise scrolls the card flush to the viewport edge and the
            // outer ring is clipped when the list returns to the top.
            .padding(vertical = 7.dp)
            .height(84.dp)
            .duoFocusRing(RoundedCornerShape(8.dp), focused = focused)
            .clip(RoundedCornerShape(8.dp))
            .background(SearchCardBg)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(128.dp)
                .height(72.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(SearchFieldBg),
        ) {
            AsyncImage(
                model = fixPic(item.pic),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (item.duration.isNotBlank()) {
                Text(
                    text = item.duration,
                    color = Color.White,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.title,
                color = SearchText,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = buildString {
                    item.author.takeIf { it.isNotBlank() }?.let { append(it) }
                    if (item.playCount > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${formatCount(item.playCount)}播放")
                    }
                    if (item.duration.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(item.duration)
                    }
                },
                color = SearchSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchPgcRow(
    item: SearchPgcItem,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier
                }
            )
            .onFocusChanged {
                focused = it.hasFocus
                onFocusChanged(it.hasFocus)
            }
            .duoClickable(onClick = onClick)
            .padding(vertical = 7.dp)
            .height(96.dp)
            .duoFocusRing(RoundedCornerShape(8.dp), focused = focused)
            .clip(RoundedCornerShape(8.dp))
            .background(SearchCardBg)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(66.dp)
                .height(84.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(SearchFieldBg),
        ) {
            AsyncImage(
                model = fixPic(item.cover.orEmpty()),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            item.badge?.takeIf { it.isNotBlank() }?.let { badge ->
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 8.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(SearchPink.copy(alpha = 0.9f))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }
            if (item.score > 0.0) {
                Text(
                    text = "${item.score} 分",
                    color = Color.White,
                    fontSize = 8.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.title.orEmpty(),
                color = SearchText,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = buildString {
                    item.seasonTypeName?.takeIf { it.isNotBlank() }?.let { append(it) }
                    item.areas?.takeIf { it.isNotBlank() }?.let {
                        if (isNotEmpty()) append(" · ")
                        append(it)
                    }
                    item.indexShow?.takeIf { it.isNotBlank() }?.let {
                        if (isNotEmpty()) append(" · ")
                        append(it)
                    }
                    item.staff?.takeIf { it.isNotBlank() }?.let {
                        if (isNotEmpty()) append(" · ")
                        append(it)
                    }
                },
                color = SearchSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun SearchPgcItem.toTopPreview(): TopPreviewUi = TopPreviewUi(
    bvid = "",
    title = title.orEmpty(),
    coverUrl = fixPic(cover.orEmpty()),
    ownerName = "哔哩哔哩${seasonTypeName.orEmpty().ifBlank { "番剧 / 影视" }}",
    ownerLabel = "番剧 / 影视",
    description = listOfNotNull(
        score.takeIf { it > 0.0 }?.let { "$it 分" },
        indexShow?.takeIf { it.isNotBlank() },
        staff?.takeIf { it.isNotBlank() },
    ).joinToString(" · "),
    category = seasonTypeName.orEmpty(),
    coverFit = true,
    eyebrow = "● 搜索 · 即将播放",
)

@Composable
private fun SearchArticleRow(
    item: SearchArticleItem,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier
                }
            )
            .onFocusChanged {
                focused = it.hasFocus
                onFocusChanged(it.hasFocus)
            }
            .duoClickable(onClick = onClick)
            .padding(vertical = 7.dp)
            .height(84.dp)
            .duoFocusRing(RoundedCornerShape(8.dp), focused = focused)
            .clip(RoundedCornerShape(8.dp))
            .background(SearchCardBg)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(128.dp)
                .height(72.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(SearchFieldBg),
        ) {
            AsyncImage(
                model = fixPic(item.imageUrls?.firstOrNull().orEmpty()),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = "专栏",
                color = Color.White,
                fontSize = 8.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(SearchPink.copy(alpha = 0.9f))
                    .padding(horizontal = 3.dp, vertical = 1.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.title.orEmpty(),
                color = SearchText,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = buildString {
                    item.author?.takeIf { it.isNotBlank() }?.let { append(it) }
                    item.categoryName?.takeIf { it.isNotBlank() }?.let {
                        if (isNotEmpty()) append(" · ")
                        append(it)
                    }
                    if (item.view > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${formatCount(item.view)}阅读")
                    }
                },
                color = SearchSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun SearchArticleItem.toTopPreview(): TopPreviewUi = TopPreviewUi(
    bvid = "",
    title = title.orEmpty(),
    coverUrl = fixPic(imageUrls?.firstOrNull().orEmpty()),
    ownerName = author.orEmpty(),
    description = desc.orEmpty(),
    category = categoryName.orEmpty(),
    playCount = view,
    ownerLabel = "作者",
    eyebrow = "● 搜索 · 专栏",
    actionHint = "阅读全文",
)

@Composable
private fun SearchLiveRow(
    item: SearchLiveItem,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    val isLive = item.liveStatus == 1
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier
                }
            )
            .onFocusChanged {
                focused = it.hasFocus
                onFocusChanged(it.hasFocus)
            }
            .duoClickable(onClick = onClick)
            .padding(vertical = 7.dp)
            .height(84.dp)
            .duoFocusRing(RoundedCornerShape(8.dp), focused = focused)
            .clip(RoundedCornerShape(8.dp))
            .background(SearchCardBg)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(128.dp)
                .height(72.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(SearchFieldBg),
        ) {
            AsyncImage(
                model = fixPic(item.cover?.takeIf { it.isNotBlank() } ?: item.pic.orEmpty()),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = if (isLive) "直播中" else "未开播",
                color = Color.White,
                fontSize = 8.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (isLive) SearchPink.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.72f)
                    )
                    .padding(horizontal = 3.dp, vertical = 1.dp),
            )
            if (isLive && item.online > 0) {
                Text(
                    text = "${formatCount(item.online)}人气",
                    color = Color.White,
                    fontSize = 8.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.title.orEmpty(),
                color = SearchText,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = buildString {
                    item.uname?.takeIf { it.isNotBlank() }?.let { append(it) }
                    (item.area?.takeIf { it.isNotBlank() } ?: item.cateName?.takeIf { it.isNotBlank() })?.let {
                        if (isNotEmpty()) append(" · ")
                        append(it)
                    }
                },
                color = SearchSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun SearchLiveItem.toTopPreview(): TopPreviewUi = TopPreviewUi(
    bvid = "",
    title = title.orEmpty(),
    coverUrl = fixPic(cover?.takeIf { it.isNotBlank() } ?: pic.orEmpty()),
    ownerName = uname.orEmpty(),
    ownerFace = fixPic(uface.orEmpty()),
    playCount = online,
    description = listOfNotNull(
        area?.takeIf { it.isNotBlank() },
        cateName?.takeIf { it.isNotBlank() },
    ).joinToString(" · "),
    category = "直播",
    ownerLabel = "主播",
    eyebrow = if (liveStatus == 1) "● 搜索 · 直播中" else "● 搜索 · 未开播",
    actionHint = "进入直播间",
)

@Composable
private fun SearchUserRow(
    item: SearchUserItem,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier
                }
            )
            .onFocusChanged {
                focused = it.hasFocus
                onFocusChanged(it.hasFocus)
            }
            .duoClickable(onClick = onClick)
            .padding(vertical = 7.dp)
            .height(88.dp)
            .duoFocusRing(RoundedCornerShape(8.dp), focused = focused)
            .clip(RoundedCornerShape(8.dp))
            .background(SearchCardBg)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SearchFieldBg),
        ) {
            AsyncImage(
                model = fixPic(item.avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.uname,
                    color = SearchText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = item.badgeLabel(),
                    color = SearchPink,
                    fontSize = 9.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(SearchPink.copy(alpha = 0.12f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.sign.ifBlank { "这个 UP 主还没有填写签名。" },
                color = SearchSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = buildString {
                    append("UID ${item.mid}")
                    item.metaLine().takeIf { it.isNotEmpty() }?.let { append(" · ").append(it) }
                    if (item.level > 0) append(" · Lv${item.level}")
                },
                color = SearchSecondary.copy(alpha = 0.8f),
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchListFooter(
    isLoadingMore: Boolean,
    hasMore: Boolean,
    moreError: String?,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoadingMore -> {
                CircularProgressIndicator(
                    color = SearchPink,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
            }

            moreError != null -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "加载失败：$moreError",
                        color = SearchSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 360.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .duoFocusRing(RoundedCornerShape(6.dp))
                            .clip(RoundedCornerShape(6.dp))
                            .duoClickable(onClick = onRetry)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text("重试", color = SearchPink, fontSize = 11.sp)
                    }
                }
            }

            !hasMore -> {
                Text(
                    text = "没有更多了",
                    color = SearchSecondary.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun SearchMessage(
    text: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            color = SearchSecondary,
            fontSize = 13.sp,
        )
        if (action != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .then(
                        if (focusRequester != null) {
                            Modifier.focusRequester(focusRequester)
                        } else {
                            Modifier
                        }
                    )
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .duoClickable(onClick = onAction)
                    .background(SearchFieldBg)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(action, color = SearchPink, fontSize = 12.sp)
            }
        }
    }
}

private fun searchAmbient(state: SearchUiState, searchFocused: Boolean): TopAmbientUi {
    val isUser = state.searchType == SearchType.USER
    val isPgc = state.searchType == SearchType.BANGUMI || state.searchType == SearchType.MOVIE
    val itemCount = when (state.searchType) {
        SearchType.USER -> state.users.size
        SearchType.BANGUMI, SearchType.MOVIE -> state.pgc.size
        else -> state.results.size
    }
    val unit = when (state.searchType) {
        SearchType.USER -> "位用户"
        SearchType.BANGUMI, SearchType.MOVIE -> "部"
        else -> "条结果"
    }
    val title: String
    val subtitle: String
    when {
        !state.hasSearched -> {
            title = "搜索 B 站。"
            subtitle = "下屏输入关键词；历史、热门搜索和排序都在下屏，上屏展示结果预览。"
        }
        state.isLoading -> {
            title = "正在搜索「${state.query}」。"
            subtitle = "结果返回后，聚焦任意条目即可在上屏查看预览。"
        }
        state.error != null && itemCount == 0 -> {
            title = "搜索没有完成。"
            subtitle = "请在下屏重试，或换一个关键词。"
        }
        itemCount == 0 -> {
            title = "没有找到「${state.query}」。"
            subtitle = "换一个关键词，或回到下屏看看热门搜索。"
        }
        searchFocused -> {
            title = "搜索「${state.query}」。"
            subtitle = if (isUser) {
                "共 $itemCount 位用户；方向键回到结果列表，确认键进入 UP 主空间。"
            } else if (isPgc) {
                "共 $itemCount 部；方向键回到结果列表，确认键进入播放。"
            } else {
                "共 $itemCount 条结果；方向键回到结果列表，B 直接播放。"
            }
        }
        else -> {
            title = "搜索「${state.query}」。"
            subtitle = "共 $itemCount $unit。"
        }
    }
    return TopAmbientUi(
        eyebrow = "SEARCH / 搜索",
        title = title,
        subtitle = subtitle,
        glyph = TopGlyph.SEARCH,
    )
}

private fun SearchVideoItem.toTopPreview(): TopPreviewUi = TopPreviewUi(
    bvid = bvid,
    title = title,
    coverUrl = pic,
    ownerName = author,
    ownerFace = authorAvatar.orEmpty(),
    playCount = playCount,
    danmakuCount = danmakuCount,
    pubdate = pubdate,
    duration = duration,
    description = description,
)

private fun SearchUserItem.toTopPerson(): TopPersonUi = TopPersonUi(
    eyebrow = "SEARCH / 用户",
    mid = mid,
    name = uname,
    subtitle = buildString {
        append("UID $mid")
        if (level > 0) append(" · Lv$level")
    },
    description = sign.ifBlank { "这个 UP 主还没有填写签名。" },
    badge = badgeLabel(),
    avatarUrl = avatar,
    glyph = TopGlyph.PERSON,
    stats = listOf(
        TopPersonStat(formatCount(fans), "粉丝"),
        TopPersonStat(formatCount(videos), "视频"),
    ),
)
