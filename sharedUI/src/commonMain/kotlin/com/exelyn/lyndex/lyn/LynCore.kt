package com.exelyn.lyndex.lyn

/**
 * Bridge contract for the Lyn core logic layer.
 *
 * The web build implements this through the compiled ES modules in
 * `preview/lyn-dist`, while native builds bind to the JNI symbols declared in
 * [LynCoreJni]. Keeping the surface small lets the Compose UI stay unchanged as
 * more modules move from Kotlin to Lyn.
 */
interface LynCore {
    /** Maps a raw Federation timeline payload (JSON) to a list of posts (JSON). */
    fun parseTimeline(json: String): String

    /** Returns a deterministic cache key for a timeline kind and parameter JSON. */
    fun cacheKey(kind: String, paramsJson: String): String

    /** Returns the display title for a raw conversation payload. */
    fun conversationTitle(conversationJson: String): String

    /** Extracts normalised @mentions from a body of text. */
    fun extractMentions(body: String): List<String>

    /** Extracts normalised #hashtags from a body of text. */
    fun extractHashtags(body: String): List<String>
}

/** Names used by the native Lyn core library. */
object LynCoreContract {
    const val LIBRARY_NAME = "lyndex_core"
    const val CORE_VERSION = "0.1.0"
}
