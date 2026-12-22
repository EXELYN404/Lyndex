package com.exelyn.lyndex.domain.model

data class PushNotification(
    val title: String,
    val body: String,
    val icon: String? = null
)
