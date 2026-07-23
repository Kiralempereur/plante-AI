package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.Converters
import com.example.data.model.PlantAnalysis
import com.example.data.model.PlantCorrection

@Database(entities = [PlantAnalysis::class, PlantCorrection::class], version = 5, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract val plantAnalysisDao: PlantAnalysisDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "plantia_database"
                )
                    // The learning/feedback columns and the corrections table are
                    // introduced in v3. We rebuild the DB on version change to avoid
                    // any hand-written migration schema mismatch. Existing cached
                    // scans are re-generated on the next scan.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
