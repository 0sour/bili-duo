package cn.xfangfang.biliduo.data.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ChatModelsTest {

    @Test
    fun parsesSessionList() {
        val json = """
            {
              "session_list": [
                {
                  "talker_id": 123,
                  "session_type": 1,
                  "unread_count": 2,
                  "account_info": {"name": "A", "pic_url": "https://x/a.jpg"},
                  "last_msg": {
                    "sender_uid": 123,
                    "receiver_id": 456,
                    "msg_seqno": 9,
                    "msg_type": 1,
                    "content": "{\"content\":\"hi\"}",
                    "timestamp": 1700000000
                  }
                }
              ],
              "has_more": 0
            }
        """.trimIndent()
        val data = Gson().fromJson(json, ChatSessionListData::class.java)
        assertEquals(1, data.session_list?.size)
        assertEquals(123L, data.session_list?.first()?.talker_id)
        assertEquals("hi", chatMessagePreview(data.session_list?.first()?.last_msg))
    }

    @Test
    fun previewsNonTextMessages() {
        val image = ChatMessage(msg_type = 2, content = "{\"url\":\"x\"}")
        val share = ChatMessage(msg_type = 7, content = "{\"title\":\"T\"}")
        val system = ChatMessage(msg_type = 18, content = "{\"content\":\"S\"}")
        assertEquals("[图片]", chatMessagePreview(image))
        assertEquals("[分享] T", chatMessagePreview(share))
        assertEquals("S", chatMessagePreview(system))
    }

    @Test
    fun textMessagesKeepFullBody() {
        val message = ChatMessage(
            msg_type = 1,
            content = "{\"content\":\"line one\\nline two\"}",
        )
        assertEquals("line one\nline two", chatMessageText(message))
    }

    @Test
    fun parsesArraySystemNotice() {
        val notice = ChatMessage(
            msg_type = 18,
            content = "[{\"text\":\"开播提醒\"},{\"text\":\" · \"},{\"text\":\"快来\"}]",
        )
        assertEquals("开播提醒 · 快来", chatMessageText(notice))
        assertEquals("开播提醒 · 快来", chatMessagePreview(notice))
    }

    @Test
    fun hidesNestedMachineJson() {
        val raw = ChatMessage(
            msg_type = 1,
            content = "{\"content\":\"{\\\"color_day\\\":\\\"#9499A0\\\"}\"}",
        )
        assertEquals("[文本消息]", chatMessageText(raw))
    }

    @Test
    fun sameDayTimeLabel() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 2, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val sameMorning = now / 1000L - 3600L
        assertEquals("11:00", chatTimeLabel(sameMorning, now))
    }

    @Test
    fun olderTimeLabels() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 2, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 9)
        }.timeInMillis / 1000L
        assertEquals("昨天", chatTimeLabel(yesterday, now))
        val lastMonth = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 3, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis / 1000L
        assertEquals("11-03", chatTimeLabel(lastMonth, now))
        val lastYear = Calendar.getInstance().apply {
            set(2025, Calendar.NOVEMBER, 3, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis / 1000L
        assertEquals("2025-11-03", chatTimeLabel(lastYear, now))
    }
}
