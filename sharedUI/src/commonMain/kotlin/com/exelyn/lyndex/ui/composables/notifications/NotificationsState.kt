package com.exelyn.lyndex.ui.composables.notifications

import com.exelyn.lyndex.domain.model.Notification

data class NotificationsState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val endReached: Boolean = false,
    val notifications: List<Notification> = emptyList(),
    val error: String = "",
    val nextId: String? = null
)