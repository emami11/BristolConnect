package com.example.britstolconnect.bins.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.britstolconnect.bins.data.BinRepository
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.HouseholdStore
import com.example.britstolconnect.bins.data.ReportRepository
import com.example.britstolconnect.bins.reports.DeviceLocationProvider
import com.example.britstolconnect.bins.reports.GeoPoint
import com.example.britstolconnect.bins.reports.ReportEligibility
import com.example.britstolconnect.bins.reports.reportEligibility
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import com.example.britstolconnect.bins.BinsContainer

class ReportViewModel(
    householdStore: HouseholdStore,
    private val binRepository: BinRepository,
    private val reportRepository: ReportRepository,
    private val locationProvider: DeviceLocationProvider,
    private val pausedDays: Set<LocalDate> = DemoData.festivePause,
    private val clock: () -> LocalDateTime = { LocalDateTime.now() }
) : ViewModel() {

    private val form = MutableStateFlow(ReportForm())

    /** The current time now, then every 30 seconds – keeps the countdown fresh while the screen is open. */
    private val ticker: Flow<LocalDateTime> = flow {
        while (true) {
            emit(clock())
            delay(30_000)
        }
    }

    /** Combines five live sources into one screen state. Any of them changing redraws the screen. */
    val uiState: StateFlow<ReportUiState> = combine(
        householdStore.household,
        householdStore.homeLocation,
        reportRepository.reports,
        ticker,
        form
    ) { household, location, history, now, formState ->
        if (household == null) {
            ReportUiState(isLoading = false, needsSetup = true)
        } else {
            // Start a week back, so yesterday's missed collection can still be reported today.
            val collections = binRepository.upcomingCollections(
                household, from = now.toLocalDate().minusDays(7), weeksAhead = 3
            )
            val eligibility = reportEligibility(collections, now, pausedDays)
            ReportUiState(
                isLoading = false,
                eligibility = eligibility,
                now = now,
                postcode = location?.postcode.orEmpty(),
                home = location?.let { GeoPoint(it.latitude, it.longitude) },
                alreadyReported = (eligibility as? ReportEligibility.Open)
                    ?.let { binsAlreadyReported(history, it.collectionDate) }
                    .orEmpty(),
                form = formState,
                history = history
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportUiState()
    )

    fun onBinToggled(binType: BinType) =
        form.update { current ->
            val selected = if (binType in current.selectedBins) {
                current.selectedBins - binType
            } else {
                current.selectedBins + binType
            }
            current.copy(selectedBins = selected, justSubmitted = emptyList())
        }

    fun onNotesChanged(notes: String) =
        form.update { it.copy(notes = notes.take(300)) }

    // ---- Photo ----

    fun onPhotoTaken(path: String) {
        form.value.photoPath?.let { old -> if (old != path) File(old).delete() } // replacing: tidy up the old one
        form.update { it.copy(photoPath = path, justSubmitted = emptyList()) }
    }

    fun onPhotoRemoved() {
        form.value.photoPath?.let { File(it).delete() }
        form.update { it.copy(photoPath = null) }
    }

    // ---- Location ----

    fun attachLocation() {
        if (form.value.isLocating) return
        form.update { it.copy(isLocating = true, locationMessage = null) }
        viewModelScope.launch {
            val point = locationProvider.currentLocation()
            form.update {
                it.copy(
                    isLocating = false,
                    location = point,
                    locationMessage = if (point == null) "Couldn't get your location – check location is switched on." else null
                )
            }
        }
    }

    fun onLocationPermissionDenied() =
        form.update { it.copy(locationMessage = "Location permission was refused. You can still report without it.") }

    fun removeLocation() = form.update { it.copy(location = null, locationMessage = null) }

    // ---- Submit ----

    fun submit() {
        val state = uiState.value
        val open = state.eligibility as? ReportEligibility.Open ?: return
        val bins = (state.form.selectedBins - state.alreadyReported).sorted()
        if (bins.isEmpty() || state.form.isSubmitting) return

        form.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val saved = reportRepository.submit(
                collectionDate = open.collectionDate,
                bins = bins,
                postcode = state.postcode,
                notes = state.form.notes.trim(),
                reportedAt = clock(),
                photoPath = state.form.photoPath,
                location = state.form.location
            )
            form.value = ReportForm(justSubmitted = saved.map { it.reference }) // clear the form, show references
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val bins = BinsContainer.from(checkNotNull(this[APPLICATION_KEY]))
                ReportViewModel(
                    householdStore = bins.householdStore,
                    binRepository = bins.binRepository,
                    reportRepository = bins.reportRepository,
                    locationProvider = bins.locationProvider
                )
            }
        }
    }
}
