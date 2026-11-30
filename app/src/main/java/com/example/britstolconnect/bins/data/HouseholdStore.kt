package com.example.britstolconnect.bins.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.example.britstolconnect.bins.reminders.ReminderSettings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** One small key–value file on the phone, named "household". */
private val Context.householdDataStore: DataStore<Preferences> by preferencesDataStore(name = "household")

/**
 * Saves and loads the resident's bin set-up, home location, reminder choices and
 * "I've put them out" tick on the phone.
 * Dates are stored as "epoch days" (days since 1 Jan 1970) and times as "minutes since midnight",
 * because DataStore can only hold simple types like String, Int, Long, Double and Boolean.
 */
class HouseholdStore(private val context: Context) {

    private object Keys {
        val COLLECTION_DAY = stringPreferencesKey("collection_day")
        val RUBBISH_ANCHOR = longPreferencesKey("rubbish_anchor_epoch_day")
        val GARDEN_ANCHOR = longPreferencesKey("garden_anchor_epoch_day")
        val POSTCODE = stringPreferencesKey("postcode")
        val WARD = stringPreferencesKey("ward")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_MINUTE_OF_DAY = intPreferencesKey("reminder_minute_of_day")
        val PUT_OUT_FOR = longPreferencesKey("bins_put_out_for_epoch_day")
    }

    /** The saved bin schedule, or null if the resident hasn't set up yet. */
    val household: Flow<HouseholdSchedule?> = context.householdDataStore.data.map { prefs ->
        val day = prefs[Keys.COLLECTION_DAY]
        val rubbishAnchor = prefs[Keys.RUBBISH_ANCHOR]
        if (day == null || rubbishAnchor == null) {
            null
        } else {
            HouseholdSchedule(
                collectionDay = DayOfWeek.valueOf(day),
                rubbishAnchor = LocalDate.ofEpochDay(rubbishAnchor),
                gardenAnchor = prefs[Keys.GARDEN_ANCHOR]?.let { LocalDate.ofEpochDay(it) }
            )
        }
    }

    /** The saved home location, or null if no postcode has been confirmed yet. */
    val homeLocation: Flow<HomeLocation?> = context.householdDataStore.data.map { prefs ->
        val postcode = prefs[Keys.POSTCODE]
        val latitude = prefs[Keys.LATITUDE]
        val longitude = prefs[Keys.LONGITUDE]
        if (postcode == null || latitude == null || longitude == null) {
            null
        } else {
            HomeLocation(postcode, prefs[Keys.WARD], latitude, longitude)
        }
    }

    /** The saved reminder choices (or the defaults if never set). */
    val reminderSettings: Flow<ReminderSettings> = context.householdDataStore.data.map { prefs ->
        val defaults = ReminderSettings()
        ReminderSettings(
            enabled = prefs[Keys.REMINDERS_ENABLED] ?: defaults.enabled,
            time = prefs[Keys.REMINDER_MINUTE_OF_DAY]?.let { LocalTime.ofSecondOfDay(it * 60L) } ?: defaults.time
        )
    }

    /** Which collection day the resident has ticked "I've put them out" for (if any). */
    val putOutFor: Flow<LocalDate?> = context.householdDataStore.data.map { prefs ->
        prefs[Keys.PUT_OUT_FOR]?.let { LocalDate.ofEpochDay(it) }
    }

    /** Saves schedule and location in one go, so we never end up with half-saved settings. */
    suspend fun save(schedule: HouseholdSchedule, location: HomeLocation) {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.COLLECTION_DAY] = schedule.collectionDay.name
            prefs[Keys.RUBBISH_ANCHOR] = schedule.rubbishAnchor.toEpochDay()
            val gardenAnchor = schedule.gardenAnchor
            if (gardenAnchor != null) {
                prefs[Keys.GARDEN_ANCHOR] = gardenAnchor.toEpochDay()
            } else {
                prefs.remove(Keys.GARDEN_ANCHOR)
            }

            prefs[Keys.POSTCODE] = location.postcode
            val ward = location.ward
            if (ward != null) prefs[Keys.WARD] = ward else prefs.remove(Keys.WARD)
            prefs[Keys.LATITUDE] = location.latitude
            prefs[Keys.LONGITUDE] = location.longitude
        }
    }

    suspend fun saveReminderSettings(settings: ReminderSettings) {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.REMINDERS_ENABLED] = settings.enabled
            prefs[Keys.REMINDER_MINUTE_OF_DAY] = settings.time.toSecondOfDay() / 60
        }
    }

    /** Tick (a date) or untick (null) "I've put them out". */
    suspend fun setPutOutFor(date: LocalDate?) {
        context.householdDataStore.edit { prefs ->
            if (date != null) prefs[Keys.PUT_OUT_FOR] = date.toEpochDay() else prefs.remove(Keys.PUT_OUT_FOR)
        }
    }
}
