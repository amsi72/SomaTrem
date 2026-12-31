package com.somatrem.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GameEntity::class,
        PlayerEntity::class,
        ScoreEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SomaTremDatabase : RoomDatabase() {
    abstract fun dao(): SomaTremDao

    companion object {
        @Volatile
        private var INSTANCE: SomaTremDatabase? = null

        fun getInstance(context: Context): SomaTremDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SomaTremDatabase::class.java,
                    "somatrem.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
