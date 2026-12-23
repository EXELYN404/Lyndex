package com.exelyn.lyndex.utils

/**
 * Short interface sounds from the UI SFX "soft" pack (https://github.com/romainsimon/uisfx).
 * Android plays the bundled MP3 assets; other targets are silent for now.
 */
enum class Sfx {
    TAP,
    SEND,
    RECEIVE,
    LIKE,
    FOLLOW,
    POST,
    ERROR,
}

expect fun playSfx(sfx: Sfx)
