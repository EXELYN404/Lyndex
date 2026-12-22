package com.exelyn.lyndex.domain.model

data class PaginatedResponse<T>(
    val data: List<T>,
    val next: String? = null
)