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
        val baselineKey = "baseline_${session.accountId}"
        // The first check for an account only records existing unread activity, so upgrading
        // does not replay every old unread conversation as a notification.
        val hasBaseline = prefs.contains(baselineKey)
        if (!hasBaseline) prefs.edit().putLong(baselineKey, System.currentTimeMillis()).apply()

        result.data.data.forEach { conversation ->
            val key = seenKey(session.accountId, conversation.id)
            val seenAt = prefs.getLong(key, 0L)
            val latest = timeKey(conversation.lastActivityAt)
            if (hasBaseline && conversation.unreadCount > 0 && latest > seenAt) {
                notifier.showDirectMessage(
                    title = conversationTitle(conversation),
                    body = conversation.lastMessageText?.takeIf { it.isNotBlank() }
                        ?: "Sent you a message",
                    conversationId = conversation.id,
                    unreadCount = conversation.unreadCount,
                    accountId = session.accountId
                )
            }
            if (latest > 0L) prefs.edit().putLong(key, latest).apply()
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

    private companion object {
        const val PREFS = "lyndex_dm_notifications"
    }
}
