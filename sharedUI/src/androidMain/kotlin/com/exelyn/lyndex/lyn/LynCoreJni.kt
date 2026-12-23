package com.exelyn.lyndex.lyn

/**
 * JNI entry points for the native Lyn core.
 *
 * The shared library is loaded lazily so builds without the native artifact can
 * still start the app. The symbols are implemented by `lyn/native/lyndex_jni.c`
 * and checked against the compiled `.lyn` modules by the native parity suite.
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
