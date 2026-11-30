package com.example.britstolconnect.bins.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.LocalDate
import java.time.LocalDateTime

/** The bins feature's database file ("bins.db"). Version goes up whenever the tables change. */
@Database(entities = [MissedReport::class], version = 1, exportSchema = false)
@TypeConverters(DateConverters::class)
abstract class BinsDatabase : RoomDatabase() {

    abstract fun missedReportDao(): MissedReportDao

    companion object {
        fun create(context: Context): BinsDatabase =
            Room.databaseBuilder(context, BinsDatabase::class.java, "bins.db").build()
    }
}

/** SQLite has no date type, so we teach Room how to store dates as plain numbers and text. */
class DateConverters {
    @TypeConverter
    fun fromLocalDate(value: LocalDate?): Long? = value?.toEpochDay()

    @TypeConverter
    fun toLocalDate(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): String? = value?.toString()

    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? = value?.let { LocalDateTime.parse(it) }
}