package com.example.britstolconnect.bins.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.britstolconnect.MainActivity
import com.example.britstolconnect.R

/** True if we're allowed to show notifications (Android 13+ requires the user's permission). */
fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

/** Builds and shows bin reminder notifications. */
class ReminderNotifier(private val context: Context) {

    /**
     * A "channel" is a category of notifications. Users can mute or change it in system settings
     * without turning off the whole app. Required since Android 8.
     */
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Bin day reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "A reminder the evening before your bins are collected"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission") // We check hasNotificationPermission() first.
    fun show(title: String, text: String) {
        if (!hasNotificationPermission(context)) return

        // What happens when the notification is tapped: open the app.
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bin) // our own white wheelie-bin icon
            .setColor(0xFF0B5C6B.toInt())     // brand teal accent
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true) // disappears once tapped
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val CHANNEL_ID = "bin_reminders"
        const val NOTIFICATION_ID = 1001
    }
}
