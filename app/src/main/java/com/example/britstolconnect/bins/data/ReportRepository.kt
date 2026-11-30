package com.example.britstolconnect.bins.data

import kotlinx.coroutines.flow.Flow
import com.example.britstolconnect.bins.data.local.MissedReport
import com.example.britstolconnect.bins.data.local.MissedReportDao
import com.example.britstolconnect.bins.reports.GeoPoint
import com.example.britstolconnect.bins.reports.reportReference
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Stores missed collection reports. In this pilot they're kept on the phone;
 * a production version would also send them to the council's system here.
 */
class ReportRepository(private val dao: MissedReportDao) {

    val reports: Flow<List<MissedReport>> = dao.observeAll()

    /** Saves one report per bin – Bristol needs a separate report for each waste type. */
    suspend fun submit(
        collectionDate: LocalDate,
        bins: List<BinType>,
        postcode: String,
        notes: String,
        reportedAt: LocalDateTime,
        photoPath: String? = null,
        location: GeoPoint? = null
    ): List<MissedReport> {
        val reports = bins.map { binType ->
            MissedReport(
                reference = reportReference(collectionDate, binType),
                binType = binType,
                collectionDate = collectionDate,
                reportedAt = reportedAt,
                postcode = postcode,
                notes = notes,
                photoUri = photoPath,
                latitude = location?.latitude,
                longitude = location?.longitude
            )
        }
        dao.insertAll(reports)
        return reports
    }
}
