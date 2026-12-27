package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RoadPointEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VietDriveDatabase : RoomDatabase() {
    abstract fun roadPointDao(): RoadPointDao

    companion object {
        @Volatile
        private var INSTANCE: VietDriveDatabase? = null

        fun getInstance(context: Context): VietDriveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VietDriveDatabase::class.java,
                    "vietdrive_guard.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
