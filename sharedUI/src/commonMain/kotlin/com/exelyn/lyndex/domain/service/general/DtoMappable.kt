package com.exelyn.lyndex.domain.service.general

interface DtoMappable<T> {
    fun toDomain(): T
}