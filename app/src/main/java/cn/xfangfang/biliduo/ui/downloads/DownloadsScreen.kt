@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package cn.xfangfang.biliduo.ui.downloads

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import cn.xfangfang.biliduo.data.local.AppSettings
import cn.xfangfang.biliduo.data.model.DownloadInfo
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.ui.common.DuoConfirmOverlay
import cn.xfangfang.biliduo.ui.common.DuoEmptyState
import cn.xfangfang.biliduo.ui.common.DuoIconAction
import cn.xfangfang.biliduo.ui.common.DuoPageHeader
import cn.xfangfang.biliduo.ui.common.DuoPalette
import cn.xfangfang.biliduo.ui.common.DuoPillButton
import cn.xfangfang.biliduo.ui.common.DuoSearchField
import cn.xfangfang.biliduo.ui.duo.requestPageFocus
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.DuoCollapsibleRow
import cn.xfangfang.biliduo.ui.duo.DuoDeferred
import cn.xfangfang.biliduo.ui.duo.duoPressEffect
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabContent
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabColumn
import cn.xfangfang.biliduo.ui.duo.DuoPageFocusGate
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.duo.restoreDuoPageFocusLater
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.duo.duoTabCycling
import cn.xfangfang.biliduo.ui.top.TopAmbientUi
import cn.xfangfang.biliduo.ui.top.TopGlyph
import cn.xfangfang.biliduo.ui.top.TopPreviewUi
import cn.xfangfang.biliduo.util.fixPic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import cn.xfangfang.biliduo.ui.duo.DuoSlidingIndicator
import cn.xfangfang.biliduo.ui.duo.DuoFilterRailSurface
import cn.xfangfang.biliduo.ui.duo.DuoFilterLeadIcon

@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    onPlay: (bvid: String, cid: Long) -> Unit,
    onBrowse: () -> Unit = {},
    onVideoFocused: (TopPreviewUi) -> Unit = {},
    onFocusCleared: () -> Unit = {},
    onTopAmbient: (TopAmbientUi) -> Unit = {},
    session: DuoSessionViewModel? = null,
    viewModel: DownloadsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
) {
    val items by viewModel.items.collectAsState()
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val searchFocus = remember { FocusRequester() }
    val searchCancelFocus = remember { FocusRequester() }
    val firstItemFocus = remember { FocusRequester() }
    val emptyActionFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    var searchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(DownloadFilter.ALL) }
    var confirmResume by remember { mutableStateOf<DownloadInfo?>(null) }
    var confirmResumeAll by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<DownloadInfo?>(null) }
    var confirmDeleteGroup by remember { mutableStateOf<DownloadGroup?>(null) }
    var confirmClearCompleted by remember { mutableStateOf(false) }
    var pendingActionFocus by remember { mutableStateOf<FocusRequester?>(null) }
    var pendingListEpoch by remember { mutableLongStateOf(-1L) }
    var pendingFilterFocus by remember { mutableStateOf(false) }
    var pendingFilterEpoch by remember { mutableLongStateOf(-1L) }
    var chipOwnsFocus by remember { mutableStateOf(false) }
    val entryEpoch = remember { DuoFocusController.interactionEpoch() }
    val resumeAllFocus = remember { FocusRequester() }
    val clearCompletedFocus = remember { FocusRequester() }
    var lastFocusedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var removingKey by remember { mutableStateOf<String?>(null) }
    var removingSubId by remember { mutableStateOf<String?>(null) }
    var bulkRemovingKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var bulkRemovingSubIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val itemFocuses = remember { mutableMapOf<String, FocusRequester>() }
    fun downloadItemKey(item: DownloadListItem): String = when (item) {
        is DownloadListItem.Single -> item.download.id
        is DownloadListItem.Group -> "group_${item.group.bvid}"
    }
    fun downloadFocus(key: String): FocusRequester =
        itemFocuses.getOrPut(key) { FocusRequester() }
    LaunchedEffect(items, removingSubId) {
        val id = removingSubId ?: return@LaunchedEffect
        val stillThere = items.any {
            when (it) {
                is DownloadListItem.Single -> it.download.id == id
                is DownloadListItem.Group -> it.group.downloads.any { d -> d.id == id }
            }
        }
        if (!stillThere) removingSubId = null
    }
    val filters = DownloadFilter.values()
    val filterFocusers = remember(filters.size) { List(filters.size) { FocusRequester() } }
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }

    val displayItems = remember(items, searchQuery, filter) {
        filterDownloadItems(items, searchQuery, filter)
    }
    LaunchedEffect(items, displayItems, removingKey) {
        val key = removingKey ?: return@LaunchedEffect
        if (displayItems.none { downloadItemKey(it) == key }) removingKey = null
    }
    RegisterDuoPrimaryFocus(
        "downloads_primary",
        if (displayItems.isNotEmpty()) firstItemFocus else emptyActionFocus,
    )
    val completedCount = remember(items) {
        items.sumOf { item ->
            when (item) {
                is DownloadListItem.Single -> if (item.download.status == DownloadInfo.STATUS_COMPLETED) 1 else 0
                is DownloadListItem.Group -> item.group.downloads.count { it.status == DownloadInfo.STATUS_COMPLETED }
            }
        }
    }
    val totalDownloadCount = remember(items) {
        items.sumOf { item ->
            when (item) {
                is DownloadListItem.Single -> 1
                is DownloadListItem.Group -> item.group.downloads.size
            }
        }
    }
    val displayTaskCount = remember(displayItems) {
        displayItems.sumOf { item ->
            when (item) {
                is DownloadListItem.Single -> 1
                is DownloadListItem.Group -> item.group.downloads.size
            }
        }
    }
    val activeDownloadCount = remember(items) {
        items.sumOf { item ->
            when (item) {
                is DownloadListItem.Single ->
                    if (item.download.status == DownloadInfo.STATUS_PENDING ||
                        item.download.status == DownloadInfo.STATUS_DOWNLOADING
                    ) 1 else 0
                is DownloadListItem.Group -> item.group.downloads.count {
                    it.status == DownloadInfo.STATUS_PENDING ||
                        it.status == DownloadInfo.STATUS_DOWNLOADING
                }
            }
        }
    }
    val resumableCount = remember(items) {
        items.sumOf { item ->
            when (item) {
                is DownloadListItem.Single ->
                    if (item.download.status == DownloadInfo.STATUS_PAUSED ||
                        item.download.status == DownloadInfo.STATUS_FAILED
                    ) 1 else 0
                is DownloadListItem.Group -> item.group.downloads.count {
                    it.status == DownloadInfo.STATUS_PAUSED ||
                        it.status == DownloadInfo.STATUS_FAILED
                }
            }
        }
    }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(items.size, displayItems.size, searchMode) {
        if (!searchMode) {
            when {
                items.isEmpty() -> onTopAmbient(
                    TopAmbientUi(
                        eyebrow = "DOWNLOADS / 本地",
                        title = "本地缓存，\n离线也能看。",
                        subtitle = "在视频简介里点「下载」，完成后会出现在下屏；上屏展示封面、清晰度与文件信息。",
                        glyph = TopGlyph.DOWNLOAD,
                    )
                )
                displayItems.isEmpty() -> onTopAmbient(
                    TopAmbientUi(
                        eyebrow = "DOWNLOADS / 本地",
                        title = "没有找到匹配的下载。",
                        subtitle = "换一个关键词，或退出搜索查看全部本地缓存。",
                        glyph = TopGlyph.SEARCH,
                    )
                )
            }
        }
    }
    LaunchedEffect(items.size, displayItems.size, searchMode, filter) {
        if (searchMode || chipOwnsFocus) return@LaunchedEffect
        if (DuoPageFocusGate.railLocked) return@LaunchedEffect
        val epoch = if (pendingListEpoch >= 0L) pendingListEpoch else entryEpoch
        if (displayItems.isNotEmpty()) {
            val savedKey = lastFocusedKey
            val savedIndex = if (savedKey != null) {
                displayItems.indexOfFirst { downloadItemKey(it) == savedKey }
            } else {
                -1
            }
            if (savedIndex >= 0) {
                val target = if (savedIndex == 0) firstItemFocus else downloadFocus(savedKey!!)
                scope.launch {
                    runCatching { listState.scrollToItem(savedIndex) }
                    requestDuoFocusWhenReady(target, epoch, maxFrames = 4)
                }
            } else {
                requestDuoFocusWhenReady(firstItemFocus, epoch)
            }
        } else {
            requestDuoFocusWhenReady(emptyActionFocus, epoch)
        }
        pendingListEpoch = -1L
    }
    LaunchedEffect(searchMode) {
        if (searchMode) {
            // C: the input is not focused on entry; keep the ring on 取消.
            requestDuoFocusWhenReady(searchCancelFocus, DuoFocusController.interactionEpoch())
        } else {
            keyboard?.hide()
        }
    }
    fun restoreFocus(focus: FocusRequester?) {
        restoreDuoPageFocusLater(focus, scope)
    }

    fun closeConfirmResume() {
        val focus = pendingActionFocus
        confirmResume = null
        restoreFocus(focus)
    }

    fun closeConfirmResumeAll() {
        val focus = pendingActionFocus
        confirmResumeAll = false
        restoreFocus(focus)
    }

    fun closeConfirmDelete() {
        val focus = pendingActionFocus
        confirmDelete = null
        restoreFocus(focus)
    }

    fun closeConfirmDeleteGroup() {
        val focus = pendingActionFocus
        confirmDeleteGroup = null
        restoreFocus(focus)
    }

    fun closeConfirmClearCompleted() {
        val focus = pendingActionFocus
        confirmClearCompleted = false
        restoreFocus(focus)
    }

    LaunchedEffect(confirmResume, confirmResumeAll, confirmDelete, confirmDeleteGroup, confirmClearCompleted, searchMode, session) {
        val cancel = when {
            confirmResume != null -> ({ closeConfirmResume() })
            confirmResumeAll -> ({ closeConfirmResumeAll() })
            confirmDelete != null -> ({ closeConfirmDelete() })
            confirmDeleteGroup != null -> ({ closeConfirmDeleteGroup() })
            confirmClearCompleted -> ({ closeConfirmClearCompleted() })
            searchMode -> ({
                chipOwnsFocus = false
                pendingListEpoch = DuoFocusController.interactionEpoch()
                searchMode = false
                searchQuery = ""
            })
            else -> null
        }
        if (cancel != null) {
            session?.setBackInterceptor {
                cancel()
                true
            }
        } else {
            session?.setBackInterceptor(null)
        }
    }
    DisposableEffect(session) {
        onDispose { session?.setBackInterceptor(null) }
    }
    BackHandler(searchMode) {
        chipOwnsFocus = false
        pendingListEpoch = DuoFocusController.interactionEpoch()
        searchMode = false
        searchQuery = ""
    }

    fun exitSearch() {
        pendingListEpoch = DuoFocusController.interactionEpoch()
        chipOwnsFocus = false
        searchMode = false
        searchQuery = ""
    }

    fun fallbackContentFocus(): FocusRequester = filterFocusers.getOrNull(filters.indexOf(filter))
        ?: if (displayItems.isNotEmpty()) firstItemFocus else emptyActionFocus

    fun requestResume(download: DownloadInfo, opener: FocusRequester?) {
        pendingActionFocus = opener
        if (AppSettings.wifiOnlyDownload && !AppSettings.isWifiConnected(context)) {
            confirmResume = download
        } else {
            viewModel.resumeDownload(download)
        }
    }

    fun requestResumeAll(opener: FocusRequester?) {
        pendingActionFocus = opener
        if (AppSettings.wifiOnlyDownload && !AppSettings.isWifiConnected(context)) {
            confirmResumeAll = true
        } else {
            viewModel.resumeAll()
        }
    }

    LaunchedEffect(filter, pendingFilterFocus) {
        if (!pendingFilterFocus) return@LaunchedEffect
        val epoch = if (pendingFilterEpoch >= 0L) {
            pendingFilterEpoch
        } else {
            DuoFocusController.interactionEpoch()
        }
        val index = filters.indexOf(filter)
        requestDuoFocusWhenReady(filterFocusers.getOrNull(index), epoch)
        pendingFilterFocus = false
        pendingFilterEpoch = -1L
    }
    fun cycleFilter(step: Int) {
        val index = filters.indexOf(filter)
        if (index < 0) return
        chipOwnsFocus = true
        pendingFilterEpoch = DuoFocusController.interactionEpoch()
        pendingFilterFocus = true
        filter = filters[(index + step + filters.size) % filters.size]
    }

    // Down from the header must enter the page content, never the app rail.
    fun contentFocus(): FocusRequester = when {
        searchMode -> searchFocus
        items.isNotEmpty() -> filterFocusers.getOrNull(filters.indexOf(filter)) ?: firstItemFocus
        else -> emptyActionFocus
    }
    val headerDown = Modifier.focusProperties { down = contentFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DuoPalette.Bg)
            .duoTabCycling(
                onPreviousTab = { cycleFilter(-1) },
                onNextTab = { cycleFilter(1) },
            ),
    ) {
        DuoPageHeader(
            title = "我的下载",
            onBack = { if (searchMode) exitSearch() else onBack() },
            backModifier = Modifier.focusRequester(backFocus).then(headerDown),
            actions = {
                if (activeDownloadCount > 0) {
                    DuoIconAction(
                        icon = Icons.Default.Pause,
                        contentDescription = "全部暂停",
                        tint = DuoPalette.Secondary,
                        onClick = { viewModel.pauseAll() },
                        modifier = headerDown,
                    )
                }
                if (resumableCount > 0) {
                    DuoIconAction(
                        icon = Icons.Default.PlayArrow,
                        contentDescription = "全部继续",
                        tint = DuoPalette.Pink,
                        onClick = { requestResumeAll(resumeAllFocus) },
                        modifier = Modifier.focusRequester(resumeAllFocus).then(headerDown),
                    )
                }
                if (completedCount > 0) {
                    DuoIconAction(
                        icon = Icons.Outlined.DeleteSweep,
                        contentDescription = "清除已完成",
                        tint = DuoPalette.Secondary,
                        onClick = {
                            pendingActionFocus = clearCompletedFocus
                            confirmClearCompleted = true
                        },
                        modifier = Modifier.focusRequester(clearCompletedFocus).then(headerDown),
                    )
                }
                if (!searchMode) {
                    DuoIconAction(
                        icon = Icons.Default.Search,
                        contentDescription = "搜索下载",
                        tint = DuoPalette.Text,
                        onClick = { searchMode = true },
                        modifier = headerDown,
                    )
                }
            },
        )

        if (searchMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuoSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "搜索下载视频",
                    focusRequester = searchFocus,
                    modifier = Modifier.weight(1f),
                    onSubmit = { keyboard?.hide() },
                    onClear = { searchQuery = "" },
                )
                Spacer(Modifier.width(8.dp))
                DuoPillButton(text = "取消", onClick = { exitSearch() }, focusRequester = searchCancelFocus)
            }
        }

        if (items.isNotEmpty()) {
            DownloadFilterRow(
                selected = filter,
                focusRequesters = filterFocusers,
                allCount = totalDownloadCount,
                activeCount = totalDownloadCount - completedCount,
                completedCount = completedCount,
                onSelect = {
                    chipOwnsFocus = true
                    pendingFilterEpoch = DuoFocusController.interactionEpoch()
                    pendingFilterFocus = true
                    filter = it
                },
            )
        }

        DuoAnimatedTabContent(
            tabKey = filter,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            when {
                items.isEmpty() -> {
                    DuoEmptyState(
                        title = "暂无下载",
                        hint = "在视频简介里点「下载」后会出现在这里",
                        actionText = "去首页找视频",
                        onAction = onBrowse,
                        focusRequester = emptyActionFocus,
                        upFocus = backFocus,
                    )
                }
                displayItems.isEmpty() -> {
                    DuoEmptyState(
                        title = when {
                            searchQuery.isNotBlank() -> "未找到匹配的下载"
                            filter == DownloadFilter.ACTIVE -> "没有进行中的下载"
                            filter == DownloadFilter.COMPLETED -> "还没有已完成的下载"
                            else -> "暂无下载"
                        },
                        hint = when {
                            searchQuery.isNotBlank() -> "换一个关键词，或清除搜索"
                            filter != DownloadFilter.ALL -> "切换到「全部」查看所有任务"
                            else -> null
                        },
                        actionText = if (searchQuery.isNotBlank() || filter != DownloadFilter.ALL) {
                            "查看全部"
                        } else {
                            "去首页找视频"
                        },
                        onAction = {
                            if (searchQuery.isNotBlank() || filter != DownloadFilter.ALL) {
                                chipOwnsFocus = false
                                pendingListEpoch = DuoFocusController.interactionEpoch()
                                searchQuery = ""
                                filter = DownloadFilter.ALL
                            } else {
                                onBrowse()
                            }
                        },
                        focusRequester = emptyActionFocus,
                        upFocus = backFocus,
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(
                            items = displayItems,
                            key = {
                                when (it) {
                                    is DownloadListItem.Single -> it.download.id
                                    is DownloadListItem.Group -> "group_${it.group.bvid}"
                                }
                            },
                        ) { item ->
                            val itemKey = downloadItemKey(item)
                            val removing = removingKey == itemKey || itemKey in bulkRemovingKeys
                            Column(modifier = Modifier.animateItemPlacement()) {
                            DuoCollapsibleRow(removing = removing) {
                            Column {
                            when (item) {
                                is DownloadListItem.Single -> DownloadCard(
                                    download = item.download,
                                    removing = removing,
                                    firstFocus = if (removing) null else if (
                                        displayItems.firstOrNull() === item
                                    ) firstItemFocus else downloadFocus(itemKey),
                                    onPlay = { onPlay(item.download.bvid, item.download.cid) },
                                    onDelete = { focus ->
                                        pendingActionFocus = focus
                                        confirmDelete = item.download
                                    },
                                    onPause = { viewModel.pauseDownload(item.download) },
                                    onResume = { opener -> requestResume(item.download, opener) },
                                    onFocused = {
                                        lastFocusedKey = itemKey
                                        onVideoFocused(downloadTopPreview(it))
                                    },
                                )
                                is DownloadListItem.Group -> {
                                    val expanded = expandedMap[item.group.bvid] ?: false
                                    DownloadGroupHeader(
                                        group = item.group,
                                        expanded = expanded,
                                        removing = removing,
                                        firstFocus = if (removing) null else if (
                                            displayItems.firstOrNull() === item
                                        ) firstItemFocus else downloadFocus(itemKey),
                                        onToggle = { expandedMap[item.group.bvid] = !expanded },
                                        onDelete = { focus ->
                                            pendingActionFocus = focus
                                            confirmDeleteGroup = item.group
                                        },
                                        onFocused = {
                                            lastFocusedKey = itemKey
                                            onVideoFocused(groupTopPreview(it))
                                        },
                                    )
                                    if (expanded) {
                                        item.group.downloads.forEach { download ->
                                            val subRemoving = removingSubId == download.id || download.id in bulkRemovingSubIds
                                            DuoCollapsibleRow(removing = subRemoving) {
                                            DownloadSubRow(
                                                download = download,
                                                removing = subRemoving,
                                                onPlay = { onPlay(download.bvid, download.cid) },
                                                onDelete = { focus ->
                                                    pendingActionFocus = focus
                                                    confirmDelete = download
                                                },
                                                onPause = { viewModel.pauseDownload(download) },
                                                onResume = { opener -> requestResume(download, opener) },
                                                onFocused = {
                                                    lastFocusedKey = itemKey
                                                    onVideoFocused(downloadTopPreview(it))
                                                },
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
                        item(key = "footer") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "共 $displayTaskCount 项下载 · ${formatFileSize(
                                        items.sumOf { item ->
                                            when (item) {
                                                is DownloadListItem.Single -> item.download.fileSize
                                                is DownloadListItem.Group ->
                                                    item.group.downloads.sumOf { it.fileSize }
                                            }
                                        }
                                    )}",
                                    color = DuoPalette.Tertiary,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    confirmResume?.let { download ->
        DuoConfirmOverlay(
            title = "移动网络下载",
            message = "当前不是 WiFi，继续下载「${download.title}」会消耗流量。",
            confirmText = "继续下载",
            danger = false,
            onConfirm = {
                confirmResume = null
                val opener = pendingActionFocus
                pendingActionFocus = null
                val epoch = DuoFocusController.interactionEpoch()
                viewModel.resumeDownload(download)
                scope.launch {
                    if (!requestDuoFocusWhenReady(opener, epoch)) {
                        requestDuoFocusWhenReady(fallbackContentFocus(), epoch)
                    }
                }
            },
            onCancel = {
                closeConfirmResume()
            },
            session = null,
        )
    }
    if (confirmResumeAll) {
        DuoConfirmOverlay(
            title = "移动网络下载",
            message = "当前不是 WiFi，继续全部 $resumableCount 个任务会消耗流量。",
            confirmText = "全部继续",
            danger = false,
            onConfirm = {
                confirmResumeAll = false
                val opener = pendingActionFocus
                pendingActionFocus = null
                val epoch = DuoFocusController.interactionEpoch()
                viewModel.resumeAll()
                scope.launch {
                    if (!requestDuoFocusWhenReady(opener, epoch)) {
                        requestDuoFocusWhenReady(fallbackContentFocus(), epoch)
                    }
                }
            },
            onCancel = {
                closeConfirmResumeAll()
            },
            session = null,
        )
    }
    confirmDelete?.let { download ->
        DuoConfirmOverlay(
            title = "删除下载",
            message = "确定删除「${download.title}」的本地文件吗？",
            confirmText = "删除",
            danger = true,
            onConfirm = {
                confirmDelete = null
                pendingActionFocus = null
                val epoch = DuoFocusController.interactionEpoch()
                val groupKey = displayItems.firstOrNull { entry ->
                    entry is DownloadListItem.Group &&
                        entry.group.downloads.any { it.id == download.id }
                }?.let(::downloadItemKey)
                chipOwnsFocus = false
                pendingListEpoch = epoch
                if (groupKey != null) {
                    lastFocusedKey = groupKey
                    val target = downloadFocus(groupKey)
                    scope.launch { requestDuoFocusWhenReady(target, epoch, maxFrames = 4) }
                    removingSubId = download.id
                    DuoDeferred.runAfter(DuoMotion.COLLAPSE_MS.toLong()) {
                        viewModel.deleteDownload(download)
                    }
                } else {
                    val key = displayItems.firstOrNull {
                        it is DownloadListItem.Single && it.download.id == download.id
                    }?.let(::downloadItemKey)
                    val index = if (key != null) {
                        displayItems.indexOfFirst { downloadItemKey(it) == key }
                    } else {
                        -1
                    }
                    val nextItem = if (index >= 0) {
                        displayItems.getOrNull(index + 1) ?: displayItems.getOrNull(index - 1)
                    } else {
                        null
                    }
                    val nextKey = nextItem?.let(::downloadItemKey)
                    lastFocusedKey = nextKey
                    if (nextItem != null && nextKey != null) {
                        val target = if (displayItems.firstOrNull() === nextItem) firstItemFocus
                        else downloadFocus(nextKey)
                        scope.launch { requestDuoFocusWhenReady(target, epoch, maxFrames = 4) }
                    }
                    if (key != null) removingKey = key
                    DuoDeferred.runAfter(DuoMotion.COLLAPSE_MS.toLong()) {
                        viewModel.deleteDownload(download)
                    }
                }
            },
            onCancel = {
                closeConfirmDelete()
            },
            session = null,
        )
    }
    confirmDeleteGroup?.let { group ->
        DuoConfirmOverlay(
            title = "删除整组分P",
            message = "确定删除「${group.title}」的全部 ${group.downloads.size} 个分P吗？",
            confirmText = "全部删除",
            danger = true,
            onConfirm = {
                confirmDeleteGroup = null
                pendingActionFocus = null
                val epoch = DuoFocusController.interactionEpoch()
                val key = "group_${group.bvid}"
                val index = displayItems.indexOfFirst { downloadItemKey(it) == key }
                val nextItem = if (index >= 0) {
                    displayItems.getOrNull(index + 1) ?: displayItems.getOrNull(index - 1)
                } else {
                    null
                }
                val nextKey = nextItem?.let(::downloadItemKey)
                lastFocusedKey = nextKey
                if (nextItem != null && nextKey != null) {
                    val target = if (displayItems.firstOrNull() === nextItem) firstItemFocus
                    else downloadFocus(nextKey)
                    scope.launch { requestDuoFocusWhenReady(target, epoch, maxFrames = 4) }
                }
                chipOwnsFocus = false
                pendingListEpoch = epoch
                removingKey = key
                DuoDeferred.runAfter(DuoMotion.COLLAPSE_MS.toLong()) {
                    viewModel.deleteGroup(group)
                }
            },
            onCancel = {
                closeConfirmDeleteGroup()
            },
            session = null,
        )
    }
    if (confirmClearCompleted) {
        DuoConfirmOverlay(
            title = "清除已完成",
            message = "确定删除全部 $completedCount 个已完成下载吗？此操作不可恢复。",
            confirmText = "清除",
            danger = true,
            onConfirm = {
                confirmClearCompleted = false
                pendingActionFocus = null
                val epoch = DuoFocusController.interactionEpoch()
                val keys = mutableSetOf<String>()
                val subIds = mutableSetOf<String>()
                displayItems.forEach { entry ->
                    when (entry) {
                        is DownloadListItem.Single -> {
                            if (entry.download.status == DownloadInfo.STATUS_COMPLETED) {
                                keys += downloadItemKey(entry)
                            }
                        }
                        is DownloadListItem.Group -> {
                            val completed = entry.group.downloads.filter {
                                it.status == DownloadInfo.STATUS_COMPLETED
                            }
                            if (completed.isNotEmpty()) {
                                if (completed.size == entry.group.downloads.size) {
                                    keys += downloadItemKey(entry)
                                } else {
                                    completed.forEach { subIds += it.id }
                                }
                            }
                        }
                    }
                }
                val remaining = displayItems.firstOrNull { downloadItemKey(it) !in keys }
                val nextKey = remaining?.let(::downloadItemKey)
                lastFocusedKey = nextKey
                if (remaining != null && nextKey != null) {
                    val target = if (displayItems.firstOrNull() === remaining) firstItemFocus
                    else downloadFocus(nextKey)
                    scope.launch { requestDuoFocusWhenReady(target, epoch, maxFrames = 4) }
                }
                chipOwnsFocus = false
                pendingListEpoch = epoch
                bulkRemovingKeys = keys
                bulkRemovingSubIds = subIds
                DuoDeferred.runAfter(DuoMotion.COLLAPSE_MS.toLong()) {
                    viewModel.clearCompleted()
                    bulkRemovingKeys = emptySet()
                    bulkRemovingSubIds = emptySet()
                }
            },
            onCancel = {
                closeConfirmClearCompleted()
            },
            session = null,
        )
    }
}

@Composable
private fun DownloadFilterRow(
    selected: DownloadFilter,
    allCount: Int,
    activeCount: Int,
    completedCount: Int,
    onSelect: (DownloadFilter) -> Unit,
    focusRequesters: List<FocusRequester> = emptyList(),
) {
    val rects = remember { mutableStateMapOf<Int, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val filters = DownloadFilter.values()
    val selectedIndex = filters.indexOf(selected).coerceAtLeast(0)
    Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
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
                    color = DuoPalette.Pink.copy(alpha = 0.15f),
                    modifier = Modifier.align(Alignment.TopStart),
                    height = 24.dp,
                    shape = RoundedCornerShape(50),
                    borderColor = DuoPalette.Pink.copy(alpha = 0.28f),
                    borderWidth = 1.dp,
                )
                Row(
                    modifier = Modifier.height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    filters.forEachIndexed { index, filter ->
                        val count = when (filter) {
                            DownloadFilter.ALL -> allCount
                            DownloadFilter.ACTIVE -> activeCount
                            DownloadFilter.COMPLETED -> completedCount
                        }
                        val isSelected = filter == selected
                        val pressSource = remember { MutableInteractionSource() }
                        val chipText by animateColorAsState(
                            targetValue = if (isSelected) DuoPalette.Pink else DuoPalette.Secondary,
                            animationSpec = tween(DuoMotion.STATE_MS),
                            label = "downloadFilterText",
                        )
                        val chipCount by animateColorAsState(
                            targetValue = if (isSelected) DuoPalette.Pink.copy(alpha = 0.8f) else DuoPalette.Tertiary,
                            animationSpec = tween(DuoMotion.STATE_MS),
                            label = "downloadFilterCount",
                        )
                        Row(
                            modifier = Modifier
                                .height(24.dp)
                                .then(if (index < focusRequesters.size) Modifier.focusRequester(focusRequesters[index]) else Modifier)
                                .onGloballyPositioned { rects[index] = it.boundsInRoot() }
                                .duoFocusRing(RoundedCornerShape(50))
                                .duoPressEffect(pressSource)
                                .duoClickable(enabled = true, interactionSource = pressSource) { onSelect(filter) }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = filter.label,
                                color = chipText,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(text = count.toString(), color = chipCount, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadCard(
    download: DownloadInfo,
    firstFocus: FocusRequester?,
    removing: Boolean = false,
    onPlay: () -> Unit,
    onDelete: (FocusRequester) -> Unit,
    onPause: () -> Unit,
    onResume: (FocusRequester) -> Unit,
    onFocused: (DownloadInfo) -> Unit = {},
) {
    var contentFocused by remember { mutableStateOf(false) }
    var actionFocused by remember { mutableStateOf(false) }
    val actionFocus = remember { FocusRequester() }
    val contentFocus = remember { FocusRequester() }
    val primaryActionFocus = remember { FocusRequester() }
    val pressSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)
    val active = download.status == DownloadInfo.STATUS_DOWNLOADING
    val resumable = download.status == DownloadInfo.STATUS_PAUSED ||
        download.status == DownloadInfo.STATUS_FAILED

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .then(if (removing) Modifier else Modifier.duoPressEffect(pressSource))
            .clip(shape)
            .background(DuoPalette.Surface)
            .border(
                width = 2.dp,
                color = if (contentFocused) DuoPalette.Text else Color.Transparent,
                shape = shape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .focusRequester(firstFocus ?: contentFocus)
                .onFocusChanged {
                    contentFocused = it.isFocused
                    if (it.isFocused) onFocused(download)
                }
                .duoClickable(enabled = !removing, interactionSource = pressSource) {
                    when {
                        download.status == DownloadInfo.STATUS_COMPLETED -> onPlay()
                        active -> onPause()
                        resumable -> onResume(firstFocus ?: contentFocus)
                    }
                }
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(DuoPalette.SurfaceHigh),
            ) {
                AsyncImage(
                    model = fixPic(download.cover),
                    contentDescription = download.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = download.title,
                    color = DuoPalette.Text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = buildString {
                        append(download.qualityDesc)
                        if (download.page > 1) append(" · P${download.page}")
                    },
                    color = DuoPalette.Secondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                DownloadStatusText(download)
                if (active || download.status == DownloadInfo.STATUS_PAUSED) {
                    Spacer(Modifier.height(4.dp))
                    DownloadProgress(download)
                }
            }
        }

        if (!removing) {
        Column(
            modifier = Modifier.padding(end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                download.status == DownloadInfo.STATUS_COMPLETED -> {
                    DuoIconAction(
                        icon = Icons.Default.PlayArrow,
                        contentDescription = "播放",
                        tint = DuoPalette.Pink,
                        onClick = onPlay,
                        modifier = Modifier.focusRequester(primaryActionFocus),
                    )
                }
                active -> {
                    DuoIconAction(
                        icon = Icons.Default.Pause,
                        contentDescription = "暂停",
                        tint = DuoPalette.Secondary,
                        onClick = onPause,
                        modifier = Modifier.focusRequester(primaryActionFocus),
                    )
                }
                resumable -> {
                    DuoIconAction(
                        icon = Icons.Default.Refresh,
                        contentDescription = "继续",
                        tint = DuoPalette.Pink,
                        onClick = { onResume(primaryActionFocus) },
                        modifier = Modifier.focusRequester(primaryActionFocus),
                    )
                }
            }
            DuoIconAction(
                icon = Icons.Default.Delete,
                contentDescription = "删除",
                tint = if (actionFocused) DuoPalette.Error else DuoPalette.Tertiary,
                onFocusChanged = { actionFocused = it },
                modifier = Modifier.focusRequester(actionFocus),
                onClick = { onDelete(actionFocus) },
            )
        }
        }
    }
}

@Composable
private fun DownloadGroupHeader(
    group: DownloadGroup,
    expanded: Boolean,
    firstFocus: FocusRequester?,
    removing: Boolean = false,
    onToggle: () -> Unit,
    onDelete: (FocusRequester) -> Unit,
    onFocused: (DownloadGroup) -> Unit = {},
) {
    var contentFocused by remember { mutableStateOf(false) }
    var actionFocused by remember { mutableStateOf(false) }
    val actionFocus = remember { FocusRequester() }
    val pressSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .then(if (removing) Modifier else Modifier.duoPressEffect(pressSource))
            .clip(shape)
            .background(DuoPalette.Surface)
            .border(
                width = 2.dp,
                color = if (contentFocused) DuoPalette.Text else Color.Transparent,
                shape = shape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(if (firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier)
                .onFocusChanged {
                    contentFocused = it.isFocused
                    if (it.isFocused) onFocused(group)
                }
                .duoClickable(enabled = !removing, interactionSource = pressSource, onClick = onToggle)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(60.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(DuoPalette.SurfaceHigh),
            ) {
                AsyncImage(
                    model = fixPic(group.cover),
                    contentDescription = group.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = group.title,
                    color = DuoPalette.Text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "共 ${group.downloads.size} 个分P · ${group.downloads.first().qualityDesc}",
                    color = DuoPalette.Secondary,
                    fontSize = 10.sp,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "收起" else "展开",
                tint = DuoPalette.Tertiary,
                modifier = Modifier.size(18.dp),
            )
        }
        if (!removing) {
            DuoIconAction(
                icon = Icons.Default.Delete,
                contentDescription = "删除整组",
                tint = if (actionFocused) DuoPalette.Error else DuoPalette.Tertiary,
                onFocusChanged = { actionFocused = it },
                modifier = Modifier.padding(end = 8.dp).focusRequester(actionFocus),
                onClick = { onDelete(actionFocus) },
            )
        }
    }
}

@Composable
private fun DownloadSubRow(
    download: DownloadInfo,
    removing: Boolean = false,
    onPlay: () -> Unit,
    onDelete: (FocusRequester) -> Unit,
    onPause: () -> Unit,
    onResume: (FocusRequester) -> Unit,
    onFocused: (DownloadInfo) -> Unit = {},
) {
    var contentFocused by remember { mutableStateOf(false) }
    val actionFocus = remember { FocusRequester() }
    val contentFocus = remember { FocusRequester() }
    val pressSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .padding(start = 14.dp)
            .then(if (removing) Modifier else Modifier.duoPressEffect(pressSource))
            .clip(shape)
            .background(DuoPalette.SurfaceHigh)
            .border(
                width = 2.dp,
                color = if (contentFocused) DuoPalette.Text else Color.Transparent,
                shape = shape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .focusRequester(contentFocus)
                .onFocusChanged {
                    contentFocused = it.isFocused
                    if (it.isFocused) onFocused(download)
                }
                .duoClickable(enabled = !removing, interactionSource = pressSource) {
                    when {
                        download.status == DownloadInfo.STATUS_COMPLETED -> onPlay()
                        download.status == DownloadInfo.STATUS_DOWNLOADING -> onPause()
                        else -> onResume(contentFocus)
                    }
                }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "P${download.page}",
                color = DuoPalette.Pink,
                fontSize = 10.sp,
                modifier = Modifier.width(26.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = download.part.ifBlank { download.title },
                    color = DuoPalette.Text,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                DownloadStatusText(download)
            }
            DownloadProgress(download, Modifier.width(70.dp))
        }
        if (!removing) {
            DuoIconAction(
                icon = Icons.Default.Delete,
                contentDescription = "删除分P",
                tint = DuoPalette.Tertiary,
                modifier = Modifier.padding(end = 8.dp).focusRequester(actionFocus),
                onClick = { onDelete(actionFocus) },
            )
        }
    }
}

private fun downloadTopPreview(download: DownloadInfo): TopPreviewUi {
    val size = if (download.fileSize > 0) download.fileSize else download.totalSize
    val status = when (download.status) {
        DownloadInfo.STATUS_COMPLETED -> "已完成"
        DownloadInfo.STATUS_DOWNLOADING -> "下载中"
        DownloadInfo.STATUS_PAUSED -> "已暂停"
        DownloadInfo.STATUS_FAILED -> "下载失败"
        else -> "等待下载"
    }
    val meta = buildString {
        if (download.qualityDesc.isNotBlank()) append(download.qualityDesc)
        if (size > 0) {
            if (isNotEmpty()) append(" · ")
            append(formatFileSize(size))
        }
        if (download.page > 0) {
            if (isNotEmpty()) append(" · ")
            append("P${download.page}")
        }
    }
    return TopPreviewUi(
        bvid = "",
        title = download.title,
        coverUrl = download.cover,
        description = download.part.ifBlank { "本地缓存，可离线播放。" },
        category = "本地下载",
        eyebrow = "● 本地缓存 · $status",
        metaLine = meta,
        ownerName = "",
        actionHint = "播放",
    )
}

private fun groupTopPreview(group: DownloadGroup): TopPreviewUi {
    return TopPreviewUi(
        bvid = "",
        title = group.title,
        coverUrl = group.cover,
        duration = "",
        description = "共 ${group.downloads.size} 个分P，可在下屏展开选择。",
        category = "本地下载",
        eyebrow = "● 本地缓存 · 分P合集",
        metaLine = "${group.downloads.size} 个分P",
        ownerName = "",
        actionHint = "展开 / 播放",
    )
}

@Composable
private fun DownloadStatusText(download: DownloadInfo) {
    val text = when (download.status) {
        DownloadInfo.STATUS_COMPLETED -> formatFileSize(download.fileSize)
        DownloadInfo.STATUS_DOWNLOADING -> buildString {
            append(formatFileSize(download.fileSize))
            if (download.totalSize > 0) append(" / ${formatFileSize(download.totalSize)}")
            if (download.speed > 0) {
                append(" · ${formatSpeed(download.speed)}")
                remainingText(download)?.let { append(" · $it") }
            }
        }
        DownloadInfo.STATUS_PAUSED -> "已暂停 · ${formatFileSize(download.fileSize)}"
        DownloadInfo.STATUS_FAILED -> "下载失败 · 点击继续"
        else -> if (download.totalSize > 0) formatFileSize(download.totalSize) else "等待下载"
    }
    Text(
        text = text,
        color = when (download.status) {
            DownloadInfo.STATUS_FAILED -> DuoPalette.Error
            DownloadInfo.STATUS_COMPLETED -> DuoPalette.Secondary
            DownloadInfo.STATUS_DOWNLOADING -> DuoPalette.Pink
            else -> DuoPalette.Tertiary
        },
        fontSize = 9.5.sp,
        maxLines = 1,
    )
}

@Composable
private fun DownloadProgress(download: DownloadInfo, modifier: Modifier = Modifier.fillMaxWidth()) {
    if (download.totalSize <= 0) {
        if (download.status == DownloadInfo.STATUS_PENDING) {
            Text("等待下载", color = DuoPalette.Tertiary, fontSize = 9.sp)
        }
    } else {
        val fraction = (download.fileSize.toFloat() / download.totalSize).coerceIn(0f, 1f)
        Box(
            modifier = modifier
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(DuoPalette.SurfaceHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(2.dp)
                    .background(DuoPalette.Pink),
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> String.format(Locale.US, "%.2f GB", bytes / 1_073_741_824.0)
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private fun formatSpeed(bytesPerSecond: Long): String =
    "${formatFileSize(bytesPerSecond)}/s"

private fun remainingText(download: DownloadInfo): String? {
    if (download.speed <= 0 || download.totalSize <= 0) return null
    val remain = download.totalSize - download.fileSize
    if (remain <= 0) return null
    val seconds = remain / download.speed
    return when {
        seconds >= 3600 -> "${seconds / 3600}小时${(seconds % 3600) / 60}分"
        seconds >= 60 -> "${seconds / 60}分${seconds % 60}秒"
        else -> "${seconds}秒"
    }.let { "剩余 $it" }
}
