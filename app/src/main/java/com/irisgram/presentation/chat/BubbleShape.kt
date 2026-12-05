package com.irisgram.presentation.chat

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Пузырь iOS: скругление 18dp и «хвостик» в нижнем углу (справа для исходящих, слева для входящих).
 * Хвост выступает за границы на 6dp — рисуйте через Modifier.background(color, shape), без clip.
 */
class BubbleShape(private val outgoing: Boolean, private val tail: Boolean) : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = minOf(with(density) { 18.dp.toPx() }, h / 2f, w / 2f)
        val t = with(density) { 6.dp.toPx() }
        val a = maxOf(r, h - with(density) { 10.dp.toPx() })
        val p = Path()

        fun x(v: Float) = if (outgoing) v else w - v
        fun arc(l: Float, top: Float, right: Float, bottom: Float, start: Float, sweep: Float) {
            if (outgoing) p.arcTo(Rect(l, top, right, bottom), start, sweep, false)
            else p.arcTo(Rect(w - right, top, w - l, bottom), 180f - start, -sweep, false)
        }

        p.moveTo(x(r), 0f)
        p.lineTo(x(w - r), 0f)
        arc(w - 2 * r, 0f, w, 2 * r, -90f, 90f)              // верх-право
        if (tail) {
            p.lineTo(x(w), a)
            p.cubicTo(x(w), a + (h - a) * 0.8f, x(w + t * 0.35f), h, x(w + t), h) // хвостик
        } else {
            p.lineTo(x(w), h - r)
            arc(w - 2 * r, h - 2 * r, w, h, 0f, 90f)         // низ-право
        }
        p.lineTo(x(r), h)
        arc(0f, h - 2 * r, 2 * r, h, 90f, 90f)               // низ-лево
        p.lineTo(x(0f), r)
        arc(0f, 0f, 2 * r, 2 * r, 180f, 90f)                 // верх-лево
        p.close()
        return Outline.Generic(p)
    }
}
