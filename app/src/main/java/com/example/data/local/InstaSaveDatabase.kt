package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DownloadEntity::class],
    version = 1,
    exportSchema = false
)
abstract class InstaSaveDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: InstaSaveDatabase? = null

        fun getInstance(context: Context): InstaSaveDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    InstaSaveDatabase::class.java,
                    "instasave_pro.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                    .also { INSTANCE = it }
            }
    }
}
