package cn.xfangfang.biliduo.data.local

import android.content.Context
import androidx.compose.runtime.mutableLongStateOf
import cn.xfangfang.biliduo.BilibiliApp
import cn.xfangfang.biliduo.data.api.BilibiliApi

/** Separate from resume positions, which are removed when playback finishes. */
object ChannelWatchMarks {
    private val revision = mutableLongStateOf(0)
    private val prefs by lazy {
        BilibiliApp.instance.getSharedPreferences("channel_watch_marks", Context.MODE_PRIVATE)
    }

    fun fraction(seconds: Long, duration: Long): Float? = when {
        duration <= 0 || seconds <= 0 -> null
        seconds >= duration * 0.95 -> 1f
        seconds < 5 -> null
        else -> seconds.toFloat() / duration
    }

    fun account(): Long? = if (BilibiliApi.loginCookies.isBlank()) 0L else BilibiliApi.parseSelfMid()?.takeIf { it > 0 }

    fun save(bvid: String, seconds: Long, duration: Long) {
        val mid = account() ?: return
        val value = fraction(seconds, duration) ?: return
        if (bvid.isBlank()) return
        prefs.edit().putFloat("$mid:$bvid", value).apply()
        revision.longValue++
    }

    fun read(bvid: String): Float {
        revision.longValue
        val mid = account() ?: return 0f
        return prefs.getFloat("$mid:$bvid", 0f)
    }
}
