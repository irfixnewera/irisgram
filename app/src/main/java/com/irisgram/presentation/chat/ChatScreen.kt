package com.irisgram.presentation.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.rememberGraphicsLayer
import com.irisgram.presentation.components.glassSource
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.irisgram.domain.model.ChatItem
import com.irisgram.domain.model.ChatKind
import com.irisgram.presentation.profile.ProfileTarget
import com.irisgram.presentation.components.Avatar
import com.irisgram.presentation.components.BarContentHeight
import com.irisgram.presentation.components.GlassTopBar
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.util.dayOf
import com.irisgram.presentation.util.formatDayLabel
import kotlin.math.abs

private const val GROUP_GAP_SECONDS = 300

@Composable
fun ChatScreen(
    chat: ChatItem?,
    vm: ChatViewModel,
    onBack: () -> Unit,
    onOpenProfile: (ProfileTarget) -> Unit,
) {
    val messages by vm.messages.collectAsStateWithLifecycle()
    val paths by vm.paths.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val isGroup = chat?.kind == ChatKind.Group
    val openChatProfile = { onOpenProfile(ProfileTarget.OfChat(vm.chatId)) }
    val listState = rememberLazyListState()
    val focus = LocalFocusManager.current
    val layer = rememberGraphicsLayer()
    var text by rememberSaveable { mutableStateOf("") }

    DisposableEffect(vm) {
        vm.open()
        onDispose { vm.close() }
    }

    // подгрузка старых сообщений при приближении к верху (в reverseLayout это конец списка)
    LaunchedEffect(listState, messages.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (messages.isNotEmpty() && last >= messages.size - 6) vm.loadOlder() }
    }

    // новое сообщение: прокрутить вниз, если это моё или мы и так у низа
    val newest = messages.firstOrNull()
    LaunchedEffect(newest?.key) {
        if (newest != null && (newest.isOutgoing || listState.firstVisibleItemIndex <= 2)) {
            listState.animateScrollToItem(0)
        }
    }

    // отметить входящие прочитанными, пока экран открыт
    val newestIncomingId = messages.firstOrNull { !it.isOutgoing }?.id
    LaunchedEffect(newestIncomingId) {
        if (newestIncomingId != null) {
            vm.markRead(messages.filter { !it.isOutgoing }.take(30).map { it.id })
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(IosColors.White)
            .imePadding()
            .pointerInput(Unit) { detectTapGestures { focus.clearFocus() } } // и не пропускаем тапы вниз
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val maxBubble = maxWidth * 0.78f
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + BarContentHeight

            LazyColumn(
                modifier = Modifier.fillMaxSize().glassSource(layer),
                state = listState,
                reverseLayout = true,
                contentPadding = PaddingValues(top = top + 6.dp, bottom = 6.dp),
            ) {
                itemsIndexed(messages, key = { _, m -> m.key }) { i, m ->
                    val newer = messages.getOrNull(i - 1)
                    val older = messages.getOrNull(i + 1)
                    val tail = newer == null || newer.isOutgoing != m.isOutgoing ||
                        abs(newer.date - m.date) > GROUP_GAP_SECONDS
                    val startOfGroup = older == null || older.isOutgoing != m.isOutgoing ||
                        abs(m.date - older.date) > GROUP_GAP_SECONDS
                    val newDay = older == null || dayOf(older.date) != dayOf(m.date)
                    Column(Modifier.animateItem()) {
                        if (newDay) DateChip(formatDayLabel(m.date))
                        MessageRow(
                        m = m, tail = tail, startOfGroup = startOfGroup || newDay, maxBubbleWidth = maxBubble,
                        files = paths, showSender = isGroup, sender = users[m.senderUserId],
                        onSenderClick = { if (m.senderUserId != 0L) onOpenProfile(ProfileTarget.OfUser(m.senderUserId)) },
                    )
                    }
                }
            }

            GlassTopBar(
                title = chat?.title.orEmpty(),
                backLabel = "Чаты",
                onBack = onBack,
                modifier = Modifier.align(Alignment.TopCenter),
                backdrop = layer,
                onTitleClick = openChatProfile,
                trailing = chat?.let {
                    {
                        Avatar(
                            it.id, it.title, it.avatarPath, size = 34.dp,
                            modifier = Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { openChatProfile() },
                        )
                    }
                },
            )
        }

        InputBar(
            text = text,
            onTextChange = { text = it },
            onSend = {
                val t = text
                text = ""
                vm.send(t)
            },
        )
    }
}
