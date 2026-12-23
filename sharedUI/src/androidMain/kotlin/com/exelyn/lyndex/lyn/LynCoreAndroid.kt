package com.exelyn.lyndex.lyn

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

object LynCoreAndroid : LynCore {
    private val json = Json { ignoreUnknownKeys = true }
    private val available: Boolean = runCatching { LynCoreJni.ensureLoaded() }.isSuccess

    fun isAvailable(): Boolean = available

    private fun checkLoaded() {
        check(available) { "Native Lyn core is not available" }
    }

    override fun parseTimeline(json: String): String {
        checkLoaded()
        return LynCoreJni.parseTimeline(json)
    }

    override fun cacheKey(kind: String, paramsJson: String): String {
        checkLoaded()
        return LynCoreJni.cacheKey(kind, paramsJson)
    }

    override fun conversationTitle(conversationJson: String): String {
        checkLoaded()
        return LynCoreJni.conversationTitle(conversationJson)
    }

    override fun extractMentions(body: String): List<String> {
        checkLoaded()
        return decodeList(LynCoreJni.extractMentions(body))
    }

    override fun extractHashtags(body: String): List<String> {
        checkLoaded()
        return decodeList(LynCoreJni.extractHashtags(body))
    }

    private fun decodeList(value: String): List<String> = try {
        json.decodeFromString(value)
    } catch (e: SerializationException) {
        emptyList()
    } catch (e: IllegalArgumentException) {
        emptyList()
    }
}

actual fun lynCoreOrNull(): LynCore? = if (LynCoreAndroid.isAvailable()) LynCoreAndroid else null
