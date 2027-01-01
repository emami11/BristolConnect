package com.example.britstolconnect.features.report.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.britstolconnect.features.report.model.ProblemReport

@Database(
    entities = [ProblemReport::class],
    version = 2,
    exportSchema = false
)
abstract class ReportDatabase : RoomDatabase() {

    abstract fun reportDao(): ReportDao

    companion object {

        @Volatile
        private var INSTANCE: ReportDatabase? = null

        // Version 2 added the map position. This upgrades the old table so saved reports are kept.
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE problem_reports ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE problem_reports ADD COLUMN longitude REAL")
            }
        }

        fun getDatabase(context: Context): ReportDatabase {
            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ReportDatabase::class.java,
                    "bristolconnect_reports"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}
