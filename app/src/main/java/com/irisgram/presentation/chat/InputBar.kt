package com.irisgram.presentation.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.theme.IosType

@Composable
fun InputBar(text: String, onTextChange: (String) -> Unit, onSend: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(IosColors.White)) {
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(IosColors.Separator))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 38.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(IosColors.Secondary)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                maxLines = 6,
                textStyle = IosType.Body.copy(color = IosColors.Label),
                cursorBrush = SolidColor(IosColors.Blue),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { inner ->
                    Box(Modifier.defaultMinSize(minHeight = 22.dp), contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) Text("Сообщение", style = IosType.Body, color = IosColors.SecondaryLabel)
                        inner()
                    }
                },
            )
            AnimatedVisibility(
                visible = text.isNotBlank(),
                enter = scaleIn(spring(0.55f, Spring.StiffnessMedium)) + fadeIn() + expandHorizontally(spring(stiffness = Spring.StiffnessMedium)),
                exit = scaleOut() + fadeOut() + shrinkHorizontally(),
            ) {
                Row {
                    Spacer(Modifier.width(8.dp))
                    SendButton(onSend)
                }
            }
        }
    }
}

@Composable
private fun SendButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(IosColors.Blue)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(18.dp)) {
            val s = 2.3.dp.toPx()
            val cx = size.width / 2
            val st = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(IosColors.White, Offset(cx, size.height - s / 2), Offset(cx, s / 2), s, StrokeCap.Round)
            val head = Path().apply {
                moveTo(s / 2, size.height * 0.42f)
                lineTo(cx, s / 2)
                lineTo(size.width - s / 2, size.height * 0.42f)
            }
            drawPath(head, IosColors.White, style = st)
        }
    }
}
