package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedFxRateEntity::class,
        BookmarkedSignalEntity::class,
        CalculationRecordEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LotWiseDatabase : RoomDatabase() {
    abstract fun lotWiseDao(): LotWiseDao

    companion object {
        @Volatile
        private var INSTANCE: LotWiseDatabase? = null

        fun getInstance(context: Context): LotWiseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LotWiseDatabase::class.java,
                    "lotwise_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
