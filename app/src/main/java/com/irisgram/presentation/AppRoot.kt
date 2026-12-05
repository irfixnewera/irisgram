package com.irisgram.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.irisgram.AppContainer
import com.irisgram.domain.model.AuthState
import com.irisgram.presentation.auth.AuthScreen
import com.irisgram.presentation.auth.AuthViewModel
import com.irisgram.presentation.chat.ChatScreen
import com.irisgram.presentation.chat.ChatViewModel
import com.irisgram.presentation.chats.ChatListScreen
import com.irisgram.presentation.profile.ProfileScreen
import com.irisgram.presentation.profile.ProfileTarget
import com.irisgram.presentation.profile.ProfileViewModel
import com.irisgram.presentation.chats.ChatListViewModel
import com.irisgram.presentation.theme.IosColors
import com.irisgram.presentation.theme.IosType

@Composable
fun AppRoot(container: AppContainer) {
    val auth by container.auth.state.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(IosColors.White)) {
        when (val a = auth) {
            is AuthState.WaitPhone, is AuthState.WaitCode, is AuthState.WaitPassword -> {
                val vm: AuthViewModel = viewModel(factory = viewModelFactory { initializer { AuthViewModel(container.auth) } })
                val ui by vm.ui.collectAsStateWithLifecycle()
                AuthScreen(step = a, ui = ui, onInput = vm::onInput, onSubmit = vm::submit)
            }
            is AuthState.Ready -> MainFlow(container)
            is AuthState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = IosColors.Blue)
            is AuthState.Failure -> Message("Ошибка: ${a.message}", IosColors.Red)
            is AuthState.Unsupported -> Message("Этот шаг входа пока не поддерживается: ${a.step}", IosColors.SecondaryLabel)
        }
    }
}

@Composable
private fun MainFlow(container: AppContainer) {
    val vm: ChatListViewModel = viewModel(factory = viewModelFactory { initializer { ChatListViewModel(container.chats) } })
    val chats by vm.chats.collectAsStateWithLifecycle()

    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lastId by rememberSaveable { mutableStateOf(0L) }
    openId?.let { lastId = it }
    BackHandler(enabled = openId != null) { openId = null }

    var profile by remember { mutableStateOf<ProfileTarget?>(null) }
    var lastProfile by remember { mutableStateOf<ProfileTarget?>(null) }
    profile?.let { lastProfile = it }
    BackHandler(enabled = profile != null) { profile = null }   // объявлен позже — обрабатывается первым

    Box(Modifier.fillMaxSize()) {
        ChatListScreen(chats = chats, onOpen = { openId = it.id })
        AnimatedVisibility(
            visible = openId != null,
            enter = slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it },
            exit = slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it },
        ) {
            val chatVm: ChatViewModel = viewModel(
                key = "chat$lastId",
                factory = viewModelFactory { initializer { ChatViewModel(lastId, container.messages, container.files, container.users) } },
            )
            ChatScreen(chat = chats.firstOrNull { it.id == lastId }, vm = chatVm, onBack = { openId = null }, onOpenProfile = { profile = it })
        }
        AnimatedVisibility(
            visible = profile != null,
            enter = slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it },
            exit = slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it },
        ) {
            val target = lastProfile
            if (target != null) {
                val pvm: ProfileViewModel = viewModel(
                    key = "profile$target",
                    factory = viewModelFactory {
                        initializer { ProfileViewModel(target, container.profiles, container.files) }
                    },
                )
                ProfileScreen(vm = pvm, onBack = { profile = null })
            }
        }
    }
}

@Composable
private fun BoxScope.Message(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text, style = IosType.Subhead, color = color, textAlign = TextAlign.Center,
        modifier = Modifier.align(Alignment.Center).padding(32.dp),
    )
}
