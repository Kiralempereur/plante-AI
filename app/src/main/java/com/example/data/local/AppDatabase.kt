package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Converters
import com.example.data.model.PlantAnalysis
import com.example.data.model.PlantCorrection

@Database(entities = [PlantAnalysis::class, PlantCorrection::class], version = 6, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract val plantAnalysisDao: PlantAnalysisDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** v6: honesty flags (health actually assessed, demo sample). */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plant_analyses ADD COLUMN healthAssessed INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE plant_analyses ADD COLUMN isDemo INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "plantia_database"
                )
                    // Real migrations from v5 on, so updates never wipe the user's
                    // history. Versions 1-4 predate exported schemas and are rebuilt.
                    .addMigrations(MIGRATION_5_6)
                    .fallbackToDestructiveMigrationFrom(true, 1, 2, 3, 4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
