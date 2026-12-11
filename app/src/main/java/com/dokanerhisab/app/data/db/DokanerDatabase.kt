package com.dokanerhisab.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CacheEntity::class, PendingMutationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DokanerDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
    abstract fun pendingDao(): PendingDao

    companion object {
        @Volatile
        private var instance: DokanerDatabase? = null

        fun get(context: Context): DokanerDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DokanerDatabase::class.java,
                    "dokaner_hisab.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}