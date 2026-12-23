package com.exelyn.lyndex.domain.service.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.model.Conversation
import com.exelyn.lyndex.domain.service.general.ConversationFilter
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.Notifier
import java.time.Instant
import kotlinx.coroutines.flow.last

class DirectMessageNotificationTask(
    context: Context,
    workerParams: WorkerParameters,
    private val appComponent: AppComponent
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val auth = appComponent.authService
        auth.openSessionIfExist()
        val session = auth.getCurrentSession() ?: return Result.success()

        val result = appComponent.directMessagesService
            .getConversations(1, 50, ConversationFilter.PRIMARY)
            .last()
        if (result !is Resource.Success) {
            return if (runAttemptCount < 2) Result.retry() else Result.failure()
        }

        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val notifier = Notifier(applicationContext)
        // The app records this at launch. Anything older belongs to the previous install or
        // previous app session and must not be replayed as a new-message notification.
        val baseline = prefs.getLong(BASELINE_KEY, 0L)
            .takeIf { it > 0L }
            ?: System.currentTimeMillis().also { prefs.edit().putLong(BASELINE_KEY, it).apply() }

        result.data.data.forEach { conversation ->
            val key = seenKey(session.accountId, conversation.id)
            val seenAt = maxOf(prefs.getLong(key, 0L), baseline)
            val latest = timeKey(conversation.lastActivityAt)
            if (conversation.unreadCount > 0 && latest > seenAt) {
                notifier.showDirectMessage(
                    title = conversationTitle(conversation),
                    body = conversation.lastMessageText?.takeIf { it.isNotBlank() }
                        ?: "Sent you a message",
                    conversationId = conversation.id,
                    unreadCount = conversation.unreadCount,
                    accountId = session.accountId,
                    messageId = conversation.lastMessageId
                )
            }
            if (latest > seenAt) prefs.edit().putLong(key, latest).apply()
        }
        return Result.success()
    }

    private fun conversationTitle(conversation: Conversation): String =
        conversation.accounts
            .mapNotNull { it.displayname ?: it.username }
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { "New message" }

    private fun seenKey(accountId: String, conversationId: String) =
        "seen_${accountId}_$conversationId"

    private fun timeKey(iso: String?): Long =
        iso?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            ?: 0L

    internal companion object {
        const val PREFS = "lyndex_dm_notifications"
        const val BASELINE_KEY = "baseline_install"
    }
}
