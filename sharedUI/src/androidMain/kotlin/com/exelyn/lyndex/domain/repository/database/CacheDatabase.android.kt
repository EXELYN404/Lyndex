package com.exelyn.lyndex.domain.repository.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.exelyn.lyndex.utils.KmpContext

internal actual fun cacheDatabaseBuilder(context: KmpContext): RoomDatabase.Builder<CacheDatabase> =
    Room.databaseBuilder<CacheDatabase>(context.applicationContext, CACHE_DATABASE_NAME)
        .setDriver(BundledSQLiteDriver())
