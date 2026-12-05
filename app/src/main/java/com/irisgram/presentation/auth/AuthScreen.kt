package com.irisgram.presentation.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.irisgram.domain.model.AuthState
import com.irisgram.presentation.components.IosButton
import com.irisgram.presentation.components.IosTextField
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.theme.IosType

@Composable
fun AuthScreen(step: AuthState, ui: AuthUi, onInput: (String) -> Unit, onSubmit: () -> Unit) {
    Box(Modifier.fillMaxSize().background(IosColors.White).systemBarsPadding().imePadding()) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 3 } + fadeOut())
            },
            label = "authStep",
        ) { s -> StepContent(s, ui, onInput, onSubmit) }
    }
}

@Composable
private fun StepContent(step: AuthState, ui: AuthUi, onInput: (String) -> Unit, onSubmit: () -> Unit) {
    val (title, subtitle, hint) = when (step) {
        is AuthState.WaitCode -> Triple("Введите код", "Код придёт в Telegram на другом устройстве или по SMS", "Код")
        is AuthState.WaitPassword -> Triple("Облачный пароль", "Аккаунт защищён двухэтапной проверкой", "Пароль")
        else -> Triple("Ваш номер телефона", "Укажите номер в международном формате", "+7 999 123 45 67")
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Spacer(Modifier.height(56.dp))
        Logo()
        Spacer(Modifier.height(24.dp))
        Text(title, style = IosType.LargeTitle, color = IosColors.Label, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = IosType.Subhead, color = IosColors.SecondaryLabel, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))
        IosTextField(
            value = ui.input,
            onValueChange = onInput,
            placeholder = hint,
            keyboardType = when (step) {
                is AuthState.WaitCode -> KeyboardType.Number
                is AuthState.WaitPassword -> KeyboardType.Password
                else -> KeyboardType.Phone
            },
            password = step is AuthState.WaitPassword,
            focusRequester = focus,
            onDone = onSubmit,
        )
        if (ui.error != null) {
            Spacer(Modifier.height(10.dp))
            Text(ui.error, style = IosType.Footnote, color = IosColors.Red, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(20.dp))
        IosButton("Продолжить", onClick = onSubmit, enabled = ui.input.isNotBlank(), loading = ui.loading)
    }
}

@Composable
private fun Logo() {
    Box(Modifier.size(96.dp).clip(CircleShape).background(IosColors.Blue), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(52.dp)) {
            val w = size.width
            val h = size.height
            val plane = Path().apply {
                moveTo(w * 0.04f, h * 0.48f)
                lineTo(w * 0.96f, h * 0.06f)
                lineTo(w * 0.70f, h * 0.94f)
                lineTo(w * 0.46f, h * 0.60f)
                close()
            }
            drawPath(plane, IosColors.White)
        }
    }
}
