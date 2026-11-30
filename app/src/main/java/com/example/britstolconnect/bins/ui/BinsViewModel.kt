package com.example.britstolconnect.bins.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import com.example.britstolconnect.bins.data.BinRepository
import com.example.britstolconnect.bins.data.HomeLocation
import com.example.britstolconnect.bins.data.HouseholdSchedule
import com.example.britstolconnect.bins.data.HouseholdStore
import com.example.britstolconnect.bins.weather.WeatherRepository
import java.time.LocalDate
import com.example.britstolconnect.bins.BinsContainer

/**
 * Watches the saved household, location and "put out" tick, and turns them into [BinsUiState].
 * Shows the schedule straight away, then adds the hot-weather warning once the forecast arrives,
 * so a slow or missing internet connection never holds up the main screen.
 */
class BinsViewModel(
    private val householdStore: HouseholdStore,
    private val repository: BinRepository,
    private val weatherRepository: WeatherRepository,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private data class Inputs(val household: HouseholdSchedule?, val location: HomeLocation?, val putOutFor: LocalDate?)

    val uiState: StateFlow<BinsUiState> = combine(
        householdStore.household,
        householdStore.homeLocation,
        householdStore.putOutFor
    ) { household, location, putOutFor -> Inputs(household, location, putOutFor) }
        .transform { (household, location, putOutFor) ->
            if (household == null) {
                emit(BinsUiState(isLoading = false, needsSetup = true))
                return@transform
            }

            val date = today()
            val collections = repository.upcomingCollections(household, from = date, weeksAhead = WEEKS_AHEAD)
            val schedule = buildUiState(collections, date, putOutFor = putOutFor, usualDay = household.collectionDay)
            emit(schedule) // 1) the schedule, instantly

            val nextDate = schedule.nextDay?.date
            if (location != null && nextDate != null) {
                val maxTemp = weatherRepository.maxTemperatureOn(location, nextDate)
                if (maxTemp != null) emit(buildUiState(collections, date, maxTemp, putOutFor, household.collectionDay)) // 2) plus the forecast
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BinsUiState()
        )

    /** "I've put them out" (true) or "Undo" (false) for the next collection. */
    fun setBinsPutOut(done: Boolean) {
        val nextDate = uiState.value.nextDay?.date ?: return
        viewModelScope.launch { householdStore.setPutOutFor(if (done) nextDate else null) }
    }

    companion object {
        private const val WEEKS_AHEAD = 8

        /** Tells Android how to build this ViewModel, since it needs objects from the container. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val bins = BinsContainer.from(checkNotNull(this[APPLICATION_KEY]))
                BinsViewModel(
                    householdStore = bins.householdStore,
                    repository = bins.binRepository,
                    weatherRepository = bins.weatherRepository
                )
            }
        }
    }
}
