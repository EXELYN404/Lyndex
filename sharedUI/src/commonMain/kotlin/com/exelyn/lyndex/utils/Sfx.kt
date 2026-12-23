package com.exelyn.lyndex.utils

/**
 * Short interface sounds. Android synthesises them with ToneGenerator, so the app
 * ships no audio assets and every other target degrades to silence.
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
