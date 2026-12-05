package com.irisgram.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irisgram.domain.model.Profile
import com.irisgram.presentation.components.Avatar
import com.irisgram.presentation.components.BarContentHeight
import com.irisgram.presentation.components.GlassTopBar
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.theme.IosType

@Composable
fun ProfileScreen(vm: ProfileViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val paths by vm.paths.collectAsStateWithLifecycle()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + BarContentHeight
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        Modifier.fillMaxSize().background(IosColors.Secondary)
            .pointerInput(Unit) { detectTapGestures { } } // не пропускать тапы в чат под профилем
    ) {
        when (val s = state) {
            is ProfileState.Loading ->
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = IosColors.Blue)
            is ProfileState.Error ->
                Text(s.message, style = IosType.Subhead, color = IosColors.Red, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(32.dp))
            is ProfileState.Loaded -> ProfileContent(s.profile, paths, top, bottom)
        }
        GlassTopBar(title = "Профиль", onBack = onBack, modifier = Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun ProfileContent(p: Profile, paths: Map<Int, String>, top: androidx.compose.ui.unit.Dp, bottom: androidx.compose.ui.unit.Dp) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(top = top + 24.dp, bottom = bottom + 24.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Avatar(p.id, p.title, p.avatarFileId?.let { paths[it] }, 112.dp)
        Spacer(Modifier.height(14.dp))
        Text(p.title, style = IosType.Headline.copy(fontSize = 24.sp), color = IosColors.Label, textAlign = TextAlign.Center)
        if (p.subtitle.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(p.subtitle, style = IosType.Subhead, color = IosColors.SecondaryLabel)
        }
        Spacer(Modifier.height(24.dp))

        val rows = buildList {
            p.phone?.let { add("Телефон" to it) }
            p.username?.let { add("Имя пользователя" to "@$it") }
            p.about?.let { add((if (p.isUser) "О себе" else "Описание") to it) }
        }
        if (rows.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(IosColors.White)) {
                rows.forEachIndexed { i, (label, value) ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(label, style = IosType.Footnote, color = IosColors.SecondaryLabel)
                        Spacer(Modifier.height(2.dp))
                        Text(value, style = IosType.Body, color = if (label == "Телефон" || label == "Имя пользователя") IosColors.Blue else IosColors.Label)
                    }
                    if (i < rows.lastIndex) {
                        Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(IosColors.Separator))
                    }
                }
            }
        }
    }
}
