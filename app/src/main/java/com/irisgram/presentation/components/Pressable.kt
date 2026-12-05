package com.irisgram.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import com.irisgram.presentation.theme.IosColors

/** iOS-подсветка строки при нажатии вместо Material-ripple. */
fun Modifier.iosRowClick(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg by animateColorAsState(if (pressed) IosColors.Pressed else Color.Transparent, tween(90), label = "press")
    this.background(bg).clickable(interactionSource = source, indication = null, onClick = onClick)
}
