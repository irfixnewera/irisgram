package com.irisgram.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer

/**
 * Настоящее «стекло» iOS: список (источник) записывается в GraphicsLayer и рисуется как обычно,
 * а шапка рисует под собой размытую копию того же слоя (API 31+).
 * Если здесь будет ошибка компиляции — замените оба тела на `= this`, останется полупрозрачная шапка.
 */
fun Modifier.glassSource(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

@Composable
fun Modifier.glassBackdrop(source: GraphicsLayer, tint: Color): Modifier {
    val blurred = rememberGraphicsLayer()
    return drawBehind {
        blurred.renderEffect = BlurEffect(28f, 28f, TileMode.Clamp)
        blurred.clip = true
        blurred.record { drawLayer(source) }
        drawLayer(blurred)
        drawRect(tint)
    }
}
