package cn.xfangfang.biliduo.data.download

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import cn.xfangfang.biliduo.BilibiliApp
import cn.xfangfang.biliduo.BuildConfig
import cn.xfangfang.biliduo.data.api.BilibiliApi
import cn.xfangfang.biliduo.data.model.DownloadInfo
import cn.xfangfang.biliduo.data.repository.BilibiliRepository
import cn.xfangfang.biliduo.data.local.AppSettings
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class DownloadManager(private val context: Context) {

    companion object {
        private const val TAG = BilibiliApp.TAG
        private const val PREFS_NAME = "bili_downloads"
        private const val KEY_DOWNLOADS = "downloads_list"
        private const val MAX_CONCURRENT_DOWNLOADS = 3

        @Volatile
        private var instance: DownloadManager? = null

        fun getInstance(context: Context): DownloadManager {
            return instance ?: synchronized(this) {
                instance ?: DownloadManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val gson = Gson()
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val store = DownloadListStore(
        readAll = { readDownloads() },
        writeAll = { downloads ->
            prefs.edit().putString(KEY_DOWNLOADS, gson.toJson(downloads)).apply()
        }
    )
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val pausedBytes = ConcurrentHashMap<String, Long>()
    private val resolvingIds = ConcurrentHashMap.newKeySet<String>()
    private val transferGate = DownloadTransferGate(MAX_CONCURRENT_DOWNLOADS)

    var onProgressChanged: ((String, Long, Long, Long) -> Unit)? = null
    var onStatusChanged: ((String, Int) -> Unit)? = null
    var onDownloadsChanged: (() -> Unit)? = null

    private val queueCoordinator = DownloadQueueCoordinator(
        scope = scope,
        persistPending = ::enqueuePendingDownloads,
        resolveUrl = ::resolveDownloadUrl,
        startTransfer = ::startResolvedDownload,
        markFailed = ::markResolutionFailed
    )

    private fun readDownloads(): List<DownloadInfo> {
        val json = prefs.getString(KEY_DOWNLOADS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<DownloadInfo>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "getDownloads parse error", e)
            emptyList()
        }
    }

    fun getDownloads(): List<DownloadInfo> = store.all()

    fun getDownload(id: String): DownloadInfo? = store.all().find { it.id == id }

    private fun updateDownload(id: String, update: (DownloadInfo) -> DownloadInfo) {
        val updated = store.update(id, update) ?: return
        onStatusChanged?.invoke(id, updated.status)
        onDownloadsChanged?.invoke()
    }

    private fun enqueuePendingDownloads(requests: List<DownloadInfo>): List<DownloadInfo> {
        val queued = store.enqueuePending(requests).filter { resolvingIds.add(it.id) }
        if (queued.isNotEmpty()) {
            onDownloadsChanged?.invoke()
        }
        return queued
    }

    fun startDownload(
        bvid: String,
        cid: Long,
        title: String,
        cover: String,
        quality: Int,
        qualityDesc: String,
        url: String,
        overrideWifiOnly: Boolean = false,
        page: Int = 1,
        part: String = "",
        aid: Long = 0
    ) {
        if (!overrideWifiOnly && AppSettings.wifiOnlyDownload && !AppSettings.isWifiConnected(context)) {
            Log.d(TAG, "Download blocked: WiFi-only mode and not on WiFi")
            return
        }
        val info = buildDownloadInfo(
            bvid = bvid,
            cid = cid,
            title = title,
            cover = cover,
            quality = quality,
            qualityDesc = qualityDesc,
            page = page,
            part = part,
            aid = aid
        )
        val queued = enqueuePendingDownloads(listOf(info))
        if (queued.isEmpty()) {
            Log.d(TAG, "Download skipped: ${info.id}")
            return
        }
        onStatusChanged?.invoke(info.id, DownloadInfo.STATUS_PENDING)
        startResolvedDownload(queued.first(), url)
    }

    private fun buildDownloadInfo(
        bvid: String,
        cid: Long,
        title: String,
        cover: String,
        quality: Int,
        qualityDesc: String,
        page: Int = 1,
        part: String = "",
        aid: Long = 0
    ): DownloadInfo {
        val fileName = targetFileName(title, page, part, qualityDesc)
        val filePath: String
        val fileSize: Long
        if (DownloadLocation.treeUri.value != null) {
            // Create the document lazily at transfer start so a deduplicated
            // queue entry never leaves an empty file in the user's folder.
            filePath = ""
            fileSize = 0L
        } else {
            val downloadsDir = File(context.getExternalFilesDir(null), "downloads")
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val file = File(downloadsDir, fileName)
            filePath = file.absolutePath
            fileSize = file.length()
        }
        return DownloadInfo(
            id = "${bvid}_${cid}",
            bvid = bvid,
            cid = cid,
            title = title,
            cover = cover,
            quality = quality,
            qualityDesc = qualityDesc,
            filePath = filePath,
            fileSize = fileSize,
            totalSize = -1,
            status = DownloadInfo.STATUS_PENDING,
            createTime = System.currentTimeMillis(),
            page = page,
            part = part,
            aid = aid
        )
    }

    private fun targetFileName(title: String, page: Int, part: String, qualityDesc: String): String {
        val safeTitle = title.replace(Regex("[^\\w\\u4e00-\\u9fff\\-]"), "_").take(50)
        val pagePrefix = if (part.isNotEmpty()) {
            "P${page} ${part.replace(Regex("[^\\w\\u4e00-\\u9fff\\-]"), "_").take(30)}_"
        } else {
            ""
        }
        return "${pagePrefix}${safeTitle}_${qualityDesc}.mp4"
    }

    /**
     * Resolves the final SAF document (or local fallback) right before the
     * transfer starts. Pending rows persist with an empty filePath so adding a
     * duplicate never creates an orphan document.
     */
    private fun prepareTarget(info: DownloadInfo): DownloadInfo {
        if (info.filePath.isNotBlank()) return info
        val name = targetFileName(info.title, info.page, info.part, info.qualityDesc)
        val safUri = if (DownloadLocation.treeUri.value != null) {
            DownloadSaf.createVideo(name)
        } else {
            null
        }
        val path = safUri?.toString() ?: run {
            val dir = File(context.getExternalFilesDir(null), "downloads")
            if (!dir.exists()) dir.mkdirs()
            File(dir, name).absolutePath
        }
        updateDownload(info.id) { it.copy(filePath = path) }
        return getDownload(info.id) ?: info.copy(filePath = path)
    }

    data class BatchPageInfo(
        val cid: Long,
        val page: Int,
        val part: String,
        val aid: Long = 0
    )

    fun startBatchDownload(
        bvid: String,
        videoTitle: String,
        cover: String,
        pages: List<BatchPageInfo>,
        quality: Int,
        qualityDesc: String
    ): Int {
        if (pages.isEmpty()) return 0
        val requests = pages.map { page ->
            buildDownloadInfo(
                bvid = bvid,
                cid = page.cid,
                title = videoTitle,
                cover = cover,
                quality = quality,
                qualityDesc = qualityDesc,
                page = page.page,
                part = page.part,
                aid = page.aid
            )
        }
        val queued = queueCoordinator.enqueue(requests)
        if (queued > 0) {
            startForegroundService()
            Log.d(TAG, "Batch download queued: $queued/${pages.size} pages for $bvid")
        }
        return queued
    }

    private suspend fun resolveDownloadUrl(download: DownloadInfo): String? {
        val api = BilibiliApi.create()
        val response = withContext(Dispatchers.IO) {
            api.getPlayUrl(bvid = download.bvid, cid = download.cid, qn = download.quality)
        }
        if (response.code != 0) {
            Log.w(TAG, "Batch download API error for P${download.page}: ${response.message}")
            return null
        }
        val url = response.data?.durl?.firstOrNull()?.url
        if (url.isNullOrEmpty()) {
            Log.w(TAG, "Batch download: no URL for P${download.page} ${download.part}")
        }
        return url
    }

    private fun startResolvedDownload(info: DownloadInfo, url: String) {
        resolvingIds.remove(info.id)
        val current = getDownload(info.id)
        if (current == null || current.status != DownloadInfo.STATUS_PENDING) {
            Log.d(TAG, "Resolved download no longer pending: ${info.id}")
            return
        }
        if (activeJobs[info.id]?.isActive == true) {
            return
        }
        startForegroundService()
        activeJobs[info.id] = scope.launch {
            val prepared = prepareTarget(current)
            transferGate.run {
                downloadFile(prepared, url)
            }
        }
    }

    private fun markResolutionFailed(info: DownloadInfo) {
        resolvingIds.remove(info.id)
        val current = getDownload(info.id) ?: return
        if (current.status != DownloadInfo.STATUS_PENDING) return
        updateDownload(info.id) { it.copy(status = DownloadInfo.STATUS_FAILED, speed = 0) }
        Log.w(TAG, "Batch download failed to resolve: ${info.id}")
    }

    private fun startForegroundService() {
        ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
    }

    private suspend fun downloadFile(info: DownloadInfo, url: String) {
        val requestedStart = pausedBytes.remove(info.id) ?: DownloadSaf.length(info.filePath)

        updateDownload(info.id) { it.copy(status = DownloadInfo.STATUS_DOWNLOADING) }

        try {
            val requestBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Referer", "https://www.bilibili.com/")
                .header("Cookie", buildString {
                    append("buvid3=${BilibiliApi.buvid3}")
                    if (BilibiliApi.loginCookies.isNotEmpty()) {
                        append("; ${BilibiliApi.loginCookies}")
                    }
                })

            if (requestedStart > 0) {
                requestBuilder.header("Range", "bytes=$requestedStart-")
            }

            val request = requestBuilder.build()
            val client = BilibiliApi.httpClient
            var expectedTotal = -1L
            var writtenBytes = 0L

            withContext(Dispatchers.IO) {
                client.newCall(request).execute().use { response ->
                    // Some CDNs answer a Range request with 200 + the whole
                    // file. Appending that to the existing prefix duplicated
                    // bytes, so restart the file instead.
                    val effectiveStart = DownloadTransfer.effectiveStart(
                        requestedStart = requestedStart,
                        statusCode = response.code,
                    )
                    if (requestedStart > 0 && effectiveStart == 0L) {
                        Log.w(TAG, "Server ignored Range (${response.code}); restarting download")
                    }
                    if (!response.isSuccessful) {
                        throw Exception("HTTP ${response.code}")
                    }

                    val body = response.body ?: throw Exception("Empty response body")
                    val contentLength = body.contentLength()
                    val totalSize = DownloadTransfer.expectedTotal(effectiveStart, contentLength)
                    expectedTotal = totalSize

                    if (totalSize > 0) {
                        updateDownload(info.id) { it.copy(totalSize = totalSize) }
                    }

                    body.byteStream().use { input ->
                        val outputStream = DownloadSaf.openOutput(
                            info.filePath,
                            append = effectiveStart > 0,
                        ) ?: throw Exception("无法打开下载文件")

                        outputStream.use { output ->
                            val buffer = ByteArray(8192)
                            var bytesRead: Int
                            var totalRead = effectiveStart
                            var lastSpeedTime = System.currentTimeMillis()
                            var lastSpeedBytes = effectiveStart

                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                ensureActive()
                                output.write(buffer, 0, bytesRead)
                                totalRead += bytesRead

                                val currentSize = DownloadSaf.length(info.filePath)
                                val now = System.currentTimeMillis()
                                val elapsed = now - lastSpeedTime
                                if (elapsed >= 1000) {
                                    val speed = ((currentSize - lastSpeedBytes) * 1000) / elapsed
                                    lastSpeedTime = now
                                    lastSpeedBytes = currentSize
                                    onProgressChanged?.invoke(info.id, currentSize, totalSize, speed)
                                    updateDownload(info.id) { it.copy(fileSize = currentSize, speed = speed) }
                                }
                            }

                            writtenBytes = totalRead
                            updateDownload(info.id) { it.copy(fileSize = DownloadSaf.length(info.filePath), speed = 0) }
                        }
                    }
                }
            }

            // Some SAF providers report 0/null for COLUMN_SIZE; fall back to
            // the number of bytes actually written so completion is not
            // rejected on a provider quirk.
            val reportedSize = DownloadSaf.length(info.filePath)
            val finalSize = reportedSize.takeIf { it > 0L } ?: writtenBytes
            if (!DownloadTransfer.isComplete(finalSize, expectedTotal)) {
                throw Exception("下载不完整：$finalSize/$expectedTotal 字节")
            }

            updateDownload(info.id) {
                it.copy(
                    status = DownloadInfo.STATUS_COMPLETED,
                    fileSize = finalSize
                )
            }
            Log.d(TAG, "Download completed: ${info.id} size=${DownloadSaf.length(info.filePath)}")
            DownloadNotificationHelper.showCompleted(context, info.title)

            downloadSubtitles(info)
            downloadDanmaku(info)

            checkAllDone()

        } catch (e: CancellationException) {
            val currentSize = DownloadSaf.length(info.filePath)
            pausedBytes[info.id] = currentSize
            updateDownload(info.id) {
                it.copy(
                    status = DownloadInfo.STATUS_PAUSED,
                    fileSize = currentSize
                )
            }
            Log.d(TAG, "Download paused: ${info.id} at $currentSize bytes")
        } catch (e: Exception) {
            val currentSize = DownloadSaf.length(info.filePath)
            val isWifiOnlyBlocked = AppSettings.wifiOnlyDownload && !AppSettings.isWifiConnected(context)
            updateDownload(info.id) {
                it.copy(
                    status = if (isWifiOnlyBlocked) DownloadInfo.STATUS_PAUSED else DownloadInfo.STATUS_FAILED,
                    fileSize = currentSize
                )
            }
            Log.e(TAG, "Download failed: ${info.id}", e)
        }
    }

    private suspend fun downloadSubtitles(info: DownloadInfo) {
        if (info.aid == 0L) {
            Log.d(TAG, "Subtitle skip: aid=0 for ${info.id}")
            return
        }
        try {
            val repository = BilibiliRepository()
            val tracks = repository.getSubtitleTracks(info.aid, info.cid).getOrNull()
            if (tracks.isNullOrEmpty()) {
                Log.d(TAG, "Subtitle skip: no tracks for ${info.id}")
                return
            }
            val dir = File(context.filesDir, "download_subtitles/${info.id}")
            if (!dir.exists()) dir.mkdirs()
            val saved = mutableListOf<String>()
            for (track in tracks) {
                try {
                    val body = repository.getSubtitleContent(track.subtitleUrl).getOrNull() ?: continue
                    val subFile = File(dir, "${info.id}_${track.lan}.json")
                    withContext(Dispatchers.IO) {
                        subFile.writeText(Gson().toJson(body))
                    }
                    saved += subFile.absolutePath
                    Log.d(TAG, "Subtitle saved: ${subFile.name} (${body.body.size} cues)")
                } catch (e: Exception) {
                    Log.w(TAG, "Subtitle download failed for ${track.lan}: ${e.message}")
                }
            }
            if (saved.isNotEmpty()) {
                updateDownload(info.id) { it.copy(subtitleUris = saved) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Subtitle tracks fetch failed: ${e.message}")
        }
    }

    /**
     * Saves the decompressed danmaku XML next to the subtitle JSONs. Kept in
     * private storage so it also works when the video itself is on SAF.
     */
    private suspend fun downloadDanmaku(info: DownloadInfo) {
        if (info.cid <= 0L) return
        try {
            val repository = BilibiliRepository()
            val xml = repository.getDanmakuXmlText(info.cid).getOrNull() ?: return
            if (xml.isBlank()) return
            val dir = File(context.filesDir, "download_danmaku")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "${info.id}.xml")
            withContext(Dispatchers.IO) { file.writeText(xml) }
            updateDownload(info.id) { it.copy(danmakuUri = file.absolutePath) }
            Log.d(TAG, "Danmaku saved: ${file.name} (${xml.length} chars)")
        } catch (e: Exception) {
            Log.w(TAG, "Danmaku download failed: ${e.message}")
        }
    }

    fun pauseDownload(id: String) {
        activeJobs.remove(id)?.cancel()
        val currentSize = DownloadSaf.length(getDownload(id)?.filePath.orEmpty())
        if (currentSize > 0) {
            pausedBytes[id] = currentSize
        }
        updateDownload(id) { it.copy(status = DownloadInfo.STATUS_PAUSED, fileSize = currentSize) }
    }

    fun pauseForWifi() {
        val active = getDownloads().filter {
            it.status == DownloadInfo.STATUS_PENDING || it.status == DownloadInfo.STATUS_DOWNLOADING
        }
        if (active.isEmpty()) return
        Log.d(TAG, "Pausing ${active.size} downloads for wifi loss")
        active.forEach { d ->
            pauseDownload(d.id)
        }
    }

    /** Pause every pending/in-flight task; completed and paused rows are untouched. */
    fun pauseAll() {
        val active = getDownloads().filter {
            it.status == DownloadInfo.STATUS_PENDING || it.status == DownloadInfo.STATUS_DOWNLOADING
        }
        if (active.isEmpty()) return
        active.forEach { pauseDownload(it.id) }
        onDownloadsChanged?.invoke()
    }

    /** Resume every paused/failed task. The transfer gate keeps 3 running. */
    fun resumeAll() {
        val resumable = getDownloads().filter {
            it.status == DownloadInfo.STATUS_PAUSED || it.status == DownloadInfo.STATUS_FAILED
        }
        if (resumable.isEmpty()) return
        resumable.forEach { resumeDownload(it.id) }
        onDownloadsChanged?.invoke()
    }

    fun clearAll() {
        val all = getDownloads()
        if (all.isEmpty()) return
        all.forEach { cancelDownload(it.id) }
        onDownloadsChanged?.invoke()
    }

    fun resumeDownload(id: String) {
        val download = getDownload(id) ?: return
        if (download.status != DownloadInfo.STATUS_PAUSED && download.status != DownloadInfo.STATUS_FAILED) return
        if (activeJobs[id]?.isActive == true) return

        startForegroundService()
        activeJobs[id] = scope.launch {
            val prepared = prepareTarget(download)
            val url = resolveDownloadUrl(prepared)
            if (url.isNullOrEmpty()) {
                updateDownload(prepared.id) {
                    it.copy(status = DownloadInfo.STATUS_FAILED, speed = 0)
                }
                return@launch
            }
            transferGate.run {
                downloadFile(prepared, url)
            }
        }
    }

    fun cancelDownload(id: String) {
        activeJobs.remove(id)?.cancel()
        pausedBytes.remove(id)
        resolvingIds.remove(id)
        val download = store.remove(id)
        if (download != null) {
            DownloadSaf.delete(download.filePath)
            deleteSubtitleFiles(download)
            deleteDanmakuFile(download)
        }
        onDownloadsChanged?.invoke()
    }

    fun deleteDownload(id: String) {
        cancelDownload(id)
    }

    private fun checkAllDone() {
        // No foreground service to stop
    }

    fun clearCompleted() {
        store.removeCompleted().forEach { download ->
            DownloadSaf.delete(download.filePath)
            deleteSubtitleFiles(download)
            deleteDanmakuFile(download)
        }
        onDownloadsChanged?.invoke()
    }

    private fun deleteDanmakuFile(download: DownloadInfo) {
        download.danmakuUri?.takeIf { it.isNotBlank() }?.let { runCatching { File(it).delete() } }
    }

    private fun deleteSubtitleFiles(download: DownloadInfo) {
        download.subtitleUris?.forEach { DownloadSaf.delete(it) }
        if (DownloadSaf.isContent(download.filePath)) return
        // Legacy rows kept subtitle JSONs next to the video file.
        val file = File(download.filePath)
        val dir = file.parentFile ?: return
        val baseName = file.nameWithoutExtension
        dir.listFiles()?.filter {
            it.name.startsWith("${baseName}_") && it.name.endsWith(".json")
        }?.forEach { it.delete() }
    }
}
