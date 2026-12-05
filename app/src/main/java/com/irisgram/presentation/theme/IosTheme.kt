package com.irisgram.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object IosColors {
    val White = Color(0xFFFFFFFF)
    val Secondary = Color(0xFFF2F2F7)
    val Blue = Color(0xFF007AFF)
    val BubbleIn = Color(0xFFE9E9EB)
    val BubbleOut = Blue
    val Label = Color(0xFF000000)
    val SecondaryLabel = Color(0xFF8E8E93)
    val Separator = Color(0xFFC6C6C8)
    val Pressed = Color(0xFFD1D1D6)
    val PinnedRow = Color(0xFFF6F6F8)
    val Glass = Color(0xD1FFFFFF)          // белый, 82% — «стекло» шапки
    val Red = Color(0xFFFF3B30)

    /** Градиенты аватарок-заглушек, как в Telegram. */
    private val avatarGradients = listOf(
        listOf(Color(0xFFFF885E), Color(0xFFFF516A)),
        listOf(Color(0xFFFFCD6A), Color(0xFFFFA85C)),
        listOf(Color(0xFF82B1FF), Color(0xFF665FFF)),
        listOf(Color(0xFFA0DE7E), Color(0xFF54CB68)),
        listOf(Color(0xFF53EDD6), Color(0xFF28C9B7)),
        listOf(Color(0xFF72D5FD), Color(0xFF2A9EF1)),
        listOf(Color(0xFFE0A2F3), Color(0xFFD669ED)),
    )
    fun avatarGradient(id: Long): List<Color> = avatarGradients[Math.floorMod(id, avatarGradients.size.toLong()).toInt()]
}

/** SF Pro — проприетарный шрифт. Положите свой в res/font и замените здесь. */
val IosFont: FontFamily = FontFamily.SansSerif

object IosType {
    val LargeTitle = TextStyle(fontFamily = IosFont, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)
    val Headline = TextStyle(fontFamily = IosFont, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp)
    val Body = TextStyle(fontFamily = IosFont, fontSize = 17.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.4).sp)
    val Subhead = TextStyle(fontFamily = IosFont, fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp, letterSpacing = (-0.2).sp)
    val Footnote = TextStyle(fontFamily = IosFont, fontSize = 13.sp, fontWeight = FontWeight.Normal)
}

@Composable
fun IosTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = IosColors.Blue,
            background = IosColors.White,
            surface = IosColors.White,
            onSurface = IosColors.Label,
        ),
        typography = Typography(
            bodyLarge = IosType.Body,
            bodyMedium = IosType.Subhead,
            titleMedium = IosType.Headline,
            labelSmall = IosType.Footnote,
        ),
        content = content,
    )
}
