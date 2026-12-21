@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package cn.xfangfang.biliduo.ui.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.xfangfang.biliduo.ui.common.DuoEmptyState
import cn.xfangfang.biliduo.ui.common.DuoPageHeader
import cn.xfangfang.biliduo.ui.common.DuoPalette
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import androidx.compose.foundation.interaction.MutableInteractionSource
import cn.xfangfang.biliduo.ui.duo.duoPressEffect

@Composable
fun PrivateChatScreen(
    talkerId: Long,
    title: String,
    onBack: () -> Unit,
    viewModel: PrivateMessageViewModel = viewModel(),
) {
    val ui by viewModel.chatState.collectAsState()
    val listState = rememberLazyListState()
    val lastMessageFocus = remember { FocusRequester() }
    val retryFocus = remember { FocusRequester() }
    val olderFocus = remember { FocusRequester() }
    var initialScrollDone by remember(talkerId) { mutableStateOf(false) }
    val entryEpoch = remember(talkerId) { DuoFocusController.interactionEpoch() }
    RegisterDuoPrimaryFocus(
        "private_chat_primary",
        if (ui.messages.isNotEmpty()) lastMessageFocus else retryFocus,
    )

    LaunchedEffect(talkerId) {
        viewModel.openChat(talkerId, title)
    }
    LaunchedEffect(ui.messages.size, ui.isLoading, ui.error) {
        if (ui.isLoading || ui.messages.isEmpty()) return@LaunchedEffect
        if (!initialScrollDone) {
            initialScrollDone = true
            runCatching { listState.scrollToItem(ui.messages.lastIndex) }
            requestDuoFocusWhenReady(lastMessageFocus, entryEpoch, maxFrames = 4)
        }
    }
    LaunchedEffect(ui.isLoading, ui.error, ui.messages.isEmpty()) {
        if (!ui.isLoading && ui.messages.isEmpty() && ui.error != null) {
            requestDuoFocusWhenReady(retryFocus, entryEpoch)
        }
    }

    Column(Modifier.fillMaxSize().background(DuoPalette.Bg)) {
        DuoPageHeader(
            title = ui.title.ifBlank { title.ifBlank { "私信" } },
            onBack = {
                viewModel.clearChat()
                onBack()
            },
        )

        // Never early-return from this inline Column lambda: leaving a
        // composable group open crashes ComposerImpl.exitGroup.
        when {
            ui.isLoading && ui.messages.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = DuoPalette.Pink)
            }

            ui.error != null && ui.messages.isEmpty() -> DuoEmptyState(
                title = "消息加载失败",
                hint = ui.error,
                actionText = "重试",
                onAction = { viewModel.openChat(talkerId, title) },
                focusRequester = retryFocus,
            )

            ui.messages.isEmpty() -> DuoEmptyState(
                title = "暂无消息",
                hint = "当前版本只读，不提供发送。",
            )

            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                if (ui.hasMore) {
                    item(key = "older") {
                        val olderPress = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp)
                                .duoFocusRing(RoundedCornerShape(8.dp))
                                .duoPressEffect(olderPress)
                                .clip(RoundedCornerShape(8.dp))
                                .background(DuoPalette.Surface)
                                .focusRequester(olderFocus)
                                .duoClickable(enabled = true, interactionSource = olderPress) { viewModel.loadOlderMessages() }
                                .padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = if (ui.isLoadingOlder) "加载中…" else "加载更早的消息",
                                color = DuoPalette.Secondary,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
                items(ui.messages, key = { it.seqno }) { message ->
                    val isLast = message.seqno == ui.messages.last().seqno
                    ChatMessageRow(
                        message = message,
                        focusRequester = if (isLast) lastMessageFocus else null,
                    )
                }
                item(key = "readonly_footer") {
                    Text(
                        text = "只读会话 · 暂不支持发送",
                        color = DuoPalette.Tertiary,
                        fontSize = 9.5.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageRow(
    message: ChatMessageUi,
    focusRequester: FocusRequester?,
) {
    val bubbleColor = if (message.mine) DuoPalette.Pink else DuoPalette.SurfaceHigh
    val textColor = if (message.mine) DuoPalette.OnPink else DuoPalette.Text
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .duoFocusRing(RoundedCornerShape(10.dp))
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .focusable()
            .padding(horizontal = 2.dp, vertical = 3.dp),
        horizontalArrangement = if (message.mine) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            horizontalAlignment = if (message.mine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 460.dp),
        ) {
            Text(
                text = message.time,
                color = DuoPalette.Tertiary,
                fontSize = 9.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 10.dp,
                            topEnd = 10.dp,
                            bottomStart = if (message.mine) 10.dp else 3.dp,
                            bottomEnd = if (message.mine) 3.dp else 10.dp,
                        )
                    )
                    .background(bubbleColor)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text(
                    text = message.text.ifBlank { "[消息]" },
                    color = textColor,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}
