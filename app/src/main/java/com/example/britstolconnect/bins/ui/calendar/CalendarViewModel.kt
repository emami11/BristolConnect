package com.example.britstolconnect.bins.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import com.example.britstolconnect.bins.calendar.CalendarDay
import com.example.britstolconnect.bins.calendar.monthGrid
import com.example.britstolconnect.bins.data.BinRepository
import com.example.britstolconnect.bins.data.HouseholdStore
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import com.example.britstolconnect.bins.BinsContainer

data class CalendarUiState(
    val isLoading: Boolean = true,
    val needsSetup: Boolean = false,
    val month: YearMonth = YearMonth.now(),
    val cells: List<CalendarDay?> = emptyList(),
    val selected: CalendarDay? = null,
    val usualDay: DayOfWeek? = null,
    val canGoBack: Boolean = true,
    val canGoForward: Boolean = true
)

/** Shows one month at a time; the resident can step a month back or up to a year ahead. */
class CalendarViewModel(
    householdStore: HouseholdStore,
    private val repository: BinRepository,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val thisMonth = YearMonth.from(today())
    private val month = MutableStateFlow(thisMonth)
    private val selectedDate = MutableStateFlow(today())

    val uiState: StateFlow<CalendarUiState> = combine(
        householdStore.household,
        month,
        selectedDate
    ) { household, shownMonth, selected ->
        if (household == null) {
            CalendarUiState(isLoading = false, needsSetup = true, month = shownMonth)
        } else {
            // Start a week early so a collection pushed into this month by a holiday still shows.
            val collections = repository.upcomingCollections(
                household, from = shownMonth.atDay(1).minusDays(7), weeksAhead = 7
            )
            val cells = monthGrid(shownMonth, collections, household.collectionDay, today())
            CalendarUiState(
                isLoading = false,
                month = shownMonth,
                cells = cells,
                selected = cells.filterNotNull().firstOrNull { it.date == selected },
                usualDay = household.collectionDay,
                canGoBack = shownMonth > thisMonth.minusMonths(MONTHS_BACK),
                canGoForward = shownMonth < thisMonth.plusMonths(MONTHS_AHEAD)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    fun previousMonth() = month.update { current ->
        if (current > thisMonth.minusMonths(MONTHS_BACK)) current.minusMonths(1) else current
    }

    fun nextMonth() = month.update { current ->
        if (current < thisMonth.plusMonths(MONTHS_AHEAD)) current.plusMonths(1) else current
    }

    fun select(date: LocalDate) {
        selectedDate.value = date
    }

    companion object {
        private const val MONTHS_BACK = 1L
        private const val MONTHS_AHEAD = 12L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val bins = BinsContainer.from(checkNotNull(this[APPLICATION_KEY]))
                CalendarViewModel(
                    householdStore = bins.householdStore,
                    repository = bins.binRepository
                )
            }
        }
    }
}
