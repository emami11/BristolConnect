package com.example.britstolconnect.bins.ui.centres

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import com.example.britstolconnect.bins.centres.BristolRecyclingCentres
import com.example.britstolconnect.bins.centres.CentreStatus
import com.example.britstolconnect.bins.centres.RecyclingCentre
import com.example.britstolconnect.bins.centres.describeOpenDays
import com.example.britstolconnect.bins.centres.describeStatus
import com.example.britstolconnect.bins.centres.statusAt
import com.example.britstolconnect.bins.data.HouseholdStore
import com.example.britstolconnect.bins.reports.GeoPoint
import com.example.britstolconnect.bins.reports.distanceMetres
import java.time.LocalDateTime
import com.example.britstolconnect.bins.BinsContainer

/** One centre, ready to show. */
data class CentreRow(
    val centre: RecyclingCentre,
    val isOpen: Boolean,
    val statusText: String,
    val openDaysText: String,
    val distanceText: String?
)

data class CentresUiState(
    val home: GeoPoint? = null,
    val centres: List<CentreRow> = emptyList()
)

/** Lists Bristol's recycling centres, nearest first, with live "open now" status. */
class CentresViewModel(
    householdStore: HouseholdStore,
    private val clock: () -> LocalDateTime = { LocalDateTime.now() }
) : ViewModel() {

    /** Ticks once a minute so "open now" flips at the right time while the screen is open. */
    private val ticker = flow {
        while (true) {
            emit(clock())
            delay(60_000)
        }
    }

    val uiState: StateFlow<CentresUiState> = combine(householdStore.homeLocation, ticker) { location, now ->
        val home = location?.let { GeoPoint(it.latitude, it.longitude) }
        val rows = BristolRecyclingCentres.all
            .map { centre ->
                val status = statusAt(centre, now)
                val metres = home?.let { distanceMetres(it, GeoPoint(centre.latitude, centre.longitude)) }
                val row = CentreRow(
                    centre = centre,
                    isOpen = status is CentreStatus.OpenNow,
                    statusText = describeStatus(status, now),
                    openDaysText = "Open ${describeOpenDays(centre)}",
                    distanceText = metres?.let { "%.1f km away".format(it / 1000) }
                )
                row to (metres ?: 0.0)
            }
            .sortedBy { (_, metres) -> metres } // nearest first (keeps the official order if home is unknown)
            .map { (row, _) -> row }
        CentresUiState(home = home, centres = rows)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CentresUiState())

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val bins = BinsContainer.from(checkNotNull(this[APPLICATION_KEY]))
                CentresViewModel(householdStore = bins.householdStore)
            }
        }
    }
}
