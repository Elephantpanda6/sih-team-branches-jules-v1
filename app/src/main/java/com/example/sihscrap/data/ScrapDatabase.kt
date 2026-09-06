package com.example.sihscrap.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ScrapTransactionEntity::class], version = 1, exportSchema = false)
abstract class ScrapDatabase : RoomDatabase() {
    abstract fun scrapDao(): ScrapDao

    companion object {
        @Volatile
        private var INSTANCE: ScrapDatabase? = null

        fun getDatabase(context: Context): ScrapDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ScrapDatabase::class.java,
                    "scrap_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
