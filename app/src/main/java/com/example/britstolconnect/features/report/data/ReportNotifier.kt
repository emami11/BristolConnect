package com.example.britstolconnect.features.report.data

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.britstolconnect.MainActivity
import com.example.britstolconnect.R
import com.example.britstolconnect.bins.reminders.hasNotificationPermission
import com.example.britstolconnect.features.report.model.ProblemReport
import com.example.britstolconnect.features.report.model.ReportStatus
import com.example.britstolconnect.features.report.model.reportReference

/** Tells the user when the status of one of their reports changes. */
class ReportNotifier(private val context: Context) {

    @SuppressLint("MissingPermission") // We check hasNotificationPermission() first.
    fun showStatusChange(report: ProblemReport, status: ReportStatus) {
        if (!hasNotificationPermission(context)) return

        // Creating a channel that already exists does nothing, so this is safe to repeat.
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Report updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "When the status of a problem you reported changes"
            }
        )

        // Each report has its own number, so a new update replaces that report's last one.
        val notificationId = FIRST_ID + report.id.toInt()

        val openApp = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_report)
            .setColor(0xFF0B5C6B.toInt())
            .setContentTitle("${reportReference(report.id)} is now ${status.label}")
            .setContentText("${report.category}: ${status.explanation}")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private companion object {
        const val CHANNEL_ID = "report_updates"
        const val FIRST_ID = 20_000
    }
}
