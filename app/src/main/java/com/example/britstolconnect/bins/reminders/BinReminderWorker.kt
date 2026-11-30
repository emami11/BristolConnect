package com.example.britstolconnect.bins.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import com.example.britstolconnect.bins.ui.headlineFor
import java.time.LocalDate
import com.example.britstolconnect.bins.BinsContainer

/**
 * Runs in the background at reminder time (even if the app is closed):
 * checks the weather, shows the notification, refreshes the widget, then books the next reminder.
 */
class BinReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = BinsContainer.from(applicationContext)
        val household = container.householdStore.household.first() ?: return Result.success()

        val today = LocalDate.now()
        val collections = container.binRepository.upcomingCollections(household, from = today, weeksAhead = 3)

        val isTest = inputData.getBoolean(KEY_IS_TEST, false)
        val targetDate = if (isTest) {
            collections.firstOrNull()?.date
        } else {
            LocalDate.ofEpochDay(inputData.getLong(KEY_COLLECTION_DATE, today.toEpochDay()))
        }

        // Re-check against current settings – the resident may have changed their bin day since booking.
        val bins = collections.filter { it.date == targetDate }.map { it.binType }
        if (targetDate != null && bins.isNotEmpty()) {
            // Hot-weather twist: if collection day is forecast 25°C+, crews may start at 5am.
            val location = container.householdStore.homeLocation.first()
            val forecastMax = location?.let { container.weatherRepository.maxTemperatureOn(it, targetDate) }

            container.reminderNotifier.show(
                title = headlineFor(targetDate, today),
                text = reminderText(bins, forecastMax)
            )
        }

        container.widgetRefresher.refresh()

        if (!isTest) {
            // Book the next one. APPEND_OR_REPLACE queues it after this job instead of cancelling this job.
            container.reminderScheduler.reschedule(policy = ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
        return Result.success()
    }

    companion object {
        const val KEY_COLLECTION_DATE = "collection_date"
        const val KEY_IS_TEST = "is_test"
    }
}
