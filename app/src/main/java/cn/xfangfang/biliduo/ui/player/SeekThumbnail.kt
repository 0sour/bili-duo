package cn.xfangfang.biliduo.ui.player

import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import cn.xfangfang.biliduo.data.model.VideoShotData
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Size

/**
 * One 160x90 progress thumbnail cut out of a Bilibili sprite sheet. The sheet
 * is loaded as a whole and cached by Coil; only [VideoShotFrame]'s source rect
 * is drawn. Kept out of the dual-screen console on purpose: there the video is
 * already on the top panel while the bottom bar is dragged.
 */
@Composable
fun SeekThumbnailPreview(
    data: VideoShotData,
    positionMs: Long,
    modifier: Modifier = Modifier,
    width: Dp = 160.dp,
    height: Dp = 90.dp,
) {
    val frame = videoShotFrameAt(data, positionMs)
    val sheetUrl = frame?.let { data.resolvedImages.getOrNull(it.sheet) }
    var sheetBitmap by remember(sheetUrl) { mutableStateOf<ImageBitmap?>(null) }
    val context = LocalContext.current

    LaunchedEffect(sheetUrl) {
        sheetBitmap = null
        if (sheetUrl == null) return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(sheetUrl)
            .size(Size.ORIGINAL)
            // Hardware bitmaps cannot be read back for a src-rect draw.
            .allowHardware(false)
            .build()
        val result = context.imageLoader.execute(request)
        if (result is SuccessResult) {
            val drawable = result.drawable
            val bitmap = if (drawable is BitmapDrawable) {
                drawable.bitmap
            } else {
                drawable.toBitmap()
            }
            sheetBitmap = bitmap.asImageBitmap()
        }
    }

    Box(
        modifier = modifier
            // requiredSize, not size: TouchSeekBar's Box is only 22dp tall and
            // would otherwise coerce the card to 160x22 (a vertical sliver).
            .requiredSize(width, height)
            .clip(RoundedCornerShape(7.dp))
            .background(Color.Black),
    ) {
        val sheet = sheetBitmap
        val tile = frame
        if (sheet != null && tile != null) {
            Canvas(Modifier.fillMaxSize()) {
                val srcX = tile.srcX.coerceIn(0, sheet.width - 1)
                val srcY = tile.srcY.coerceIn(0, sheet.height - 1)
                val srcW = tile.width.coerceAtMost(sheet.width - srcX)
                val srcH = tile.height.coerceAtMost(sheet.height - srcY)
                if (srcW > 0 && srcH > 0) {
                    drawImage(
                        image = sheet,
                        srcOffset = IntOffset(srcX, srcY),
                        srcSize = IntSize(srcW, srcH),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
        } else {
            Text(
                text = if (tile == null) "无预览" else "加载中…",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Text(
            text = singleClock(positionMs.coerceAtLeast(0L)),
            color = Color.White,
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(5.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * Warm the first sheet as soon as metadata arrives, so the first drag does not
 * show an empty box while a 1600x900 JPEG downloads. Later sheets load lazily.
 */
@Composable
fun VideoShotSheetPreloader(data: VideoShotData?) {
    val url = data?.resolvedImages?.firstOrNull()
    if (url == null) return
    val context = LocalContext.current
    LaunchedEffect(url) {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(Size.ORIGINAL)
            .allowHardware(false)
            .build()
        context.imageLoader.enqueue(request)
    }
}
