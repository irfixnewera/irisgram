package com.irisgram.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.theme.IosType

/** Поиск как в iOS: серая «таблетка» с лупой, первым элементом списка. */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(IosColors.Secondary)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(16.dp)) {
            val s = 1.8.dp.toPx()
            val r = size.width * 0.34f
            drawCircle(IosColors.SecondaryLabel, r, Offset(r + s / 2, r + s / 2), style = Stroke(s))
            drawLine(IosColors.SecondaryLabel, Offset(r * 1.9f + s, r * 1.9f + s), Offset(size.width - s / 2, size.height - s / 2), s, StrokeCap.Round)
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text("Поиск", style = IosType.Body, color = IosColors.SecondaryLabel)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = IosType.Body.copy(color = IosColors.Label),
                cursorBrush = SolidColor(IosColors.Blue),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Canvas(
                Modifier.size(18.dp).clickable(remember { MutableInteractionSource() }, indication = null) { onChange("") }
            ) {
                val s = 1.8.dp.toPx()
                val m = 4.dp.toPx()
                drawLine(IosColors.SecondaryLabel, Offset(m, m), Offset(size.width - m, size.height - m), s, StrokeCap.Round)
                drawLine(IosColors.SecondaryLabel, Offset(size.width - m, m), Offset(m, size.height - m), s, StrokeCap.Round)
            }
        }
    }
}
