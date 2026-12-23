package com.exelyn.lyndex.utils

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.exelyn.lyndex.MyApplication
import com.exelyn.lyndex.R

private val sfxAttributes by lazy {
    AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
}

private val Sfx.rawResource: Int
    get() = when (this) {
        Sfx.TAP -> R.raw.uisfx_press
        Sfx.SEND -> R.raw.uisfx_send
        Sfx.RECEIVE -> R.raw.uisfx_receive
        Sfx.LIKE -> R.raw.uisfx_reaction
        Sfx.FOLLOW -> R.raw.uisfx_select
        Sfx.POST -> R.raw.uisfx_complete
        Sfx.ERROR -> R.raw.uisfx_error
    }

actual fun playSfx(sfx: Sfx) {
    val context = MyApplication.currentActivity?.get()?.applicationContext ?: return
    runCatching {
        val player = MediaPlayer.create(context, sfx.rawResource, sfxAttributes, 0) ?: return
        player.setVolume(0.7f, 0.7f)
        player.setOnCompletionListener { it.release() }
        player.setOnErrorListener { failed, _, _ ->
            failed.release()
            true
        }
        player.start()
    }
}
