package com.mistrialog.fieldsofmistria.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        FarmSaveEntity::class,
        CustomGoalEntity::class,
        StaticCatalogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(MistriaTypeConverters::class)
abstract class MistriaDatabase : RoomDatabase() {
    abstract fun farmSaveDao(): FarmSaveDao
    abstract fun customGoalDao(): CustomGoalDao
    abstract fun staticCatalogDao(): StaticCatalogDao

    companion object {
        @Volatile
        private var INSTANCE: MistriaDatabase? = null

        fun getInstance(context: Context): MistriaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MistriaDatabase::class.java,
                    "mistria_log.db",
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
