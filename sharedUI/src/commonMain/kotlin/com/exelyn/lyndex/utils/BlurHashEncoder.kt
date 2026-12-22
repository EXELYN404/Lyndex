package com.exelyn.lyndex.utils

expect object BlurHashEncoder {
    fun encode(byteArray: ByteArray): String?
}