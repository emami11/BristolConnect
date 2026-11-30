package com.example.britstolconnect.bins.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** "Data Access Object" – the questions we can ask the missed_reports table. Room writes the code. */
@Dao
interface MissedReportDao {

    /** Every report, newest first. A Flow, so the list updates itself when a report is added. */
    @Query("SELECT * FROM missed_reports ORDER BY reportedAt DESC")
    fun observeAll(): Flow<List<MissedReport>>

    @Insert
    suspend fun insertAll(reports: List<MissedReport>)
}