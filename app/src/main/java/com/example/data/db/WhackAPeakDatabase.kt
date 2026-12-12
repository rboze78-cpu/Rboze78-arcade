package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room SQLite Database for Whack-A-Peak local match history and statistics.
 */
@Database(
    entities = [GameResultEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WhackAPeakDatabase : RoomDatabase() {

    abstract fun gameResultDao(): GameResultDao

    companion object {
        @Volatile
        private var INSTANCE: WhackAPeakDatabase? = null

        fun getInstance(context: Context): WhackAPeakDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WhackAPeakDatabase::class.java,
                    "whack_a_peak_sql_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
