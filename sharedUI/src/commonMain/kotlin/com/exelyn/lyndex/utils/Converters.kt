package com.exelyn.lyndex.utils

fun String?.toCoordinateOrNull(): Double? =
    this
        ?.trim()
        ?.replace(",", ".")
        ?.toDoubleOrNull()
        ?.takeIf { it.isFinite() }