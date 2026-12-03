package cn.xfangfang.biliduo.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.xfangfang.biliduo.data.api.BilibiliApi
import cn.xfangfang.biliduo.data.model.ChatMessage
import cn.xfangfang.biliduo.data.model.ChatSessionItem
import cn.xfangfang.biliduo.data.model.chatMessagePreview
import cn.xfangfang.biliduo.data.model.chatMessageText
import cn.xfangfang.biliduo.data.model.chatTimeLabel
import cn.xfangfang.biliduo.data.repository.BilibiliRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatSessionUi(
    val talkerId: Long,
    val title: String,
    val avatar: String,
    val preview: String,
    val time: String,
    val unread: Int,
    val lastTimestamp: Long,
)

data class ChatMessageUi(
    val seqno: Long,
    val text: String,
    val time: String,
    val mine: Boolean,
    val msgType: Int,
)

data class PrivateMessageUiState(
    val sessions: List<ChatSessionUi> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val nextBeginTs: Long = 0L,
)

data class ChatDetailUiState(
    val talkerId: Long = 0L,
    val title: String = "",
    val messages: List<ChatMessageUi> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingOlder: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val nextSeqno: Long? = null,
)

class PrivateMessageViewModel(
    private val repository: BilibiliRepository = BilibiliRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrivateMessageUiState())
    val uiState: StateFlow<PrivateMessageUiState> = _uiState.asStateFlow()

    private val _chatState = MutableStateFlow(ChatDetailUiState())
    val chatState: StateFlow<ChatDetailUiState> = _chatState.asStateFlow()

    private var sessionsJob: Job? = null
    private var chatJob: Job? = null

    fun loadSessions(reset: Boolean = true) {
        sessionsJob?.cancel()
        val beginTs = if (reset) 0L else _uiState.value.nextBeginTs
        _uiState.value = _uiState.value.copy(
            isLoading = reset,
            isLoadingMore = !reset,
            error = null,
        )
        sessionsJob = viewModelScope.launch {
            val result = repository.getChatSessions(beginTs)
            result.onSuccess { page ->
                val incoming = page.items.mapNotNull { it.toUi() }
                val merged = if (reset) {
                    incoming
                } else {
                    val seen = _uiState.value.sessions.map { it.talkerId }.toMutableSet()
                    _uiState.value.sessions + incoming.filter { seen.add(it.talkerId) }
                }
                _uiState.value = _uiState.value.copy(
                    sessions = merged,
                    isLoading = false,
                    isLoadingMore = false,
                    hasMore = page.hasMore,
                    nextBeginTs = page.nextBeginTs,
                    error = null,
                )
                // new_sessions often omits account_info; fill names/avatars
                // from the batch user-card endpoint.
                val missing = merged
                    .filter { it.avatar.isBlank() || it.title.startsWith("用户 ") }
                    .map { it.talkerId }
                if (missing.isNotEmpty()) {
                    val cards = repository.getChatUserCards(missing).getOrNull().orEmpty()
                    if (cards.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(
                                sessions = state.sessions.map { session ->
                                    val card = cards[session.talkerId] ?: return@map session
                                    session.copy(
                                        title = card.name.ifBlank { session.title },
                                        avatar = card.face.ifBlank { session.avatar },
                                    )
                                }
                            )
                        }
                    }
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    error = error.message ?: "私信加载失败",
                )
            }
        }
    }

    fun openChat(talkerId: Long, title: String) {
        chatJob?.cancel()
        _chatState.value = ChatDetailUiState(
            talkerId = talkerId,
            title = title,
            isLoading = true,
        )
        chatJob = viewModelScope.launch {
            val result = repository.getChatMessages(talkerId)
            result.onSuccess { page ->
                _chatState.value = _chatState.value.copy(
                    messages = page.items.toUiList(),
                    isLoading = false,
                    hasMore = page.hasMore,
                    nextSeqno = page.nextSeqno,
                    error = null,
                )
            }.onFailure { error ->
                _chatState.value = _chatState.value.copy(
                    isLoading = false,
                    error = error.message ?: "消息加载失败",
                )
            }
        }
    }

    fun loadOlderMessages() {
        val state = _chatState.value
        if (state.isLoading || state.isLoadingOlder || !state.hasMore) return
        val cursor = state.nextSeqno ?: return
        _chatState.value = state.copy(isLoadingOlder = true, error = null)
        chatJob = viewModelScope.launch {
            val result = repository.getChatMessages(
                talkerId = state.talkerId,
                endSeqno = cursor,
            )
            result.onSuccess { page ->
                val existing = _chatState.value.messages.map { it.seqno }.toMutableSet()
                val older = page.items.toUiList().filter { existing.add(it.seqno) }
                _chatState.value = _chatState.value.copy(
                    messages = (older + _chatState.value.messages)
                        .sortedBy { it.seqno },
                    isLoadingOlder = false,
                    hasMore = page.hasMore,
                    nextSeqno = page.nextSeqno,
                    error = null,
                )
            }.onFailure { error ->
                _chatState.value = _chatState.value.copy(
                    isLoadingOlder = false,
                    error = error.message ?: "更早的消息加载失败",
                )
            }
        }
    }

    fun clearChat() {
        chatJob?.cancel()
        _chatState.value = ChatDetailUiState()
    }
}

private fun ChatSessionItem.toUi(): ChatSessionUi? {
    if (talker_id <= 0L) return null
    val name = account_info?.name?.takeIf { it.isNotBlank() }
        ?: "用户 $talker_id"
    return ChatSessionUi(
        talkerId = talker_id,
        title = name,
        avatar = account_info?.pic_url.orEmpty(),
        preview = chatMessagePreview(last_msg),
        time = chatTimeLabel(last_msg?.timestamp ?: 0L),
        unread = unread_count.coerceAtLeast(0),
        lastTimestamp = last_msg?.timestamp ?: 0L,
    )
}

private fun List<ChatMessage>.toUiList(): List<ChatMessageUi> {
    val selfMid = BilibiliApi.parseSelfMid() ?: 0L
    return map { message ->
        ChatMessageUi(
            seqno = message.msg_seqno,
            text = chatMessageText(message),
            time = chatTimeLabel(message.timestamp),
            mine = message.sender_uid == selfMid,
            msgType = message.msg_type,
        )
    }
}
