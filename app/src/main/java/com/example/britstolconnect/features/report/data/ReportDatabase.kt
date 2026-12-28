
package com.example.britstolconnect.features.report.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.britstolconnect.features.report.model.ProblemReport

@Database(
    entities = [ProblemReport::class],
    version = 1,
    exportSchema = false
)
abstract class ReportDatabase : RoomDatabase() {

    abstract fun reportDao(): ReportDao

    companion object {

        @Volatile
        private var INSTANCE: ReportDatabase? = null

        fun getDatabase(context: Context): ReportDatabase {
            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ReportDatabase::class.java,
                    "bristolconnect_reports"
                ).build()

                INSTANCE = instance
                instance
            }
        }
    }
}

