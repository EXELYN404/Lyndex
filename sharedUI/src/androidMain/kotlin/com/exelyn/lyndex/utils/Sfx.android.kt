package com.exelyn.lyndex.utils

import android.media.AudioManager
import android.media.ToneGenerator

private val tones by lazy { ToneGenerator(AudioManager.STREAM_MUSIC, 55) }

actual fun playSfx(sfx: Sfx) {
    val (tone, duration) = when (sfx) {
        Sfx.TAP -> ToneGenerator.TONE_PROP_BEEP to 35
        Sfx.SEND -> ToneGenerator.TONE_PROP_ACK to 60
        Sfx.RECEIVE -> ToneGenerator.TONE_PROP_PROMPT to 90
        Sfx.LIKE -> ToneGenerator.TONE_PROP_BEEP2 to 70
        Sfx.FOLLOW -> ToneGenerator.TONE_PROP_ACK to 70
        Sfx.POST -> ToneGenerator.TONE_PROP_ACK to 110
        Sfx.ERROR -> ToneGenerator.TONE_PROP_NACK to 110
    }
    runCatching { tones.startTone(tone, duration) }
}
