package com.example.britstolconnect.bins.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.britstolconnect.bins.data.HouseholdStore
import com.example.britstolconnect.bins.data.PostcodeRepository
import com.example.britstolconnect.bins.reminders.ReminderScheduler
import com.example.britstolconnect.bins.reminders.ReminderSettings
import com.example.britstolconnect.bins.widget.WidgetRefresher
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import com.example.britstolconnect.bins.BinsContainer

/** Holds the setup form's answers, checks the postcode, and saves when the resident taps Save. */
class SetupViewModel(
    private val householdStore: HouseholdStore,
    private val postcodeRepository: PostcodeRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetRefresher: WidgetRefresher,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

    init {
        // Pre-fill previous answers (if any) and reminder choices.
        viewModelScope.launch {
            val saved = householdStore.household.first()
            val reminders = householdStore.reminderSettings.first()
            val answers = saved?.toSetupUiState(today(), householdStore.homeLocation.first()) ?: SetupUiState()
            _uiState.value = answers.copy(remindersEnabled = reminders.enabled, reminderTime = reminders.time)
        }
    }

    // ---- Postcode ----

    fun onPostcodeChanged(input: String) =
        _uiState.update {
            // Typing anything new means the old check no longer applies.
            it.copy(postcodeInput = input.uppercase().take(10), postcodeStatus = PostcodeStatus.NotChecked)
        }

    fun checkPostcode() {
        val input = _uiState.value.postcodeInput
        _uiState.update { it.copy(postcodeStatus = PostcodeStatus.Checking) }

        viewModelScope.launch {
            val status = postcodeRepository.lookup(input).toPostcodeStatus()
            _uiState.update { current ->
                if (current.postcodeInput != input) {
                    current // The resident typed something new while we were checking – ignore this old answer.
                } else {
                    current.copy(
                        postcodeStatus = status,
                        postcodeInput = (status as? PostcodeStatus.Valid)?.location?.postcode ?: current.postcodeInput
                    )
                }
            }
        }
    }

    // ---- Bin questions ----

    fun onDaySelected(day: DayOfWeek) =
        _uiState.update { it.copy(collectionDay = day) }

    fun onBlackBinAnswered(thisWeek: Boolean) =
        _uiState.update { it.copy(blackBinThisWeek = thisWeek) }

    fun onGardenWasteChanged(hasGarden: Boolean) =
        _uiState.update {
            it.copy(hasGardenWaste = hasGarden, greenBinThisWeek = if (hasGarden) it.greenBinThisWeek else null)
        }

    fun onGreenBinAnswered(thisWeek: Boolean) =
        _uiState.update { it.copy(greenBinThisWeek = thisWeek) }

    // ---- Reminders ----

    fun onRemindersChanged(enabled: Boolean) =
        _uiState.update { it.copy(remindersEnabled = enabled, showNotificationPermissionHint = false) }

    fun onNotificationPermissionDenied() =
        _uiState.update { it.copy(remindersEnabled = false, showNotificationPermissionHint = true) }

    fun onReminderTimeSelected(time: LocalTime) =
        _uiState.update { it.copy(reminderTime = time) }

    fun sendTestReminder() = reminderScheduler.sendTestReminder()

    // ---- Save ----

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        val location = state.location ?: return
        val schedule = state.toHouseholdSchedule(today()) ?: return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            householdStore.save(schedule, location)
            householdStore.saveReminderSettings(ReminderSettings(state.remindersEnabled, state.reminderTime))
            reminderScheduler.reschedule() // book (or cancel) the next reminder using the new settings
            widgetRefresher.refresh()      // the home-screen widget shows the new schedule straight away
            onSaved()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val bins = BinsContainer.from(checkNotNull(this[APPLICATION_KEY]))
                SetupViewModel(
                    householdStore = bins.householdStore,
                    postcodeRepository = bins.postcodeRepository,
                    reminderScheduler = bins.reminderScheduler,
                    widgetRefresher = bins.widgetRefresher
                )
            }
        }
    }
}
