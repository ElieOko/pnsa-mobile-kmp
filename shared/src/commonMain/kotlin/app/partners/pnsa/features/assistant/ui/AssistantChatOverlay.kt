package app.partners.pnsa.features.assistant.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.partners.pnsa.core.di.LocalAppGraph
import app.partners.pnsa.core.network.ApiException
import app.partners.pnsa.core.ui.components.ChatConversationBackdrop
import app.partners.pnsa.core.ui.components.StatusBanner
import app.partners.pnsa.core.ui.components.quietClick
import app.partners.pnsa.core.ui.theme.RepereLavender
import app.partners.pnsa.core.ui.theme.RepereMuted
import app.partners.pnsa.core.ui.theme.ReperePurple
import app.partners.pnsa.features.assistant.data.N8nChatRepository
import app.partners.pnsa.features.forum.ui.ChatMessageBubble
import app.partners.pnsa.features.forum.ui.InlineConversationHeader
import app.partners.pnsa.features.forum.ui.WhatsAppComposerBar
import kotlinx.coroutines.launch

@Composable
fun AssistantChatFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(56.dp),
        shape = CircleShape,
        containerColor = ReperePurple,
        contentColor = Color.White,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Chat,
            contentDescription = "Ouvrir le chat",
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
fun AssistantChatOverlay(
    visible: Boolean,
    onClose: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
    ) {
        AssistantChatPanel(onClose = onClose)
    }
}

@Composable
private fun AssistantChatPanel(onClose: () -> Unit) {
    val graph = LocalAppGraph.current
    val repo = graph.assistant
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf(repo.messages()) }
    var draft by remember { mutableStateOf(repo.draft()) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    LaunchedEffect(messages.size, sending, imeVisible) {
        val target = if (sending) messages.size else messages.lastIndex
        if (target >= 0) {
            listState.animateScrollToItem(target)
        }
    }

    fun sendCurrent() {
        val text = draft.trim()
        if (text.isBlank() || sending) return
        sending = true
        error = null
        draft = ""
        messages = repo.appendUserMessage(text)
        scope.launch {
            try {
                messages = repo.requestReply(text)
            } catch (failure: Exception) {
                messages = repo.messages()
                error = (failure as? ApiException)?.userMessage()
                    ?: "Connexion indisponible. Vérifie ton réseau puis réessaie."
            } finally {
                sending = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(
                WindowInsets.ime
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Bottom),
            )
            .clipToBounds(),
    ) {
        ChatConversationBackdrop()
        Column(Modifier.fillMaxSize()) {
        Surface(
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    InlineConversationHeader(
                        title = N8nChatRepository.BOT_NAME,
                        subtitle = if (sending) "Écrit…" else "Assistante · en ligne",
                        initials = "EL",
                        onBack = onClose,
                    )
                }
                Surface(
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .size(36.dp)
                        .quietClick(enabled = !sending) {
                            repo.resetConversation()
                            messages = repo.messages()
                            draft = ""
                            error = null
                        },
                    shape = CircleShape,
                    color = RepereLavender,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Nouvelle conversation",
                            tint = ReperePurple,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(messages, key = { it.id }) { message ->
                    ChatMessageBubble(
                        senderName = if (message.fromUser) "Toi" else N8nChatRepository.BOT_NAME,
                        messageText = message.text,
                        timeText = message.timeLabel,
                        isSentByMe = message.fromUser,
                        statusRead = true,
                    )
                }
                if (sending) {
                    item(key = "typing") {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ReperePurple,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${N8nChatRepository.BOT_NAME} écrit…",
                                color = RepereMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        error?.let { message ->
            StatusBanner(message, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        }

        WhatsAppComposerBar(
            value = draft,
            onValueChange = {
                draft = it
                repo.saveDraft(it)
            },
            placeholder = "Écrire un message à Elenge…",
            sending = sending,
            onSend = { sendCurrent() },
        )
        }
    }
}
