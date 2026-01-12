package com.example.scantimer.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.scantimer.data.model.ScanEvent

/**
 * Room database for storing scan events
 */
@Database(
    entities = [ScanEvent::class],
    version = 1,
    exportSchema = false
)
abstract class ScanTimerDatabase : RoomDatabase() {
    
    abstract fun scanEventDao(): ScanEventDao
    
    companion object {
        @Volatile
        private var INSTANCE: ScanTimerDatabase? = null
        
        fun getDatabase(context: Context): ScanTimerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ScanTimerDatabase::class.java,
                    "scan_timer_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

