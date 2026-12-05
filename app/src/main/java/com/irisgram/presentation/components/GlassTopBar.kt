package com.irisgram.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.theme.IosType

/** Высота контентной части шапки (без статус-бара), как у UINavigationBar. */
val BarContentHeight = 44.dp

/**
 * Полупрозрачная «стеклянная» шапка. Список едет под ней (contentPadding сверху).
 * С backdrop (API 31+) — настоящее размытие содержимого под шапкой.
 */
@Composable
fun GlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backLabel: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    backdrop: GraphicsLayer? = null,
    onTitleClick: (() -> Unit)? = null,
) {
    val glass = if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        Modifier.glassBackdrop(backdrop, Color(0x99FFFFFF))
    else Modifier.background(IosColors.Glass)
    Column(modifier.fillMaxWidth().then(glass).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(BarContentHeight)) {
            if (onBack != null) {
                Row(
                    Modifier
                        .align(Alignment.CenterStart)
                        .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onBack)
                        .padding(horizontal = 8.dp)
                        .height(BarContentHeight),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BackChevron()
                    if (backLabel != null) {
                        Text(backLabel, color = IosColors.Blue, style = IosType.Body, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            val titleClick = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .align(Alignment.Center)
                    .then(
                        if (onTitleClick != null) Modifier.clickable(titleClick, indication = null, onClick = onTitleClick)
                        else Modifier
                    )
                    .padding(horizontal = 96.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, style = IosType.Headline, color = IosColors.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = IosType.Footnote, color = IosColors.SecondaryLabel, maxLines = 1)
                }
            }
            if (trailing != null) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) { trailing() }
            }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(IosColors.Separator))
    }
}

@Composable
private fun BackChevron() {
    Canvas(Modifier.size(width = 12.dp, height = 21.dp)) {
        val s = 2.6.dp.toPx()
        val path = Path().apply {
            moveTo(size.width - s / 2, s / 2)
            lineTo(s / 2, size.height / 2)
            lineTo(size.width - s / 2, size.height - s / 2)
        }
        drawPath(path, IosColors.Blue, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
