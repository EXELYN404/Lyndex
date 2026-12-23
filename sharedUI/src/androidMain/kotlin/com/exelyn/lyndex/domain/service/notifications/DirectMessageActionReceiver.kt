package com.exelyn.lyndex.domain.service.notifications

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import co.touchlab.kermit.Logger
import com.exelyn.lyndex.MyApplication.Companion.appComponent
import com.exelyn.lyndex.domain.model.NewMessage
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DirectMessageActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val conversationId = intent.getStringExtra(EXTRA_CONVERSATION_ID) ?: return
        val accountId = intent.getStringExtra(EXTRA_ACCOUNT_ID)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appComponent.authService.openSessionIfExist()
                val notifier = Notifier(context)
                when (intent.action) {
                    ACTION_REPLY -> {
                        val text = RemoteInput.getResultsFromIntent(intent)
                            ?.getCharSequence(KEY_REPLY_TEXT)
                            ?.toString()
                            ?.trim()
                        if (text.isNullOrBlank()) return@launch
                        var sent = false
                        appComponent.directMessagesService.sendMessage(
                            NewMessage(conversationId = conversationId, message = text)
                        ).collect { result ->
                            when (result) {
                                is Resource.Success -> sent = true
                                is Resource.Error -> Logger.e(
                                    tag = "LyndexDmAction"
                                ) { "Inline reply failed: ${result.message}" }
                                is Resource.Loading -> Unit
                            }
                        }
                        if (sent) {
                            appComponent.directMessagesService
                                .markConversationAsRead(conversationId).collect {}
                            markSeen(context, accountId, conversationId)
                            notifier.cancelDirectMessage(conversationId, accountId)
                        } else {
                            notifier.showDirectMessage(
                                title = "Reply not sent",
                                body = "Open Lyndex and try again.",
                                conversationId = conversationId,
                                unreadCount = 1,
                                accountId = accountId
                            )
                        }
                    }
                    ACTION_LIKE -> {
                        val messageId = intent.getStringExtra(EXTRA_MESSAGE_ID) ?: return@launch
                        var sent = false
                        appComponent.directMessagesService.reactToMessage(
                            conversationId, messageId, "❤️"
                        ).collect { result ->
                            when (result) {
                                is Resource.Success -> sent = true
                                is Resource.Error -> Logger.e(
                                    tag = "LyndexDmAction"
                                ) { "Inline like failed: ${result.message}" }
                                is Resource.Loading -> Unit
                            }
                        }
                        if (sent) {
                            markSeen(context, accountId, conversationId)
                            notifier.cancelDirectMessage(conversationId, accountId)
                        }
                    }
                }
            } catch (error: Exception) {
                Logger.e(tag = "LyndexDmAction", throwable = error) { "Action failed" }
            } finally {
                pending.finish()
            }
        }
    }

    private fun markSeen(context: Context, accountId: String?, conversationId: String) {
        context.getSharedPreferences(
            DirectMessageNotificationTask.PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putLong("seen_${accountId.orEmpty()}_$conversationId", System.currentTimeMillis())
            .apply()
    }

    companion object {
        const val ACTION_REPLY = "com.exelyn.lyndex.DM_REPLY"
        const val ACTION_LIKE = "com.exelyn.lyndex.DM_LIKE"
        const val KEY_REPLY_TEXT = "lyndex_dm_reply"
        const val EXTRA_CONVERSATION_ID = "conversation_id"
        const val EXTRA_MESSAGE_ID = "message_id"
        const val EXTRA_ACCOUNT_ID = "account_id"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
