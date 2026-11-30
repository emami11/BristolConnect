package com.example.britstolconnect.bins.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.first
import com.example.britstolconnect.bins.data.BinRepository
import com.example.britstolconnect.bins.data.HouseholdStore
import java.time.Duration
import java.time.LocalDateTime

/** Books (or cancels) the next reminder with WorkManager. */
class ReminderScheduler(
    context: Context,
    private val householdStore: HouseholdStore,
    private val binRepository: BinRepository
) {
    private val workManager = WorkManager.getInstance(context)

    /** Works out when the next reminder is due and books it, replacing any earlier booking. */
    suspend fun reschedule(
        now: LocalDateTime = LocalDateTime.now(),
        policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE
    ) {
        val household = householdStore.household.first()
        val settings = householdStore.reminderSettings.first()

        if (household == null || !settings.enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }

        val collections = binRepository.upcomingCollections(household, from = now.toLocalDate(), weeksAhead = 3)
        val plan = planNextReminder(collections.map { it.date }, settings.time, now) ?: return

        val request = OneTimeWorkRequestBuilder<BinReminderWorker>()
            .setInitialDelay(Duration.between(now, plan.remindAt))
            .setInputData(workDataOf(BinReminderWorker.KEY_COLLECTION_DATE to plan.collectionDate.toEpochDay()))
            .build()

        workManager.enqueueUniqueWork(WORK_NAME, policy, request)
    }

    /** Shows a reminder for the next collection straight away – for testing and demos. */
    fun sendTestReminder() {
        val request = OneTimeWorkRequestBuilder<BinReminderWorker>()
            .setInputData(workDataOf(BinReminderWorker.KEY_IS_TEST to true))
            .build()
        workManager.enqueue(request)
    }

    private companion object {
        const val WORK_NAME = "bin_reminder"
    }
}