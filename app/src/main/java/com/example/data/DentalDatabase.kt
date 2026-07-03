package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Event::class,
        TreatmentMaterial::class,
        ChecklistItem::class,
        StudentIdentity::class,
        UserPreference::class,
        PatientRecord::class,
        LocalTask::class
    ],
    version = 5,
    exportSchema = false
)
abstract class DentalDatabase : RoomDatabase() {
    abstract fun dentalDao(): DentalDao

    companion object {
        @Volatile
        private var INSTANCE: DentalDatabase? = null

        fun getDatabase(context: Context): DentalDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DentalDatabase::class.java,
                    "dental_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
