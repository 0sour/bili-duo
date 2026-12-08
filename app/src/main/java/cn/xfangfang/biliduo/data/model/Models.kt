package cn.xfangfang.biliduo.data.model

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type

data class ApiResponse<T>(
    val code: Int,
    val message: String,
    val data: T?,
    val ttl: Int = 0
)

data class SearchResult(
    val result: List<SearchVideoItem>?,
    val page: Int = 1,
    val pagesize: Int = 20,
    @SerializedName("numResults") val totalResults: Int = 0,
    @SerializedName("numPages") val totalPages: Int = 0
)

/** Server-issued browser buvid cookies (x/frontend/finger/spi). */
data class BuvidSpiData(
    @SerializedName("b_3") val b3: String? = null,
    @SerializedName("b_4") val b4: String? = null,
)

data class SearchUserResult(
    val result: List<SearchUserItem>?,
    val page: Int = 1,
    val pagesize: Int = 20,
    @SerializedName("numResults") val totalResults: Int = 0,
    @SerializedName("numPages") val totalPages: Int = 0
)

/** `search/type` with `search_type=article`. */
data class SearchArticleResult(
    val result: List<SearchArticleItem>?,
    val page: Int = 1,
    val pagesize: Int = 20,
    @SerializedName("numResults") val totalResults: Int = 0,
    @SerializedName("numPages") val totalPages: Int = 0
)

data class SearchArticleItem(
    val id: Long = 0,
    val title: String? = null,
    val desc: String? = null,
    @SerializedName("image_urls") val imageUrls: List<String>? = null,
    val author: String? = null,
    val mid: Long = 0,
    val view: Long = 0,
    val like: Long = 0,
    val reply: Long = 0,
    @SerializedName("pub_time") val pubTime: Long = 0,
    @SerializedName("category_name") val categoryName: String? = null,
)

/** `search/type` with `search_type=live_room`. */
data class SearchLiveResult(
    val result: List<SearchLiveItem>?,
    val page: Int = 1,
    val pagesize: Int = 20,
    @SerializedName("numResults") val totalResults: Int = 0,
    @SerializedName("numPages") val totalPages: Int = 0
)

data class SearchLiveItem(
    @SerializedName("roomid") val roomId: Long = 0,
    val uid: Long = 0,
    val uname: String? = null,
    val title: String? = null,
    val cover: String? = null,
    val pic: String? = null,
    val online: Long = 0,
    val area: String? = null,
    @SerializedName("cate_name") val cateName: String? = null,
    @SerializedName("live_status") val liveStatus: Int = 0,
    val uface: String? = null,
)

/** `search/type` with `search_type=media_bangumi` or `media_ft`. */
data class SearchPgcResult(
    val result: List<SearchPgcItem>?,
    val page: Int = 1,
    val pagesize: Int = 20,
    @SerializedName("numResults") val totalResults: Int = 0,
    @SerializedName("numPages") val totalPages: Int = 0
)

data class SearchPgcItem(
    @SerializedName("season_id") val seasonId: Long = 0,
    @SerializedName("media_id") val mediaId: Long = 0,
    val title: String? = null,
    val cover: String? = null,
    val areas: String? = null,
    val staff: String? = null,
    val score: Double = 0.0,
    @SerializedName("index_show") val indexShow: String? = null,
    @SerializedName("season_type_name") val seasonTypeName: String? = null,
    val badge: String? = null,
    val type: String? = null,
)

/** Some movie results only carry media_id. */
val SearchPgcItem.seasonKey: Long
    get() = seasonId.takeIf { it > 0 } ?: mediaId

data class SearchUserItem(
    val mid: Long = 0,
    val uname: String = "",
    @SerializedName("usign") val sign: String = "",
    @SerializedName("upic") val avatar: String = "",
    val fans: Long = 0,
    val videos: Long = 0,
    val level: Int = 0,
    @SerializedName("is_upuser") val isUpUser: Int = 0,
    @SerializedName("official_verify") val officialVerify: SearchUserVerify? = null,
)

data class SearchUserVerify(
    val type: Int = 0,
    val desc: String = "",
)

data class SearchSuggestResponse(
    val code: Int = 0,
    val result: SearchSuggestResult? = null,
)

data class SearchSuggestResult(
    val tag: List<SearchSuggestTag>? = null,
)

data class SearchSuggestTag(
    val value: String = "",
    val term: String = "",
)

data class SearchSquareData(
    val trending: SearchTrending? = null
)

data class SearchTrending(
    val list: List<SearchTrendingItem>? = null
)

data class SearchTrendingItem(
    val keyword: String = "",
    @SerializedName("show_name") val showName: String = ""
)

data class RelatedVideoItem(
    val bvid: String = "",
    val aid: Long = 0,
    val cid: Long = 0,
    val pic: String = "",
    val title: String = "",
    val desc: String = "",
    val duration: Long = 0,
    val pubdate: Long = 0,
    val owner: VideoOwner? = null,
    val stat: VideoStat? = null
)

data class DanmakuItem(
    val timeMs: Long,
    val mode: Int,
    val fontSize: Float,
    val color: Int,
    val text: String,
    /** 9th field of the XML `p` attribute; official "shield level" weight 0–10. */
    val weight: Int = 0,
    /** 7th field of the XML `p` attribute: hashed sender id, not a numeric mid. */
    val uidHash: String = "",
)

data class SearchVideoItem(
    val bvid: String,
    val aid: Long,
    val title: String,
    val pic: String,
    val author: String,
    @SerializedName("play") val playCount: Long,
    @SerializedName("video_review") val danmakuCount: Long,
    val pubdate: Long,
    val duration: String,
    val description: String,
    @SerializedName("upic") val authorAvatar: String? = null,
    @SerializedName("mid") val authorId: Long = 0
)

data class VideoInfo(
    val bvid: String,
    val aid: Long,
    val title: String,
    val pic: String,
    val desc: String,
    val owner: VideoOwner,
    val stat: VideoStat,
    val cid: Long,
    val tid: Long = 0,
    val tname: String = "",
    val videos: Int = 1,
    val pubdate: Long = 0,
    val pages: List<VideoPage>? = null,
    @SerializedName("ugc_season") val ugcSeason: UgcSeason? = null,
    @SerializedName("is_upower_exclusive") val isUpowerExclusive: Boolean = false,
    /** Uploader-defined opening/ending markers; absent for most videos. */
    @SerializedName("view_points") val viewPoints: List<VideoViewPoint>? = null,
)

/** 1 = 片头, 2 = 片尾; times are seconds from the start. */
data class VideoViewPoint(
    val type: Int = 0,
    val from: Double = 0.0,
    val to: Double = 0.0,
    val content: String = "",
)

/** A resolved skip window in milliseconds. [kind] 1 = opening, 2 = ending. */
data class PlaybackSkipRange(
    val kind: Int,
    val startMs: Long,
    val endMs: Long,
)

data class VideoOwner(
    val mid: Long,
    val name: String,
    val face: String
)

data class VideoStat(
    val view: Long = 0,
    val like: Long = 0,
    val coin: Long = 0,
    val favorite: Long = 0,
    val danmaku: Long = 0,
    val reply: Long = 0,
    val share: Long = 0
)

data class VideoCoinsData(
    val multiply: Int = 0
)

data class DanmakuPostData(
    val dmid: Long = 0L,
    val dmstr: String = "",
)

data class VideoPage(
    val cid: Long,
    val page: Int,
    val part: String,
    val duration: Long,
    /**
     * PGC badge such as 会员 / 抢先; empty for UGC pages. Gson leaves this null
     * when the field is absent (UGC page JSON has no badge), so it must stay
     * nullable even though code-built PGC pages always set it.
     */
    val badge: String? = null,
)

data class UgcSeason(
    val id: Long = 0,
    val title: String = "",
    val cover: String = "",
    val intro: String = "",
    @SerializedName("sections") val sections: List<UgcSeasonSection>? = null
)

data class UgcSeasonSection(
    val id: Long = 0,
    val title: String = "",
    @SerializedName("episodes") val episodes: List<UgcSeasonEpisode>? = null
)

data class UgcSeasonEpisode(
    val aid: Long = 0,
    val bvid: String = "",
    val cid: Long = 0,
    val title: String = "",
    @SerializedName("arc") val arc: UgcSeasonEpisodeArc? = null,
    @SerializedName("page") val page: UgcSeasonEpisodePage? = null
)

data class UgcSeasonEpisodeArc(
    val pic: String = "",
    val title: String = "",
    val pubdate: Long = 0,
    val duration: Long = 0,
    val stat: VideoStat? = null
)

data class UgcSeasonEpisodePage(
    @SerializedName("page") val page: Int = 1,
    @SerializedName("part") val part: String = "",
    @SerializedName("cid") val cid: Long = 0,
    @SerializedName("duration") val duration: Long = 0
)

data class SpaceSeasonsData(
    @SerializedName("items_lists") val itemsLists: SeasonsItemsLists? = null
)

data class SeasonsItemsLists(
    @SerializedName("seasons_list") val seasonsList: List<SeasonSummary>? = null
)

data class SeasonSummary(
    val meta: SeasonMeta? = null,
    val archives: List<SeasonArchiveItem>? = null
)

data class SeasonMeta(
    @SerializedName("season_id") val seasonId: Long = 0,
    val name: String = "",
    val cover: String = "",
    val total: Int = 0,
    val description: String = ""
)

data class SeasonArchiveData(
    val archives: List<SeasonArchiveItem>? = null,
    val meta: SeasonMeta? = null
)

data class SeasonArchiveItem(
    val bvid: String = "",
    val title: String = "",
    val pic: String = "",
    val duration: Long = 0,
    val pubdate: Long = 0,
    val stat: VideoStat? = null
)

data class CommentList(
    val replies: List<CommentItem>?,
    val cursor: CommentCursor? = null,
    @SerializedName("top_replies") val topReplies: List<CommentItem>? = null
)

data class CommentItem(
    val rpid: Long,
    val content: CommentContent,
    val member: CommentMember,
    val like: Int = 0,
    val rcount: Int = 0,
    val ctime: Long = 0,
    val action: Int = 0,
    @SerializedName("note_cvid") val noteCvid: Long = 0,
    @SerializedName("note_cvid_str") val noteCvidStr: String = "",
    @SerializedName("reply_control") val replyControl: CommentReplyControl? = null
)

data class CommentReplyControl(
    @SerializedName("is_note") val isNote: Boolean? = null,
    @SerializedName("is_note_v2") val isNoteV2: Boolean? = null,
    @SerializedName("hide_note_icon") val hideNoteIcon: Boolean? = null
)

data class CommentContent(
    val message: String,
    @SerializedName("emote") val emote: Map<String, EmoteInfo>? = null,
    val pictures: List<CommentPicture>? = null,
    @SerializedName("jump_url") val jumpUrl: Map<String, CommentJumpUrl>? = null
)

data class CommentJumpUrl(
    @SerializedName("pc_url") val pcUrl: String = "",
    @SerializedName("app_url_schema") val appSchema: String = "",
    val title: String = ""
)

data class NoteArticle(
    val id: Long = 0,
    val title: String = "",
    val summary: String? = null,
    @SerializedName("banner_url") val bannerUrl: String? = null,
    val author: NoteArticleAuthor? = null,
    val content: String = "",
    @SerializedName("image_urls") val imageUrls: List<String>? = null,
    @SerializedName("publish_time") val publishTime: Long = 0,
    val stats: NoteArticleStats? = null,
    val type: Int? = null
)

data class NoteArticleAuthor(
    val mid: Long = 0,
    val name: String = "",
    val face: String = ""
)

data class NoteArticleStats(
    val view: Int = 0,
    val reply: Int = 0,
    val like: Int = 0,
    val share: Int = 0,
    val coin: Int = 0,
    val favorite: Int = 0
)

data class EmoteInfo(
    @SerializedName("text") val text: String = "",
    @SerializedName("url") val url: String = "",
    @SerializedName("meta") val meta: EmoteMeta? = null
)

data class EmoteMeta(
    @SerializedName("size") val size: Int = 1
)

data class CommentPicture(
    @SerializedName("img_src") val imgSrc: String,
    @SerializedName("img_width") val imgWidth: Int,
    @SerializedName("img_height") val imgHeight: Int,
    @SerializedName("img_size") val imgSize: Double,
    @SerializedName("play_gif_thumbnail") val playGifThumbnail: Boolean = false
)

data class CommentMember(
    val mid: Long = 0,
    val uname: String,
    val avatar: String
)

data class CommentCursor(
    @SerializedName("prev") val prev: Int = 0,
    @SerializedName("next") val next: Int = 0,
    @SerializedName("is_end") val isEnd: Boolean = true
)

data class CommentAddData(
    val rpid: Long = 0,
    @SerializedName("rpid_str") val rpidStr: String = "",
    @SerializedName("success_toast") val successToast: String = ""
)

data class PlayUrlInfo(
    val quality: Int,
    val format: String,
    val timelength: Long,
    val accept_quality: List<Int>? = null,
    val accept_description: List<String>? = null,
    val durl: List<DurlItem>? = null,
    val dash: DashData? = null,
    @SerializedName("is_preview") val isPreview: Int = 0,
    @SerializedName("preview_toast") val previewToast: String? = null,
)

data class DurlItem(
    val url: String,
    val length: Long,
    val size: Long
)

data class DashData(
    val duration: Int = 0,
    val minBufferTime: Double = 1.5,
    val video: List<DashStream>? = null,
    val audio: List<DashStream>? = null,
    val dolby: DashDolby? = null,
    val flac: DashFlac? = null
)

data class DashSegmentBase(
    @SerializedName("Initialization") val initializationUpper: String = "",
    @SerializedName("initialization") val initializationLower: String = "",
    @SerializedName("indexRange") val indexRangeCamel: String = "",
    @SerializedName("index_range") val indexRangeSnake: String = "",
) {
    fun getInitialization(): String =
        initializationUpper.orEmpty().ifEmpty { initializationLower.orEmpty() }

    fun getIndexRange(): String =
        indexRangeCamel.orEmpty().ifEmpty { indexRangeSnake.orEmpty() }
}

data class DashStream(
    val id: Int = 0,
    @SerializedName("baseUrl") val baseUrl: String = "",
    @SerializedName("base_url") val base_url: String = "",
    @SerializedName("backupUrl") val backupUrl: List<String>? = null,
    @SerializedName("backup_url") val backup_url: List<String>? = null,
    val bandwidth: Int = 0,
    @SerializedName("mimeType") val mimeType: String = "",
    @SerializedName("mime_type") val mime_type: String = "",
    val codecs: String = "",
    val width: Int = 0,
    val height: Int = 0,
    @SerializedName("frameRate") val frameRate: String = "",
    @SerializedName("frame_rate") val frame_rate: String = "",
    val sar: String = "",
    @SerializedName("startWithSap") val startWithSap: Int = 0,
    @SerializedName("start_with_sap") val start_with_sap: Int = 0,
    @SerializedName("SegmentBase") val segmentBaseUpper: DashSegmentBase? = null,
    @SerializedName("segment_base") val segmentBaseLower: DashSegmentBase? = null,
    val codecid: Int = 0
) {
    fun getUrl(): String = baseUrl.orEmpty().ifEmpty { base_url.orEmpty() }
    fun getBackupUrls(): List<String> = (backupUrl ?: backup_url ?: emptyList())
    fun resolveMimeType(): String = mimeType.orEmpty().ifEmpty { mime_type.orEmpty() }
    fun resolveFrameRate(): String = frameRate.orEmpty().ifEmpty { frame_rate.orEmpty() }
    fun resolveStartWithSap(): Int = if (startWithSap != 0) startWithSap else start_with_sap
    fun getSegmentBase(): DashSegmentBase? = segmentBaseUpper ?: segmentBaseLower
}

data class DashDolby(
    val type: Int = 0,
    val audio: List<DashStream>? = null
)

data class DashFlac(
    val display: Boolean = false,
    val audio: DashStream? = null
)

data class QualityOption(
    val quality: Int,
    val description: String,
    /** 1080P+ / 4K / HDR and PGC 1080P require a大会员 account. */
    val vipOnly: Boolean = false,
)

/** A selectable DASH audio stream (normal / Dolby / FLAC). */
data class AudioTrackOption(
    val id: Int,
    val label: String,
    val stream: DashStream,
    val vipOnly: Boolean = false,
    /** False when this device has no decoder for the stream's codec. */
    val supported: Boolean = true,
)

data class DownloadInfo(
    val id: String,
    val bvid: String,
    val cid: Long,
    val title: String,
    val cover: String,
    val quality: Int,
    val qualityDesc: String,
    val filePath: String,
    val fileSize: Long = 0,
    val totalSize: Long = -1,
    val status: Int = 0,
    val speed: Long = 0,
    val createTime: Long = System.currentTimeMillis(),
    val page: Int = 1,
    val part: String = "",
    val aid: Long = 0,
    /** Private subtitle JSON paths saved for this task; null for legacy rows. */
    val subtitleUris: List<String>? = null,
    /** Private danmaku XML path saved for offline playback; null for legacy rows. */
    val danmakuUri: String? = null
) {
    companion object {
        const val STATUS_PENDING = 0
        const val STATUS_DOWNLOADING = 1
        const val STATUS_COMPLETED = 2
        const val STATUS_FAILED = 3
        const val STATUS_PAUSED = 4
    }
}

data class HistoryPage(
    val page: Int = 1,
    val part: String = "",
    val duration: Long = 0,
    val cid: Long = 0
)

data class HistoryItem(
    val bvid: String,
    val aid: Long,
    val title: String,
    val pic: String? = null,
    val owner: VideoOwner,
    val stat: VideoStat,
    val duration: Long,
    val progress: Long,
    @SerializedName("view_at") val viewAt: Long,
    val cid: Long = 0,
    val page: HistoryPage? = null,
    val videos: Int = 1
)

data class HistorySearchData(
    val list: List<HistorySearchItem> = emptyList(),
    val cursor: Any? = null
)

data class HistorySearchItem(
    val title: String = "",
    val cover: String? = null,
    @SerializedName("author_name") val authorName: String = "",
    @SerializedName("author_face") val authorFace: String? = null,
    @SerializedName("author_mid") val authorMid: Long = 0,
    val history: SearchHistoryInfo? = null,
    val videos: Int = 1,
    val duration: Long = 0,
    val progress: Long = 0,
    @SerializedName("view_at") val viewAt: Long = 0
)

data class SearchHistoryInfo(
    val oid: Long = 0,
    val bvid: String = "",
    val page: Int = 1,
    val cid: Long = 0,
    val part: String = ""
)

data class QRLoginData(
    val url: String,
    @SerializedName("qrcode_key") val qrcodeKey: String
)

data class QRPollData(
    val url: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    val timestamp: Long = 0,
    val code: Int? = null,
    val message: String? = null
)

data class CaptchaData(
    val type: String = "",
    val token: String = "",
    val geetest: GeetestData? = null
)

data class GeetestData(
    val gt: String = "",
    val challenge: String = ""
)

data class SmsSendData(
    @SerializedName("captcha_key") val captchaKey: String = ""
)

data class WebKeyData(
    val hash: String = "",
    val key: String = ""
)

data class WebLoginData(
    val url: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    val message: String? = null
)

data class UserSpaceData(
    val list: UserVideoList?,
    val page: UserSpacePage?
)

data class UserVideoList(
    val vlist: List<UserVideoItem>?
)

data class UserVideoItem(
    val bvid: String,
    val aid: Long,
    val title: String,
    val pic: String,
    @SerializedName("play") val playCount: Long,
    @SerializedName("video_review") val danmakuCount: Long,
    val pubdate: Long,
    val description: String,
    val mid: Long,
    val author: String,
    val duration: String = ""
) {
    companion object {
        val deserializer = JsonDeserializer { json: JsonElement, _: Type, _: JsonDeserializationContext ->
            val obj = json.asJsonObject
            fun safeLong(key: String): Long {
                val elem = obj.get(key) ?: return 0L
                if (elem.isJsonPrimitive) {
                    val p = elem.asJsonPrimitive
                    if (p.isNumber) return p.asLong
                    if (p.isString) return p.asString.toLongOrNull() ?: 0L
                }
                return 0L
            }
            UserVideoItem(
                bvid = obj.get("bvid")?.asString ?: "",
                aid = obj.get("aid")?.asLong ?: 0L,
                title = obj.get("title")?.asString ?: "",
                pic = obj.get("pic")?.asString ?: "",
                playCount = safeLong("play"),
                danmakuCount = safeLong("video_review"),
                pubdate = safeLong("created").takeIf { it > 0 } ?: safeLong("pubdate"),
                description = obj.get("description")?.asString ?: "",
                mid = safeLong("mid"),
                author = obj.get("author")?.asString ?: "",
                duration = obj.get("length")?.takeIf { it.isJsonPrimitive }?.asString ?: ""
            )
        }
    }
}

data class UserSpacePage(
    val pn: Int = 1,
    val ps: Int = 30,
    val count: Int = 0
)

data class FavFolderList(
    val count: Int = 0,
    val list: List<FavFolder>? = null
)

data class FavFolder(
    val id: Long,
    val title: String,
    @SerializedName("media_count") val mediaCount: Int,
    val cover: String? = null,
    val upper: FavFolderOwner? = null,
    val attr: Int = 0,
    @SerializedName("fav_state") val favState: Int = 0
)

data class FavFolderOwner(
    val mid: Long,
    val name: String,
    val face: String? = null
)

data class FavFolderAddData(
    val id: Long = 0,
    @SerializedName("media_id") val mediaId: Long = 0
) {
    fun folderId(): Long = if (id != 0L) id else mediaId
}

data class FavFolderInfo(
    val id: Long = 0,
    val title: String = "",
    val intro: String? = null,
    @SerializedName("media_count") val mediaCount: Int = 0,
    val attr: Int = 0
)

data class FavResourceList(
    val medias: List<FavResourceItem>? = null,
    @SerializedName("has_more") val hasMore: Boolean = false
)

data class FavResourceItem(
    val id: Long,
    val type: Int,
    val title: String,
    val cover: String,
    val upper: FavResourceUpper,
    @SerializedName("cnt_info") val cntInfo: FavResourceCntInfo? = null,
    val duration: Long = 0,
    val pubtime: Long = 0,
    val bvid: String = "",
    val aid: Long = 0
)

data class FavResourceUpper(
    val mid: Long,
    val name: String,
    val face: String? = null
)

data class FavResourceCntInfo(
    val play: Long = 0,
    val danmaku: Long = 0,
    val collect: Long = 0
)

data class FavouredData(
    val favoured: Boolean = false
)

data class FollowingItem(
    val mid: Long,
    val uname: String,
    val face: String,
    val sign: String = "",
    val attribute: Int = 0
)

data class FollowingListData(
    val list: List<FollowingItem>?,
    val total: Int = 0
)

data class RelationStat(
    val mid: Long,
    val following: Int = 0,
    val follower: Int = 0
)

data class RelationData(
    val mid: Long,
    val attribute: Int = 0,
    val mtime: Long = 0,
    val tag: List<Long>? = null,
    val special: Int = 0
)

data class SpaceAccInfo(
    val mid: Long,
    val name: String,
    val face: String,
    val sign: String = "",
    val attribute: Int = 0
)

data class NavInfo(
    val isLogin: Boolean = false,
    val mid: Long = 0,
    val uname: String = "",
    val face: String = "",
    @SerializedName("level_info") val levelInfo: NavLevelInfo? = null,
    val vipStatus: Int = 0,
    val vipType: Int = 0,
    val vipDueDate: Long = 0,
)

data class NavLevelInfo(
    @SerializedName("current_level") val currentLevel: Int = 0
)

data class UserCardData(
    val card: UserCardInfo? = null,
    val following: Boolean = false,
    val archive_count: Int = 0,
    val follower: Int = 0
)

data class UserCardInfo(
    val mid: Long = 0,
    val name: String = "",
    val face: String = "",
    val sign: String = ""
)

data class PlayerInfo(
    val subtitle: SubtitleData? = null,
    /** Milliseconds; the last reported playback position for this page. */
    @SerializedName("last_play_time") val lastPlayTime: Long = 0,
    @SerializedName("last_play_cid") val lastPlayCid: Long = 0,
    @SerializedName("view_points") val viewPoints: List<VideoViewPoint>? = null,
)

data class SubtitleData(
    @SerializedName("allow_submit") val allowSubmit: Boolean = false,
    val lan: String = "",
    val lan_doc: String = "",
    val subtitles: List<SubtitleTrackInfo> = emptyList()
)

data class SubtitleTrackInfo(
    val id: Long = 0,
    val lan: String = "",
    val lan_doc: String = "",
    @SerializedName("subtitle_url") val subtitleUrl: String = "",
    val type: Int = 0,
    @SerializedName("ai_status") val aiStatus: Int = 0,
    @SerializedName("ai_type") val aiType: Int = 0,
    @SerializedName("is_lock") val isLock: Boolean = false,
    @SerializedName("id_str") val idStr: String = ""
)

data class SubtitleTrack(
    val id: Long,
    val lan: String,
    val lanDoc: String,
    val subtitleUrl: String,
    val type: Int,
    val aiStatus: Int = 0
) {
    val isAiSubtitle: Boolean get() = type == 1
    val displayName: String get() = if (isAiSubtitle) "${lanDoc}（AI）" else lanDoc
}

data class SubtitleBody(
    val font_size: Float = 0.4f,
    val font_color: String = "#FFFFFF",
    val body: List<SubtitleCue> = emptyList()
)

data class SubtitleCue(
    val from: Double = 0.0,
    val to: Double = 0.0,
    val content: String = "",
    val sid: Int = 0,
    val location: Int = 2
)
