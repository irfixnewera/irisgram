package com.irisgram.presentation.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.irisgram.presentation.components.SearchField
import androidx.compose.ui.graphics.rememberGraphicsLayer
import com.irisgram.presentation.components.glassSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irisgram.domain.model.ChatItem
import com.irisgram.presentation.components.Avatar
import com.irisgram.presentation.components.BarContentHeight
import com.irisgram.presentation.components.GlassTopBar
import com.irisgram.presentation.components.UnreadBadge
import com.irisgram.presentation.components.iosRowClick
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.theme.IosType
import com.irisgram.presentation.util.formatChatTime

@Composable
fun ChatListScreen(chats: List<ChatItem>, onOpen: (ChatItem) -> Unit) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + BarContentHeight
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val layer = rememberGraphicsLayer()
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(chats, query) {
        val q = query.trim()
        if (q.isEmpty()) chats else chats.filter { it.title.contains(q, true) || it.lastMessage.contains(q, true) }
    }
    Box(Modifier.fillMaxSize().background(IosColors.White)) {
        if (shown.isEmpty()) {
            val msg = if (chats.isEmpty()) "Загрузка…" else "Ничего не найдено"
            Text(msg, style = IosType.Subhead, color = IosColors.SecondaryLabel, modifier = Modifier.align(Alignment.Center))
        }
        LazyColumn(Modifier.fillMaxSize().glassSource(layer), contentPadding = PaddingValues(top = top, bottom = bottom)) {
            item(key = "search") { SearchField(query, { query = it }) }
            items(shown, key = { it.id }) { chat ->
                ChatRow(chat, onClick = { onOpen(chat) }, modifier = Modifier.animateItem())
            }
        }
        GlassTopBar(title = "Чаты", modifier = Modifier.align(Alignment.TopCenter), backdrop = layer)
    }
}

@Composable
private fun ChatRow(chat: ChatItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(if (chat.isPinned) IosColors.PinnedRow else IosColors.White)) {
        Row(
            Modifier
                .fillMaxWidth()
                .iosRowClick(onClick)
                .padding(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Avatar(chat.id, chat.title, chat.avatarPath, size = 54.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        chat.title,
                        modifier = Modifier.weight(1f),
                        style = IosType.Headline.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                        color = IosColors.Label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        formatChatTime(chat.lastMessageDate),
                        style = IosType.Footnote.copy(fontSize = 14.sp),
                        color = if (chat.unreadCount > 0) IosColors.Blue else IosColors.SecondaryLabel,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        chat.lastMessage.replace('\n', ' '),
                        modifier = Modifier.weight(1f),
                        style = IosType.Subhead,
                        color = IosColors.SecondaryLabel,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (chat.unreadCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        UnreadBadge(chat.unreadCount, Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
        // тонкий разделитель с отступом под аватаркой
        Box(Modifier.padding(start = 78.dp).fillMaxWidth().height(0.5.dp).background(IosColors.Separator))
    }
}
