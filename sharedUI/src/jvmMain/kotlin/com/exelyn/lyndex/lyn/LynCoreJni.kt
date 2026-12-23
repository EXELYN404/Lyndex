package com.exelyn.lyndex.lyn

object LynCoreJni {
    @Volatile
    private var loaded = false

    fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val explicit = System.getProperty("lyndex.native.library")
            if (!explicit.isNullOrBlank()) {
                System.load(explicit)
            } else {
                System.loadLibrary(LynCoreContract.LIBRARY_NAME)
            }
            loaded = true
        }
    }

    external fun parseTimeline(json: String): String
    external fun cacheKey(kind: String, paramsJson: String): String
    external fun conversationTitle(conversationJson: String): String
    external fun extractMentions(body: String): String
    external fun extractHashtags(body: String): String
}
