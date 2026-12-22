package com.exelyn.lyndex.lyn

/**
 * JNI entry points for the native Lyn core.
 *
 * The shared library is loaded lazily so builds without the native artifact can
 * still start the app. Symbols must be generated from the same `.lyn` sources
 * that produce `preview/lyn-dist` for the web target.
 */
object LynCoreJni {
    @Volatile
    private var loaded = false

    fun ensureLoaded() {
        if (!loaded) {
            System.loadLibrary(LynCoreContract.LIBRARY_NAME)
            loaded = true
        }
    }

    external fun parseTimeline(json: String): String
    external fun cacheKey(kind: String, paramsJson: String): String
    external fun conversationTitle(conversationJson: String): String
    external fun extractMentions(body: String): String
    external fun extractHashtags(body: String): String
}
