@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cn.xfangfang.biliduo.ui.duo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.xfangfang.biliduo.data.local.GamepadStyle

/**
 * Keycap A: neutral circular outline (wide keys use a rounded rect). It marks a
 * gamepad button without painting a solid key background, so it stays readable
 * in both dark and light themes.
 */
@Composable
fun DuoKeycap(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    color: Color,
) {
    val wide = text.length > 1
    val shape = if (wide) RoundedCornerShape(size * 0.28f) else CircleShape
    val stroke = color.copy(alpha = 0.30f)
    val fill = color.copy(alpha = 0.05f)
    Box(
        modifier = modifier
            .then(
                if (wide) Modifier.height(size).widthIn(min = size)
                else Modifier.size(size)
            )
            .background(fill, shape)
            .border(1.dp, stroke, shape),
        contentAlignment = Alignment.Center,
    ) {
        when (text) {
            "✕", "○", "□", "△" -> SonyGlyph(text, color, Modifier.size(size * 0.58f))
            else -> Text(
                text = text,
                color = color,
                fontSize = if (wide) (size.value * 0.5f).sp else (size.value * 0.64f).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                style = TextStyle(
                    lineHeight = (size.value * 0.7f).sp,
                ),
            )
        }
    }
}

@Composable
private fun SonyGlyph(symbol: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.13f
        when (symbol) {
            "✕" -> {
                drawLine(color, Offset(w * 0.14f, h * 0.14f), Offset(w * 0.86f, h * 0.86f), strokeWidth)
                drawLine(color, Offset(w * 0.86f, h * 0.14f), Offset(w * 0.14f, h * 0.86f), strokeWidth)
            }
            "○" -> drawCircle(
                color = color,
                radius = w * 0.36f,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(strokeWidth),
            )
            "□" -> drawRect(
                color = color,
                topLeft = Offset(w * 0.17f, h * 0.17f),
                size = Size(w * 0.66f, h * 0.66f),
                style = Stroke(strokeWidth),
            )
            "△" -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.9f, h * 0.84f)
                    lineTo(w * 0.1f, h * 0.84f)
                    close()
                }
                drawPath(path, color, style = Stroke(strokeWidth))
            }
        }
    }
}

private val KeycapTokenRegex = Regex(
    "(?<![A-Za-z0-9])(?:START|MENU|SELECT|L1|R1|L2|R2|LB|RB|LT|RT|B|A|Y|X|✕|○|□|△)(?![A-Za-z0-9])"
)

/**
 * Renders a hint string with inline Keycap A chips. Existing plain string
 * hints can be dropped in without restructuring their wording; tokens such as
 * A/B/X/Y/L1/R1/START and Sony symbols become circular/rounded keycaps.
 */
@Composable
fun GamepadHintText(
    text: String,
    style: GamepadStyle,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    keycapSize: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    val matches = KeycapTokenRegex.findAll(text).toList()
    if (matches.isEmpty()) {
        Text(
            text = text,
            color = color,
            fontSize = fontSize,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }
    val builder = AnnotatedString.Builder()
    val inline = linkedMapOf<String, InlineTextContent>()
    val density = LocalDensity.current
    val keycapHeightSp = with(density) { keycapSize.toSp() }
    val keycapWidthSp = with(density) { (keycapSize * 1.55f).toSp() }
    var cursor = 0
    matches.forEachIndexed { index, match ->
        if (match.range.first > cursor) {
            builder.append(text.substring(cursor, match.range.first))
        }
        val token = match.value
        // Keep the token text as the alternate for accessibility/ellipsis.
        val id = "gk$index"
        builder.appendInlineContent(id, token)
        val wide = token.length > 1
        inline[id] = InlineTextContent(
            placeholder = Placeholder(
                width = if (wide) keycapWidthSp else keycapHeightSp,
                height = keycapHeightSp,
                placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
            ),
        ) {
            DuoKeycap(
                text = token,
                size = keycapSize,
                color = color,
            )
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) builder.append(text.substring(cursor))
    Text(
        text = builder.toAnnotatedString(),
        inlineContent = inline,
        color = color,
        fontSize = fontSize,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
