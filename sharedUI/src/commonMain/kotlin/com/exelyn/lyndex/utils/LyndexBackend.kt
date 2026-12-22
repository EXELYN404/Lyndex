package com.exelyn.lyndex.utils

/**
 * Single Lyndex backend. Every client uses this account system; there is no server picker.
 * The publishable key is safe to ship in the client. Never put a service-role key here.
 */
object LyndexBackend {
    const val SUPABASE_URL = "https://osxjvarfcqzktddqgdmk.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY = "sb_publishable_XQd1Mnm8ZW_ERjmWfyMnxA_hv1Ul8lT"
    const val REST_URL = "$SUPABASE_URL/rest/v1"
    const val AUTH_URL = "$SUPABASE_URL/auth/v1"
    const val MEDIA_BUCKET = "media"
}
