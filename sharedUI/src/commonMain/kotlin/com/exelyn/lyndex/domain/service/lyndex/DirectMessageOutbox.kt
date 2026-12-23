package com.exelyn.lyndex.domain.service.lyndex

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.PendingMessage
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Durable local queue for messages composed while the network is unavailable. */
@Inject
@SingleIn(AppScope::class)
class DirectMessageOutbox(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {
    private val key = stringPreferencesKey("lyndex_dm_outbox")
    private val serializer = ListSerializer(PendingMessage.serializer())

    suspend fun all(): List<PendingMessage> = runCatching {
        val raw = dataStore.data.first()[key].orEmpty()
        if (raw.isBlank()) emptyList() else json.decodeFromString(serializer, raw)
    }.getOrDefault(emptyList())

    suspend fun pendingFor(accountId: String, conversationId: String): List<PendingMessage> =
        all().filter { it.accountId == accountId && it.conversationId == conversationId }

    suspend fun add(message: PendingMessage) {
        dataStore.edit { prefs ->
            val current = decode(prefs[key])
            if (current.none { it.localId == message.localId }) {
                prefs[key] = json.encodeToString(serializer, current + message)
            }
        }
    }

    suspend fun remove(localId: String) {
        dataStore.edit { prefs ->
            val next = decode(prefs[key]).filterNot { it.localId == localId }
            if (next.isEmpty()) prefs.remove(key)
            else prefs[key] = json.encodeToString(serializer, next)
        }
    }

    suspend fun markAttempt(localId: String) {
        dataStore.edit { prefs ->
            val next = decode(prefs[key]).map {
                if (it.localId == localId) it.copy(attempts = it.attempts + 1) else it
            }
            prefs[key] = json.encodeToString(serializer, next)
        }
    }

    private fun decode(raw: String?): List<PendingMessage> =
        raw?.takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }
            .orEmpty()
}
