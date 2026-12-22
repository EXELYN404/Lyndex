package com.exelyn.lyndex.domain.repository.database

import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.exelyn.lyndex.domain.model.FediseaInstance
import com.exelyn.lyndex.domain.model.FediseaSoftware

@Entity
data class CachedSoftware(
    @PrimaryKey val cacheKey: String,
    val cachedAt: Long,
    @Embedded val software: FediseaSoftware,
)

@Entity
data class CachedServer(
    @PrimaryKey val cacheKey: String,
    val cachedAt: Long,
    @Embedded val server: FediseaInstance,
)
