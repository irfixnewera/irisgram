package com.irisgram.presentation.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irisgram.domain.model.MessageContent
import com.irisgram.domain.model.MessageItem
import com.irisgram.domain.model.MessageStatus
import com.irisgram.domain.model.UserInfo
import com.irisgram.presentation.components.Avatar
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.theme.IosType
import com.irisgram.presentation.util.formatMessageTime

private val nameColors = listOf(
    Color(0xFFD32F2F), Color(0xFFE67E22), Color(0xFF8E44AD),
    Color(0xFF27AE60), Color(0xFF16A085), Color(0xFF2980B9), Color(0xFFD81B60),
)

@Composable
fun MessageRow(
    m: MessageItem,
    tail: Boolean,
    startOfGroup: Boolean,
    maxBubbleWidth: Dp,
    files: Map<Int, String>,
    showSender: Boolean,
    sender: UserInfo?,
    onSenderClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = m.content
    if (c is MessageContent.Service) {
        DateChip(c.text)
        return
    }
    val out = m.isOutgoing
    val groupIn = showSender && !out
    val showName = groupIn && startOfGroup
    val bubbleMax = if (groupIn) maxBubbleWidth - 40.dp else maxBubbleWidth
    val textColor = if (out) IosColors.White else IosColors.Label
    val metaColor = if (out) IosColors.White.copy(alpha = 0.7f) else IosColors.SecondaryLabel
    val shape = remember(out, tail) { BubbleShape(out, tail) }
    val noBubble = c is MessageContent.Sticker || c is MessageContent.VideoNote
    val click = remember { MutableInteractionSource() }

    Row(
        modifier.fillMaxWidth().padding(
            start = 10.dp, end = 10.dp,
            top = if (startOfGroup) 7.dp else 1.dp, bottom = 1.dp,
        ),
        horizontalArrangement = if (out) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (groupIn) {
            Box(Modifier.width(34.dp)) {
                if (tail && sender != null) {
                    Avatar(sender.id, sender.name, sender.avatarFileId?.let { files[it] }, 34.dp,
                        Modifier.clickable(click, indication = null, onClick = onSenderClick))
                }
            }
            Spacer(Modifier.width(6.dp))
        }

        if (noBubble) {
            Box { MediaBody(m, c, bubbleMax, files, textColor, metaColor, inBubble = false) }
        } else {
            Box(
                Modifier
                    .widthIn(max = bubbleMax)
                    .background(if (out) IosColors.BubbleOut else IosColors.BubbleIn, shape)
            ) {
                Column {
                    if (showName && sender != null) {
                        Text(
                            sender.name,
                            color = nameColors[Math.floorMod(sender.id, nameColors.size.toLong()).toInt()],
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(start = 12.dp, end = 12.dp, top = 6.dp)
                                .clickable(click, indication = null, onClick = onSenderClick),
                        )
                    }
                    when (c) {
                        is MessageContent.Text -> TextBody(m, c.text, textColor, metaColor)
                        is MessageContent.Other -> TextBody(
                            m, if (c.caption.isNotBlank()) c.label + "\n" + c.caption else c.label,
                            textColor, metaColor,
                        )
                        is MessageContent.Photo, is MessageContent.Video ->
                            MediaBody(m, c, bubbleMax, files, textColor, metaColor, inBubble = true)
                        is MessageContent.Voice -> VoiceBody(m, c, out, textColor, metaColor)
                        is MessageContent.Document -> FileBody(m, c.name, formatSize(c.size), c.caption, out, textColor, metaColor)
                        is MessageContent.Audio -> FileBody(m, c.title, formatDuration(c.duration), c.caption, out, textColor, metaColor)
                        else -> Unit
                    }
                }
            }
        }
    }
}

/** Время и статус; BoxScope — чтобы выровнять в правый нижний угол. */
@Composable
private fun Meta(m: MessageItem, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(formatMessageTime(m.date), color = color, fontSize = 11.sp)
        if (m.isOutgoing) {
            Spacer(Modifier.width(3.dp))
            StatusMark(m.status, color)
        }
    }
}

@Composable
private fun MetaChip(m: MessageItem, modifier: Modifier = Modifier) {
    Meta(
        m, Color.White,
        modifier.background(Color(0x80000000), RoundedCornerShape(10.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun TextBody(m: MessageItem, text: String, textColor: Color, metaColor: Color) {
    // невидимые неразрывные пробелы резервируют место под время в последней строке
    val reserve = "\u00A0".repeat(if (m.isOutgoing) 12 else 8)
    Box(Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(text + reserve, color = textColor, style = IosType.Body.copy(lineHeight = 22.sp, letterSpacing = 0.sp))
        Meta(m, metaColor, Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun MediaBody(
    m: MessageItem,
    c: MessageContent,
    maxW: Dp,
    files: Map<Int, String>,
    textColor: Color,
    metaColor: Color,
    inBubble: Boolean,
) {
    when (c) {
        is MessageContent.Sticker -> {
            val side = 170.dp
            val ratio = (c.width.toFloat() / c.height.coerceAtLeast(1)).coerceIn(0.4f, 2.5f)
            val w = if (ratio >= 1f) side else side * ratio
            val h = if (ratio >= 1f) side / ratio else side
            Box(Modifier.size(w, h)) {
                StickerView(c, files, Modifier.fillMaxWidthAndHeight())
                MetaChip(m, Modifier.align(Alignment.BottomEnd).padding(4.dp))
            }
        }

        is MessageContent.VideoNote -> Box(Modifier.size(190.dp).clip(CircleShape)) {
            MediaImage(c.thumbFileId?.let { files[it] }, null, Modifier.fillMaxWidthAndHeight())
            PlayBadge(Modifier.align(Alignment.Center))
            MediaChip(formatDuration(c.duration), Modifier.align(Alignment.TopStart).padding(8.dp))
            MetaChip(m, Modifier.align(Alignment.BottomEnd).padding(8.dp))
        }

        is MessageContent.Photo -> MediaWithCaption(
            m, c.width, c.height, c.caption, maxW, textColor, metaColor,
        ) {
            MediaImage(files[c.fileId], c.mini, Modifier.fillMaxWidthAndHeight())
        }

        is MessageContent.Video -> MediaWithCaption(
            m, c.width, c.height, c.caption, maxW, textColor, metaColor,
        ) {
            MediaImage(c.thumbFileId?.let { files[it] }, c.mini, Modifier.fillMaxWidthAndHeight())
            PlayBadge(Modifier.align(Alignment.Center))
            MediaChip(
                if (c.isGif) "GIF" else formatDuration(c.duration),
                Modifier.align(Alignment.TopStart).padding(8.dp),
            )
        }

        else -> Unit
    }
}

private fun Modifier.fillMaxWidthAndHeight(): Modifier = this.fillMaxSize()

@Composable
private fun MediaWithCaption(
    m: MessageItem,
    w: Int,
    h: Int,
    caption: String,
    maxW: Dp,
    textColor: Color,
    metaColor: Color,
    media: @Composable BoxScope.() -> Unit,
) {
    val mw = minOf(maxW, 280.dp) - 6.dp
    val ratio = (w.toFloat() / h.coerceAtLeast(1)).coerceIn(0.75f, 1.8f)
    Column(Modifier.padding(3.dp)) {
        Box(Modifier.width(mw).aspectRatio(ratio).clip(RoundedCornerShape(15.dp))) {
            media()
            if (caption.isBlank()) MetaChip(m, Modifier.align(Alignment.BottomEnd).padding(8.dp))
        }
        if (caption.isNotBlank()) {
            val reserve = "\u00A0".repeat(if (m.isOutgoing) 12 else 8)
            Box(Modifier.width(mw).padding(horizontal = 9.dp, vertical = 5.dp)) {
                Text(caption + reserve, color = textColor, style = IosType.Body.copy(lineHeight = 22.sp, letterSpacing = 0.sp))
                Meta(m, metaColor, Modifier.align(Alignment.BottomEnd))
            }
        }
    }
}

@Composable
private fun VoiceBody(m: MessageItem, c: MessageContent.Voice, out: Boolean, textColor: Color, metaColor: Color) {
    val accent = if (out) IosColors.White else IosColors.Blue
    val bars = remember { listOf(5, 9, 14, 8, 18, 12, 6, 15, 10, 5, 13, 17, 8, 12, 6, 14, 9, 5, 11, 7) }
    Box(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(14.dp)) {
                    val p = Path().apply {
                        moveTo(size.width * 0.15f, 0f); lineTo(size.width, size.height / 2)
                        lineTo(size.width * 0.15f, size.height); close()
                    }
                    drawPath(p, if (out) IosColors.BubbleOut else IosColors.White)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Canvas(Modifier.size(width = 110.dp, height = 20.dp)) {
                    val step = size.width / bars.size
                    bars.forEachIndexed { i, b ->
                        val bh = b.dp.toPx()
                        drawRoundRect(
                            accent.copy(alpha = 0.6f),
                            topLeft = Offset(i * step, (size.height - bh) / 2),
                            size = Size(2.dp.toPx(), bh),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()),
                        )
                    }
                }
                Text(formatDuration(c.duration), color = metaColor, fontSize = 12.sp)
            }
            Spacer(Modifier.width(if (out) 56.dp else 40.dp))
        }
        Meta(m, metaColor, Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun FileBody(
    m: MessageItem, title: String, sub: String, caption: String, out: Boolean,
    textColor: Color, metaColor: Color,
) {
    val accent = if (out) IosColors.White else IosColors.Blue
    Box(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(width = 16.dp, height = 20.dp)) {
                        val s = 2.dp.toPx()
                        drawRoundRect(
                            if (out) IosColors.BubbleOut else IosColors.White,
                            size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                            style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.widthIn(max = 200.dp)) {
                    Text(title.ifBlank { "Файл" }, color = textColor, style = IosType.Body.copy(fontWeight = FontWeight.Medium),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (sub.isNotBlank()) Text(sub, color = metaColor, fontSize = 13.sp)
                }
                Spacer(Modifier.width(if (out) 56.dp else 40.dp))
            }
            if (caption.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(caption, color = textColor, style = IosType.Body.copy(lineHeight = 22.sp, letterSpacing = 0.sp))
            }
        }
        Meta(m, metaColor, Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun StatusMark(status: MessageStatus, color: Color) {
    when (status) {
        MessageStatus.Failed -> Box(
            Modifier.size(14.dp).clip(CircleShape).background(IosColors.Red),
            contentAlignment = Alignment.Center,
        ) { Text("!", color = IosColors.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }

        MessageStatus.Sending -> Canvas(Modifier.size(11.dp)) {       // часики
            val s = 1.3.dp.toPx()
            val c = Offset(size.width / 2, size.height / 2)
            drawCircle(color, radius = size.width / 2 - s / 2, style = Stroke(s))
            drawLine(color, c, Offset(c.x, c.y - size.height * 0.28f), s, StrokeCap.Round)
            drawLine(color, c, Offset(c.x + size.width * 0.22f, c.y), s, StrokeCap.Round)
        }

        else -> Canvas(Modifier.size(width = 17.dp, height = 11.dp)) { // одна или две галочки
            val s = 1.4.dp.toPx()
            val cw = size.width * 0.62f
            val h = size.height
            fun check(dx: Float) = Path().apply {
                moveTo(dx + s / 2, h * 0.55f)
                lineTo(dx + cw * 0.38f, h - s / 2)
                lineTo(dx + cw - s / 2, s / 2)
            }
            val st = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(check(0f), color, style = st)
            if (status == MessageStatus.Read) drawPath(check(size.width - cw), color, style = st)
        }
    }
}
