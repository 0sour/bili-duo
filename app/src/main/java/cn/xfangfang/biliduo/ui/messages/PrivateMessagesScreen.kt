@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package cn.xfangfang.biliduo.ui.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import cn.xfangfang.biliduo.data.api.BilibiliApi
import cn.xfangfang.biliduo.ui.common.DuoEmptyState
import cn.xfangfang.biliduo.ui.common.DuoIconAction
import cn.xfangfang.biliduo.ui.common.DuoPageHeader
import cn.xfangfang.biliduo.ui.common.DuoPalette
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.duo.requestPageFocus
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoPageFocusGate
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.top.TopAmbientUi
import cn.xfangfang.biliduo.ui.top.TopGlyph
import cn.xfangfang.biliduo.util.fixPic
import kotlinx.coroutines.delay
import androidx.compose.foundation.interaction.MutableInteractionSource
import cn.xfangfang.biliduo.ui.duo.duoPressEffect

@Composable
fun PrivateMessagesScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onOpenChat: (talkerId: Long, title: String) -> Unit,
    onTopAmbient: (TopAmbientUi) -> Unit = {},
    onFocusCleared: () -> Unit = {},
    viewModel: PrivateMessageViewModel = viewModel(),
) {
    val ui by viewModel.uiState.collectAsState()
    val loggedIn = BilibiliApi.parseSelfMid() != null
    val listState = rememberLazyListState()
    val firstRowFocus = remember { FocusRequester() }
    val refreshFocus = remember { FocusRequester() }
    val footerFocus = remember { FocusRequester() }
    var contentFocusWanted by remember { mutableStateOf(true) }
    var refreshEpoch by remember { mutableLongStateOf(-1L) }
    val entryEpoch = remember { DuoFocusController.interactionEpoch() }
    var lastFocusedKey by rememberSaveable { mutableStateOf<Long?>(null) }
    val itemFocuses = remember { mutableMapOf<Long, FocusRequester>() }
    RegisterDuoPrimaryFocus(
        "private_messages_primary",
        if (ui.sessions.isNotEmpty()) firstRowFocus else refreshFocus,
    )

    LaunchedEffect(loggedIn) {
        if (loggedIn) viewModel.loadSessions()
    }
    LaunchedEffect(Unit) {
        onTopAmbient(
            TopAmbientUi(
                eyebrow = "PRIVATE / 私信",
                title = "只读的私信，\n安静地看。",
                subtitle = "会话列表与消息历史；当前版本不提供发送。",
                glyph = TopGlyph.MESSAGE,
            )
        )
    }
    DisposableEffect(Unit) {
        onDispose { onFocusCleared() }
    }
    LaunchedEffect(loggedIn, ui.isLoading, ui.sessions.size, ui.error) {
        if (DuoPageFocusGate.railLocked) {
            contentFocusWanted = false
            return@LaunchedEffect
        }
        val epoch = if (refreshEpoch >= 0L) refreshEpoch else entryEpoch
        if (!loggedIn) {
            requestDuoFocusWhenReady(refreshFocus, epoch)
            return@LaunchedEffect
        }
        if (ui.isLoading) return@LaunchedEffect
        if (ui.sessions.isNotEmpty()) {
            if (contentFocusWanted) {
                contentFocusWanted = false
                refreshEpoch = -1L
                val savedKey = lastFocusedKey
                val savedIndex = if (savedKey != null && !DuoPageFocusGate.railLocked) {
                    ui.sessions.indexOfFirst { it.talkerId == savedKey }
                } else {
                    -1
                }
                if (savedIndex >= 0) {
                    val target = if (savedIndex == 0) firstRowFocus
                    else itemFocuses.getOrPut(savedKey!!) { FocusRequester() }
                    androidx.compose.runtime.withFrameNanos { }
                    runCatching { listState.scrollToItem(savedIndex) }
                    requestDuoFocusWhenReady(target, epoch, maxFrames = 4)
                } else {
                    requestDuoFocusWhenReady(firstRowFocus, epoch)
                }
            }
        } else if (ui.error != null) {
            requestDuoFocusWhenReady(refreshFocus, epoch)
        }
    }

    Column(Modifier.fillMaxSize().background(DuoPalette.Bg)) {
        DuoPageHeader(
            title = "私信",
            onBack = onBack,
            actions = {
                DuoIconAction(
                    icon = Icons.Filled.Refresh,
                    contentDescription = "刷新",
                    onClick = {
                        contentFocusWanted = true
                        refreshEpoch = DuoFocusController.interactionEpoch()
                        viewModel.loadSessions()
                    },
                    modifier = Modifier.focusRequester(refreshFocus),
                )
            },
        )

        // Never early-return from this inline Column lambda: leaving a
        // composable group open crashes ComposerImpl.exitGroup.
        when {
            !loggedIn -> DuoEmptyState(
                title = "登录后查看私信",
                hint = "只读展示会话列表和消息历史，不提供发送。",
                actionText = "去登录",
                onAction = onLogin,
                focusRequester = refreshFocus,
            )

            ui.isLoading && ui.sessions.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = DuoPalette.Pink)
            }

            ui.error != null && ui.sessions.isEmpty() -> DuoEmptyState(
                title = "私信加载失败",
                hint = ui.error,
                actionText = "重试",
                onAction = { viewModel.loadSessions() },
                focusRequester = refreshFocus,
            )

            ui.sessions.isEmpty() -> DuoEmptyState(
                title = "暂无私信",
                hint = "对方给你发私信后会显示在这里。",
            )

            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                itemsIndexed(ui.sessions, key = { _, item -> item.talkerId }) { index, session ->
                    Box(modifier = Modifier.animateItemPlacement()) {
                    ChatSessionRow(
                        session = session,
                        focusRequester = if (index == 0) firstRowFocus
                        else itemFocuses.getOrPut(session.talkerId) { FocusRequester() },
                        onClick = { onOpenChat(session.talkerId, session.title) },
                        onFocused = { lastFocusedKey = session.talkerId },
                    )
                    }
                }
                if (ui.hasMore) {
                    item(key = "sessions_more") {
                        val footerPress = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp)
                                .duoFocusRing(RoundedCornerShape(8.dp))
                                .duoPressEffect(footerPress)
                                .clip(RoundedCornerShape(8.dp))
                                .background(DuoPalette.Surface)
                                .focusRequester(footerFocus)
                                .duoClickable(enabled = true, interactionSource = footerPress) { viewModel.loadSessions(reset = false) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = if (ui.isLoadingMore) "加载中…" else "加载更多会话",
                                color = DuoPalette.Secondary,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatSessionRow(
    session: ChatSessionUi,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
) {
    val pressSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .duoFocusRing(RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(DuoPalette.Surface)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { if (it.isFocused) onFocused() }
            .duoPressEffect(pressSource)
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(DuoPalette.SurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (session.avatar.isNotBlank()) {
                AsyncImage(
                    model = fixPic(session.avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = session.title.take(1),
                    color = DuoPalette.Secondary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = session.title,
                    color = DuoPalette.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = session.time,
                    color = DuoPalette.Tertiary,
                    fontSize = 9.5.sp,
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = session.preview,
                    color = DuoPalette.Secondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (session.unread > 0) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DuoPalette.Pink)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = if (session.unread > 99) "99+" else session.unread.toString(),
                            color = DuoPalette.OnPink,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}
