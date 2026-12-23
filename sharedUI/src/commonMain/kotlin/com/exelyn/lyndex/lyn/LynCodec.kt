package com.exelyn.lyndex.lyn

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * UI-facing access to the Lyn core.
 *
 * Native and web builds provide their own implementation. The fallback keeps
 * non-native targets usable while the native backend is rolled out.
 */
object LynCodec {
    private val core: LynCore? by lazy { lynCoreOrNull() }

    val isNative: Boolean
        get() = core != null

    fun parseTimeline(json: String): String =
        core?.parseTimeline(json) ?: """{"posts":[],"next":""}"""

    fun cacheKey(kind: String, paramsJson: String): String =
        core?.cacheKey(kind, paramsJson) ?: fallbackCacheKey(kind, paramsJson)

    fun conversationTitle(conversationJson: String): String =
        core?.conversationTitle(conversationJson) ?: fallbackConversationTitle(conversationJson)

    fun extractMentions(body: String): List<String> =
        core?.extractMentions(body) ?: fallbackMentions(body)

    fun extractHashtags(body: String): List<String> =
        core?.extractHashtags(body) ?: fallbackHashtags(body)

    private val mentionPattern =
        Regex("""(?:^|[^A-Za-z0-9_])@([A-Za-z0-9_]+(?:@[A-Za-z0-9.-]+)?)""")
    private val hashtagPattern = Regex("""#([A-Za-z0-9_]+)""")

    private fun fallbackMentions(body: String): List<String> =
        mentionPattern.findAll(body).map { match ->
            match.groupValues[1].trim().trimStart('@').lowercase()
        }.distinct().toList()

    private fun fallbackHashtags(body: String): List<String> =
        hashtagPattern.findAll(body).map { it.groupValues[1].lowercase() }
            .distinct().toList()

    private fun fallbackConversationTitle(json: String): String {
        val conversation = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull()
            ?: return "Unknown"
        val accounts = conversation["accounts"] as? JsonArray ?: return "Unknown"
        val first = accounts.firstOrNull()?.jsonObject ?: return "Unknown"
        return text(first["displayName"]) ?: text(first["username"]) ?: "Unknown"
    }

    private fun fallbackCacheKey(kind: String, paramsJson: String): String {
        val params = runCatching { Json.parseToJsonElement(paramsJson) }.getOrNull()
        val serialized = params?.toString() ?: "{}"
        var hash = 0x811c9dc5.toInt()
        var index = 0
        while (index < serialized.length) {
            val code = serialized[index].code
            hash = hash xor code
            hash *= 0x01000193
            index++
        }
        return "$kind:${(hash.toUInt()).toString(16).padStart(8, '0')}"
    }

    private fun text(value: kotlinx.serialization.json.JsonElement?): String? {
        val primitive = value as? JsonPrimitive ?: return null
        if (primitive.isString) return primitive.content
        return primitive.contentOrNull
    }
}

expect fun lynCoreOrNull(): LynCore?
