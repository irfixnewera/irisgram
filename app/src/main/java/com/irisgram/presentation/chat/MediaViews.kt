package com.irisgram.presentation.chat

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.irisgram.domain.model.MessageContent
import com.irisgram.domain.model.StickerKind
import com.irisgram.presentation.theme.IosColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.zip.GZIPInputStream

/** Картинка из файла; пока файл качается — размытая миниатюра (minithumbnail) из сообщения. */
@Composable
fun MediaImage(
    path: String?,
    mini: ByteArray?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    Box(modifier.background(IosColors.Secondary)) {
        val miniBitmap = remember(mini) {
            mini?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() }
        }
        if (miniBitmap != null) {
            Image(miniBitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (path != null) {
            val ctx = LocalContext.current
            val request = remember(path) { ImageRequest.Builder(ctx).data(File(path)).crossfade(180).build() }
            AsyncImage(request, null, Modifier.fillMaxSize(), contentScale = contentScale)
        }
    }
}

/** Стикер: .webp — как картинка, .tgs — анимация Lottie, видео-стикер — статичное превью. */
@Composable
fun StickerView(c: MessageContent.Sticker, files: Map<Int, String>, modifier: Modifier = Modifier) {
    when (c.kind) {
        StickerKind.Webp -> StaticSticker(files[c.fileId], modifier)
        StickerKind.Webm -> StaticSticker(c.thumbFileId?.let { files[it] }, modifier)
        StickerKind.Tgs -> TgsSticker(files[c.fileId], modifier)
    }
}

@Composable
private fun StaticSticker(path: String?, modifier: Modifier) {
    if (path == null) return
    val ctx = LocalContext.current
    val request = remember(path) { ImageRequest.Builder(ctx).data(File(path)).crossfade(120).build() }
    AsyncImage(request, null, modifier, contentScale = ContentScale.Fit)
}

@Composable
private fun TgsSticker(path: String?, modifier: Modifier) {
    if (path == null) return
    // .tgs — это gzip-архив с Lottie JSON
    val json by produceState<String?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching { GZIPInputStream(FileInputStream(path)).bufferedReader().use { it.readText() } }.getOrNull()
        }
    }
    val j = json ?: return
    val composition by rememberLottieComposition(LottieCompositionSpec.JsonString(j))
    val progress by animateLottieCompositionAsState(composition, iterations = LottieConstants.IterateForever)
    LottieAnimation(composition, { progress }, modifier)
}

/** Кружок с треугольником «play» поверх превью видео. */
@Composable
fun PlayBadge(modifier: Modifier = Modifier, diameter: Int = 44) {
    Box(modifier.size(diameter.dp).clip(CircleShape).background(Color(0x99000000)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size((diameter * 0.4f).dp)) {
            val p = Path().apply {
                moveTo(size.width * 0.15f, 0f)
                lineTo(size.width, size.height / 2)
                lineTo(size.width * 0.15f, size.height)
                close()
            }
            drawPath(p, Color.White)
        }
    }
}

/** Маленькая тёмная плашка с текстом (длительность, GIF). */
@Composable
fun MediaChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium,
        modifier = modifier.background(Color(0x80000000), RoundedCornerShape(10.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

fun formatDuration(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> ""
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> "${bytes / 1024} КБ"
    else -> "%.1f МБ".format(bytes / 1024f / 1024f)
}
