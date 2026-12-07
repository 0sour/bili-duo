package cn.xfangfang.biliduo.data.model

import com.google.gson.annotations.SerializedName

/**
 * `x/player/videoshot` sprite-sheet metadata.
 *
 * `image` is one or more 10x10 sheets of 160x90 JPEG thumbnails and `index`
 * holds the timestamp (seconds) for each thumbnail in reading order. All
 * fields are nullable because Gson does not apply Kotlin defaults and the
 * endpoint omits them for videos without shots.
 */
data class VideoShotData(
    val image: List<String>? = null,
    val index: List<Int>? = null,
    @SerializedName("img_x_len") val imgXLen: Int? = null,
    @SerializedName("img_y_len") val imgYLen: Int? = null,
    @SerializedName("img_x_size") val imgXSize: Int? = null,
    @SerializedName("img_y_size") val imgYSize: Int? = null,
) {
    /** Sheets are returned protocol-relative (`//i0.hdslb.com/...`). */
    val resolvedImages: List<String>
        get() = image.orEmpty().map { url ->
            when {
                url.startsWith("//") -> "https:$url"
                url.startsWith("http://") -> "https://${url.removePrefix("http://")}"
                else -> url
            }
        }
}
