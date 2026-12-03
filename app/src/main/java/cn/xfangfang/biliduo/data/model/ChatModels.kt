package cn.xfangfang.biliduo.data.model

import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** `session_svr/new_sessions` response. */
data class ChatSessionListData(
    val session_list: List<ChatSessionItem>? = null,
    val has_more: Int = 0,
)

data class ChatSessionItem(
    val talker_id: Long = 0,
    val session_type: Int = 1,
    val unread_count: Int = 0,
    val max_seqno: Long = 0,
    val account_info: ChatAccountInfo? = null,
    val last_msg: ChatMessage? = null,
)

data class ChatAccountInfo(
    val name: String? = null,
    val pic_url: String? = null,
)

/** `account/v1/user/cards` entry; only the two display fields are needed. */
data class ChatUserCardData(
    val mid: Long = 0,
    val name: String? = null,
    val face: String? = null,
)

data class ChatUserCard(
    val name: String,
    val face: String,
)

/**
 * One private message. The server sends `content` as a JSON string whose
 * shape depends on [msg_type] (1 text, 2 image, 7 share, system notices...).
 */
data class ChatMessage(
    val sender_uid: Long = 0,
    val receiver_id: Long = 0,
    val msg_seqno: Long = 0,
    val msg_type: Int = 0,
    val content: String? = null,
    val timestamp: Long = 0,
)

/** `svr_sync/fetch_session_msgs` response. */
data class ChatMessageListData(
    val messages: List<ChatMessage>? = null,
    val has_more: Int = 0,
    val max_seqno: Long = 0,
    /** Oldest seqno in this page; pass as `end_seqno` to fetch older messages. */
    val min_seqno: Long = 0,
)

data class ChatSessionPage(
    val items: List<ChatSessionItem>,
    val hasMore: Boolean,
    val nextBeginTs: Long,
)

data class ChatMessagePage(
    val items: List<ChatMessage>,
    val hasMore: Boolean,
    val nextSeqno: Long,
)

private fun chatContentElement(raw: String?): com.google.gson.JsonElement? = runCatching {
    if (raw.isNullOrBlank()) null else JsonParser().parse(raw)
}.getOrNull()

private fun chatObjectField(raw: String?, field: String): String? = runCatching {
    val element = chatContentElement(raw) ?: return null
    if (!element.isJsonObject) return null
    val value = element.asJsonObject.get(field) ?: return null
    if (value.isJsonPrimitive) value.asString else null
}.getOrNull()?.takeIf { it.isNotBlank() }

/**
 * Rich cards use a JSON object (`{"content":...}`) while system notices and
 * some auto-replies send a JSON array of segments (`[{"text":...}]`). Pull
 * whichever text field the shape provides instead of showing raw JSON.
 */
private fun chatBodyText(raw: String?): String? {
    val element = chatContentElement(raw) ?: return null
    val text = when {
        element.isJsonObject -> listOf("content", "title", "desc", "text")
            .firstNotNullOfOrNull { chatObjectField(raw, it) }

        element.isJsonArray -> element.asJsonArray.mapNotNull { item ->
            when {
                item.isJsonObject -> listOf("text", "content", "title")
                    .firstNotNullOfOrNull { key ->
                        item.asJsonObject.get(key)?.takeIf { it.isJsonPrimitive }?.asString
                            ?.takeIf { it.isNotBlank() }
                    }

                item.isJsonPrimitive -> item.asString.takeIf { it.isNotBlank() }
                else -> null
            }
        }.joinToString("").takeIf { it.isNotBlank() }

        element.isJsonPrimitive -> element.asString.takeIf { it.isNotBlank() }
        else -> null
    } ?: return null
    // A card's text can itself be another serialized card; unwrap one level
    // and otherwise refuse to show machine JSON in a chat bubble.
    val trimmed = text.trim()
    if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
        val nested = chatBodyText(trimmed)
        if (nested != null && !nested.trim().startsWith("{") && !nested.trim().startsWith("[")) {
            return nested
        }
        return null
    }
    return text
}

/** Short one-line description shown in the conversation list. */
fun chatMessagePreview(message: ChatMessage?): String {
    if (message == null) return "暂无消息"
    return when (message.msg_type) {
        1 -> chatBodyText(message.content) ?: "[文本消息]"
        2 -> "[图片]"
        7 -> chatBodyText(message.content)?.let { "[分享] $it" } ?: "[分享]"
        14, 18 -> chatBodyText(message.content) ?: "[系统消息]"
        else -> chatBodyText(message.content) ?: "[消息]"
    }
}

/** Full text shown inside the read-only chat history. */
fun chatMessageText(message: ChatMessage): String = when (message.msg_type) {
    1 -> chatBodyText(message.content) ?: "[文本消息]"
    2 -> "[图片]"
    7 -> buildString {
        val body = chatBodyText(message.content)
        if (body.isNullOrBlank()) {
            append("[分享]")
        } else {
            append("[分享] $body")
        }
    }
    14, 18 -> chatBodyText(message.content) ?: "[系统消息]"
    else -> chatBodyText(message.content) ?: "[消息]"
}

fun chatTimeLabel(timestampSec: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampSec <= 0L) return ""
    val now = Calendar.getInstance().apply { timeInMillis = nowMs }
    val then = Calendar.getInstance().apply { timeInMillis = timestampSec * 1000L }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    if (sameDay) {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampSec * 1000L))
    }
    val yesterday = Calendar.getInstance().apply {
        timeInMillis = nowMs
        add(Calendar.DAY_OF_YEAR, -1)
    }
    if (yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    ) {
        return "昨天"
    }
    val pattern = if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) {
        "MM-dd"
    } else {
        "yyyy-MM-dd"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestampSec * 1000L))
}
