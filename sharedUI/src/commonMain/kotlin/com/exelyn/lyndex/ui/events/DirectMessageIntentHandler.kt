package com.exelyn.lyndex.ui.events

import com.exelyn.lyndex.di.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@Inject
@SingleIn(AppScope::class)
class DirectMessageIntentHandler {
    private val pendingChat = Channel<String?>(Channel.CONFLATED)
    val pendingChatOpen = pendingChat.receiveAsFlow()

    fun onChatOpen(conversationId: String?) {
        pendingChat.trySend(conversationId)
    }
}
