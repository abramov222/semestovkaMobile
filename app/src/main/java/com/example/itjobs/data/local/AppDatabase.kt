package com.example.itjobs.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VacancyEntity::class,
        SearchResultEntity::class,
        SearchMetaEntity::class,
        FavoriteEntity::class,
        VacancyDetailsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun vacancyDao(): VacancyDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "itjobs.db")
                    .build()
                    .also { instance = it }
            }
    }
}
