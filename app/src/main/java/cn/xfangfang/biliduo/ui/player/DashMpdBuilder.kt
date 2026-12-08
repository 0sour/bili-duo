package cn.xfangfang.biliduo.ui.player

import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import cn.xfangfang.biliduo.BilibiliApp
import cn.xfangfang.biliduo.data.model.DashStream
import java.util.Locale

private val BYTE_RANGE_REGEX = Regex("""^\d+-\d+$""")
private val SAR_REGEX = Regex("""^\d+:\d+$""")

/**
 * Builds a static ISO-on-demand DASH MPD XML document for a Bilibili video/audio
 * stream pair so Media3's [DashMediaSource] issues bounded byte-range requests
 * (`Range: bytes=start-end`) and automatically fails over across `backupUrl`s.
 *
 * Returns `null` when duration, URLs, or `SegmentBase` ranges are missing or
 * malformed so callers can fall back to [MergingMediaSource].
 */
internal fun buildBilibiliDashMpd(
    video: DashStream,
    audio: DashStream?,
    durationMs: Long,
    minBufferTimeSec: Double = 1.5,
    urlOffset: Int = 0,
): String? {
    if (durationMs <= 0L) return null

    val videoUrls = orderedStreamUrls(video, urlOffset)
    if (videoUrls.isEmpty()) return null
    val videoBase = video.getSegmentBase() ?: return null
    val videoInit = videoBase.getInitialization().trim()
    val videoIndex = videoBase.getIndexRange().trim()
    if (!isValidByteRange(videoInit) || !isValidByteRange(videoIndex)) return null

    var audioUrls: List<String> = emptyList()
    var audioInit = ""
    var audioIndex = ""
    if (audio != null) {
        audioUrls = orderedStreamUrls(audio, urlOffset)
        val audioBase = audio.getSegmentBase() ?: return null
        audioInit = audioBase.getInitialization().trim()
        audioIndex = audioBase.getIndexRange().trim()
        if (audioUrls.isEmpty() || !isValidByteRange(audioInit) || !isValidByteRange(audioIndex)) {
            return null
        }
    }

    val durationText = String.format(Locale.US, "PT%.3fS", durationMs / 1000.0)
    val minBufferText = String.format(Locale.US, "PT%.3fS", minBufferTimeSec.coerceAtLeast(0.5))
    val videoMime = video.resolveMimeType().trim().ifEmpty { "video/mp4" }

    return buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?>""")
        append(
            """<MPD xmlns="urn:mpeg:dash:schema:mpd:2011" type="static" """ +
                """profiles="urn:mpeg:dash:profile:isoff-on-demand:2011" """ +
                """mediaPresentationDuration="${escapeXml(durationText)}" """ +
                """minBufferTime="${escapeXml(minBufferText)}">""",
        )
        append("""<Period id="0" start="PT0S">""")

        append(
            """<AdaptationSet id="0" contentType="video" """ +
                """mimeType="${escapeXml(videoMime)}" segmentAlignment="true">""",
        )
        append("""<Representation id="v_${video.id}" mimeType="${escapeXml(videoMime)}" """)
        append("""bandwidth="${video.bandwidth.coerceAtLeast(1)}"""")
        video.codecs.orEmpty().trim().takeIf { it.isNotEmpty() }?.let {
            append(""" codecs="${escapeXml(it)}"""")
        }
        if (video.width > 0 && video.height > 0) {
            append(""" width="${video.width}" height="${video.height}"""")
        }
        video.resolveFrameRate().trim().takeIf { it.isNotEmpty() }?.let {
            append(""" frameRate="${escapeXml(it)}"""")
        }
        video.sar.orEmpty().trim().takeIf { SAR_REGEX.matches(it) }?.let {
            append(""" sar="${escapeXml(it)}"""")
        }
        val videoSap = video.resolveStartWithSap()
        if (videoSap > 0) {
            append(""" startWithSAP="$videoSap"""")
        }
        append('>')
        for (url in videoUrls) {
            append("<BaseURL>").append(escapeXml(url)).append("</BaseURL>")
        }
        append(
            """<SegmentBase indexRange="${escapeXml(videoIndex)}" indexRangeExact="true">""" +
                """<Initialization range="${escapeXml(videoInit)}"/></SegmentBase>""",
        )
        append("</Representation>")
        append("</AdaptationSet>")

        if (audio != null) {
            val audioMime = audio.resolveMimeType().trim().ifEmpty { "audio/mp4" }
            append(
                """<AdaptationSet id="1" contentType="audio" """ +
                    """mimeType="${escapeXml(audioMime)}" segmentAlignment="true">""",
            )
            append("""<Representation id="a_${audio.id}" mimeType="${escapeXml(audioMime)}" """)
            append("""bandwidth="${audio.bandwidth.coerceAtLeast(1)}"""")
            audio.codecs.orEmpty().trim().takeIf { it.isNotEmpty() }?.let {
                append(""" codecs="${escapeXml(it)}"""")
            }
            val audioSap = audio.resolveStartWithSap()
            if (audioSap > 0) {
                append(""" startWithSAP="$audioSap"""")
            }
            append('>')
            for (url in audioUrls) {
                append("<BaseURL>").append(escapeXml(url)).append("</BaseURL>")
            }
            append(
                """<SegmentBase indexRange="${escapeXml(audioIndex)}" indexRangeExact="true">""" +
                    """<Initialization range="${escapeXml(audioInit)}"/></SegmentBase>""",
            )
            append("</Representation>")
            append("</AdaptationSet>")
        }

        append("</Period>")
        append("</MPD>")
    }
}

internal fun streamUrls(stream: DashStream): List<String> =
    (listOf(stream.getUrl()) + stream.getBackupUrls())
        .map { it.orEmpty().trim() }
        .filter { it.isNotBlank() }
        .map { url -> if (url.startsWith("//")) "https:$url" else url }
        .distinct()

/**
 * Rotates the primary/backup order so source retry N starts from
 * `backup_url[N-1]` while still keeping the remaining edges as fallbacks.
 */
internal fun orderedStreamUrls(stream: DashStream, offset: Int = 0): List<String> {
    val urls = streamUrls(stream)
    if (urls.size <= 1 || offset <= 0) return urls
    val start = offset % urls.size
    return urls.drop(start) + urls.take(start)
}

internal fun isValidByteRange(range: String): Boolean {
    if (!BYTE_RANGE_REGEX.matches(range)) return false
    val dashIdx = range.indexOf('-')
    val start = range.substring(0, dashIdx).toLongOrNull() ?: return false
    val end = range.substring(dashIdx + 1).toLongOrNull() ?: return false
    return start <= end
}

private fun escapeXml(value: String): String = buildString(value.length + 16) {
    for (ch in value) {
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&apos;")
            else -> append(ch)
        }
    }
}

/**
 * Builds a [DashMediaSource] from an in-memory MPD when `SegmentBase` metadata
 * is present, falling back to progressive [MergingMediaSource] (or a single
 * [ProgressiveMediaSource] for DURL/local playback).
 */
@OptIn(UnstableApi::class)
internal fun buildDashOrProgressiveMediaSource(
    uiState: PlayerUiState,
    dataSourceFactory: DataSource.Factory,
    urlOffset: Int = 0,
): MediaSource {
    val dashVideo = uiState.dashVideo
    if (uiState.isDash && dashVideo != null) {
        val mpdXml = buildBilibiliDashMpd(
            video = dashVideo,
            audio = uiState.dashAudio,
            durationMs = uiState.dashDurationMs,
            minBufferTimeSec = uiState.dashMinBufferTimeSec,
            urlOffset = urlOffset,
        )
        if (mpdXml != null) {
            val manifestResult = runCatching {
                DashManifestParser().parse(
                    Uri.parse("https://www.bilibili.com/"),
                    mpdXml.byteInputStream(Charsets.UTF_8),
                )
            }
            manifestResult.onSuccess { manifest ->
                Log.d(
                    BilibiliApp.TAG,
                    "DashMpdBuilder: DashMediaSource ready, duration=${uiState.dashDurationMs}ms",
                )
                return DashMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(manifest)
            }.onFailure { error ->
                Log.w(
                    BilibiliApp.TAG,
                    "DashMpdBuilder: failed to parse MPD, falling back to progressive",
                    error,
                )
            }
        }
        val videoUrl = orderedStreamUrls(dashVideo, urlOffset).firstOrNull()
            ?: dashVideo.getUrl()
        val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(MediaItem.fromUri(videoUrl))
        val audioSource = uiState.dashAudio?.let {
            val audioUrl = orderedStreamUrls(it, urlOffset).firstOrNull() ?: it.getUrl()
            ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(MediaItem.fromUri(audioUrl))
        }
        return if (audioSource != null) {
            MergingMediaSource(videoSource, audioSource)
        } else {
            videoSource
        }
    }
    return ProgressiveMediaSource.Factory(dataSourceFactory)
        .createMediaSource(MediaItem.fromUri(uiState.videoUrl ?: ""))
}
